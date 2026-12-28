package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test

class FixtureControlsTest {
    private val valid=FixtureControls.Settings("Vegetative",listOf(75,0,100,null,20,null))
    @Test fun independentChannelsCanExceed100InTotal(){
        assertTrue(valid.valid())
        assertEquals(valid,FixtureControls.decode(valid.encode()))
    }
    @Test fun unsupportedChannelsCanBeUnset(){
        val settings=FixtureControls.Settings("Custom",List(6){null})
        assertTrue(settings.valid())
        assertEquals(settings,FixtureControls.decode(settings.encode()))
    }
    @Test fun invalidChannelValuesAndShapeRejected(){
        assertFalse(valid.copy(channels=listOf(101,0,0,0,0,0)).valid())
        assertFalse(valid.copy(channels=listOf(-1,0,0,0,0,0)).valid())
        assertFalse(valid.copy(channels=listOf(50)).valid())
        assertFalse(valid.copy(preset="Unknown").valid())
        assertNull(FixtureControls.decode(valid.encode().replace("75","no")))
    }
    @Test fun simulatedCommandAcknowledgementOnly(){
        val simulator=FixtureControls.Simulator()
        assertTrue(simulator.simulated)
        val result=simulator.apply(valid)
        assertTrue(result.accepted)
        assertEquals(valid,result.applied)
        assertTrue(result.message.contains("No real fixture"))
    }
    @Test fun rejectedCommandDoesNotChangeSimulation(){
        val simulator=FixtureControls.Simulator()
        simulator.apply(valid)
        val result=simulator.apply(FixtureControls.Settings("Custom",List(6){null}))
        assertFalse(result.accepted)
        assertEquals(valid,result.applied)
        simulator.reset()
        assertNull(simulator.apply(FixtureControls.Settings("Custom",List(6){null})).applied)
    }
    @Test fun customDurationWrapAndBounds(){
        assertEquals(PlantLight.Plan(1430,20),PlantLight.withDuration(1430,30))
        assertEquals(PlantLight.Plan(0,1439),PlantLight.withDuration(0,1439))
        assertNull(PlantLight.withDuration(0,1440))
        assertNull(PlantLight.withDuration(0,0))
        assertNull(PlantLight.withDuration(-1,720))
    }
}
