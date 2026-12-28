package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test

class MeterMathTest {
    @Test fun calibration() {
        assertEquals(125.0, MeterMath.calibrate(100.0,1.25)!!,0.0)
        assertEquals(0.0, MeterMath.calibrate(0.0,1.0)!!,0.0)
    }
    @Test fun rejectsBadValues() {
        assertNull(MeterMath.calibrate(-1.0,1.0))
        assertNull(MeterMath.calibrate(Double.NaN,1.0))
        assertNull(MeterMath.calibrate(Double.MAX_VALUE,10.0))
        assertNull(MeterMath.calibrate(1.0,0.0))
    }
    @Test fun referenceCalibration() {
        assertEquals(2.0,MeterMath.calibrationFactor(100.0,200.0)!!,0.0)
        assertNull(MeterMath.calibrationFactor(0.0,100.0))
        assertNull(MeterMath.calibrationFactor(1.0,100.0))
    }
    @Test fun parsesClock() {
        assertEquals(1439,MeterMath.parseTime("23:59"))
        assertNull(MeterMath.parseTime("24:00"))
        assertNull(MeterMath.parseTime("1:00"))
    }
    @Test fun plannedDurations() {
        assertEquals(480,MeterMath.duration(480,960))
        assertEquals(480,MeterMath.duration(1320,360))
        assertNull(MeterMath.duration(60,60))
        assertNull(MeterMath.duration(-1,30))
    }
    @Test fun protectsCsv() {
        assertEquals("\"one,\"\"two\"\"\"",MeterMath.csv("one,\"two\""))
        assertEquals("\"'  =1+1\"",MeterMath.csv("  =1+1"))
        assertEquals("\"\"",MeterMath.csv(null))
        assertEquals("\"/QUOTE/\"",MeterMath.csv("/QUOTE/"))
    }
}
