package tech.hcgt.growmeter
import org.junit.Assert.*
import org.junit.Test

class TransparencyTest {
    private val x=LiveMeter.Sample(100.0,100.0,1.0,1L,false,false)
    private fun level(s:LiveMeter.Sample?,held:Boolean=true,has:Boolean=true,issue:LiveMeter.Issue=LiveMeter.Issue.VALID)=
        Transparency.verdict(has,true,issue,s,held,x,true).level
    @Test fun exactHeldOnly(){
        assertEquals(Transparency.Level.CHECKED,level(x))
        assertEquals(Transparency.Level.ESTIMATED,level(x.copy()))
        assertEquals(Transparency.Level.ESTIMATED,level(x,false))
    }
    @Test fun failedCheckStaysRedOnlyOnThatSample(){
        fun classify(s:LiveMeter.Sample)=Transparency.verdict(true,true,LiveMeter.Issue.VALID,s,true,null,true,x).level
        assertEquals(Transparency.Level.UNRELIABLE,classify(x))
        assertEquals(Transparency.Level.ESTIMATED,classify(x.copy()))
    }
    @Test fun inactive(){
        assertEquals(Transparency.Level.UNAVAILABLE,Transparency.verdict(true,false,LiveMeter.Issue.VALID,x,true,x,true).level)
    }
    @Test fun unsupported(){assertEquals(Transparency.Level.UNAVAILABLE,level(null,has=false))}
    @Test fun clipped(){assertEquals(Transparency.Level.UNRELIABLE,level(null,issue=LiveMeter.Issue.RANGE_LIMIT))}
    @Test fun invalid(){assertEquals(Transparency.Level.UNRELIABLE,level(null,issue=LiveMeter.Issue.INVALID))}
    @Test fun unstable(){
        for(s in listOf(x.copy(variable=true),x.copy(nearLimit=true),x.copy(rawLux=0.0))){
            assertFalse(Transparency.matches(s,100.0))
            assertEquals(Transparency.Level.UNRELIABLE,level(s))
        }
    }
    @Test fun tolerance(){
        assertTrue(Transparency.matches(x.copy(lux=105.0),100.0))
        assertFalse(Transparency.matches(x.copy(lux=105.1),100.0))
        assertFalse(Transparency.matches(x,Double.NaN))
    }
    @Test fun isolatedProfiles(){
        assertNotEquals(Transparency.scope("a","b:c","d"),Transparency.scope("a","b","c:d"))
        assertNotEquals(Transparency.scope("a","b","d"),Transparency.scope("z","b","d"))
    }
    private val a=Transparency.Snapshot("A",1.0,List(9){100.0})
    @Test fun snapshotRoundTrip(){assertEquals(a,Transparency.decode(a.encode()))}
    @Test fun damaged(){
        for(v in listOf("NaN","-1","Infinity","")) assertNull(Transparency.decode(a.encode().replace("100.0",v)))
        assertNull(Transparency.decode("Map6|x|1|1,2"))
    }
    @Test fun heatmap(){assertTrue(Transparency.low(79.9,100.0));assertFalse(Transparency.low(80.0,100.0))}
    @Test fun changes(){
        val report=Transparency.compare(a,a.copy(label="B",values=List(9){125.0}))
        assertTrue(report.contains("+25.0%"));assertTrue(report.contains("P9"))
    }
    @Test fun zeroBaseline(){assertTrue(Transparency.delta(0.0,10.0).contains("unavailable"))}
    @Test fun calibrationMismatch(){assertTrue(Transparency.compare(a,a.copy(factor=1.1)).startsWith("Different"))}
    @Test fun percentInLabel(){assertTrue(a.copy(label="50%").summary().contains("50%"))}
}
