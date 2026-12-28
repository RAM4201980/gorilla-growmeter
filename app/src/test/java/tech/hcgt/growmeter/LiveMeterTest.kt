package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test

class LiveMeterTest {
    @Test fun nothingInventedBeforeSensorEvent() {
        val m=LiveMeter()
        assertNull(m.ingest(500.0,1000.0,1.0,1))
        m.start();assertNull(m.selected());assertFalse(m.hold())
        assertEquals(LiveMeter.Issue.WAITING,m.issue)
    }
    @Test fun rejectsSaturationIncludingExactLimit() {
        val m=LiveMeter();m.start()
        assertNotNull(m.ingest(100.0,1000.0,1.0,1))
        assertNull(m.ingest(1000.0,1000.0,1.0,2))
        assertNull(m.selected());assertEquals(LiveMeter.Issue.RANGE_LIMIT,m.issue)
        assertNull(m.ingest(1200.0,1000.0,1.0,3))
    }
    @Test fun unknownSensorRangeDoesNotInventLimit() {
        val m=LiveMeter();m.start()
        assertFalse(m.ingest(200.0,Double.NaN,1.0,1)!!.nearLimit)
        assertFalse(m.ingest(300.0,0.0,1.0,2)!!.nearLimit)
    }
    @Test fun zeroIsObservedNotInvented() {
        val m=LiveMeter();m.start()
        assertEquals(0.0,m.ingest(0.0,1000.0,1.0,123)!!.lux,0.0)
        assertEquals(123L,m.selected()!!.observedMs)
    }
    @Test fun invalidEventClearsCurrent() {
        val m=LiveMeter();m.start()
        m.ingest(10.0,1000.0,1.0,1)
        listOf(-1.0,Double.NaN,Double.POSITIVE_INFINITY,null).forEach {
            assertNull(m.ingest(it,1000.0,1.0,2));assertNull(m.selected())
            assertEquals(LiveMeter.Issue.INVALID,m.issue)
        }
    }
    @Test fun heldReadingRetainsOriginalTimestampAndFactor() {
        val m=LiveMeter();m.start()
        m.ingest(40.0,1000.0,2.0,123)
        assertTrue(m.hold())
        m.ingest(80.0,1000.0,2.0,456)
        assertEquals(80.0,m.selected()!!.lux,0.0)
        assertEquals(123L,m.selected()!!.observedMs)
        assertEquals(2.0,m.selected()!!.factor,0.0)
        m.release();assertEquals(160.0,m.selected()!!.lux,0.0)
    }
    @Test fun heldHistoricalReadingDoesNotBecomeInvalidLiveValue() {
        val m=LiveMeter();m.start()
        m.ingest(40.0,1000.0,1.0,1);m.hold()
        m.ingest(1000.0,1000.0,1.0,2)
        assertEquals(40.0,m.selected()!!.lux,0.0)
        assertEquals(LiveMeter.Issue.RANGE_LIMIT,m.issue)
        m.release();assertNull(m.selected())
    }
    @Test fun pauseClearsCurrentAndHoldAndIgnoresEvents() {
        val m=LiveMeter();m.start()
        m.ingest(100.0,1000.0,1.0,1);m.hold();m.stop()
        assertNull(m.selected());assertFalse(m.hold());assertNull(m.ingest(40.0,1000.0,1.0,2))
        m.start();assertNull(m.selected())
    }
    @Test fun clearResetsForNewProfileOrCalibration() {
        val m=LiveMeter();m.start()
        m.ingest(20.0,1000.0,1.0,1);m.hold();m.clear()
        assertNull(m.selected());assertNull(m.held);assertTrue(m.running)
    }
    @Test fun warnsNearLimitWithoutRewritingRawValue() {
        val m=LiveMeter();m.start()
        assertFalse(m.ingest(949.0,1000.0,1.0,1)!!.nearLimit)
        val near=m.ingest(950.0,1000.0,1.0,2)!!
        assertTrue(near.nearLimit);assertEquals(950.0,near.rawLux,0.0)
    }
    @Test fun detectsVariationWithoutSmoothingOrFakingSensorReadings() {
        val m=LiveMeter();m.start()
        m.ingest(100.0,1000.0,1.0,1);m.ingest(100.0,1000.0,1.0,2)
        val unstable=m.ingest(180.0,1000.0,1.0,3)!!
        assertTrue(unstable.variable);assertEquals(180.0,unstable.lux,0.0)
        m.clear();repeat(4){assertFalse(m.ingest(100.0,1000.0,1.0,it.toLong())!!.variable)}
    }
    @Test fun conversionAndPrecisionRespectUnitsAndResolution() {
        assertEquals(1.0,LiveMeter.footCandles(10.763910416709722)!!,0.000001)
        assertNull(LiveMeter.footCandles(-1.0));assertNull(LiveMeter.footCandles(Double.NaN))
        assertEquals(0,LiveMeter.decimals(10.0,1.0))
        assertEquals(1,LiveMeter.decimals(0.5,1.0))
        assertEquals(2,LiveMeter.decimals(0.01,1.0))
        assertEquals(0,LiveMeter.decimals(0.0,1.0))
    }
    @Test fun smallNonzeroReadingsAreNotDisplayedAsDarkness() {
        assertEquals("<1 lx",LiveMeter.display(0.2,1.0,1.0,"lx"))
        assertEquals("0 lx",LiveMeter.display(0.0,1.0,1.0,"lx"))
        assertEquals("<0.01 fc",LiveMeter.display(0.001,0.001,1.0,"fc"))
        assertEquals("10.5 lx",LiveMeter.display(10.5,0.1,1.0,"lx"))
    }
}
