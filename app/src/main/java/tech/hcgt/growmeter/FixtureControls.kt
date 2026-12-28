package tech.hcgt.growmeter

/** User-selected dimmer/channel percentages, never optical power or measured spectral fractions. */
object FixtureControls {
    const val PREFIX="Fixture control plan v1 | "
    val presets=listOf("Vegetative","Flowering","Custom")
    val channelNames=listOf("Master dimmer","Red channel","Blue channel","White channel","Green channel","Far-red channel")
    data class Settings(val preset:String,val channels:List<Int?>) {
        fun valid()=preset in presets && channels.size==channelNames.size && channels.all{it==null||it in 0..100}
        fun encode():String{require(valid());return PREFIX+(listOf(preset)+channels.map{it?.toString()?:"—"}).joinToString(" | ")}
        fun description()=channelNames.zip(channels).joinToString(" · "){(n,p)->"$n: "+(p?.let{"$it%"}?:"not set")}
    }
    fun decode(note:String):Settings?{
        if(!note.startsWith(PREFIX))return null
        val fields=note.removePrefix(PREFIX).split(" | ")
        if(fields.size!=channelNames.size+1 || fields.drop(1).any{it!="—"&&it.toIntOrNull()==null})return null
        return Settings(fields[0],fields.drop(1).map{it.toIntOrNull()}).takeIf{it.valid()}
    }

    /** No physical connection implied. A future real driver must implement acknowledgements and capabilities. */
    interface Controller {
        val simulated:Boolean
        fun apply(settings:Settings):Result
    }
    data class Result(val accepted:Boolean,val message:String,val applied:Settings?)
    class Simulator:Controller {
        override val simulated=true
        private var state:Settings?=null
        override fun apply(settings:Settings):Result {
            if(!settings.valid()||settings.channels.all{it==null})return Result(false,"Simulator: choose at least one valid channel",state)
            state=settings.copy(channels=settings.channels.toList())
            return Result(true,"Simulator accepted settings. No real fixture was contacted.",state)
        }
        fun reset(){state=null}
    }
}
