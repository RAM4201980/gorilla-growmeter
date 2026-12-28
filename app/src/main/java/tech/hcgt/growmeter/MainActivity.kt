package tech.hcgt.growmeter

import android.app.Activity
import android.os.Bundle
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.os.Build
import android.net.Uri
import android.widget.*
import kotlin.math.roundToInt

class MainActivity : Activity(), SensorEventListener {
    private val bg=Color.rgb(16,23,19)
    private val panel=Color.rgb(28,42,34)
    private val light=Color.rgb(232,242,234)
    private val muted=Color.rgb(166,187,173)
    private val mint=Color.rgb(141,240,177)
    private lateinit var store: RecordStore
    private lateinit var manager: SensorManager
    private var sensor: Sensor?=null
    private var active=false
    private val live=LiveMeter()
    private var userPaused=false
    private var fileBusy=false
    private var keepAwake=false
    private var footCandles=false
    private var referenceSet=false
    private lateinit var holdButton: Button
    private lateinit var pauseButton: Button
    private lateinit var currentProfile: TextView
    private lateinit var sensorInfo: TextView
    private var factor=1.0
    private var count=0
    private var mean=0.0
    private var minimum=Double.POSITIVE_INFINITY
    private var maximum=0.0
    private var profile="My space"
    private var space="Closet"
    private val map=Array<Double?>(9){null}
    private val mapButtons=mutableListOf<Button>()
    private lateinit var coverageStatus:TextView
    private lateinit var canopySource:Spinner
    private lateinit var sameSetup:CheckBox
    private lateinit var referencePpfd:EditText
    private lateinit var estimateStatus:TextView
    private lateinit var canopyReferenceStatus:TextView
    private lateinit var targetStage:Spinner
    private lateinit var targetLow:EditText
    private lateinit var targetHigh:EditText
    private lateinit var targetStatus:TextView
    private var resetSpectrumCalculation: (() -> Unit)? = null
    private var canopyReference:CanopyMath.PairedReference?=null
    private var canopyTarget:CanopyMath.Target?=null
    private lateinit var diagnosticSetup:EditText
    private lateinit var repeatConfirm:CheckBox
    private lateinit var pairConfirm:CheckBox
    private lateinit var repeatStatus:TextView
    private lateinit var proportionalStatus:TextView
    private lateinit var diagnosticReference:EditText
    private lateinit var diagnosticMeter:EditText
    private val repeatReadings=mutableListOf<SensorDiagnostics.Reading>()
    private val pairedReadings=mutableListOf<SensorDiagnostics.ReferenceReading>()
    private var diagnosticRun:Pair<String,String>?=null
    private var diagnosticMeterName:String?=null
    private lateinit var rawCameras:Spinner
    private lateinit var rawStatus:TextView
    private lateinit var rawInfo:TextView
    private lateinit var rawIso:EditText
    private lateinit var rawExposure:EditText
    private lateinit var rawDiffuser:EditText
    private lateinit var rawConfirm:CheckBox
    private lateinit var rawRef:EditText
    private lateinit var rawRefMeter:EditText
    private var rawChoices:List<RawCameraLab.CameraInfo> = emptyList()
    private var rawCapture:RawCameraLab.OneShot?=null
    private var rawSequence=0L
    private var rawSample:RawCameraLab.Sample?=null
    private var rawSetup:Pair<String,String>?=null
    private lateinit var reading: TextView
    private lateinit var status: TextView
    private lateinit var stats: TextView
    private lateinit var calibration: TextView
    private lateinit var colorStatus: TextView
    private lateinit var colorSwatch: View
    private lateinit var history: TextView
    private lateinit var profileInput: EditText
    private lateinit var spaceSpinner: Spinner
    private lateinit var planOn:EditText
    private lateinit var planOff:EditText
    private lateinit var durationSlider:SeekBar
    private lateinit var draftDuration:TextView
    private lateinit var presetSpinner:Spinner
    private lateinit var fixturePlanStatus:TextView
    private lateinit var simulatorStatus:TextView
    private val fixtureSimulator=FixtureControls.Simulator()
    private val channelEnabled=mutableListOf<CheckBox>()
    private val channelSliders=mutableListOf<SeekBar>()
    private val channelValues=mutableListOf<TextView>()
    private lateinit var planStatus:TextView
    private lateinit var observationStatus:TextView
    private lateinit var stageSpinner:Spinner
    private lateinit var fixtureSpinner:Spinner
    private lateinit var sourceSpinner:Spinner
    private lateinit var ppfdInput:EditText
    private lateinit var blueInput:EditText
    private lateinit var greenInput:EditText
    private lateinit var redInput:EditText
    private lateinit var referenceStatus:TextView
    private lateinit var dliStatus:TextView
    private var currentPlan:PlantLight.Plan?=null
    private var plantReference:PlantLight.Reference?=null
    private val clockHandler=android.os.Handler(android.os.Looper.getMainLooper())
    private val clockTick=object:Runnable{
        override fun run(){renderPlanClock();clockHandler.postDelayed(this,15_000L)}
    }
    private var captureProfile: Pair<String,String>?=null
    private var exportProfile: Pair<String,String>?=null
    private val spaces=listOf("Closet","2×2 ft tent","2×4 ft tent","3×3 ft tent","4×4 ft tent","5×5 ft tent","Room","Greenhouse","Outdoors","Custom")
    private fun dp(n:Int)=(n*resources.displayMetrics.density).roundToInt()
    private fun rounded(color:Int,r:Int=16)=GradientDrawable().apply { setColor(color);cornerRadius=dp(r).toFloat() }
    private fun col()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    private fun line(parent:LinearLayout, value:String,size:Float=14f,color:Int=light,bold:Boolean=false):TextView {
        return TextView(this).apply {
            text=value;textSize=size;setTextColor(color)
            if(bold)setTypeface(null,Typeface.BOLD)
            setPadding(0,dp(4),0,dp(4));parent.addView(this)
        }
    }
    private fun button(parent:LinearLayout,label:String,action:()->Unit):Button {
        return Button(this).apply {
            text=label;isAllCaps=false;setTextColor(light);background=rounded(Color.rgb(46,67,54),10)
            minHeight=dp(48);setPadding(dp(10),dp(8),dp(10),dp(8))
            layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(8)}
            setOnClickListener{ action() };parent.addView(this)
        }
    }
    private fun input(parent:LinearLayout,hint:String,value:String="",numeric:Boolean=false):EditText {
        return EditText(this).apply {
            this.hint=hint;setText(value);setTextColor(light);setHintTextColor(muted)
            isSingleLine=true;setPadding(dp(10),dp(8),dp(10),dp(8));background=rounded(bg,8)
            if(numeric)inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            layoutParams=LinearLayout.LayoutParams(-1,dp(50)).apply{topMargin=dp(6)}
            parent.addView(this)
        }
    }
    private fun section(parent:LinearLayout,title:String):LinearLayout=col().apply {
        background=rounded(panel);setPadding(dp(16),dp(16),dp(16),dp(16))
        layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(14)}
        parent.addView(this);line(this,title,19f,light,true)
    }
    private fun msg(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
    private fun save(kind:String,fields:ContentValues=ContentValues(),user:Pair<String,String> = profile to space) {
        try { store.save(user.first,user.second,kind,fields);refresh();msg("Saved on device") }
        catch (_:Exception){msg("Could not save record")}
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        captureProfile=savedInstanceState?.getString("captureName")?.let { n ->
            savedInstanceState.getString("captureSpace")?.let { n to it }
        }
        exportProfile=savedInstanceState?.getString("exportName")?.let { n ->
            savedInstanceState.getString("exportSpace")?.let { n to it }
        }
        store=RecordStore(this)
        manager=getSystemService(SENSOR_SERVICE) as SensorManager
        sensor=manager.getDefaultSensor(Sensor.TYPE_LIGHT)
        val prefs=getSharedPreferences("local",MODE_PRIVATE)
        profile=prefs.getString("profile","My space") ?: "My space"
        space=prefs.getString("space","Closet")?.takeIf{it in spaces} ?: "Closet"
        loadAdjustment(true)
        footCandles=prefs.getBoolean("footCandles",false)
        keepAwake=prefs.getBoolean("keepAwake",false)
        userPaused=savedInstanceState?.getBoolean("userPaused")?:false
        val scroll=ScrollView(this).apply {setBackgroundColor(bg);isFillViewport=true}
        val content=col().apply{setPadding(dp(18),dp(18),dp(18),dp(32))}
        scroll.addView(content);setContentView(scroll)
        scroll.setOnApplyWindowInsetsListener{v,insets->
            v.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop,
                insets.systemWindowInsetRight,insets.systemWindowInsetBottom)
            insets
        }
        line(content,"HUMBOLDT COUNTY GORILLA TECH",12f,mint,true)
        line(content,"Gorilla GrowMeter",30f,light,true)
        line(content,"Plant lighting · spectrum references · photoperiod · offline",14f,muted)
        currentProfile=line(content,"$profile · $space",15f,light,true)
        val meter=section(content,"Live illuminance")
        reading=line(meter,"— lx",42f,mint,true)
        status=line(meter,"Waiting for sensor",15f,muted)
        confidence=line(meter,"",15f,mint,true)
        val details=col()
        button(meter,"Why this reading? · Diagnostics") {
            details.visibility=if(details.visibility==View.VISIBLE)View.GONE else View.VISIBLE
        }
        meter.addView(details)
        details.visibility=View.GONE
        line(details,"Lux comes from the ambient sensor. Foot-candles are converted from lux. PPFD is estimated separately. Shadows, tilt, flicker and range limits can alter readings.",14f)
        val compat=line(details,"Check this phone to see sensor and camera support.")
        button(details,"Check phone compatibility"){
            val cameras=try{RawCameraLab.inspect(this).joinToString("\n"){
                it.label()+if(it.supported)" · RAW lab supported" else " · lab unavailable"
            }.ifEmpty{"No camera found"}}catch(_:Exception){"Camera check unavailable · verify permission in RAW lab"}
            compat.text="${Build.MODEL} · Android ${Build.VERSION.RELEASE}\n"+
                manager.getSensorList(Sensor.TYPE_LIGHT).joinToString("\n"){"${it.name} · max ${it.maximumRange} lx · step ${it.resolution} lx"}.ifEmpty{"No ambient sensor · manual entry only"}+"\n"+cameras
        }
        line(details,"Hold a steady sample. Enter a separate lux meter reading from the same location. Green means agreement within 5% for that sample only. This check does not change calibration.")
        val checkLux=input(details,"Independent lux",numeric=true)
        button(details,"Check held lux"){
            val held=live.held?:return@button msg("Hold a sample first")
            val target=checkLux.text.toString().toDoubleOrNull()
            checkedSample=null;rejectedSample=null
            if(target==null||!target.isFinite()||target<=0)msg("Enter positive reference lux")
            else if(Transparency.matches(held,target)){checkedSample=held;msg("Within 5% for this reading")}
            else {rejectedSample=held;msg("Outside tolerance or unstable sample")}
            checkLux.setText("")
            renderReading()
        }
        sensorInfo=line(meter,"",12f,muted)
        line(meter,"Measures visible light with your phone’s ambient sensor. Use without an accessory; reference calibration is optional.",13f,muted)
        holdButton=button(meter,"Hold reading"){
            checkedSample=null;rejectedSample=null;checkLux.setText("")
            if(live.held!=null)live.release() else if(!live.hold())msg("Wait for a valid reading")
            renderReading()
        }
        pauseButton=button(meter,"Pause meter"){
            userPaused=!userPaused
            if(userPaused)stopSensor() else startSensor()
            renderReading()
        }
        button(meter,"Switch lux / foot-candles"){
            footCandles=!footCandles;prefs.edit().putBoolean("footCandles",footCandles).apply();renderReading()
        }
        Switch(this).apply {
            text="Keep screen awake while measuring";setTextColor(light);isChecked=keepAwake
            meter.addView(this);setOnCheckedChangeListener{_,checked->
                keepAwake=checked;prefs.edit().putBoolean("keepAwake",checked).apply();applyAwake()
            }
        }
        stats=line(meter,"Min —   Avg —   Max —",14f,muted)
        line(meter,"Session statistics use live events, even when the display is held.",12f,muted)
        calibration=line(meter,"",13f,muted)
        button(meter,"Save reading"){currentValues()?.let{save("lux",it)}?:msg("No usable sensor reading")}
        button(meter,"Reset session stats"){resetStats(); renderReading()}
        buildFieldTools(content)
        buildCanopyMeasurement(content)
        buildSensorDiagnostics(content)
        buildRawLab(content)
        buildPlantLighting(content)
        val advanced=section(content,"Optional reference calibration")
        line(advanced,"No reference meter? Leave this unchanged. Uncalibrated values can be useful for comparisons but are not guaranteed accurate.",13f,muted)
        line(advanced,"Each phone sensor and named space profile keeps its own adjustment. Use separate profile names for different lamps. Record backups exclude device settings.")
        val ref=input(advanced,"Reference lux (independent meter)",numeric=true)
        button(advanced,"Calibrate to reference"){
            val sample=live.current;val target=ref.text.toString().toDoubleOrNull()
            val newFactor=if(active&&live.held==null&&sample!=null&&!sample.nearLimit&&!sample.variable&&target!=null)MeterMath.calibrationFactor(sample.rawLux,target)else null
            if(newFactor==null){msg("Need a steady, live, nonzero reading away from the range limit and a valid reference");return@button}
            factor=newFactor;referenceSet=true;saveAdjustment(target!!);ref.setText("")
            clearCanopyReference();clearGrid();restartAfterCalibration();renderReading();refresh()
        }
        button(advanced,"Reset calibration"){
            factor=1.0;referenceSet=false;saveAdjustment(null);ref.setText("")
            clearCanopyReference();clearGrid();restartAfterCalibration();renderReading();refresh()
        }
        val profileCard=section(content,"Your space")
        profileInput=input(profileCard,"Profile name",profile)
        spaceSpinner=Spinner(this).apply {
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,spaces)
            setSelection(spaces.indexOf(space));profileCard.addView(this)
        }
        button(profileCard,"Switch / save profile"){
            val name=profileInput.text.toString().trim()
            if(name.isEmpty()||name.length>80){msg("Enter a profile name of 1–80 characters");return@button}
            stopTools();bubble.start();noiseReport="";leakReport=""
            noiseInfo.text="Ready for new profile";leakInfo.text="Ready"
            profile=name;space=spaceSpinner.selectedItem.toString()
            prefs.edit().putString("profile",profile).putString("space",space).apply()
            mapName.setText("");loadAdjustment(false);ref.setText("");checkLux.setText("")
            live.clear();resetStats();loadGrid();renderGrid();refresh();renderReading()
            currentProfile.text="$profile · $space"
            loadPlantLighting();loadCanopyTarget();clearCanopyReference();resetSpectrumCalculation?.invoke()
            colorSwatch.setBackgroundColor(Color.DKGRAY);colorStatus.text="No camera sample"
            if(active){stopSensor();startSensor()}
        }
        val grid=section(content,"Light distribution · 9 points")
        line(grid,"Use 9 evenly spaced canopy locations, reading at the same height and orientation. Amber = relatively dim; green = relatively bright. No crop health verdict. Do not mix measurements from changed setups.",13f,muted)
        coverageStatus=line(grid,"No canopy points captured",15f,light,true)
        repeat(3){row->
            val horizontal=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};grid.addView(horizontal)
            repeat(3){column->
                val index=row*3+column
                val b=Button(this).apply{
                    isAllCaps=false;text="P${index+1}\n—";textSize=12f;setTextColor(light)
                    background=rounded(bg,8);layoutParams=LinearLayout.LayoutParams(0,dp(76),1f).apply{setMargins(dp(3),dp(3),dp(3),dp(3))}
                    setOnClickListener{
                        val values=currentValues()?.takeUnless{live.selected()?.let{it.nearLimit||it.variable||it===rejectedSample}==true}
                        if(values==null){msg("No usable sensor reading")}
                        else {
                            values.put("grid_index",index)
                            try{
                                store.save(profile,space,"grid",values);loadGrid()
                                renderGrid();refresh()
                            }catch(_:Exception){msg("Could not save grid point")}
                        }
                    }
                }
                horizontal.addView(b);mapButtons.add(b)
            }
        }
        button(grid,"Clear current map"){clearGrid()}
        buildComparison(grid)
        val color=section(content,"Light color")
        line(color,"Camera RGB is a processed visual sample, not a spectrum or a reliable Kelvin reading. Use a neutral target.",13f,muted)
        colorSwatch=View(this).apply{setBackgroundColor(Color.DKGRAY);color.addView(this,ViewGroup.LayoutParams(-1,dp(54)))}
        colorStatus=line(color,"No camera sample",14f)
        button(color,"Capture camera sample"){
            if(!cameraPermission())return@button
            captureProfile=profile to space
            try{startActivityForResult(Intent(MediaStore.ACTION_IMAGE_CAPTURE),101)}
            catch(_:Exception){captureProfile=null;msg("No compatible camera app")}
        }
        val kelvin=input(color,"Reference Kelvin (external meter)",numeric=true)
        button(color,"Save reference Kelvin"){
            val k=kelvin.text.toString().toIntOrNull()
            if(k==null||k !in 1000..40000){msg("Enter a Kelvin reading from 1000 to 40000");return@button}
            save("reference_kelvin",ContentValues().apply{put("kelvin",k);put("note","User-entered external measurement")})
        }
        val schedule=section(content,"Grow journal")
        val note=input(schedule,"Observation / growth-stage note")
        button(schedule,"Save observation"){
            val n=note.text.toString().trim()
            if(n.isEmpty()||n.length>1000){msg("Enter a note of 1–1000 characters");return@button}
            save("note",ContentValues().apply{put("note",n)});note.setText("")
        }
        val log=section(content,"Measurement history & export")
        trend=line(log,"",14f)
        button(log,"Save trend report for CSV"){
            if(trendReport.isEmpty())return@button msg("Save two readings first")
            save("note",ContentValues().apply{put("note",trendReport)})
        }
        history=line(log,"No records",13f,muted)
        button(log,"Export profile as CSV"){
            if(fileBusy){msg("A file operation is in progress");return@button}
            exportProfile=profile to space
            try{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                addCategory(Intent.CATEGORY_OPENABLE);type="text/csv";putExtra(Intent.EXTRA_TITLE,"growmeter-records.csv")
            },102)}catch(_:Exception){exportProfile=null;msg("File picker unavailable")}
        }
        button(log,"Export all profiles as CSV"){
            if(fileBusy){msg("A file operation is in progress");return@button}
            try{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                addCategory(Intent.CATEGORY_OPENABLE);type="text/csv";putExtra(Intent.EXTRA_TITLE,"growmeter-all-records.csv")
            },103)}catch(_:Exception){msg("File picker unavailable")}
        }
        button(log,"Create portable record backup"){
            if(fileBusy){msg("A file operation is in progress");return@button}
            try{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                addCategory(Intent.CATEGORY_OPENABLE);type="text/plain";putExtra(Intent.EXTRA_TITLE,"growmeter-records-backup.txt")
            },104)}catch(_:Exception){msg("File picker unavailable")}
        }
        button(log,"Restore records from backup"){
            if(fileBusy){msg("A file operation is in progress");return@button}
            try{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{
                addCategory(Intent.CATEGORY_OPENABLE);type="text/plain"
            },105)}catch(_:Exception){msg("File picker unavailable")}
        }
        line(log,"Back up before uninstalling. Restore merges records and skips matching entries; it never deletes existing history. Calibration and app settings are not transferred. CSV is for spreadsheets. Backups contain private notes and are not encrypted: keep them somewhere safe.",13f,muted)
        val help=section(content,"Help & device details")
        line(help,"No account, ads, subscription, mandatory diffuser or paid light-source selection in this build.",14f)
        line(help,"Phone: ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}",13f,muted)
        line(help,"If readings do not change, check that the sensor is uncovered and that the reported range is not reached. A zero event is a sensor report, not proof of darkness. A reference meter is needed to establish absolute accuracy.",13f,muted)
        line(help,"Microphone permission is optional for short equipment checks. Only the numeric baseline and any saved notes persist.",13f,muted)
        line(help,"Camera permission is optional, requested only for visual samples or experimental RAW capture. The system camera may retain its own images; RAW lab retains numeric sample notes only when saved. Neither is a calibrated spectral or PPFD measurement.",13f,muted)
        button(help,"Close app"){finish()}
        line(content,"Calculation engine: "+if(MeterMath.rustLoaded)"Rust JNI" else "Kotlin fallback (Rust library not loaded)",12f,muted)
        line(content,"Phone sensors are estimates. Lamp-factor estimates are approximate; paired estimates require an independent reference and unchanged setup. Neither is direct PPFD measurement.",12f,muted)
        loadGrid();renderGrid();renderReading();refresh();loadPlantLighting();loadCanopyTarget()
    }
    override fun onSaveInstanceState(outState:Bundle){
        outState.putBoolean("userPaused",userPaused)
        captureProfile?.let{outState.putString("captureName",it.first);outState.putString("captureSpace",it.second)}
        exportProfile?.let{outState.putString("exportName",it.first);outState.putString("exportSpace",it.second)}
        super.onSaveInstanceState(outState)
    }
    private lateinit var bubble:LevelBubble
    private lateinit var leakInfo:TextView
    private lateinit var noiseInfo:TextView
    private lateinit var thresholdInput:EditText
    private val noise by lazy{NoiseCheck(this)}
    private var measuringAudio=false
    private var noiseReport=""
    private var leak:Tools.Leaks?=null
    private var leakStart=0L
    private var leakReport=""
    private fun noiseKey()="noise:"+adjustmentKey()
    private fun stopTools(){
        bubble.stop()
        noise.cancel()
        if(measuringAudio)noiseInfo.text="Sample cancelled"
        measuringAudio=false
        finishLeak()
    }
    private fun reportLeak(){
        val check=leak?:return
        val first=check.first?.let{stamp(it)}?:"none detected"
        leakInfo.text="Checking raw lux since ${stamp(leakStart)}\nThreshold ${check.threshold} lx · peak ${if(check.limited)"at least " else ""}${check.peak} lx\nBright episodes ${check.count} · first $first · invalid events ${check.invalid}"
    }
    private fun finishLeak(){
        if(leak==null)return
        reportLeak()
        leakReport=leakInfo.text.toString().replaceFirst("Checking","Checked")+"\nStopped ${stamp(System.currentTimeMillis())}"
        leakInfo.text=leakReport
        leak=null
        thresholdInput.isEnabled=true
    }
    private fun recordTool(text:String){
        if(text.isBlank()||text.length>1000)return msg("Complete a check first")
        save("note",ContentValues().apply{put("note",text)})
    }
    private fun buildFieldTools(parent:LinearLayout){
        val tools=section(parent,"Field tools")
        bubble=LevelBubble(this)
        tools.addView(bubble,LinearLayout.LayoutParams(-1,dp(90)))
        line(tools,"Keep the screen face up. Center the bubble within 3° before measuring.",13f,muted)
        val panel=col()
        button(tools,"Light leaks · Noise · Power cost"){
            if(panel.visibility==View.VISIBLE){
                finishLeak()
                if(measuringAudio){noise.cancel();measuringAudio=false;noiseInfo.text="Cancelled"}
                panel.visibility=View.GONE
            }else panel.visibility=View.VISIBLE
        }
        tools.addView(panel)
        panel.visibility=View.GONE
        line(panel,"Light leak check",18f,mint,true)
        line(panel,"Start during planned darkness. Uses the latest raw sensor value and subsequent events. Dim the display to reduce reflections. A phone can miss faint light. Stop before leaving this screen.",13f)
        line(panel,"Threshold in raw lux · reported step ${sensor?.resolution?.toString()?:"unknown"} lx. Closing tools or pausing stops the check.",13f,muted)
        thresholdInput=input(panel,"Threshold in lx","1",true)
        leakInfo=line(panel,"Ready · foreground only")
        button(panel,"Start light check"){
            if(leak!=null)return@button msg("Already checking")
            val limit=thresholdInput.text.toString().toDoubleOrNull()
            val max=sensor?.maximumRange?.toDouble()?:0.0
            if(limit==null||!limit.isFinite()||limit<=0||(max>0&&limit>=max))return@button msg("Choose a positive threshold below the sensor limit")
            val now=live.current
            if(!active || live.held!=null || now==null)return@button msg("Resume live lux and release Hold first")
            leakStart=System.currentTimeMillis()
            leakReport=""
            leak=Tools.Leaks(limit).apply{observe(now.rawLux,leakStart)}
            thresholdInput.isEnabled=false
            reportLeak()
        }
        button(panel,"Stop light check"){finishLeak()}
        button(panel,"Save stopped light check"){recordTool(leakReport)}
        line(panel,"Equipment noise",18f,mint,true)
        line(panel,"Compare 3-second samples at the same distance and orientation. dBFS is relative to the microphone signal. Automatic gain can change it. No audio is stored. This cannot diagnose a fault or measure sound safety.",13f)
        noiseInfo=line(panel,"Optional microphone · tap below to begin")
        fun capture(baseline:Boolean){
            if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),211)
                return
            }
            val prefs=getSharedPreferences("local",MODE_PRIVATE)
            val key=noiseKey()
            val base=Double.fromBits(prefs.getLong(key,Double.NaN.toBits()))
            if(!baseline&&!base.isFinite())return msg("Take a baseline for this profile first")
            val started=noise.sample{value,reason->
                measuringAudio=false
                if(value==null)noiseInfo.text=reason
                else{
                    if(baseline)prefs.edit().putLong(key,value.toBits()).apply()
                    noiseReport=if(baseline)"Noise baseline %.1f dBFS".format(java.util.Locale.US,value)
                    else "Noise %.1f dBFS · baseline %.1f · change %+.1f dB".format(java.util.Locale.US,value,base,value-base)
                    noiseInfo.text=noiseReport
                }
            }
            if(started){measuringAudio=true;noiseReport="";noiseInfo.text="Sampling microphone for 3 seconds…"}
            else msg("Wait for the current sample to finish")
        }
        button(panel,"Set / replace noise baseline"){capture(true)}
        button(panel,"Compare equipment noise"){capture(false)}
        button(panel,"Cancel microphone sample"){
            if(measuringAudio){noise.cancel();measuringAudio=false;noiseInfo.text="Cancelled"}
        }
        button(panel,"Save numeric noise result"){recordTool(noiseReport)}
        line(panel,"Electricity cost",18f,mint,true)
        line(panel,"Enter combined watts, hours per day and your flat rate in dollars per kWh. Excludes fixed fees and time-of-use changes.",13f)
        val watts=input(panel,"Total watts",numeric=true)
        val hours=input(panel,"Hours per day (0–24)",numeric=true)
        val rate=input(panel,"USD per kWh",numeric=true)
        val billInfo=line(panel,"Daily · 30 days · 365 days")
        val clearBill=object:android.text.TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){billInfo.text="Calculate to update the estimate"}
            override fun afterTextChanged(s:android.text.Editable?){}
        }
        listOf(watts,hours,rate).forEach{it.addTextChangedListener(clearBill)}
        fun calculate():String{
            fun read(field:EditText)=field.text.toString().trim().replace(',','.').toDoubleOrNull()?:Double.NaN
            val w=read(watts);val h=read(hours);val r=read(rate)
            val bill=Tools.bill(w,h,r)
            if(bill==null){billInfo.text="Check watts, hours (0–24) and rate";return ""}
            val result="Power estimate · $w W × $h h/day at USD $r/kWh\n%.3f kWh/day · USD %.2f/day\nUSD %.2f per 30 days · USD %.2f/year".format(java.util.Locale.US,bill.kwh,bill.daily,bill.month,bill.year)
            billInfo.text=result
            return result
        }
        button(panel,"Calculate cost"){calculate()}
        button(panel,"Calculate and save cost"){calculate().takeIf{it.isNotEmpty()}?.let{recordTool(it)}}
    }

    override fun onResume(){
        super.onResume();bubble.start()
        if(!userPaused)startSensor() else renderReading()
        clockHandler.removeCallbacks(clockTick);clockHandler.post(clockTick)
    }
    override fun onPause(){stopTools();clockHandler.removeCallbacks(clockTick);clearCanopyReference();clearRawLab();stopSensor();super.onPause()}
    override fun onDestroy(){clockHandler.removeCallbacks(clockTick);clearRawLab();store.close();super.onDestroy()}
    private fun choice(parent:LinearLayout,label:String,values:List<String>):Spinner {
        line(parent,label,13f,muted)
        return Spinner(this).apply{
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,values)
            parent.addView(this)
        }
    }
    private fun buildCanopyMeasurement(content:LinearLayout){
        val canopy=section(content,"Canopy measurement guide")
        line(canopy,"1. Identify the light source. 2. Hold the ambient sensor uncovered at canopy height, facing the fixture. Avoid casting a shadow. 3. Wait for a steady, unsaturated reading. 4. Repeat at evenly spaced points in the map.",13f,light)
        line(canopy,"Phone sensors are designed mainly for screen brightness, not plant photons. Different spectra and devices can cause substantial error. This ambient-sensor mode does not require a paper diffuser. Camera RGB is a separate visual sample.",13f,muted)
        canopySource=choice(canopy,"Light source (your identification; no automatic conversion)",CanopyMath.lightTypes)
        line(canopy,"Optional paired PPFD reference",16f,mint,true)
        line(canopy,"For a paired-reference estimate, take an independent quantum-meter reading next to the phone in the same unchanged setup. A separate approximate lamp-factor calculator is below.",13f,muted)
        referencePpfd=input(canopy,"Independent reference PPFD (µmol/m²/s)",numeric=true)
        sameSetup=CheckBox(this).apply{
            text="Same fixture, spectrum, sensor position technique; independent reference measured at same point";setTextColor(light)
            canopy.addView(this)
        }
        canopyReferenceStatus=line(canopy,"No paired reference active",13f,muted)
        estimateStatus=line(canopy,"Estimated PPFD —",22f,mint,true)
        sameSetup.setOnCheckedChangeListener{_,checked->if(!checked){canopyReference=null;renderCanopyEstimate()}}
        canopySource.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){
                if(canopyReference?.source!=null&&canopyReference?.source!=canopySource.selectedItem.toString())clearCanopyReference()
                if(diagnosticRun?.first!=null&&diagnosticRun?.first!=canopySource.selectedItem.toString())resetDiagnostics()
                if(rawSetup?.first!=null&&rawSetup?.first!=canopySource.selectedItem.toString())clearRawLab()
                renderCanopyEstimate()
            }
            override fun onNothingSelected(parent:AdapterView<*>?){}
        }
        button(canopy,"Pair reference with current sensor"){
            val sample=live.current
            val external=referencePpfd.text.toString().trim().toDoubleOrNull()
            if(!sameSetup.isChecked||!active||live.held!=null||sample==null||sample.nearLimit||sample.variable||external==null){
                msg("Confirm the setup, enter independent PPFD and use a steady valid live reading");return@button
            }
            val paired=CanopyMath.PairedReference(canopySource.selectedItem.toString(),sample.rawLux,external)
            if(!paired.valid()){msg("Choose a specific light source and a positive valid reference");return@button}
            canopyReference=paired;renderCanopyEstimate();msg("Session reference paired; estimate, not a direct measurement")
        }
        button(canopy,"Clear paired reference"){clearCanopyReference()}
        button(canopy,"Save estimated PPFD"){
            val sample=live.selected();val paired=canopyReference
            val estimate=paired?.estimate(sample,canopySource.selectedItem.toString(),sameSetup.isChecked)
            if(estimate==null||sample==null){msg("No valid reference-based estimate");return@button}
            save("note",ContentValues().apply{
                put("created_ms",sample.observedMs)
                put("note","Estimated PPFD (paired reference; not measured): ${"%.1f".format(estimate)} µmol/m²/s; source ${paired.source}; raw phone lux ${sample.rawLux}; reference raw lux ${paired.rawLux}; external reference PPFD ${paired.externalPpfd}")
            })
        }
        line(canopy,"A one-point reference assumes similar sensor response and unchanged spectrum. Estimates are blocked outside 0.5–2× the paired sensor reading; this guard is not an accuracy guarantee. Re-pair after leaving the app or changing setup. No automatic source correction in paired mode.",12f,muted)
        line(canopy,"Editable stage target (optional)",16f,mint,true)
        targetStage=choice(canopy,"Stage",CanopyMath.stages)
        line(canopy,"User-provided starting ranges: seedling 100–300, vegetative 300–600, flowering 600–900 µmol/m²/s. These are optional planning examples, not universal targets. Conditions and cultivar matter.",13f,muted)
        targetLow=input(canopy,"Lower PPFD target",numeric=true)
        targetHigh=input(canopy,"Upper PPFD target",numeric=true)
        button(canopy,"Load stage starting range"){
            val t=CanopyMath.startingTarget(targetStage.selectedItem.toString())
            if(t==null){msg("Enter your custom range");return@button}
            targetLow.setText(t.low.toString());targetHigh.setText(t.high.toString())
        }
        button(canopy,"Save target range"){
            val lo=targetLow.text.toString().trim().toDoubleOrNull()
            val hi=targetHigh.text.toString().trim().toDoubleOrNull()
            if(lo==null||hi==null){msg("Enter both target bounds");return@button}
            val t=CanopyMath.Target(targetStage.selectedItem.toString(),lo,hi)
            if(!t.valid()){msg("Enter valid increasing nonnegative bounds");return@button}
            try{
                store.save(profile,space,"note",ContentValues().apply{put("note",t.encode())})
                canopyTarget=t;renderCanopyEstimate();refresh();msg("User target saved to this profile")
            }catch(_:Exception){msg("Could not save target")}
        }
        button(canopy,"Clear target comparison for this session"){canopyTarget=null;renderCanopyEstimate()}
        targetStatus=line(canopy,"No saved target selected",13f,muted)
        buildSpectrumCalculator(content)
    }
    private fun buildSpectrumCalculator(content:LinearLayout){
        val card=section(content,"Lux → PPFD · lamp-factor estimate")
        line(card,"PPFD ≈ lux × CF. Select a representative lamp spectrum or enter a fixture-specific factor. Same lux can mean very different photon flux. This calculator does not calibrate your phone or measure spectrum.",13f,muted)
        val lamp=choice(card,"Lamp spectrum (no automatic detection)",SpectrumFactor.choices)
        val custom=input(card,"Custom CF (PPFD per lux)",numeric=true)
        val basis=input(card,"Custom fixture / factor source")
        val factorInfo=line(card,"Select a known lamp spectrum or enter a custom factor",13f,muted)
        val luxInput=input(card,"Enter illuminance in lux (not fc)",numeric=true)
        val result=line(card,"Approximate PPFD —",20f,mint,true)
        var last:SpectrumFactor.Calculation?=null
        var lastTime=0L
        fun clearResult(){last=null;result.text="Approximate PPFD —"}
        resetSpectrumCalculation={clearResult();lamp.setSelection(0);luxInput.setText("");custom.setText("");basis.setText("")}
        fun chosen()=SpectrumFactor.factor(lamp.selectedItem.toString(),custom.text.toString().trim().toDoubleOrNull(),basis.text.toString())
        fun showFactor(){
            val manual=lamp.selectedItem.toString()==SpectrumFactor.CUSTOM
            custom.visibility=if(manual)View.VISIBLE else View.GONE
            basis.visibility=if(manual)View.VISIBLE else View.GONE
            factorInfo.text=chosen()?.let{"CF ×${it.cf} · ${it.basis}"}?:"Select a spectrum or supply a positive fixture-specific CF and its source."
        }
        fun update(){clearResult();showFactor()}
        lamp.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){update()}
            override fun onNothingSelected(parent:AdapterView<*>?){update()}
        }
        val watcher=object:android.text.TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){update()}
            override fun afterTextChanged(s:android.text.Editable?){}
        }
        listOf(custom,basis,luxInput).forEach{it.addTextChangedListener(watcher)}
        fun calculate(lux:Double?,provenance:String,time:Long){
            clearResult()
            val f=chosen()
            if(lux==null||f==null){msg("Enter valid lux and select a known or custom factor");return}
            val c=SpectrumFactor.Calculation(lux,f,provenance)
            val value=c.ppfd()
            if(value==null){msg("Invalid factor or reading outside supported range");return}
            last=c;lastTime=time
            val display=if(value>0&&value<1)"less than 1" else String.format(java.util.Locale.US,"%,.0f",value)
            result.text="Approximate PPFD: $display µmol/m²/s\nLux ${c.lux} × CF ${f.cf}\n${f.lamp} · $provenance\nNot a measured PPFD"
        }
        button(card,"Calculate entered lux"){
            calculate(luxInput.text.toString().trim().toDoubleOrNull(),"Manually entered lux",System.currentTimeMillis())
        }
        button(card,"Estimate from current phone lux"){
            val sample=live.current
            val lux=SpectrumFactor.phoneLux(sample,active,live.held!=null)
            if(lux==null||sample==null){clearResult();msg("Wait for a positive, steady live reading below the sensor limit; release hold");return@button}
            calculate(lux,"Phone lux estimate; raw ${sample.rawLux}; adjustment ×${sample.factor}",sample.observedMs)
        }
        button(card,"Save last factor estimate"){
            val note=last?.note()
            if(note==null){msg("Calculate an estimate first");return@button}
            save("note",ContentValues().apply{put("note",note);put("created_ms",lastTime)})
        }
        line(card,"Preset figures are approximate examples from Apogee and AGi32, not universal lamp values. Red-blue, mixed, custom-channel and unknown lights have no default factor; obtain fixture-specific data. Phone spectral error can remain large. Estimates do not feed the paired-reference target comparison, measured reference, RAW calibration or DLI.",12f,muted)
        showFactor()
    }
    private fun loadCanopyTarget(){
        canopyTarget=try{store.latestTarget(profile,space)}catch(_:Exception){msg("Could not load target");null}
        val t=canopyTarget
        targetStage.setSelection(CanopyMath.stages.indexOf(t?.stage?:"").coerceAtLeast(0))
        targetLow.setText(t?.low?.toString()?:"");targetHigh.setText(t?.high?.toString()?:"")
        renderCanopyEstimate()
    }
    private fun clearCanopyReference(){
        canopyReference=null
        resetDiagnostics();clearRawLab()
        if(::sameSetup.isInitialized){sameSetup.isChecked=false;referencePpfd.setText("")}
        renderCanopyEstimate()
    }
    private fun renderCanopyEstimate(){
        if(!::estimateStatus.isInitialized)return
        val paired=canopyReference
        val estimate=paired?.estimate(live.selected(),canopySource.selectedItem?.toString()?:"",sameSetup.isChecked)
        canopyReferenceStatus.text=paired?.let{"Session pair: ${it.source} · ${it.rawLux} raw lx / ${it.externalPpfd} external PPFD"}?:"No paired reference active"
        estimateStatus.text=if(estimate==null)"Estimated PPFD —" else "Estimated PPFD: ${"%.1f".format(estimate)} µmol/m²/s"
        if(::targetStatus.isInitialized){
            val t=canopyTarget
            targetStatus.text=t?.let{"Saved target: ${it.stage} · ${it.low}–${it.high} µmol/m²/s"+(estimate?.let{e->" · "+it.compare(e)}?:" · No valid PPFD estimate")}?: "No active target comparison"
        }
    }
    private fun cameraPermission():Boolean{
        if(checkSelfPermission(android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED)return true
        requestPermissions(arrayOf(android.Manifest.permission.CAMERA),210)
        return false
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==211)msg(if(grantResults.firstOrNull()==android.content.pm.PackageManager.PERMISSION_GRANTED)
            "Microphone enabled. Tap again to sample." else "Microphone denied. Other tools remain available.")
        if(requestCode==210)msg(if(grantResults.firstOrNull()==android.content.pm.PackageManager.PERMISSION_GRANTED)
            "Camera permission granted. Confirm your setup again, then tap capture." else "Camera permission denied; the lux meter still works.")
    }
    private fun buildSensorDiagnostics(content:LinearLayout){
        val lab=section(content,"Sensor quality checks · raw ambient sensor")
        line(lab,"Compare separate sensor events. These checks show observed spread and proportionality, not certified accuracy. The results never automatically alter calibration.",13f,muted)
        diagnosticSetup=input(lab,"Fixture / setup identifier")
        line(lab,"Repeatability · same spot",16f,mint,true)
        repeatConfirm=CheckBox(this).apply{text="Same fixture, position, orientation and light conditions";setTextColor(light);lab.addView(this)}
        repeatStatus=line(lab,"0/8 readings · at least 3 independent events required",13f,light)
        button(lab,"Capture repeatability reading"){
            val sample=live.current
            if(!repeatConfirm.isChecked||!active||live.held!=null||!SensorDiagnostics.canCapture(sample,repeatReadings)){
                msg("Confirm same setup and use a fresh steady nonsaturated sensor event");return@button
            }
            if(!prepareDiagnosticRun())return@button
            repeatReadings.add(SensorDiagnostics.Reading(sample!!.rawLux,sample.observedMs));renderDiagnostics()
        }
        line(lab,"Proportional response · independent reference",16f,mint,true)
        line(lab,"Capture 3–8 distinct intensity levels spanning at least 2× while keeping the same light spectrum and measurement technique. Fit through the origin and show residuals on the same observations. Different reference values for equal raw readings flag a monotonicity conflict. This is not out-of-sample accuracy.",13f,muted)
        diagnosticMeter=input(lab,"Independent quantum meter make / model")
        diagnosticReference=input(lab,"Paired external PPFD",numeric=true)
        pairConfirm=CheckBox(this).apply{text="Paired independent reference at the same point; same fixture spectrum";setTextColor(light);lab.addView(this)}
        proportionalStatus=line(lab,"0/8 paired points · at least 3 sufficiently separated levels needed",13f,light)
        button(lab,"Capture proportionality point"){
            val sample=live.current;val external=diagnosticReference.text.toString().trim().toDoubleOrNull()
            val meter=diagnosticMeter.text.toString().trim()
            if(!pairConfirm.isChecked||!active||live.held!=null||!SensorDiagnostics.canCapture(sample,pairedReadings.map{it.phone})||
                external==null||!external.isFinite()||external<=0||external>100000||meter.length !in 1..60||
                canopySource.selectedItem.toString()=="Unknown / mixed"){
                msg("Use a specific source, independent meter identity, valid reference and fresh steady sensor event");return@button
            }
            if(diagnosticMeterName!=null&&diagnosticMeterName!=meter){msg("Meter changed; reset checks first");return@button}
            if(!prepareDiagnosticRun())return@button
            diagnosticMeterName=meter
            pairedReadings.add(SensorDiagnostics.ReferenceReading(SensorDiagnostics.Reading(sample!!.rawLux,sample.observedMs),external))
            diagnosticReference.setText("");renderDiagnostics()
        }
        button(lab,"Save sensor check report"){
            val run=diagnosticRun
            val repeat=SensorDiagnostics.repeatability(repeatReadings)
            val proportional=SensorDiagnostics.proportionality(pairedReadings)
            if(run==null||(repeat==null&&proportional==null)){msg("Complete at least one check before saving");return@button}
            val device=("${Build.MANUFACTURER} ${Build.MODEL} Android ${Build.VERSION.RELEASE} · ${sensor?.name?:"unknown"}").take(90)
            val note="Sensor check v1 · $device · ${run.first} · ${run.second}; "+
                (repeat?.let{"Repeat n=${it.count} CV=${"%.2f".format(it.cvPercent)}% raw lx: "+repeatReadings.joinToString(","){r->r.rawLux.toString()}+"; "}?:"")+
                (proportional?.let{"Paired fit n=${it.count} max in-sample residual=${"%.2f".format(it.maxResidualPercent)}% monotonic=${it.monotonic} meter=${diagnosticMeterName}; raw lx:PPFD "+pairedReadings.joinToString(","){p->"${p.phone.rawLux}:${p.ppfd}"}}?:"")
            if(note.length>1000){msg("Report too long for journal; shorten setup identity");return@button}
            save("note",ContentValues().apply{put("note",note)})
        }
        button(lab,"Reset sensor checks"){resetDiagnostics()}
        line(lab,"After changes to fixture/setup, app pause or calibration, start a new check. A sensor may not emit new data while a reading stays constant; cached events are not counted twice.",12f,muted)
    }
    private fun prepareDiagnosticRun():Boolean{
        val setup=diagnosticSetup.text.toString().trim()
        if(setup.length !in 1..60){msg("Enter a setup identifier (1–60 characters)");return false}
        val run=canopySource.selectedItem.toString() to setup
        if(diagnosticRun!=null&&diagnosticRun!=run){msg("Setup changed; reset sensor checks");return false}
        diagnosticRun=run;return true
    }
    private fun renderDiagnostics(){
        if(!::repeatStatus.isInitialized||!::proportionalStatus.isInitialized)return
        val r=SensorDiagnostics.repeatability(repeatReadings)
        repeatStatus.text="${repeatReadings.size}/8 readings"+(r?.let{" · mean ${"%.1f".format(it.mean)} raw lx · CV ${"%.2f".format(it.cvPercent)}% · range/mean ${"%.2f".format(it.rangePercent)}%"}?:" · need 3 independent positive readings")
        val p=SensorDiagnostics.proportionality(pairedReadings)
        proportionalStatus.text="${pairedReadings.size}/8 paired points"+(p?.let{" · phone span ${"%.2f".format(it.rawSpan)}× · reference span ${"%.2f".format(it.referenceSpan)}× · monotonic: ${if(it.monotonic)"yes" else "no"} · max in-sample residual ${"%.2f".format(it.maxResidualPercent)}%"}?:" · need 3 distinct levels and 2× span")
    }
    private fun resetDiagnostics(){
        repeatReadings.clear();pairedReadings.clear();diagnosticRun=null;diagnosticMeterName=null
        if(::repeatConfirm.isInitialized)repeatConfirm.isChecked=false
        if(::pairConfirm.isInitialized)pairConfirm.isChecked=false
        if(::diagnosticReference.isInitialized)diagnosticReference.setText("")
        renderDiagnostics()
    }
    private fun buildRawLab(content:LinearLayout){
        val lab=section(content,"Experimental Camera2 RAW lab")
        line(lab,"Requires a camera advertising RAW and manual sensor controls. For this research mode use a fixed diffuser over the selected camera and identify it below. No calibrated diffuser profile exists yet; paper thickness and tint change transmission. RAW capture records sampled digital numbers, not lux, PPFD or spectrum.",13f,muted)
        rawInfo=line(lab,"Check your phone's camera capabilities.",13f,light)
        rawCameras=choice(lab,"Camera",listOf("Probe cameras first"))
        button(lab,"Allow optional camera access"){if(cameraPermission())msg("Camera access already granted")}
        button(lab,"Check RAW camera support"){
            try{
                rawChoices=RawCameraLab.inspect(this)
                rawCameras.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,
                    rawChoices.map{it.label()}.ifEmpty{listOf("No cameras found")})
                rawInfo.text=rawChoices.joinToString("\n"){c->c.label()+" · "+if(c.supported)"Research mode available" else "Unavailable (capabilities, Bayer layout, metadata or frame size)"}.ifEmpty{"No cameras available"}
                if(rawChoices.isNotEmpty())rawCameras.setSelection(rawChoices.indexOfFirst{it.supported}.coerceAtLeast(0))
            }catch(_:Exception){rawChoices=emptyList();rawInfo.text="Camera capability query failed; camera permission or device support may be required"}
        }
        rawIso=input(lab,"Manual ISO (e.g. 100)",numeric=true)
        rawExposure=input(lab,"Exposure milliseconds (e.g. 10)",numeric=true)
        rawDiffuser=input(lab,"Diffuser / setup identifier (paper type, thickness)")
        rawConfirm=CheckBox(this).apply{text="Fixed diffuser installed; camera faces light at canopy height; same setup for paired readings";setTextColor(light);lab.addView(this)}
        rawStatus=line(lab,"No RAW sample captured",14f,light)
        button(lab,"Capture one RAW frame"){
            if(rawCapture!=null){msg("RAW capture in progress");return@button}
            val camera=rawChoices.getOrNull(rawCameras.selectedItemPosition)
            val diffuser=rawDiffuser.text.toString().trim()
            val source=canopySource.selectedItem.toString()
            val iso=rawIso.text.toString().trim().toIntOrNull()
            val ms=rawExposure.text.toString().trim().toDoubleOrNull()
            if(camera==null||!camera.supported){msg("Probe and choose a supported RAW camera");return@button}
            if(!rawConfirm.isChecked||diffuser.length !in 1..60||source=="Unknown / mixed"){
                msg("Choose a specific fixture source, identify the diffuser and confirm the setup");return@button
            }
            if(iso==null||iso !in camera.isoMin!!..camera.isoMax!!||ms==null||!ms.isFinite()||ms<=0||ms>1000){
                msg("Enter supported ISO and positive exposure up to 1000 ms");return@button
            }
            val ns=(ms*1_000_000).toLong()
            if(ns !in camera.nsMin!!..camera.nsMax!!){msg("Exposure outside device range");return@button}
            if(!cameraPermission())return@button
            rawSample=null;rawSetup=source to diffuser
            val generation=++rawSequence
            rawStatus.text="Capturing one RAW frame… no image stored"
            val capture=RawCameraLab.OneShot(this,camera,iso,ns){sample,message->
                if(generation==rawSequence&&!isFinishing&&!isDestroyed){
                    rawCapture=null;rawSample=sample
                    rawStatus.text=if(sample==null)message else message+"\nActual ISO ${sample.iso}, exposure ${sample.ns/1_000_000.0} ms (requested ${sample.requestedIso}, ${sample.requestedNs/1_000_000.0} ms)\n2×2 parity means: "+sample.summary.means.joinToString(" / "){"%.1f".format(it)}+" DN · CFA code ${sample.camera.cfa}\nSample fraction ≥ white: "+(sample.summary.atOrAboveWhiteFraction?.let{"%.2f%%".format(it*100)}?:"unknown")
                }
            }
            rawCapture=capture;capture.start()
        }
        rawCameras.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){
                val c=rawChoices.getOrNull(position)?:return
                if(rawCapture!=null||rawSample?.camera?.id?.let{it!=c.id}==true)clearRawLab()
                rawInfo.text=rawInfo.text.toString().substringBefore("\nSelected:")+"\nSelected: ${c.label()} · ISO ${c.isoMin}–${c.isoMax} · exposure ${c.nsMin}–${c.nsMax} ns · CFA ${c.cfa}"
            }
            override fun onNothingSelected(parent:AdapterView<*>?){}
        }
        line(lab,"Calibration collection (optional independent reference). Save multiple distinct observations at unchanged exposure, diffuser and fixture spectrum for later fitting. Never use another unverified phone estimate as ground truth.",13f,muted)
        rawRef=input(lab,"Independent PPFD at capture (optional)",numeric=true)
        rawRefMeter=input(lab,"Independent meter identity (if supplied)")
        button(lab,"Save numeric RAW sample"){
            val sample=rawSample;val setup=rawSetup
            if(sample==null||setup==null||!rawConfirm.isChecked||setup!=(canopySource.selectedItem.toString() to rawDiffuser.text.toString().trim())){
                msg("Capture a RAW sample under the same confirmed setup first");return@button
            }
            val text=rawRef.text.toString().trim();val external=text.toDoubleOrNull();val meter=rawRefMeter.text.toString().trim()
            if(text.isNotEmpty()&&(external==null||!external.isFinite()||external !in 0.0..100000.0||meter.length !in 1..60)){
                msg("Provide valid independent PPFD and meter identity, or leave reference blank");return@button
            }
            val note="RAW lab v1 | ${Build.MANUFACTURER.take(40)} ${Build.MODEL.take(40)} Android ${Build.VERSION.RELEASE} | camera ${sample.camera.id.take(40)} CFA ${sample.camera.cfa} | source ${setup.first} | diffuser ${setup.second} | actual ISO ${sample.iso} exposure ns ${sample.ns} | requested ISO ${sample.requestedIso} exposure ns ${sample.requestedNs} | parity DN "+sample.summary.means.joinToString(",")+" | n/parity ${sample.summary.samplesPerParity} | white ${sample.whiteLevel} black ${sample.blackLevels} fraction >=white ${sample.summary.atOrAboveWhiteFraction} | external PPFD ${external?:"not supplied"} meter ${if(external==null)"not supplied" else meter}"
            if(note.length>1000){msg("RAW note too long");return@button}
            try{
                store.save(profile,space,"note",ContentValues().apply{put("note",note)})
                refresh();clearRawLab();msg("RAW numeric observation saved; capture a new frame for the next row")
            }catch(_:Exception){msg("Could not save RAW observation")}
        }
        button(lab,"Clear RAW sample"){clearRawLab()}
        line(lab,"No spectral correction matrix, cosine curve, or calibrated photometric conversion is included. RAW frame statistics are sampled uncorrected Bayer parity values; physical channel alignment and accuracy still require device validation. No images or video saved.",12f,muted)
    }
    private fun clearRawLab(){
        rawSequence++;rawCapture?.cancel();rawCapture=null;rawSample=null;rawSetup=null
        if(::rawConfirm.isInitialized)rawConfirm.isChecked=false
        if(::rawStatus.isInitialized)rawStatus.text="No RAW sample captured"
    }
    private fun buildPlantLighting(content:LinearLayout){
        val schedule=section(content,"Cannabis photoperiod")
        line(schedule,"Photosynthesis uses light; photoperiod is the light/dark timing cue. A 12/12 cycle is common for photoperiod-sensitive flowering cultivars, not universal. Autoflowering cultivars differ.",13f,muted)
        planStatus=line(schedule,"No saved plan",19f,mint,true)
        line(schedule,"Planned lights ON · local time (24-hour)",13f,muted)
        planOn=input(schedule,"Lights on (HH:mm)")
        button(schedule,"Choose ON time"){chooseClockTime(planOn)}
        line(schedule,"Planned lights OFF · local time (24-hour)",13f,muted)
        planOff=input(schedule,"Lights off (HH:mm)")
        button(schedule,"Choose OFF time"){chooseClockTime(planOff)}
        draftDuration=line(schedule,"Enter ON time to adjust duration",14f,muted)
        durationSlider=SeekBar(this).apply{
            max=1438;progress=719;contentDescription="Planned light duration, one minute through 23 hours 59 minutes"
            schedule.addView(this,ViewGroup.LayoutParams(-1,-2))
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(bar:SeekBar?,progress:Int,fromUser:Boolean){
                    if(fromUser)MeterMath.parseTime(planOn.text.toString().trim())?.let{on->
                        PlantLight.withDuration(on,progress+1)?.let{plan->planOff.setText(PlantLight.formatTime(plan.off))}
                    }
                }
                override fun onStartTrackingTouch(bar:SeekBar?){}
                override fun onStopTrackingTouch(bar:SeekBar?){}
            })
        }
        val watcher=object:android.text.TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){updateDraftDuration()}
            override fun afterTextChanged(s:android.text.Editable?){}
        }
        planOn.addTextChangedListener(watcher);planOff.addTextChangedListener(watcher);updateDraftDuration()
        button(schedule,"Set 12h light / 12h dark"){
            val on=MeterMath.parseTime(planOn.text.toString().trim())
            if(on==null){msg("Enter lights-on time in HH:mm first");return@button}
            val plan=PlantLight.preset(on,12)!!
            planOff.setText(PlantLight.formatTime(plan.off))
            savePlantPlan(plan)
        }
        button(schedule,"Record planned schedule"){
            val on=MeterMath.parseTime(planOn.text.toString().trim())
            val off=MeterMath.parseTime(planOff.text.toString().trim())
            if(on==null||off==null||MeterMath.duration(on,off)==null){msg("Use distinct valid 24-hour times");return@button}
            savePlantPlan(PlantLight.Plan(on,off))
        }
        line(schedule,"Countdown follows the phone clock while open. It does not control lights, detect interruptions or confirm darkness. Local clock changes can affect timing.",12f,muted)
        observationStatus=line(schedule,"No manual light observation",14f,light)
        button(schedule,"Log lights observed ON"){save("observed_on",ContentValues().apply{put("note","Manually observed on")});loadObserved()}
        button(schedule,"Log lights observed OFF"){save("observed_off",ContentValues().apply{put("note","Manually observed off")});loadObserved()}
        buildFixtureControls(content)
        val spectrum=section(content,"Plant light spectrum")
        line(spectrum,"Blue · 400–500 nm",17f,Color.rgb(130,185,255),true)
        line(spectrum,"Contributes to photosynthesis and affects plant form and light responses.",13f,light)
        line(spectrum,"Green · 500–600 nm",17f,mint,true)
        line(spectrum,"Also contributes to photosynthesis; not wasted light.",13f,light)
        line(spectrum,"Red · 600–700 nm",17f,Color.rgb(255,143,143),true)
        line(spectrum,"Drives photosynthesis and participates in plant light signaling. Red alone is not a complete spectrum.",13f,light)
        line(spectrum,"Plant lighting depends on stage, cultivar, photon dose and spectrum. This guide describes light bands, not a guaranteed plant outcome.",12f,muted)
        stageSpinner=choice(spectrum,"Your grow stage",PlantLight.stages)
        fixtureSpinner=choice(spectrum,"Fixture type (your identification)",PlantLight.fixtures)
        sourceSpinner=choice(spectrum,"Source of optional reference data",PlantLight.sources)
        line(spectrum,"Optional reference PPFD at canopy level (µmol/m²/s). Enter an independent instrument reading only.",13f,muted)
        ppfdInput=input(spectrum,"External PPFD",numeric=true)
        line(spectrum,"Optional photon percentages within 400–700 nm — use compatible spectral data, all three bands, totaling 100%. Do not enter camera RGB or Kelvin.",13f,muted)
        blueInput=input(spectrum,"Blue photon %",numeric=true)
        greenInput=input(spectrum,"Green photon %",numeric=true)
        redInput=input(spectrum,"Red photon %",numeric=true)
        button(spectrum,"Save lighting reference"){
            val texts=listOf(ppfdInput,blueInput,greenInput,redInput).map{it.text.toString().trim()}
            if(texts.any{it.isNotEmpty()&&it.toDoubleOrNull()==null}){msg("Use valid numbers or leave fields blank");return@button}
            val values=texts.map{it.toDoubleOrNull()}
            val ref=PlantLight.Reference(stageSpinner.selectedItem.toString(),fixtureSpinner.selectedItem.toString(),
                sourceSpinner.selectedItem.toString(),values[0],values[1],values[2],values[3])
            if(!ref.valid()){
                msg("PPFD needs an independent instrument. Bands need a reference source, valid percentages and a 100% total.");return@button
            }
            try{
                store.save(profile,space,"note",ContentValues().apply{put("note",ref.encode())})
                plantReference=ref;clearCanopyReference();renderReference();refresh();msg("Lighting reference saved")
            }catch(_:Exception){msg("Could not save lighting reference")}
        }
        referenceStatus=line(spectrum,"No lighting reference saved",14f,light)
        dliStatus=line(spectrum,"Projected DLI —",17f,mint,true)
        line(spectrum,"Projected daily light integral assumes the external PPFD stays constant for the saved light interval. Not a measured daily dose. If fixture settings change, supply a new independent PPFD reading; dimmer settings are not PPFD. A phone's lux and camera RGB cannot establish spectral photon percentages or PPFD.",12f,muted)
    }
    private fun chooseClockTime(field:EditText){
        val now=java.time.LocalTime.now()
        val existing=MeterMath.parseTime(field.text.toString().trim())?:now.hour*60+now.minute
        android.app.TimePickerDialog(this,{_,hour,minute->field.setText(PlantLight.formatTime(hour*60+minute))},existing/60,existing%60,true).apply{
            setTitle(if(field===planOn)"Planned ON time" else "Planned OFF time")
            show()
        }
    }
    private fun updateDraftDuration(){
        val on=MeterMath.parseTime(planOn.text.toString().trim())
        val off=MeterMath.parseTime(planOff.text.toString().trim())
        durationSlider.isEnabled=on!=null
        val duration=if(on!=null&&off!=null)MeterMath.duration(on,off)else null
        draftDuration.text=when{
            on==null->"Enter ON time to adjust duration"
            duration==null->"Adjust slider or choose a valid OFF time"
            else->"Draft: ${MeterMath.formatMinutes(duration)} light / ${MeterMath.formatMinutes(1440-duration)} dark"
        }
        if(duration!=null)durationSlider.progress=duration-1
    }
    private fun buildFixtureControls(content:LinearLayout){
        val controls=section(content,"Adjust fixture settings")
        line(controls,"Plan independent fixture channel settings from 0–100%. Enable only the channels your fixture supports. These percentages are dimmer settings, not measured photons. This build has no connected hardware.",13f,muted)
        presetSpinner=choice(controls,"Saved settings preset for this space",FixtureControls.presets)
        val colors=listOf(mint,Color.rgb(255,143,143),Color.rgb(130,185,255),light,mint,Color.rgb(238,138,183))
        FixtureControls.channelNames.forEachIndexed{index,name->
            val check=CheckBox(this).apply{text=name;setTextColor(colors[index]);isChecked=false}
            controls.addView(check);channelEnabled.add(check)
            val label=line(controls,"Not set",14f,muted,true);channelValues.add(label)
            val slider=SeekBar(this).apply{
                max=100;progress=0;isEnabled=false;contentDescription="$name planned percent"
                progressTintList=android.content.res.ColorStateList.valueOf(colors[index])
                thumbTintList=android.content.res.ColorStateList.valueOf(colors[index])
                controls.addView(this,ViewGroup.LayoutParams(-1,-2))
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(bar:SeekBar?,progress:Int,fromUser:Boolean){
                        label.text=if(check.isChecked)"$progress%" else "Not set"
                    }
                    override fun onStartTrackingTouch(bar:SeekBar?){}
                    override fun onStopTrackingTouch(bar:SeekBar?){}
                })
            }
            channelSliders.add(slider)
            check.setOnCheckedChangeListener{_,checked->
                slider.isEnabled=checked;label.text=if(checked)"${slider.progress}%" else "Not set"
            }
        }
        line(controls,"Save to keep your settings. Changing presets or spaces loads the last saved values and discards unsaved edits.",12f,muted)
        button(controls,"Save fixture settings"){
            val settings=draftFixtureSettings()
            try{
                store.save(profile,space,"note",ContentValues().apply{put("note",settings.encode())})
                fixturePlanStatus.text="Saved ${settings.preset} settings: "+settings.description()
                clearCanopyReference();refresh();msg("Fixture settings saved locally")
            }catch(_:Exception){msg("Could not save fixture settings")}
        }
        fixturePlanStatus=line(controls,"No saved fixture settings",13f,light)
        line(controls,"Controller test · simulator only",16f,mint,true)
        simulatorStatus=line(controls,"No simulated command sent. Real fixture disconnected.",13f,muted)
        button(controls,"Apply to simulator"){
            val result=fixtureSimulator.apply(draftFixtureSettings())
            simulatorStatus.text=result.message+(if(result.accepted)"\n"+result.applied!!.description() else "")
        }
        button(controls,"Reset simulator"){
            fixtureSimulator.reset();simulatorStatus.text="Simulator reset. Real fixture disconnected."
        }
        presetSpinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){loadFixtureSettings()}
            override fun onNothingSelected(parent:AdapterView<*>?){}
        }
        line(controls,"To change a real light, a supported controller and verified protocol are required. Simulator commands never leave this phone.",12f,muted)
    }
    private fun draftFixtureSettings()=FixtureControls.Settings(presetSpinner.selectedItem.toString(),
        channelSliders.mapIndexed{index,slider->if(channelEnabled[index].isChecked)slider.progress else null})
    private fun loadFixtureSettings(){
        if(!::simulatorStatus.isInitialized)return
        val preset=presetSpinner.selectedItem?.toString()?:return
        fixtureSimulator.reset();simulatorStatus.text="No simulated command sent. Real fixture disconnected."
        val saved=try{store.latestFixtureSettings(profile,space,preset)}catch(_:Exception){msg("Could not load fixture settings");null}
        channelSliders.forEachIndexed{index,slider->
            val value=saved?.channels?.get(index)
            slider.progress=value?:0;channelEnabled[index].isChecked=value!=null
            slider.isEnabled=value!=null;channelValues[index].text=value?.let{"$it%"}?:"Not set"
        }
        fixturePlanStatus.text=saved?.let{"Saved ${it.preset} settings: "+it.description()}?:"No saved $preset settings"
    }
    private fun savePlantPlan(plan:PlantLight.Plan){
        try{
            store.save(profile,space,"schedule",ContentValues().apply{
                put("on_minute",plan.on);put("off_minute",plan.off);put("light_minutes",plan.lightMinutes)
                put("note","Planned only: ${MeterMath.formatMinutes(plan.lightMinutes)} light / ${MeterMath.formatMinutes(1440-plan.lightMinutes)} dark")
            })
            currentPlan=plan
            planOn.setText(PlantLight.formatTime(plan.on));planOff.setText(PlantLight.formatTime(plan.off))
            renderPlanClock();renderReference();refresh();msg("Saved on device")
        }catch(_:Exception){msg("Could not save light plan")}
    }
    private fun renderPlanClock(){
        if(!::planStatus.isInitialized)return
        val p=currentPlan
        if(p==null){planStatus.text="No saved light plan";return}
        val now=java.time.LocalTime.now()
        val phase=p.phase(now.hour*60+now.minute)
        planStatus.text="${MeterMath.formatMinutes(p.lightMinutes)} light / ${MeterMath.formatMinutes(1440-p.lightMinutes)} dark\n"+
            "Planned ${if(phase.light)"LIGHT" else "DARK"} · next ${if(phase.light)"OFF" else "ON"} ${PlantLight.formatTime(phase.nextMinute)}\n"+
            "About ${MeterMath.formatMinutes(phase.minutesToTransition)} until transition"
    }
    private fun loadObserved(){
        observationStatus.text=try{store.latestObserved(profile,space)?.let{(kind,ms)->
            "Last manually observed ${if(kind=="observed_on")"ON" else "OFF"} · "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date(ms))
        }?:"No manual light observation"}catch(_:Exception){"Could not read manual observations"}
    }
    private fun renderReference(){
        if(!::referenceStatus.isInitialized)return
        referenceStatus.text=plantReference?.description()?:"No lighting reference saved"
        val dli=currentPlan?.let{PlantLight.projectedDli(plantReference?.ppfd,it.lightMinutes)}
        dliStatus.text=if(dli==null)"Projected DLI — · needs external PPFD + saved plan"
            else "Projected DLI: ${"%.2f".format(dli)} mol/m²/day"
    }
    private fun loadPlantLighting(){
        currentPlan=null;plantReference=null
        try{currentPlan=store.latestPlan(profile,space);plantReference=store.latestPlantReference(profile,space)}
        catch(_:Exception){msg("Could not load saved plant lighting")}
        planOn.setText(currentPlan?.let{PlantLight.formatTime(it.on)}?:"")
        planOff.setText(currentPlan?.let{PlantLight.formatTime(it.off)}?:"")
        val r=plantReference
        stageSpinner.setSelection(PlantLight.stages.indexOf(r?.stage ?: "").coerceAtLeast(0))
        fixtureSpinner.setSelection(PlantLight.fixtures.indexOf(r?.fixture ?: "").coerceAtLeast(0))
        sourceSpinner.setSelection(PlantLight.sources.indexOf(r?.source ?: "").coerceAtLeast(0))
        ppfdInput.setText(r?.ppfd?.toString()?:"");blueInput.setText(r?.blue?.toString()?: "")
        greenInput.setText(r?.green?.toString()?: "");redInput.setText(r?.red?.toString()?: "")
        renderPlanClock();loadObserved();renderReference();loadFixtureSettings()
    }
    private fun applyAwake(){
        if(active&&keepAwake)window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    private fun startSensor(){
        if(active)return
        active=sensor?.let{manager.registerListener(this,it,SensorManager.SENSOR_DELAY_NORMAL)}?:false
        if(active)live.start() else live.stop()
        applyAwake();renderReading()
    }
    private fun stopSensor(){
        finishLeak();checkedSample=null;rejectedSample=null;manager.unregisterListener(this);active=false;live.stop();applyAwake();renderReading()
    }
    private fun restartAfterCalibration(){
        resetStats();val wasActive=active;stopSensor();if(wasActive&&!userPaused)startSensor()
    }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
    override fun onSensorChanged(event:SensorEvent){
        if(!active||event.sensor.type!=Sensor.TYPE_LIGHT)return
        val sample=live.ingest(event.values.firstOrNull()?.toDouble(),event.sensor.maximumRange.toDouble(),factor,System.currentTimeMillis())
        leak?.let{
            val raw=if(live.issue==LiveMeter.Issue.RANGE_LIMIT)event.sensor.maximumRange.toDouble() else sample?.rawLux
            it.observe(raw,System.currentTimeMillis(),live.issue==LiveMeter.Issue.RANGE_LIMIT)
            reportLeak()
        }
        if(sample!=null){
            val lux=sample.lux
            count++;mean+=(lux-mean)/count;minimum=minOf(minimum,lux);maximum=maxOf(maximum,lux)
        }
        renderReading()
    }
    private fun resetStats(){count=0;mean=0.0;minimum=Double.POSITIVE_INFINITY;maximum=0.0}
    private fun currentValues():ContentValues?{
        val sample=live.selected()?:return null
        return ContentValues().apply{
            put("raw_lux",sample.rawLux);put("lux",sample.lux);put("factor",sample.factor);put("sensor",sensor?.name?:"unknown")
            put("created_ms",sample.observedMs)
            put("note",(if(live.held!=null)"Held" else "Live")+" · "+confidence.text.toString())
        }
    }
    private fun displayValue(lux:Double):String{
        val value=if(footCandles)LiveMeter.footCandles(lux)!! else lux
        val scale=if(footCandles)factor/10.763910416709722 else factor
        return LiveMeter.display(value,sensor?.resolution?.toDouble()?:0.0,scale,if(footCandles)"fc" else "lx")
    }
    private fun renderReading(){
        if(!::reading.isInitialized)return
        val sample=live.selected()
        val verdict=Transparency.verdict(sensor!=null,active,live.issue,sample,live.held!=null,checkedSample,referenceSet,rejectedSample)
        confidence.text=verdict.reason
        confidence.setTextColor(when(verdict.level){
            Transparency.Level.UNAVAILABLE -> muted
            Transparency.Level.UNRELIABLE -> Color.rgb(255,145,130)
            Transparency.Level.ESTIMATED -> Color.rgb(255,209,112)
            Transparency.Level.CHECKED -> mint
        })
        reading.text=sample?.let{displayValue(it.lux)}?:if(footCandles)"— fc" else "— lx"
        status.text=when {
            sensor==null->"No ambient light sensor available"
            userPaused->"Paused · no live measurement"
            !active->"Sensor inactive"
            live.held!=null->"HELD · recorded at "+java.text.DateFormat.getTimeInstance().format(java.util.Date(sample!!.observedMs))+
                (if(sample.nearLimit)" · near reported limit" else "")+(if(sample.variable)" · variable at capture" else "")
            live.issue==LiveMeter.Issue.RANGE_LIMIT->"Sensor at reported range limit · cannot save"
            live.issue==LiveMeter.Issue.INVALID->"Invalid sensor event · cannot save"
            sample==null->"Waiting for valid reading"
            sample.nearLimit->"Near reported sensor range limit · interpret cautiously"
            sample.variable->"Variable recent readings · hold phone steady"
            sample.rawLux==0.0->"Sensor reports zero · not proof of darkness"
            else->"Live estimate · last sensor event"
        }
        val s=sensor
        sensorInfo.text=if(s==null)"No sensor detected. Manual notes and external Kelvin records remain available."
            else "${s.name} · ${s.vendor}\nReported limit: ${if(s.maximumRange.isFinite()&&s.maximumRange>0)"${s.maximumRange} lx" else "unknown"} · resolution: ${if(s.resolution.isFinite()&&s.resolution>0)"${s.resolution} lx" else "unknown"}"
        if(s!=null&&sample!=null)sensorInfo.append("\nRaw sensor: "+LiveMeter.display(sample.rawLux,s.resolution.toDouble(),1.0,"lx"))
        stats.text=if(count>0)"Min ${displayValue(minimum)} · Avg ${displayValue(mean)} · Max ${displayValue(maximum)}" else "Min —   Avg —   Max —"
        calibration.text=if(referenceSet)"Reference-adjusted ×${"%.3f".format(factor)} · not accuracy certified" else "Uncalibrated phone estimate · calibration optional"
        if(referenceSet) calibration.append(" · "+adjustmentInfo)
        holdButton.text=if(live.held!=null)"Release held reading" else "Hold reading"
        holdButton.isEnabled=active&&(live.current!=null||live.held!=null)
        pauseButton.text=if(userPaused)"Resume meter" else "Pause meter"
        pauseButton.isEnabled=sensor!=null
        renderCanopyEstimate()
    }
    private lateinit var confidence:TextView
    private var checkedSample:LiveMeter.Sample?=null
    private var rejectedSample:LiveMeter.Sample?=null
    private var adjustmentInfo=""
    private fun adjustmentKey()=Transparency.scope("${Build.MANUFACTURER}/${Build.MODEL}/${sensor?.vendor}/${sensor?.name}",profile,space)
    private fun loadAdjustment(migrate:Boolean){
        val p=getSharedPreferences("local",MODE_PRIVATE)
        val k=adjustmentKey()
        if(migrate && !p.getBoolean("adjusted_v2",false)){
            val old=p.getLong("factor",1.0.toBits())
            p.edit().putBoolean("adjusted_v2",true).putLong(k,old)
                .putBoolean(k+"#set",p.getBoolean("referenceSet",false)||old!=1.0.toBits()).apply()
        }
        factor=Double.fromBits(p.getLong(k,1.0.toBits())).takeIf{it in 0.1..10.0}?:1.0
        referenceSet=p.getBoolean(k+"#set",false)
        adjustmentInfo=p.getString(k+"#info",null)?:"Legacy adjustment · date unknown"
        checkedSample=null;rejectedSample=null
    }
    private fun saveAdjustment(target:Double?){
        val k=adjustmentKey()
        adjustmentInfo=if(target==null)"" else "${java.text.DateFormat.getDateTimeInstance().format(java.util.Date())} · $target lx reference"
        getSharedPreferences("local",MODE_PRIVATE).edit().putLong(k,factor.toBits())
            .putBoolean(k+"#set",referenceSet).putString(k+"#info",adjustmentInfo).apply()
        checkedSample=null;rejectedSample=null
    }
    private fun gridKey():String = "grid_watermark:"+profile.length+":"+profile+":"+space
    private fun loadGrid(){
        val watermark=getSharedPreferences("local",MODE_PRIVATE).getLong(gridKey(),0)
        map.fill(null)
        try{store.gridPoints(profile,space,factor,watermark).forEach{(index,lux)->map[index]=lux}}
        catch(_:Exception){msg("Could not restore saved map")}
    }
    private fun clearGrid(){
        try{
            val watermark=store.lastRecordId()
            getSharedPreferences("local",MODE_PRIVATE).edit().putLong(gridKey(),watermark).apply()
            map.fill(null);renderGrid()
        }catch(_:Exception){msg("Could not clear map")}
    }
    private fun renderGrid(){
        val observed=map.filterNotNull();val low=observed.minOrNull();val high=observed.maxOrNull()
        val coverage=CanopyMath.coverage(observed)
        if(::coverageStatus.isInitialized)coverageStatus.text=coverage?.let{c->
            "${c.count}/9 points · "+(if(c.count<9)"Partial map" else "Complete map")+"\n"+
            "Min ${"%.0f".format(c.low)} · Avg ${"%.0f".format(c.mean)} · Max ${"%.0f".format(c.high)} lx\n"+
            "Min/average uniformity: "+(c.minOverMean?.let{"%.1f%%".format(it)}?:"unavailable (zero mean)")
        }?:"No canopy points captured"
        mapButtons.forEachIndexed{i,b->
            val value=map[i]
            b.text=if(value==null)"P${i+1}\n—" else "P${i+1}\n${"%.0f".format(value)} lx"
            val f=if(value!=null&&low!=null&&high!=null&&high>low)((value-low)/(high-low)).coerceIn(0.0,1.0)else 0.5
            val dim=value!=null && coverage!=null && Transparency.low(value,coverage.mean)
            if(dim)b.append(" · LOW")
            b.background=rounded(if(dim) Color.rgb(130,56,28) else if(value==null)bg else if(high==low)panel else
                Color.rgb((125-87*f).toInt(),(82+47*f).toInt(),(33+41*f).toInt()),8)
            b.contentDescription=if(value==null)"Grid point ${i+1}, no reading" else "Grid point ${i+1}, ${"%.1f".format(value)} lux"
            if(dim)b.contentDescription=b.contentDescription.toString()+", below 80 percent of mean"
        }
    }
    private lateinit var trend:TextView
    private var trendReport=""
    private lateinit var before:Spinner
    private lateinit var after:Spinner
    private lateinit var comparison:TextView
    private lateinit var mapName:EditText
    private var snapshots=listOf<Pair<Long,Transparency.Snapshot>>()
    private fun stamp(ms:Long)=java.text.DateFormat.getDateTimeInstance().format(java.util.Date(ms))
    private fun buildComparison(grid:LinearLayout){
        line(grid,"LOW = below 80% of this map’s average. Save a complete map for each light, clearing points between setups. Keep point positions, height and sensor the same. Lux comparisons depend on spectrum.",13f,muted)
        mapName=input(grid,"Light or setup name")
        button(grid,"Save 9-point snapshot"){
            val label=mapName.text.toString().trim()
            val snap=Transparency.Snapshot(label,factor,map.filterNotNull())
            if(Transparency.decode(snap.encode())!=snap)return@button msg("Fill all 9 points and enter 1–40 characters without |")
            try{
                store.save(profile,space,"note",ContentValues().apply{put("note",snap.encode())})
                mapName.setText("");clearGrid();refresh();msg("Saved map. Capture the next setup.")
            }catch(_:Exception){msg("Could not save snapshot")}
        }
        before=choice(grid,"A · baseline",listOf("No maps"))
        after=choice(grid,"B · comparison",listOf("No maps"))
        comparison=line(grid,"Save two maps in this profile.")
        val listener=object:AdapterView.OnItemSelectedListener{
            override fun onItemSelected(p:AdapterView<*>?,v:View?,i:Int,id:Long){showComparison()}
            override fun onNothingSelected(p:AdapterView<*>?){comparison.text=""}
        }
        before.onItemSelectedListener=listener
        after.onItemSelectedListener=listener
        button(grid,"Save comparison report for CSV"){
            val report=showComparison()?:return@button msg("Select two different maps with matching calibration")
            save("note",ContentValues().apply{put("note",report)})
        }
    }
    private fun showComparison():String?{
        val a=snapshots.getOrNull(before.selectedItemPosition)
        val b=snapshots.getOrNull(after.selectedItemPosition)
        if(a==null||b==null||before.selectedItemPosition==after.selectedItemPosition){
            comparison.text="Select two different saved maps in this profile."
            return null
        }
        val text="A: ${stamp(a.first)} · B: ${stamp(b.first)}\n"+Transparency.compare(a.second,b.second)
        comparison.text=text
        return text.takeIf{a.second.factor==b.second.factor && it.length<=1000}
    }
    private fun reloadReports(){
        trendReport=""
        snapshots=emptyList()
        try{
            snapshots=store.savedMaps(profile,space)
            val labels=snapshots.mapIndexed{i,item->"${i+1}. ${item.second.label} · ${stamp(item.first)}"}.ifEmpty{listOf("No maps")}
            for(spinner in listOf(before,after))spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,labels)
            before.setSelection(if(snapshots.size>1)1 else 0)
            after.setSelection(0)
            showComparison()
            val rows=store.recentLux(profile,space,factor,sensor?.name?:"unknown")
            trend.text="Save two lux readings on this sensor with the same adjustment to see a trend."
            if(rows.size>=2){
                val first=rows.first();val last=rows.last()
                trendReport="Last ${rows.size} saved readings · first to last · ×$factor\n"+
                    "${stamp(first.first)} → ${stamp(last.first)}\n"+
                    rows.joinToString(" → "){"%.5g".format(java.util.Locale.US,it.second)}+
                    " lx\nChange "+Transparency.delta(first.second,last.second)
                trend.text=trendReport
            }
        }catch(_:Exception){trend.text="History unavailable";comparison.text="Comparison unavailable"}
    }
    private fun refresh(){
        if(!::history.isInitialized)return
        reloadReports()
        history.text=try{store.latest(profile,space).joinToString("\n\n").ifEmpty{"No records for $profile · $space"}}catch(_:Exception){"Could not read history"}
    }
    @Deprecated("Uses system camera and document intents for this dependency-free prototype")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==101){
            val destination=captureProfile;captureProfile=null
            if(resultCode!=RESULT_OK||destination==null)return
            @Suppress("DEPRECATION") val image=data?.extras?.get("data") as? Bitmap
            if(image==null||image.width<4||image.height<4){msg("Camera returned no usable thumbnail");return}
            val rgb=sample(image)
            if(destination==(profile to space)){
                colorSwatch.setBackgroundColor(Color.rgb(rgb[0],rgb[1],rgb[2]))
                colorStatus.text="Camera sample · R ${rgb[0]}   G ${rgb[1]}   B ${rgb[2]}\nNo spectral or Kelvin estimate"
            }
            save("camera_rgb",ContentValues().apply{
                put("red",rgb[0]);put("green",rgb[1]);put("blue",rgb[2]);put("note","Processed camera thumbnail; relative RGB")
            },destination)
        }else if(requestCode in 102..105){
            val destination=exportProfile
            if(requestCode==102)exportProfile=null
            if(resultCode!=RESULT_OK)return
            val uri=data?.data?:return
            if(requestCode==102&&destination==null)return
            runFileTask(uri,requestCode,destination)
        }
    }
    private fun runFileTask(uri:Uri,requestCode:Int,destination:Pair<String,String>?){
        if(fileBusy){msg("A file operation is in progress");return}
        fileBusy=true
        msg("Working on selected file…")
        val context=applicationContext
        Thread {
            val result=try{
                RecordStore(context).use { records ->
                    if(requestCode==105){
                        val input=context.contentResolver.openInputStream(uri)?:error("No input stream")
                        val merged=input.bufferedReader(Charsets.UTF_8).use{records.restore(it)}
                        "Restored ${merged.imported} records; ${merged.skipped} matching records skipped"
                    }else{
                        val output=context.contentResolver.openOutputStream(uri,"wt")?:error("No output stream")
                        output.bufferedWriter(Charsets.UTF_8).use{writer->
                            when(requestCode){
                                102->records.export(destination!!.first,destination.second,writer)
                                103->records.exportAll(writer)
                                104->records.backup(writer)
                            }
                        }
                        if(requestCode==104)"Record backup saved" else "CSV exported"
                    }
                }
            }catch(_:Exception){
                if(requestCode==105)"Restore failed. Check saved history before retrying." else "Export failed. The selected file may be incomplete."
            }
            runOnUiThread {
                fileBusy=false
                if(!isDestroyed&&!isFinishing){refresh();loadGrid();renderGrid();if(requestCode==105){loadPlantLighting();loadCanopyTarget();clearCanopyReference()};msg(result)}
                else Toast.makeText(context,result,Toast.LENGTH_LONG).show()
            }
        }.start()
    }
    private fun sample(image:Bitmap):IntArray{
        var r=0L;var g=0L;var b=0L;var n=0L
        val step=maxOf(1,minOf(image.width,image.height)/64)
        for(y in image.height/4 until image.height*3/4 step step){
            for(x in image.width/4 until image.width*3/4 step step){
                val pixel=image.getPixel(x,y);r+=Color.red(pixel);g+=Color.green(pixel);b+=Color.blue(pixel);n++
            }
        }
        return intArrayOf((r/n).toInt(),(g/n).toInt(),(b/n).toInt())
    }
}
