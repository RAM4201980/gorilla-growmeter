package tech.hcgt.growmeter

import java.util.Locale
import kotlin.math.abs

object Transparency {
    enum class Level { UNAVAILABLE, UNRELIABLE, ESTIMATED, CHECKED }
    data class Verdict(val level:Level, val reason:String)
    fun verdict(hasSensor:Boolean, running:Boolean, issue:LiveMeter.Issue,
                sample:LiveMeter.Sample?, held:Boolean, checked:LiveMeter.Sample?, adjusted:Boolean, rejected:LiveMeter.Sample?=null):Verdict {
        val off=Level.UNAVAILABLE
        val bad=Level.UNRELIABLE
        val amber=Level.ESTIMATED
        return when {
            !hasSensor -> Verdict(off,"Unsupported · no ambient sensor")
            !running -> Verdict(off,"Inactive · resume to measure")
            sample==null && issue==LiveMeter.Issue.RANGE_LIMIT -> Verdict(bad,"Unreliable · sensor clipped")
            sample==null && issue==LiveMeter.Issue.INVALID -> Verdict(bad,"Unreliable · invalid event")
            sample==null -> Verdict(off,"Waiting for the first reading")
            sample.nearLimit -> Verdict(bad,"Unreliable · near the sensor ceiling")
            sample.variable -> Verdict(bad,"Unreliable · changing light or movement")
            sample.rawLux<=0 -> Verdict(bad,"Unreliable · zero may be below sensor resolution")
            held && sample===rejected -> Verdict(bad,"Unreliable · held lux differs from reference by more than 5%")
            held && sample===checked -> Verdict(Level.CHECKED,"Reference checked · held lux within 5% of entered reference only")
            held -> Verdict(amber,"Estimated · frozen reading, no independent check")
            adjusted -> Verdict(amber,"Estimated · reference adjustment applied, current sample unchecked")
            else -> Verdict(amber,"Estimated · uncalibrated ambient sensor")
        }
    }
    fun matches(sample:LiveMeter.Sample, target:Double):Boolean =
        !sample.nearLimit && !sample.variable && sample.rawLux>0 && target.isFinite() &&
        target>0 && abs(sample.lux-target)<=target*0.05
    fun scope(device:String, profile:String, space:String)=
        "lux.v2:${device.length}:$device:${profile.length}:$profile:$space"
    fun low(value:Double,mean:Double)=mean>0 && value<mean*0.8
    fun delta(a:Double,b:Double):String {
        val percent=if(a>0) (b-a)/a*100 else Double.NaN
        return String.format(Locale.US,"%+.5g lx",b-a)+
            if(percent.isFinite() && abs(percent)<1e12) String.format(Locale.US," (%+.1f%%)",percent) else " (% unavailable)"
    }
    data class Snapshot(val label:String,val factor:Double,val values:List<Double>){
        fun encode()="Map6|$label|$factor|"+values.joinToString(",")
        fun summary():String {
            val c=CanopyMath.coverage(values)!!
            val uniform=c.minOverMean?.let{"%.1f%%".format(Locale.US,it)}?:"n/a"
            return "%s · mean %.1f lx · min %.1f lx · uniformity %s".format(Locale.US,label,c.mean,c.low,uniform)
        }
    }
    fun decode(note:String):Snapshot? {
        val p=note.split('|')
        if(p.size!=4 || p[0]!="Map6" || p[1].isBlank() || p[1].length>40 || p[1].any{it.isISOControl()})return null
        val factor=p[2].toDoubleOrNull()?.takeIf{it in 0.1..10.0}?:return null
        val v=p[3].split(',').map{it.toDoubleOrNull()?:return null}
        if(v.size!=9 || CanopyMath.coverage(v)==null)return null
        return Snapshot(p[1],factor,v)
    }
    fun compare(a:Snapshot,b:Snapshot):String {
        if(a.factor!=b.factor)return "Different calibration factors. Capture both maps with the same adjustment."
        val x=CanopyMath.coverage(a.values)!!
        val y=CanopyMath.coverage(b.values)!!
        return a.summary()+"\n"+b.summary()+"\nMean change B − A: "+delta(x.mean,y.mean)+"\n"+
            a.values.indices.joinToString("\n"){i->"P${i+1}  "+delta(a.values[i],b.values[i])}
    }
}
