package tech.hcgt.growmeter

/** Illustrative source-specific photometric conversions, never device calibration. */
object SpectrumFactor {
    const val APOGEE = "Apogee Instruments, PPFD to Lux Conversion"
    const val AGI = "Lighting Analysts AGi32, PPFD Concepts (specific Philips Luxeon Rebel spectrum)"
    const val NONE = "Select a known lamp spectrum"
    const val CUSTOM = "Custom / red-blue / mixed / other"
    data class Factor(val lamp:String,val cf:Double,val basis:String) {
        fun valid() = lamp.isNotBlank() && lamp.length<=100 && basis.isNotBlank() &&
            basis.length<=160 && cf.isFinite() && cf>0.0
    }
    // Representative spectra only. No universal white, full-spectrum, red-blue or mixed LED factor.
    val presets=listOf(
        Factor("Sunlight (representative)",0.0185,APOGEE),
        Factor("Cool-white fluorescent (representative)",0.0135,APOGEE),
        Factor("Mogul-base HPS",0.0122,APOGEE),
        Factor("Double-ended HPS (ePapillion 1000 W)",0.0130,APOGEE),
        Factor("Metal halide (representative)",0.0141,APOGEE),
        Factor("CMH 4200 K (CMH942)",0.0154,APOGEE),
        Factor("CMH 3100 K (CMH930-Agro)",0.0170,APOGEE),
        Factor("White LED 2700 K (specific example)",0.0181,AGI),
        Factor("White LED 3000 K (specific example)",0.0171,AGI),
        Factor("White LED 3500 K (specific example)",0.0146,AGI),
        Factor("White LED 4000 K (specific example)",0.0143,AGI),
        Factor("White LED 5000 K (specific example)",0.0146,AGI)
    )
    val choices=listOf(NONE)+presets.map{it.lamp}+CUSTOM
    fun factor(choice:String,customCf:Double?,customBasis:String):Factor? =
        if(choice==CUSTOM) customCf?.let{Factor(CUSTOM,it,"User supplied: "+customBasis.trim())}
            ?.takeIf{customBasis.isNotBlank()&&it.valid()}
        else presets.firstOrNull{it.lamp==choice}
    /** CF is PPFD per lux; NOT lux per PPFD. Bound output to app's existing range. */
    fun estimate(lux:Double,cf:Double):Double? {
        if(!lux.isFinite()||lux<0.0||!cf.isFinite()||cf<=0.0)return null
        val ppfd=lux*cf
        return ppfd.takeIf{it.isFinite()&&it in 0.0..100000.0&&(lux==0.0||it>0.0)}
    }
    data class Calculation(val lux:Double,val factor:Factor,val inputSource:String) {
        fun ppfd():Double?=if(factor.valid()&&inputSource.isNotBlank()&&inputSource.length<=200)
            estimate(lux,factor.cf) else null
        fun note():String?=ppfd()?.let{
            "Spectrum-factor estimate v1 | not measured PPFD | lux $lux | CF ${factor.cf} PPFD/lx | estimated PPFD $it µmol/m²/s | lamp ${factor.lamp} | factor basis ${factor.basis} | lux source $inputSource"
        }
    }
    fun phoneLux(sample:LiveMeter.Sample?,active:Boolean,held:Boolean):Double? =
        sample?.lux?.takeIf{active&&!held&&!sample.nearLimit&&!sample.variable&&sample.rawLux.isFinite()&&sample.rawLux>0&&it.isFinite()&&it>0}
}
