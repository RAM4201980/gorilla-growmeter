package tech.hcgt.growmeter

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.hardware.*
import android.media.*
import android.os.SystemClock
import android.view.Surface
import android.view.View
import java.util.Locale
import kotlin.math.*

class LevelBubble(context:Context):View(context),SensorEventListener {
    private val manager=context.getSystemService(SensorManager::class.java)!!
    private val source=manager.getDefaultSensor(Sensor.TYPE_GRAVITY)?:manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private var tilt:Tools.Tilt?=null
    private var message="Waiting for tilt"
    private fun update(text:String){
        message=text
        contentDescription=text
        invalidate()
    }
    fun start(){
        stop()
        val s=source
        if(s==null || !manager.registerListener(this,s,SensorManager.SENSOR_DELAY_UI))
            update("Level sensor unavailable")
        else update("Hold the screen face up")
    }
    fun stop(){manager.unregisterListener(this);tilt=null;update("Level paused")}
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
    override fun onSensorChanged(event:SensorEvent){
        if(event.values.size<3)return
        val x=event.values[0].toDouble()
        val y=event.values[1].toDouble()
        val z=event.values[2].toDouble()
        val t=when(display?.rotation){
            Surface.ROTATION_90 -> Tools.tilt(y,-x,z)
            Surface.ROTATION_180 -> Tools.tilt(-x,-y,z)
            Surface.ROTATION_270 -> Tools.tilt(-y,x,z)
            else -> Tools.tilt(x,y,z)
        }
        tilt=t
        update(when{
            t==null -> "Hold steady"
            z<=0 -> "Turn screen face up"
            t.level -> "Level · %.1f°".format(Locale.US,t.angle)
            else -> "Tilt · %.1f°".format(Locale.US,t.angle)
        })
    }
    override fun onDraw(c:Canvas){
        super.onDraw(c)
        val r=min(height*.39f,width*.16f)
        val x=r+5f;val y=height*.5f
        pen.style=Paint.Style.STROKE;pen.strokeWidth=3f;pen.color=Color.LTGRAY
        c.drawCircle(x,y,r,pen);c.drawCircle(x,y,r*.26f,pen)
        pen.style=Paint.Style.FILL
        val t=tilt
        pen.color=if(t?.level==true)Color.rgb(141,240,177) else Color.rgb(255,209,112)
        if(t!=null && t.angle<90){
            val scale=r*.85/max(0.20,hypot(t.dx,t.dy))
            c.drawCircle(x+(t.dx*scale).toFloat(),y-(t.dy*scale).toFloat(),r*.13f,pen)
        }
        pen.textSize=min(16f*resources.displayMetrics.scaledDensity,width*.6f/max(1,message.length)*1.7f)
        c.drawText(message,x+r*1.28f,y+pen.textSize*.35f,pen)
    }
}

class NoiseCheck(private val owner:Activity){
    @Volatile private var runId=0
    @Volatile private var busy=false
    fun cancel(){runId++}
    fun sample(done:(Double?,String)->Unit):Boolean{
        if(busy)return false
        busy=true
        val id=++runId
        Thread {
            var mic:AudioRecord?=null
            var result:Double?=null
            var reason="Microphone unavailable or busy"
            try{
                val rate=44100
                val mono=AudioFormat.CHANNEL_IN_MONO
                val format=AudioFormat.ENCODING_PCM_16BIT
                val minimum=AudioRecord.getMinBufferSize(rate,mono,format)
                check(minimum>0)
                val recorder=AudioRecord(MediaRecorder.AudioSource.MIC,rate,mono,format,max(minimum,16384))
                mic=recorder
                check(recorder.state==AudioRecord.STATE_INITIALIZED && id==runId)
                recorder.startRecording()
                val buf=ShortArray(2048)
                val power=Tools.AudioPower()
                val deadline=SystemClock.elapsedRealtime()+5500
                while(id==runId && power.count<rate*3 && SystemClock.elapsedRealtime()<deadline){
                    val n=recorder.read(buf,0,min(buf.size,rate*3-power.count),AudioRecord.READ_NON_BLOCKING)
                    check(n>=0)
                    if(n==0)Thread.sleep(15) else power.add(buf,n)
                }
                buf.fill(0)
                reason=when{
                    power.count<rate*3 -> "Incomplete sample. Try again."
                    power.clipped -> "Clipped signal. Move farther away."
                    else -> "No measurable signal. Check microphone access."
                }
                if(power.count==rate*3)result=power.db()
            }catch(_:Exception){reason="Microphone unavailable. Check permission or other apps."}
            finally{
                runCatching{mic?.stop()}
                runCatching{mic?.release()}
                owner.runOnUiThread {
                    busy=false
                    if(id==runId && !owner.isDestroyed && !owner.isFinishing)done(result,reason)
                }
            }
        }.start()
        return true
    }
}
