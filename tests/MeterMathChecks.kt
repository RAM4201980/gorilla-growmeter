// Append to MeterMath.kt (same package) for an independent JVM test.
package tech.hcgt.growmeter

fun main() {
    var passed=0
    fun verify(name:String, condition:Boolean) {
        check(condition) { "FAIL: $name" }
        println("PASS: $name");passed++
    }
    verify("calibration",MeterMath.calibrate(100.0,1.25)==125.0)
    verify("zero lux",MeterMath.calibrate(0.0,1.0)==0.0)
    verify("invalid negatives",MeterMath.calibrate(-1.0,1.0)==null)
    verify("NaN rejected",MeterMath.calibrate(Double.NaN,1.0)==null)
    verify("overflow rejected",MeterMath.calibrate(Double.MAX_VALUE,10.0)==null)
    verify("bad factor",MeterMath.calibrate(1.0,0.0)==null)
    verify("reference factor",MeterMath.calibrationFactor(100.0,200.0)==2.0)
    verify("zero reference rejected",MeterMath.calibrationFactor(0.0,100.0)==null)
    verify("factor out of range",MeterMath.calibrationFactor(1.0,100.0)==null)
    verify("clock parse",MeterMath.parseTime("23:59")==1439)
    verify("clock invalid",MeterMath.parseTime("24:00")==null)
    verify("strict clock",MeterMath.parseTime("1:00")==null)
    verify("day interval",MeterMath.duration(480,960)==480)
    verify("overnight interval",MeterMath.duration(1320,360)==480)
    verify("identical times rejected",MeterMath.duration(60,60)==null)
    verify("range rejected",MeterMath.duration(-1,30)==null)
    verify("CSV quoting",MeterMath.csv("one,\"two\"")=="\"one,\"\"two\"\"\"")
    verify("CSV formula escaped",MeterMath.csv("  =1+1")=="\"'  =1+1\"")
    verify("CSV null",MeterMath.csv(null)=="\"\"")
    verify("CSV preserves literal text",MeterMath.csv("/QUOTE/")=="\"/QUOTE/\"")
    println("RESULT: $passed passed; engine="+if(MeterMath.rustLoaded)"Rust" else "Kotlin fallback")
}
