package tech.hcgt.growmeter

import kotlin.math.abs
import kotlin.math.sqrt

/** Observational checks; not a factory calibration or accredited measurement certificate. */
object SensorDiagnostics {
    const val MAX_SAMPLES = 8
    data class Reading(val rawLux:Double,val observedMs:Long) {
        fun valid()=rawLux.isFinite()&&rawLux>0&&observedMs>=0
    }
    data class ReferenceReading(val phone:Reading,val ppfd:Double) {
        fun valid()=phone.valid()&&ppfd.isFinite()&&ppfd>0&&ppfd<=100000
    }
    data class Repeatability(val count:Int,val mean:Double,val min:Double,val max:Double,val cvPercent:Double,val rangePercent:Double)
    data class Proportionality(val count:Int,val rawSpan:Double,val referenceSpan:Double,val monotonic:Boolean,
                              val gain:Double,val maxResidualPercent:Double,val meanResidualPercent:Double)
    fun repeatability(readings:List<Reading>):Repeatability? {
        if(readings.size !in 3..MAX_SAMPLES||readings.any{!it.valid()}||readings.map{it.observedMs}.distinct().size!=readings.size)return null
        val values=readings.map{it.rawLux}
        val mean=values.sumOf{it/values.size}
        if(!mean.isFinite()||mean<=0)return null
        val lo=values.minOrNull()!!;val hi=values.maxOrNull()!!
        val cv=sqrt(values.sumOf{val relative=it/mean-1;relative*relative}/(values.size-1))*100
        val range=(hi-lo)/mean*100
        if(!cv.isFinite()||!range.isFinite())return null
        return Repeatability(values.size,mean,lo,hi,cv,range)
    }
    /** Fit through the origin, using the same observations; residuals are in-sample, not validation accuracy. */
    fun proportionality(points:List<ReferenceReading>):Proportionality? {
        if(points.size !in 3..MAX_SAMPLES||points.any{!it.valid()}||points.map{it.phone.observedMs}.distinct().size!=points.size)return null
        val sorted=points.sortedBy{it.phone.rawLux}
        val maxRaw=sorted.last().phone.rawLux;val minRaw=sorted.first().phone.rawLux
        val maxRef=points.maxOf{it.ppfd};val minRef=points.minOf{it.ppfd}
        val rawSpan=maxRaw/minRaw;val refSpan=maxRef/minRef
        // Three distinct positive levels and at least twofold span; a deliberate software criterion, not a standard.
        if(sorted.map{it.phone.rawLux}.distinct().size<3||points.map{it.ppfd}.distinct().size<3||rawSpan<2||refSpan<2||
            !rawSpan.isFinite()||!refSpan.isFinite())return null
        val denom=sorted.sumOf{val x=it.phone.rawLux/maxRaw;x*x}
        val normalizedGain=sorted.sumOf{(it.phone.rawLux/maxRaw)*(it.ppfd/maxRef)}/denom
        val gain=normalizedGain*maxRef/maxRaw
        if(!gain.isFinite()||gain<=0)return null
        val errors=sorted.map{abs(gain*it.phone.rawLux-it.ppfd)/it.ppfd*100}
        if(errors.any{!it.isFinite()})return null
        // Identical phone readings with different reference values are a conflict,
        // independent of capture/tie ordering. Exact repeated pairs remain valid.
        val monotonic=sorted.zipWithNext().all{(a,b)->
            if(a.phone.rawLux==b.phone.rawLux) a.ppfd==b.ppfd else b.ppfd>=a.ppfd
        }
        return Proportionality(points.size,rawSpan,refSpan,monotonic,gain,errors.maxOrNull()!!,errors.average())
    }
    /** Separate sensor events only. Do not treat repeated reads of a cached event as independent samples. */
    fun canCapture(sample:LiveMeter.Sample?,previous:List<Reading>):Boolean =
        sample!=null&&sample.rawLux.isFinite()&&sample.rawLux>0&&!sample.nearLimit&&!sample.variable&&
            sample.observedMs>=0&&previous.size<MAX_SAMPLES&&previous.none{it.observedMs==sample.observedMs}
}
