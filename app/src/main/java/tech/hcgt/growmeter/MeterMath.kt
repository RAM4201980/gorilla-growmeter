package tech.hcgt.growmeter

/** All values are estimates unless independently calibrated. */
object MeterMath {
    val rustLoaded: Boolean = try {
        System.loadLibrary("growmeter_engine")
        calibrateNative(1.0,1.0)==1.0 && durationNative(0,1)==1
    } catch (_: LinkageError) { false } catch (_: SecurityException) { false }
    @JvmStatic private external fun calibrateNative(raw: Double, factor: Double): Double
    @JvmStatic private external fun durationNative(on: Int, off: Int): Int

    fun calibrate(raw: Double, factor: Double): Double? {
        if (!raw.isFinite() || raw < 0 || !factor.isFinite() || factor !in 0.1..10.0) return null
        val value = if (rustLoaded) calibrateNative(raw, factor) else raw * factor
        return value.takeIf { it.isFinite() && it >= 0 }
    }
    fun calibrationFactor(raw: Double, reference: Double): Double? {
        if (!raw.isFinite() || raw <= 0 || !reference.isFinite() || reference <= 0) return null
        return (reference / raw).takeIf { it.isFinite() && it in 0.1..10.0 }
    }
    fun parseTime(text: String): Int? {
        if (!Regex("[0-9]{2}:[0-9]{2}").matches(text)) return null
        val (h,m) = text.split(":").map { it.toInt() }
        return if (h in 0..23 && m in 0..59) h*60+m else null
    }
    fun duration(on: Int, off: Int): Int? {
        if (on !in 0..1439 || off !in 0..1439 || on == off) return null
        val minutes = if (rustLoaded) durationNative(on,off) else (off-on+1440)%1440
        return minutes.takeIf { it in 1..1439 }
    }
    fun formatMinutes(minutes: Int): String = "%dh %02dm".format(minutes/60,minutes%60)
    /** CSV text is quoted and spreadsheet-formula prefixes are neutralized. */
    fun csv(value: String?): String {
        val raw = value ?: ""
        val safe = if (raw.trimStart().firstOrNull() in listOf('=', '+', '-', '@') ||
            raw.firstOrNull() in listOf('\t','\r','\n')) "'"+raw else raw
        return "\"" + safe.replace("\"","\"\"") + "\""
    }
}
