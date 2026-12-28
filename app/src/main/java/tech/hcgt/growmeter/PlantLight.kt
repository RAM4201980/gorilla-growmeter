package tech.hcgt.growmeter

import java.util.Locale
import kotlin.math.abs

/** Planned wall-clock timing and independently supplied photon data. Never converts lux or RGB to PAR. */
object PlantLight {
    const val REFERENCE_PREFIX = "Plant light reference v1 | "
    val stages = listOf("Unspecified", "Vegetative", "Flowering", "Other", "Seedling")
    val fixtures = listOf("Unknown", "White / full-spectrum LED", "Red + blue LED", "HID / HPS", "Sunlight", "Mixed / other", "CMH", "Fluorescent")
    val sources = listOf("No external data", "Independent instrument", "Fixture specifications")

    data class Plan(val on:Int, val off:Int) {
        init { require(MeterMath.duration(on,off)!=null) }
        val lightMinutes:Int get()=MeterMath.duration(on,off)!!
        fun phase(now:Int):Phase {
            require(now in 0..1439)
            val elapsed=(now-on+1440)%1440
            val lit=elapsed<lightMinutes
            return Phase(lit,if(lit)lightMinutes-elapsed else 1440-elapsed,if(lit)off else on)
        }
    }
    data class Phase(val light:Boolean,val minutesToTransition:Int,val nextMinute:Int)
    fun preset(on:Int,hours:Int):Plan? =
        if(on in 0..1439 && hours in 1..23)Plan(on,(on+hours*60)%1440) else null
    fun withDuration(on:Int,minutes:Int):Plan? =
        if(on in 0..1439 && minutes in 1..1439)Plan(on,(on+minutes)%1440) else null
    fun formatTime(minute:Int):String=String.format(Locale.ROOT,"%02d:%02d",minute/60,minute%60)
    data class Reference(val stage:String,val fixture:String,val source:String,val ppfd:Double?,
                         val blue:Double?,val green:Double?,val red:Double?) {
        fun valid():Boolean {
            if(stage !in stages || fixture !in fixtures || source !in sources)return false
            if(ppfd!=null && (!ppfd.isFinite() || ppfd !in 0.0..100000.0 || source != sources[1]))return false
            val bands=listOf(blue,green,red)
            if(bands.all{it==null})return true
            if(source==sources[0] || bands.any{it==null || !it.isFinite() || it !in 0.0..100.0})return false
            return abs(bands.sumOf{it!!}-100.0)<=0.1+1e-9
        }
        fun encode():String {
            require(valid())
            return REFERENCE_PREFIX+listOf(stage,fixture,source,ppfd,blue,green,red).joinToString(" | "){it?.toString()?:"—"}
        }
        fun description():String {
            val bands=if(blue==null)"Bands not supplied" else "Blue $blue% · Green $green% · Red $red%"
            return "$stage · $fixture\n$source · "+(ppfd?.let{"$it µmol/m²/s PPFD"}?:"PPFD not supplied")+"\n$bands"
        }
    }
    fun decode(note:String):Reference? {
        if(!note.startsWith(REFERENCE_PREFIX))return null
        val f=note.removePrefix(REFERENCE_PREFIX).split(" | ")
        if(f.size!=7)return null
        if(f.drop(3).any{it!="—" && it.toDoubleOrNull()==null})return null
        return Reference(f[0],f[1],f[2],f[3].toDoubleOrNull(),f[4].toDoubleOrNull(),f[5].toDoubleOrNull(),f[6].toDoubleOrNull()).takeIf{it.valid()}
    }
    /** Constant externally measured canopy PPFD across a planned interval; not measured daily exposure. */
    fun projectedDli(ppfd:Double?,lightMinutes:Int):Double? {
        if(ppfd==null || !ppfd.isFinite() || ppfd !in 0.0..100000.0 || lightMinutes !in 1..1439)return null
        return ppfd*lightMinutes*60.0/1_000_000.0
    }
}
