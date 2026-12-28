package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test

class SpectrumFactorTest {
    @Test fun sunlightUsesMultiplication(){assertEquals(555.0,SpectrumFactor.estimate(30000.0,0.0185)!!,1e-9)}
    @Test fun customFullSpectrumExample(){assertEquals(420.0,SpectrumFactor.estimate(30000.0,0.014)!!,1e-9)}
    @Test fun sourceSpecific(){assertEquals(366.0,SpectrumFactor.estimate(30000.0,0.0122)!!,1e-9)
        assertEquals(438.0,SpectrumFactor.estimate(30000.0,0.0146)!!,1e-9)}
    @Test fun noGenericDefault(){
        assertNull(SpectrumFactor.factor(SpectrumFactor.NONE,0.014,"example"))
        assertNull(SpectrumFactor.factor("Full spectrum LED",0.014,"example"))
        assertNull(SpectrumFactor.factor(SpectrumFactor.CUSTOM,0.014," "))
    }
    @Test fun presetsHaveDistinctNamesAndProvenance(){
        assertEquals(SpectrumFactor.presets.size,SpectrumFactor.presets.map{it.lamp}.distinct().size)
        assertTrue(SpectrumFactor.presets.all{it.valid()&&it.basis.isNotBlank()})
        assertEquals(0.0185,SpectrumFactor.factor(SpectrumFactor.presets.first().lamp,1.0,"ignored")!!.cf,1e-12)
    }
    @Test fun customFactorRequiresEvidenceText(){
        assertEquals(0.014,SpectrumFactor.factor(SpectrumFactor.CUSTOM,0.014,"fixture datasheet")!!.cf,1e-12)
        assertNull(SpectrumFactor.factor(SpectrumFactor.CUSTOM,0.0,"fixture datasheet"))
        assertNull(SpectrumFactor.factor(SpectrumFactor.CUSTOM,0.014,"x".repeat(200)))
    }
    @Test fun invalidInputs() {
        for(lux in listOf(-1.0,Double.NaN,Double.POSITIVE_INFINITY))assertNull(SpectrumFactor.estimate(lux,0.014))
        for(cf in listOf(-1.0,0.0,Double.NaN,Double.POSITIVE_INFINITY))assertNull(SpectrumFactor.estimate(100.0,cf))
        assertNull(SpectrumFactor.estimate(Double.MAX_VALUE,2.0))
        assertNull(SpectrumFactor.estimate(100001.0,1.0))
        assertEquals(0.0,SpectrumFactor.estimate(0.0,0.014)!!,0.0)
        assertNull(SpectrumFactor.estimate(Double.MIN_VALUE,Double.MIN_VALUE))
    }
    @Test fun snapshotNoteDistinguishesEstimate(){
        val f=SpectrumFactor.presets.first()
        val note=SpectrumFactor.Calculation(30000.0,f,"Manually entered lux").note()!!
        assertTrue(note.contains("not measured PPFD")&&note.contains("CF 0.0185")&&note.contains("555.0")&&note.contains(f.basis))
        assertNull(SpectrumFactor.Calculation(-1.0,f,"Manually entered lux").note())
    }
    @Test fun phoneGuard(){
        val s=LiveMeter.Sample(10000.0,12000.0,1.2,100,false,false)
        assertEquals(12000.0,SpectrumFactor.phoneLux(s,true,false)!!,0.0)
        assertNull(SpectrumFactor.phoneLux(s,false,false))
        assertNull(SpectrumFactor.phoneLux(s,true,true))
        assertNull(SpectrumFactor.phoneLux(s.copy(nearLimit=true),true,false))
        assertNull(SpectrumFactor.phoneLux(s.copy(variable=true),true,false))
        assertNull(SpectrumFactor.phoneLux(s.copy(rawLux=0.0,lux=0.0),true,false))
        assertNull(SpectrumFactor.phoneLux(null,true,false))
    }
}
