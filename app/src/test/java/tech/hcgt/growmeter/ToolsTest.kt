package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test

class ToolsTest {
    @Test fun level(){assertTrue(Tools.tilt(0.0,0.0,9.81)!!.level)}
    @Test fun tilt(){assertEquals(45.0,Tools.tilt(7.0,0.0,7.0)!!.angle,0.001)}
    @Test fun upsideDown(){assertFalse(Tools.tilt(0.0,0.0,-9.81)!!.level)}
    @Test fun rejectMotion(){assertNull(Tools.tilt(0.0,0.0,0.0));assertNull(Tools.tilt(Double.NaN,0.0,9.8))}
    @Test fun leakPeak(){
        val l=Tools.Leaks(2.0)
        listOf(0.0,2.0,3.0,1.9,2.1,1.0,2.3).forEachIndexed{i,v->l.observe(v,i.toLong())}
        assertEquals(2,l.count);assertEquals(1L,l.first);assertEquals(3.0,l.peak,0.0)
    }
    @Test fun saturationIsLowerBound(){
        val l=Tools.Leaks(1.0)
        l.observe(100.0,10L,true)
        l.observe(0.0,20L)
        assertTrue(l.limited)
        assertEquals(100.0,l.peak,0.0)
    }
    @Test fun initialBright(){val l=Tools.Leaks(1.0);l.observe(5.0,7L);assertEquals(1,l.count)}
    @Test fun dark(){val l=Tools.Leaks(1.0);l.observe(0.0,1L);assertNull(l.first)}
    @Test fun invalid(){val l=Tools.Leaks(1.0);l.observe(null,0L);l.observe(Double.NaN,1L);assertEquals(2,l.invalid);assertEquals(0,l.count)}
    @Test(expected=IllegalArgumentException::class) fun badThreshold(){Tools.Leaks(0.0)}
    @Test fun noise(){val p=Tools.AudioPower();p.add(shortArrayOf(16384,-16384),2);assertEquals(-6.0206,p.db()!!,0.0001)}
    @Test fun silence(){val p=Tools.AudioPower();p.add(ShortArray(10),10);assertNull(p.db())}
    @Test fun clipped(){val p=Tools.AudioPower();p.add(shortArrayOf(-32768),1);assertNull(p.db());assertTrue(p.clipped)}
    @Test fun partialRead(){val p=Tools.AudioPower();p.add(shortArrayOf(123,32767),1);assertFalse(p.clipped);assertEquals(1,p.count)}
    @Test fun doubling(){val a=Tools.AudioPower();val b=Tools.AudioPower();a.add(shortArrayOf(100),1);b.add(shortArrayOf(200),1);assertEquals(6.0206,b.db()!!-a.db()!!,0.001)}
    @Test fun power(){val b=Tools.bill(500.0,12.0,0.25)!!;assertEquals(6.0,b.kwh,0.0);assertEquals(45.0,b.month,0.0);assertEquals(547.5,b.year,0.0)}
    @Test fun zero(){assertEquals(0.0,Tools.bill(0.0,24.0,0.1)!!.daily,0.0)}
    @Test fun invalidPower(){
        assertNull(Tools.bill(10.0,24.01,0.0));assertNull(Tools.bill(10.0,1.0,-0.1))
        assertNull(Tools.bill(-1.0,1.0,1.0));assertNull(Tools.bill(Double.NaN,1.0,1.0))
        assertNull(Tools.bill(Double.MAX_VALUE,24.0,Double.MAX_VALUE))
    }
}
