package tech.hcgt.growmeter

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class RawFrameMathTest {
    private fun frame(w:Int,h:Int,stride:Int):ByteBuffer {
        val b=ByteBuffer.allocate(stride*h).order(ByteOrder.LITTLE_ENDIAN)
        for(y in 0 until h)for(x in 0 until w)b.putShort(y*stride+x*2,((y%2*2+x%2+1)*100).toShort())
        return b
    }
    @Test fun preservesBayerParitiesWithRowPadding(){
        val s=RawFrameMath.summarize(frame(8,8,20),8,8,20,2,400)!!
        assertEquals(listOf(100.0,200.0,300.0,400.0),s.means)
        assertEquals(0.25,s.atOrAboveWhiteFraction!!,1e-9)
    }
    @Test fun unsignedValuesAndBufferPosition(){
        val b=ByteBuffer.allocate(4+8*8).order(ByteOrder.LITTLE_ENDIAN)
        for(i in 4 until b.capacity() step 2)b.putShort(i,60000.toShort())
        b.position(4)
        val s=RawFrameMath.summarize(b,4,4,8,2,null)!!
        assertEquals(List(4){60000.0},s.means)
        assertNull(s.atOrAboveWhiteFraction)
    }
    @Test fun rejectsTruncatedOrInvalidLayout(){
        assertNull(RawFrameMath.summarize(ByteBuffer.allocate(32),8,8,16,2,1023))
        assertNull(RawFrameMath.summarize(frame(8,8,20),8,8,4,2,1023))
        assertNull(RawFrameMath.summarize(frame(8,8,20),8,8,20,1,1023))
    }
}
