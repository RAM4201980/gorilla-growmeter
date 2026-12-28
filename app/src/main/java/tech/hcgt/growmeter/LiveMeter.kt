package tech.hcgt.growmeter

import java.util.Locale
import kotlin.math.pow


/** A model of delivered ambient-light sensor events, not a claim about the physical sensor's accuracy. */
class LiveMeter {
    enum class Issue { WAITING, INVALID, RANGE_LIMIT, VALID }
    data class Sample(val rawLux: Double, val lux: Double, val factor: Double,
                      val observedMs: Long, val nearLimit: Boolean, val variable: Boolean)
    private val recent=ArrayDeque<Double>()
    var issue=Issue.WAITING
        private set
    var running=false
        private set
    var current:Sample?=null
        private set
    var held:Sample?=null
        private set

    fun start() { running=true; clear() }
    fun stop() { running=false; clear() }
    fun clear() { recent.clear(); current=null; held=null; issue=Issue.WAITING }
    fun release() { held=null }
    fun hold():Boolean {
        if(!running || current==null) return false
        held=current; return true
    }
    fun selected():Sample? = if(running) held ?: current else null

    fun ingest(raw:Double?, maximumRange:Double, factor:Double, observedMs:Long):Sample? {
        if(!running) return null
        current=null
        if(raw==null || !raw.isFinite() || raw<0 || observedMs<0) {
            recent.clear(); issue=Issue.INVALID; return null
        }
        val rangeKnown=maximumRange.isFinite() && maximumRange>0
        if(rangeKnown && raw>=maximumRange) {
            recent.clear(); issue=Issue.RANGE_LIMIT; return null
        }
        val corrected=MeterMath.calibrate(raw,factor)
        if(corrected==null) {
            recent.clear(); issue=Issue.INVALID; return null
        }
        recent.addLast(corrected)
        while(recent.size>5) recent.removeFirst()
        val variable=recent.size>=3 && (recent.maxOrNull()!!-recent.minOrNull()!!) >
            maxOf(2.0, recent.average()*0.15)
        val sample=Sample(raw,corrected,factor,observedMs,rangeKnown && raw>=maximumRange*0.95,variable)
        issue=Issue.VALID;current=sample;return sample
    }

    companion object {
        /** Defined photometric unit conversion; does not estimate PAR, PPFD or a spectrum. */
        fun footCandles(lux:Double):Double? = if(lux.isFinite() && lux>=0) lux/10.763910416709722 else null
        fun display(value:Double,reportedResolution:Double,scale:Double,unit:String):String {
            val places=decimals(reportedResolution,scale)
            val step=10.0.pow(-places)
            // A real nonzero sub-display-resolution signal must never be rounded into reported darkness.
            if(value>0 && value<step) return String.format(Locale.US,"<%.${places}f %s",step,unit)
            return String.format(Locale.US,"%,.${places}f %s",value,unit)
        }
        fun decimals(reportedResolution:Double,factor:Double):Int {
            val step=reportedResolution*factor
            return when {
                !step.isFinite() || step<=0 || step>=1.0 -> 0
                step>=0.1 -> 1
                else -> 2
            }
        }
    }
}
