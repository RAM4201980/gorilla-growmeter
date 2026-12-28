package tech.hcgt.growmeter

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Uncorrected RAW_SENSOR digital numbers, sampled by Bayer parity; NOT lux, spectral power, or PPFD. */
object RawFrameMath {
    data class Summary(val means:List<Double>,val samplesPerParity:Int,val atOrAboveWhiteFraction:Double?)
    fun summarize(buffer:ByteBuffer,width:Int,height:Int,rowStride:Int,pixelStride:Int,whiteLevel:Int?):Summary? {
        if(width<4||height<4||rowStride<=0||pixelStride<2||width>30000||height>30000)return null
        val needed=(height-1L)*rowStride+(width-1L)*pixelStride+2
        if(needed>buffer.remaining()||rowStride.toLong()<(width-1L)*pixelStride+2)return null
        val b=buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
        val x0=((width/4)/2)*2;val y0=((height/4)/2)*2
        val xEnd=minOf(width-1,width*3/4);val yEnd=minOf(height-1,height*3/4)
        val stepX=maxOf(2,((xEnd-x0)/32/2)*2)
        val stepY=maxOf(2,((yEnd-y0)/32/2)*2)
        val sums=LongArray(4);var count=0;var white=0
        for(y in y0 until yEnd step stepY)for(x in x0 until xEnd step stepX){
            if(y+1>=height||x+1>=width)continue
            for(dy in 0..1)for(dx in 0..1){
                val offset=((y+dy).toLong()*rowStride+(x+dx).toLong()*pixelStride).toInt()
                val value=b.getShort(offset).toInt() and 0xffff
                sums[dy*2+dx]+=value.toLong()
                if(whiteLevel!=null&&whiteLevel>0&&value>=whiteLevel)white++
            }
            count++
        }
        if(count==0)return null
        return Summary(sums.map{it.toDouble()/count},count,if(whiteLevel!=null&&whiteLevel>0)white.toDouble()/(count*4) else null)
    }
}
