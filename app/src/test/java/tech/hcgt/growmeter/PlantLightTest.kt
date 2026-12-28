package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test

class PlantLightTest {
    private val ref=PlantLight.Reference("Flowering","White / full-spectrum LED","Independent instrument",500.0,20.0,30.0,50.0)
    @Test fun twelveHourPreset() {
        val plan=PlantLight.preset(420,12)!!
        assertEquals(1140,plan.off);assertEquals(720,plan.lightMinutes)
        assertEquals("19:00",PlantLight.formatTime(plan.off))
    }
    @Test fun midnightPreset() {
        val plan=PlantLight.preset(1080,12)!!
        assertEquals(360,plan.off);assertEquals(720,plan.lightMinutes)
        assertEquals(PlantLight.Phase(true,360,360),plan.phase(0))
    }
    @Test fun exactTransitions() {
        val plan=PlantLight.Plan(420,1140)
        assertEquals(PlantLight.Phase(false,1,420),plan.phase(419))
        assertEquals(PlantLight.Phase(true,720,1140),plan.phase(420))
        assertEquals(PlantLight.Phase(true,1,1140),plan.phase(1139))
        assertEquals(PlantLight.Phase(false,720,420),plan.phase(1140))
    }
    @Test fun allMinutesForCrossMidnightPlan() {
        val plan=PlantLight.Plan(1320,360)
        for(now in 0..1439){
            val phase=plan.phase(now)
            assertEquals(now>=1320||now<360,phase.light)
            assertTrue(phase.minutesToTransition in 1..1440)
            assertEquals(phase.nextMinute,(now+phase.minutesToTransition)%1440)
        }
    }
    @Test fun invalidPreset() {
        assertNull(PlantLight.preset(-1,12));assertNull(PlantLight.preset(1440,12))
        assertNull(PlantLight.preset(1,24));assertNull(PlantLight.preset(1,0))
    }
    @Test fun projectedDliArithmetic() {
        assertEquals(21.6,PlantLight.projectedDli(500.0,720)!!,1e-9)
        assertEquals(0.0,PlantLight.projectedDli(0.0,720)!!,1e-9)
    }
    @Test fun dliRejectsMissingOrInvalidData() {
        listOf(null,-1.0,Double.NaN,Double.POSITIVE_INFINITY,100001.0).forEach{
            assertNull(PlantLight.projectedDli(it,720))
        }
        assertNull(PlantLight.projectedDli(500.0,0))
        assertNull(PlantLight.projectedDli(500.0,1440))
    }
    @Test fun referenceRoundTrip() {
        assertTrue(ref.valid());assertEquals(ref,PlantLight.decode(ref.encode()))
        val empty=PlantLight.Reference("Vegetative","Unknown","No external data",null,null,null,null)
        assertTrue(empty.valid());assertEquals(empty,PlantLight.decode(empty.encode()))
    }
    @Test fun badBands() {
        assertFalse(ref.copy(red=49.0).valid())
        assertFalse(ref.copy(blue=null).valid())
        assertFalse(ref.copy(red=Double.NaN).valid())
        assertFalse(ref.copy(red=-1.0).valid())
        assertFalse(ref.copy(blue=110.0).valid())
    }
    @Test fun sourceMustBeExternal() {
        assertFalse(ref.copy(source="No external data").valid())
        assertFalse(ref.copy(source="Fixture specifications").valid())
        assertTrue(ref.copy(source="Fixture specifications",ppfd=null).valid())
        assertFalse(ref.copy(ppfd=Double.POSITIVE_INFINITY).valid())
    }
    @Test fun malformedReferenceRejected() {
        assertNull(PlantLight.decode("ordinary journal note"))
        assertNull(PlantLight.decode(ref.encode().replace("500.0","unknown")))
        assertNull(PlantLight.decode(ref.encode().replace("Flowering","Unknown stage")))
        assertNull(PlantLight.decode(ref.encode().replace("50.0","0.0")))
    }
}
