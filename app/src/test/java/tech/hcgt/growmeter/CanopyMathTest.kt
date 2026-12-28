package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test

class CanopyMathTest {
    private val ref=CanopyMath.PairedReference("White / full-spectrum LED",20000.0,400.0)
    private fun sample(raw:Double,near:Boolean=false,variable:Boolean=false)=LiveMeter.Sample(raw,raw,1.0,1,near,variable)
    @Test fun pairedEstimateUsesRawSensorRatio(){
        assertEquals(400.0,ref.estimate(sample(20000.0),ref.source,true)!!,1e-9)
        assertEquals(500.0,ref.estimate(sample(25000.0),ref.source,true)!!,1e-9)
    }
    @Test fun noEstimateForDifferentFixtureOrUnconfirmed(){
        assertNull(ref.estimate(sample(20000.0),"HPS",true))
        assertNull(ref.estimate(sample(20000.0),ref.source,false))
        assertNull(ref.estimate(null,ref.source,true))
    }
    @Test fun noEstimateForUnstableSaturationOrExtrapolation(){
        assertNull(ref.estimate(sample(20000.0,near=true),ref.source,true))
        assertNull(ref.estimate(sample(20000.0,variable=true),ref.source,true))
        assertNull(ref.estimate(sample(9999.0),ref.source,true))
        assertNull(ref.estimate(sample(40001.0),ref.source,true))
        assertNull(ref.estimate(sample(Double.NaN),ref.source,true))
    }
    @Test fun invalidReferenceCannotConvert(){
        assertFalse(ref.copy(rawLux=0.0).valid())
        assertFalse(ref.copy(externalPpfd=Double.POSITIVE_INFINITY).valid())
        assertFalse(ref.copy(source="Unknown / mixed").valid())
        assertFalse(ref.copy(externalPpfd=-1.0).valid())
    }
    @Test fun targetPresetsEditableAndPortable(){
        val t=CanopyMath.startingTarget("Seedling")!!
        assertEquals(CanopyMath.Target("Seedling",100.0,300.0),t)
        assertEquals(CanopyMath.Target("Vegetative",300.0,600.0),CanopyMath.startingTarget("Vegetative"))
        assertEquals(CanopyMath.Target("Flowering",600.0,900.0),CanopyMath.startingTarget("Flowering"))
        val custom=t.copy(low=125.0,high=225.0)
        assertEquals(custom,CanopyMath.decodeTarget(custom.encode()))
        assertEquals("Within selected range",custom.compare(125.0))
        assertEquals("Above selected range",custom.compare(226.0))
        assertEquals("Below selected range",custom.compare(124.0))
        assertNull(CanopyMath.decodeTarget("User PPFD target v1 | Seedling | 500 | 100"))
    }
    @Test fun coverageCalculatesMinimumOverMean(){
        val c=CanopyMath.coverage(listOf(20.0,30.0,40.0))!!
        assertEquals(3,c.count);assertEquals(30.0,c.mean,1e-9)
        assertEquals(66.6666667,c.minOverMean!!,1e-6)
        assertEquals(40.0,c.high,1e-9)
    }
    @Test fun emptyAndZeroCoverageDoesNotInventUniformity(){
        assertNull(CanopyMath.coverage(emptyList()))
        assertNull(CanopyMath.coverage(listOf(0.0,0.0))!!.minOverMean)
        assertNull(CanopyMath.coverage(listOf(1.0,Double.NaN)))
        assertNull(CanopyMath.coverage(listOf(-1.0,20.0)))
    }
}
