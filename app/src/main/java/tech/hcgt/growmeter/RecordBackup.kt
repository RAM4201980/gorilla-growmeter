package tech.hcgt.growmeter

import java.io.Reader
import java.util.Base64

/** Versioned, text-only, bounded record backup. No device calibration setting, credentials or images. */
object RecordBackup {
    const val HEADER="HCGT-GROWMETER-RECORDS-1"
    const val MAX_ROWS=10000
    const val MAX_CHARS=4_000_000
    val columns=listOf("profile","space","kind","created_ms","raw_lux","lux","factor","sensor",
        "grid_index","red","green","blue","kelvin","on_minute","off_minute","light_minutes","note")
    val realFields=setOf("raw_lux","lux","factor")
    val integerFields=setOf("created_ms","grid_index","red","green","blue","kelvin","on_minute","off_minute","light_minutes")
    private val kinds=setOf("lux","grid","camera_rgb","reference_kelvin","schedule","observed_on","observed_off","note")
    // Portable decimal text understood both by JVM numeric conversion and SQLite affinity.
    // Java-only hex floats and type suffixes would insert a number but never match it on restore.
    private val decimal=Regex("""[+-]?(?:[0-9]+(?:\.[0-9]*)?|\.[0-9]+)(?:[eE][+-]?[0-9]+)?""")
    private val encoder=Base64.getUrlEncoder().withoutPadding()
    private val decoder=Base64.getUrlDecoder()

    fun validate(row:List<String?>) {
        require(row.size==columns.size){"Wrong record field count"}
        val fields=columns.zip(row).toMap()
        fun field(name:String)=fields[name]
        fun required(name:String)=requireNotNull(field(name)){"Missing required field"}
        require(required("profile").length in 1..80)
        require(required("space").length in 1..80)
        val kind=required("kind");require(kind in kinds)
        require(required("created_ms").toLong()>=0)
        require(required("note").length<=1000)
        require((field("sensor")?.length?:0)<=512)
        realFields.forEach { key->field(key)?.let {
            require(decimal.matches(it)){"Non-portable real number"}
            val value=it.toDouble();require(value.isFinite())
            require(if(key=="factor")value in 0.1..10.0 else value>=0)
        }}
        val ranges=mapOf("grid_index" to 0..8,"red" to 0..255,"green" to 0..255,"blue" to 0..255,
            "kelvin" to 1000..40000,"on_minute" to 0..1439,"off_minute" to 0..1439,"light_minutes" to 1..1439)
        ranges.forEach{(key,range)->field(key)?.let{require(it.toInt() in range)}}
        when(kind){
            "lux","grid"->{
                required("raw_lux");required("lux");required("factor");required("sensor")
                if(kind=="grid")required("grid_index")
            }
            "camera_rgb"->{required("red");required("green");required("blue")}
            "reference_kelvin"->required("kelvin")
            "schedule"->{
                val on=required("on_minute").toInt();val off=required("off_minute").toInt()
                require(MeterMath.duration(on,off)==required("light_minutes").toInt())
            }
        }
    }

    fun encode(rows:Sequence<List<String?>>):String {
        val out=StringBuilder(HEADER).append('\n')
        var count=0
        rows.forEach { row->
            require(++count<=MAX_ROWS){"Backup contains too many records"}
            validate(row)
            val line=row.joinToString("\t"){value->if(value==null)"~" else encoder.encodeToString(value.toByteArray(Charsets.UTF_8))}
            require(out.length+line.length+1<=MAX_CHARS){"Backup exceeds size limit"}
            out.append(line).append('\n')
        }
        return out.toString()
    }
    fun decode(reader:Reader):List<List<String?>> {
        val text=StringBuilder()
        val buffer=CharArray(4096)
        while(true) {
            val n=reader.read(buffer);if(n<0)break
            require(text.length+n<=MAX_CHARS){"Backup exceeds size limit"}
            text.append(buffer,0,n)
        }
        val lines=text.lineSequence().iterator()
        require(lines.hasNext()&&lines.next()==HEADER){"Not a supported GrowMeter backup"}
        val rows=mutableListOf<List<String?>>()
        while(lines.hasNext()){
            val line=lines.next()
            if(line.isEmpty()&&!lines.hasNext())break
            require(rows.size<MAX_ROWS){"Backup contains too many records"}
            val row=line.split('\t').map{token->
                if(token=="~")null else {
                    val bytes=decoder.decode(token)
                    val value=bytes.toString(Charsets.UTF_8)
                    require(value.toByteArray(Charsets.UTF_8).contentEquals(bytes)){"Invalid UTF-8"}
                    value
                }
            }
            validate(row);rows.add(row)
        }
        return rows
    }
}
