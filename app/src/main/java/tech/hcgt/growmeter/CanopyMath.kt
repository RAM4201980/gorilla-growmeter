package tech.hcgt.growmeter

/** Relative canopy measurements and optional, session-specific paired-reference estimates. */
object CanopyMath {
    const val TARGET_PREFIX="User PPFD target v1 | "
    val lightTypes=listOf("Unknown / mixed","White / full-spectrum LED","Red + blue LED","HPS","CMH","Fluorescent","Sunlight","Other")
    val stages=listOf("Seedling","Vegetative","Flowering","Custom")
    data class Target(val stage:String,val low:Double,val high:Double){
        fun valid()=stage in stages && low.isFinite() && high.isFinite() && low>=0 && high>low && high<=100000
        fun encode():String{require(valid());return TARGET_PREFIX+"$stage | $low | $high"}
        fun compare(value:Double):String?=if(!valid()||!value.isFinite()||value<0)null else when{
            value<low->"Below selected range";value>high->"Above selected range";else->"Within selected range"
        }
    }
    fun startingTarget(stage:String):Target?=when(stage){
        "Seedling"->Target(stage,100.0,300.0)
        "Vegetative"->Target(stage,300.0,600.0)
        "Flowering"->Target(stage,600.0,900.0)
        else->null
    }
    fun decodeTarget(note:String):Target?{
        if(!note.startsWith(TARGET_PREFIX))return null
        val f=note.removePrefix(TARGET_PREFIX).split(" | ")
        if(f.size!=3)return null
        return Target(f[0],f[1].toDoubleOrNull()?:return null,f[2].toDoubleOrNull()?:return null).takeIf{it.valid()}
    }
    data class PairedReference(val source:String,val rawLux:Double,val externalPpfd:Double) {
        fun valid()=source in lightTypes && source!="Unknown / mixed" && rawLux.isFinite() && rawLux>0 &&
            externalPpfd.isFinite() && externalPpfd>0 && externalPpfd<=100000 &&
            (externalPpfd/rawLux).isFinite()
        /** Narrow range guard is not an accuracy guarantee. Do not extrapolate to other spectra. */
        fun estimate(sample:LiveMeter.Sample?,selectedSource:String,confirmed:Boolean):Double?{
            if(!valid()||!confirmed||source!=selectedSource||sample==null||sample.nearLimit||sample.variable)return null
            val relative=sample.rawLux/rawLux
            if(!relative.isFinite()||relative !in 0.5..2.0)return null
            return (externalPpfd*relative).takeIf{it.isFinite()&&it in 0.0..100000.0}
        }
    }
    data class Coverage(val count:Int,val low:Double,val mean:Double,val high:Double,val minOverMean:Double?)
    fun coverage(values:List<Double>):Coverage?{
        if(values.isEmpty()||values.any{!it.isFinite()||it<0})return null
        val low=values.minOrNull()!!;val high=values.maxOrNull()!!
        val mean=values.sumOf{it/values.size}
        if(!mean.isFinite())return null
        return Coverage(values.size,low,mean,high,if(mean>0)(low/mean*100).coerceIn(0.0,100.0) else null)
    }
}
