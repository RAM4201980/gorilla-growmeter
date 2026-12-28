package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test

class SensorDiagnosticsTest {
    private fun readings(vararg values:Double)=values.mapIndexed{i,v->SensorDiagnostics.Reading(v,i.toLong()+1)}
    private fun pairs(vararg values:Pair<Double,Double>)=values.mapIndexed{i,v->
        SensorDiagnostics.ReferenceReading(SensorDiagnostics.Reading(v.first,i.toLong()+1),v.second)
    }
    @Test fun identicalIndependentObservations(){
        val r=SensorDiagnostics.repeatability(readings(100.0,100.0,100.0))!!
        assertEquals(0.0,r.cvPercent,1e-9);assertEquals(0.0,r.rangePercent,1e-9);assertEquals(100.0,r.mean,1e-9)
    }
    @Test fun repeatabilitySampleCoefficientOfVariation(){
        val r=SensorDiagnostics.repeatability(readings(90.0,100.0,110.0))!!
        assertEquals(10.0,r.cvPercent,1e-9);assertEquals(20.0,r.rangePercent,1e-9)
    }
    @Test fun repeatabilityRejectsBadDataAndInsufficientSamples(){
        assertNull(SensorDiagnostics.repeatability(readings(1.0,2.0)))
        assertNull(SensorDiagnostics.repeatability(readings(0.0,1.0,2.0)))
        assertNull(SensorDiagnostics.repeatability(readings(1.0,Double.NaN,2.0)))
        assertNull(SensorDiagnostics.repeatability(List(9){SensorDiagnostics.Reading(1.0,it.toLong())}))
        assertNull(SensorDiagnostics.repeatability(List(3){SensorDiagnostics.Reading(1.0,5)}))
    }
    @Test fun proportionalReferencePerfectFit(){
        val r=SensorDiagnostics.proportionality(pairs(1000.0 to 20.0,2000.0 to 40.0,4000.0 to 80.0))!!
        assertEquals(0.02,r.gain,1e-9);assertEquals(0.0,r.maxResidualPercent,1e-9);assertTrue(r.monotonic)
    }
    @Test fun nonlinearityAndNonmonotonicObservationsAreVisible(){
        val r=SensorDiagnostics.proportionality(pairs(1000.0 to 20.0,2000.0 to 80.0,4000.0 to 40.0))!!
        assertFalse(r.monotonic);assertTrue(r.maxResidualPercent>0)
    }
    @Test fun conflictingReferencesAtEqualRawReadingsCannotDependOnCaptureOrder(){
        val ascending=pairs(1000.0 to 20.0,1000.0 to 30.0,2000.0 to 40.0,4000.0 to 80.0)
        val swapped=pairs(1000.0 to 30.0,1000.0 to 20.0,2000.0 to 40.0,4000.0 to 80.0)
        assertFalse(SensorDiagnostics.proportionality(ascending)!!.monotonic)
        assertFalse(SensorDiagnostics.proportionality(swapped)!!.monotonic)
    }
    @Test fun exactRepeatAtSameLevelDoesNotImplyConflict(){
        val repeated=pairs(1000.0 to 20.0,1000.0 to 20.0,2000.0 to 40.0,4000.0 to 80.0)
        assertTrue(SensorDiagnostics.proportionality(repeated)!!.monotonic)
    }
    @Test fun noLinearityClaimForNarrowSpanOrRepeatedLevels(){
        assertNull(SensorDiagnostics.proportionality(pairs(1000.0 to 20.0,1100.0 to 22.0,1200.0 to 24.0)))
        assertNull(SensorDiagnostics.proportionality(pairs(1000.0 to 20.0,1000.0 to 40.0,4000.0 to 80.0)))
        assertNull(SensorDiagnostics.proportionality(pairs(1000.0 to 20.0,2000.0 to 20.0,4000.0 to 80.0)))
    }
    @Test fun rejectsInvalidReferenceAndDuplicateEvent(){
        assertNull(SensorDiagnostics.proportionality(pairs(1000.0 to 20.0,2000.0 to Double.POSITIVE_INFINITY,4000.0 to 80.0)))
        val p=pairs(1000.0 to 20.0,2000.0 to 40.0,4000.0 to 80.0)
        assertNull(SensorDiagnostics.proportionality(p.map{it.copy(phone=it.phone.copy(observedMs=1))}))
    }
    @Test fun captureGuards()
    {
        val s=LiveMeter.Sample(100.0,100.0,1.0,10,false,false)
        assertTrue(SensorDiagnostics.canCapture(s,emptyList()))
        assertFalse(SensorDiagnostics.canCapture(s,listOf(SensorDiagnostics.Reading(100.0,10))))
        assertFalse(SensorDiagnostics.canCapture(s.copy(nearLimit=true),emptyList()))
        assertFalse(SensorDiagnostics.canCapture(s.copy(variable=true),emptyList()))
        assertFalse(SensorDiagnostics.canCapture(null,emptyList()))
        assertFalse(SensorDiagnostics.canCapture(s.copy(rawLux=0.0),emptyList()))
    }
}
