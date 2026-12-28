package tech.hcgt.growmeter

import android.content.ContentValues
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSensor
import org.robolectric.shadows.ShadowSensorManager
import java.io.StringWriter

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class MainActivityTest {
    @Before fun resetDatabase() {
        val context=RuntimeEnvironment.getApplication()
        context.deleteDatabase("growmeter.db")
        context.getSharedPreferences("local", Context.MODE_PRIVATE).edit().clear().commit()
    }
    private fun views(root: View): Sequence<View> = sequence {
        yield(root)
        if(root is ViewGroup) for(i in 0 until root.childCount) yieldAll(views(root.getChildAt(i)))
    }
    private fun text(root: View)=views(root).filterIsInstance<TextView>().map{it.text.toString()}.joinToString("\n")
    private fun button(root: View, name:String)=views(root).filterIsInstance<Button>().first{it.text.toString()==name}
    private fun field(root: View, hint:String)=views(root).filterIsInstance<EditText>().first{it.hint?.toString()==hint}

    @Test fun launchesWithoutSensorAndDoesNotSaveInventedReading() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val root=controller.get().window.decorView
        assertTrue(text(root).contains("Gorilla GrowMeter"))
        assertTrue(text(root).contains("— lx"))
        button(root,"Save reading").performClick()
        RecordStore(RuntimeEnvironment.getApplication()).use {
            assertTrue(it.latest("My space","Closet").isEmpty())
        }
        controller.pause().stop().destroy()
    }
    @Test fun manualObservationAndHistory() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val root=controller.get().window.decorView
        field(root,"Observation / growth-stage note").setText("Synthetic test observation")
        button(root,"Save observation").performClick()
        assertTrue(text(root).contains("Synthetic test observation"))
        controller.pause().stop().destroy()
    }
    @Test fun plannedScheduleAcrossMidnight() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val root=controller.get().window.decorView
        field(root,"Lights on (HH:mm)").setText("22:00")
        field(root,"Lights off (HH:mm)").setText("06:00")
        button(root,"Record planned schedule").performClick()
        assertTrue(text(root).contains("8h 00m planned light"))
        controller.pause().stop().destroy()
    }
    @Test fun databaseIsolationAndCsv() {
        RecordStore(RuntimeEnvironment.getApplication()).use { s->
            s.save("Room A","Closet","note",ContentValues().apply{put("note","=1+1")})
            s.save("Room B","Closet","note",ContentValues().apply{put("note","Private B")})
            assertEquals(1,s.latest("Room A","Closet").size)
            val csv=StringWriter();s.export("Room A","Closet",csv)
            assertTrue(csv.toString().contains("'=1+1"))
            assertFalse(csv.toString().contains("Private B"))
        }
    }
    @Test fun sensorEventSaveAndPause() {
        val context=RuntimeEnvironment.getApplication()
        val manager=context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        shadowOf(manager).addSensor(ShadowSensor.newInstance(Sensor.TYPE_LIGHT))
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=controller.get()
        val root=activity.window.decorView
        val event=ShadowSensorManager.createSensorEvent(1,Sensor.TYPE_LIGHT)
        event.values[0]=250f
        activity.onSensorChanged(event)
        assertTrue(text(root).contains("250") && text(root).contains("lx"))
        button(root,"Save reading").performClick()
        RecordStore(context).use{assertEquals(1,it.latest("My space","Closet").size)}
        controller.pause()
        assertTrue(text(root).contains("Sensor inactive"))
        controller.stop().destroy()
    }
    @Test fun backupRestoreMergesWithoutReplacingAndPreservesProfiles() {
        val context=RuntimeEnvironment.getApplication()
        val backup=StringWriter()
        RecordStore(context).use{s->
            s.save("Room A","Closet","note",ContentValues().apply{put("note","Original profile")})
            s.save("Room B","Closet","note",ContentValues().apply{put("note","Second profile")})
            s.backup(backup)
        }
        context.deleteDatabase("growmeter.db")
        RecordStore(context).use{s->
            val first=s.restore(java.io.StringReader(backup.toString()))
            assertEquals(2,first.imported)
            val second=s.restore(java.io.StringReader(backup.toString()))
            assertEquals(0,second.imported);assertEquals(2,second.skipped)
            assertEquals(1,s.latest("Room A","Closet").size)
            assertEquals(1,s.latest("Room B","Closet").size)
        }
    }
    @Test fun gridSnapshotRespectsProfileFactorAndWatermark(){
        val context=RuntimeEnvironment.getApplication()
        RecordStore(context).use{s->
            fun point(profile:String,index:Int,raw:Double,factor:Double){
                s.save(profile,"Closet","grid",ContentValues().apply{
                    put("raw_lux",raw);put("lux",raw*factor);put("factor",factor);put("sensor","fixture");put("grid_index",index)
                })
            }
            point("Room A",0,10.0,1.0);val marker=s.lastRecordId()
            point("Room A",0,20.0,1.0);point("Room A",1,30.0,2.0);point("Room B",2,40.0,1.0)
            assertEquals(mapOf(0 to 20.0),s.gridPoints("Room A","Closet",1.0,marker))
        }
    }
    @Test fun plantPlanAndReferenceRestoreByProfile(){
        val context=RuntimeEnvironment.getApplication()
        val ref=PlantLight.Reference("Flowering","Red + blue LED","Fixture specifications",null,25.0,0.0,75.0)
        val backup=StringWriter()
        RecordStore(context).use{s->
            s.save("Room A","Closet","schedule",ContentValues().apply{
                put("on_minute",1080);put("off_minute",360);put("light_minutes",720)
            })
            s.save("Room A","Closet","note",ContentValues().apply{put("note",ref.encode())})
            s.save("Room A","Closet","observed_off")
            assertNull(s.latestPlan("Room B","Closet"))
            assertNull(s.latestPlantReference("Room B","Closet"))
            s.backup(backup)
        }
        context.deleteDatabase("growmeter.db")
        RecordStore(context).use{s->
            assertEquals(3,s.restore(java.io.StringReader(backup.toString())).imported)
            assertEquals(PlantLight.Plan(1080,360),s.latestPlan("Room A","Closet"))
            assertEquals(ref,s.latestPlantReference("Room A","Closet"))
            assertEquals("observed_off",s.latestObserved("Room A","Closet")?.first)
        }
    }
    @Test fun twelveHourPresetSavesAndRestores(){
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val root=controller.get().window.decorView
        field(root,"Lights on (HH:mm)").setText("18:00")
        button(root,"Set 12h light / 12h dark").performClick()
        assertEquals("06:00",field(root,"Lights off (HH:mm)").text.toString())
        assertTrue(text(root).contains("12h 00m light / 12h 00m dark"))
        controller.pause().stop().destroy()
        val reopened=Robolectric.buildActivity(MainActivity::class.java).setup()
        assertEquals("18:00",field(reopened.get().window.decorView,"Lights on (HH:mm)").text.toString())
        reopened.pause().stop().destroy()
    }
    @Test fun fixtureControlsPresetsAreIndependentAndPortable(){
        val context=RuntimeEnvironment.getApplication()
        val veg=FixtureControls.Settings("Vegetative",listOf(75,10,50,null,null,null))
        val bloom=FixtureControls.Settings("Flowering",listOf(60,50,10,null,null,null))
        val backup=StringWriter()
        RecordStore(context).use{s->
            s.save("Room A","Closet","note",ContentValues().apply{put("note",veg.encode())})
            s.save("Room A","Closet","note",ContentValues().apply{put("note",bloom.encode())})
            s.save("Room B","Closet","note",ContentValues().apply{put("note",bloom.copy(preset="Vegetative").encode())})
            assertEquals(veg,s.latestFixtureSettings("Room A","Closet","Vegetative"))
            assertEquals(bloom,s.latestFixtureSettings("Room A","Closet","Flowering"))
            assertNull(s.latestFixtureSettings("Room A","Room","Vegetative"))
            s.backup(backup)
        }
        context.deleteDatabase("growmeter.db")
        RecordStore(context).use{s->
            assertEquals(3,s.restore(java.io.StringReader(backup.toString())).imported)
            assertEquals(veg,s.latestFixtureSettings("Room A","Closet","Vegetative"))
            assertEquals(bloom,s.latestFixtureSettings("Room A","Closet","Flowering"))
        }
    }
    @Test fun targetPersistsAndNoPpfdIsInvented(){
        val context=RuntimeEnvironment.getApplication()
        val t=CanopyMath.Target("Seedling",110.0,290.0)
        RecordStore(context).use{s->
            s.save("My space","Closet","note",ContentValues().apply{put("note",t.encode())})
            assertEquals(t,s.latestTarget("My space","Closet"))
            assertNull(s.latestTarget("Room B","Closet"))
        }
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val root=controller.get().window.decorView
        assertEquals("110.0",field(root,"Lower PPFD target").text.toString())
        assertTrue(text(root).contains("Estimated PPFD —"))
        button(root,"Save estimated PPFD").performClick()
        RecordStore(context).use{assertEquals(1,it.latest("My space","Closet").size)}
        controller.pause().stop().destroy()
    }
}
