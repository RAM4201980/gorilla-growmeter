package tech.hcgt.growmeter

import kotlin.math.*

object Tools {
    data class Tilt(val angle:Double,val dx:Double,val dy:Double){
        val level get()=angle<=3.0
    }
    fun tilt(x:Double,y:Double,z:Double):Tilt?{
        val norm=sqrt(x*x+y*y+z*z)
        if(norm !in 8.5..11.2)return null
        return Tilt(Math.toDegrees(atan2(hypot(x,y),z)),x/norm,y/norm)
    }
    class Leaks(val threshold:Double) {
        init { require(threshold.isFinite() && threshold>0) }
        var count=0;private set
        var peak=0.0;private set
        var limited=false;private set
        var invalid=0;private set
        var first:Long?=null;private set
        private var bright=false
        fun observe(lux:Double?,ms:Long,clipped:Boolean=false){
            if(lux==null || !lux.isFinite() || lux<0){invalid++;return}
            limited=limited||clipped
            peak=max(peak,lux)
            if(!bright && lux>=threshold){
                if(first==null)first=ms
                count++
                bright=true
            }else if(lux<threshold*0.9)bright=false
        }
    }
    data class Bill(val kwh:Double,val daily:Double) {
        val month get()=daily*30
        val year get()=daily*365
    }
    fun bill(watts:Double,hours:Double,rate:Double):Bill?{
        if(!watts.isFinite()||watts<0 || hours !in 0.0..24.0 || !rate.isFinite()||rate<0)return null
        val kwh=watts/1000*hours
        return Bill(kwh,kwh*rate).takeIf{it.kwh.isFinite()&&it.year.isFinite()}
    }
    class AudioPower {
        private var energy=0.0
        var count=0;private set
        var clipped=false;private set
        fun add(pcm:ShortArray,n:Int){
            require(n in 0..pcm.size)
            for(i in 0 until n){
                val v=pcm[i].toInt()
                if(v>=32767 || v<=-32768)clipped=true
                energy+=v.toDouble()*v
            }
            count+=n
        }
        fun db():Double?=if(clipped||count==0||energy<=0)null else 10*log10(energy/count/1073741824.0)
    }
}
