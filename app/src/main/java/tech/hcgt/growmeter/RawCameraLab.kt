package tech.hcgt.growmeter

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import java.util.concurrent.atomic.AtomicBoolean

/** Explicit, foreground-only experimental RAW capture. No photos are written or networked. */
object RawCameraLab {
    data class CameraInfo(val id:String,val facing:String,val raw:Boolean,val manual:Boolean,val sizes:List<Size>,
                          val isoMin:Int?,val isoMax:Int?,val nsMin:Long?,val nsMax:Long?,val cfa:Int?,val white:Int?) {
        val size:Size? get()=sizes.filter{it.width.toLong()*it.height<=24_000_000L}.minByOrNull{it.width.toLong()*it.height}
        val supported:Boolean get()=raw&&manual&&size!=null&&isoMin!=null&&isoMax!=null&&nsMin!=null&&nsMax!=null&&cfa!=null&&cfa in 0..3
        fun label()="$facing camera $id · RAW ${if(raw)"yes" else "no"} · manual ${if(manual)"yes" else "no"}"
    }
    data class Sample(val camera:CameraInfo,val summary:RawFrameMath.Summary,val iso:Int,val ns:Long,
                      val requestedIso:Int,val requestedNs:Long,val frameTimestamp:Long,val whiteLevel:Int?,
                      val blackLevels:List<Float>?)
    fun inspect(context:Context):List<CameraInfo>{
        val manager=context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        return manager.cameraIdList.map{ id->
            val c=manager.getCameraCharacteristics(id)
            val caps=c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toList()?:emptyList()
            val facing=when(c.get(CameraCharacteristics.LENS_FACING)){
                CameraCharacteristics.LENS_FACING_FRONT->"Front";CameraCharacteristics.LENS_FACING_BACK->"Back";else->"External/other"
            }
            val sizes=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)?.getOutputSizes(ImageFormat.RAW_SENSOR)?.toList()?:emptyList()
            val range=c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            val exposure=c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
            CameraInfo(id,facing,CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW in caps,
                CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR in caps,sizes,range?.lower,range?.upper,
                exposure?.lower,exposure?.upper,c.get(CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT),
                c.get(CameraCharacteristics.SENSOR_INFO_WHITE_LEVEL))
        }
    }

    class OneShot(private val context:Context,private val info:CameraInfo,private val iso:Int,private val exposure:Long,
                  private val finished:(Sample?,String)->Unit) {
        private val thread=HandlerThread("growmeter-raw")
        private lateinit var worker:Handler
        private val done=AtomicBoolean(false)
        private var device:CameraDevice?=null
        private var session:CameraCaptureSession?=null
        private var reader:ImageReader?=null
        private var image:Image?=null
        private var result:TotalCaptureResult?=null
        fun start(){
            if(!info.supported||iso !in (info.isoMin?:0)..(info.isoMax?:0)||
                exposure !in (info.nsMin?:0)..(info.nsMax?:0)||exposure>1_000_000_000L||
                context.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
                finished(null,"RAW capture unavailable, permission missing or settings out of range");return
            }
            thread.start();worker=Handler(thread.looper)
            worker.post{
                try{
                    val size=info.size!!
                    reader=ImageReader.newInstance(size.width,size.height,ImageFormat.RAW_SENSOR,2)
                    reader!!.setOnImageAvailableListener({r->
                        try{
                            val next=r.acquireNextImage()
                            if(done.get()){next?.close();return@setOnImageAvailableListener}
                            image?.close();image=next;finishIfReady()
                        }catch(_:Exception){complete(null,"Could not read RAW frame")}
                    },worker)
                    val manager=context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                    manager.openCamera(info.id,object:CameraDevice.StateCallback(){
                        override fun onOpened(camera:CameraDevice){
                            if(done.get()){camera.close();return}
                            val posted=worker.post cameraReady@{
                            if(done.get()){camera.close();return@cameraReady}
                            device=camera
                            try{
                                val surface=reader!!.surface
                                camera.createCaptureSession(listOf(surface),object:CameraCaptureSession.StateCallback(){
                                    override fun onConfigured(s:CameraCaptureSession){
                                        if(done.get()){s.close();return}
                                        session=s
                                        try{
                                            val request=camera.createCaptureRequest(CameraDevice.TEMPLATE_MANUAL).apply{
                                                addTarget(surface)
                                                set(CaptureRequest.CONTROL_MODE,CameraMetadata.CONTROL_MODE_OFF)
                                                set(CaptureRequest.CONTROL_AE_MODE,CameraMetadata.CONTROL_AE_MODE_OFF)
                                                set(CaptureRequest.CONTROL_AWB_MODE,CameraMetadata.CONTROL_AWB_MODE_OFF)
                                                set(CaptureRequest.CONTROL_AF_MODE,CameraMetadata.CONTROL_AF_MODE_OFF)
                                                set(CaptureRequest.FLASH_MODE,CameraMetadata.FLASH_MODE_OFF)
                                                set(CaptureRequest.SENSOR_SENSITIVITY,iso)
                                                set(CaptureRequest.SENSOR_EXPOSURE_TIME,exposure)
                                            }.build()
                                            s.capture(request,object:CameraCaptureSession.CaptureCallback(){
                                                override fun onCaptureCompleted(s:CameraCaptureSession,r:CaptureRequest,t:TotalCaptureResult){
                                                    if(done.get())return
                                                    result=t;finishIfReady()
                                                }
                                                override fun onCaptureFailed(s:CameraCaptureSession,r:CaptureRequest,f:CaptureFailure){
                                                    complete(null,"Camera reported RAW capture failure")
                                                }
                                            },worker)
                                        }catch(_:Exception){complete(null,"Camera rejected manual RAW request")}
                                    }
                                    override fun onConfigureFailed(s:CameraCaptureSession){s.close();complete(null,"RAW session configuration failed")}
                                },worker)
                            }catch(_:Exception){complete(null,"Could not open RAW session")}
                            }
                            if(!posted)camera.close()
                        }
                        override fun onDisconnected(camera:CameraDevice){camera.close();worker.post{complete(null,"Camera disconnected")}}
                        override fun onError(camera:CameraDevice,error:Int){camera.close();worker.post{complete(null,"Camera error $error")}}
                    },Handler(context.mainLooper))
                }catch(_:Exception){complete(null,"Unable to open RAW camera")}
            }
            worker.postDelayed({complete(null,"RAW capture timed out")},12_000)
        }
        private fun finishIfReady(){
            val img=image?:return;val meta=result?:return
            val timestamp=meta.get(CaptureResult.SENSOR_TIMESTAMP)
            val actualIso=meta.get(CaptureResult.SENSOR_SENSITIVITY)
            val actualExposure=meta.get(CaptureResult.SENSOR_EXPOSURE_TIME)
            if(timestamp==null||timestamp!=img.timestamp||actualIso==null||actualExposure==null||
                meta.get(CaptureResult.CONTROL_AE_MODE)!=CameraMetadata.CONTROL_AE_MODE_OFF||
                meta.get(CaptureResult.CONTROL_AWB_MODE)!=CameraMetadata.CONTROL_AWB_MODE_OFF){
                complete(null,"RAW frame and manual metadata could not be matched");return
            }
            val plane=img.planes.firstOrNull()
            val white=meta.get(CaptureResult.SENSOR_DYNAMIC_WHITE_LEVEL)?:info.white
            val black=meta.get(CaptureResult.SENSOR_DYNAMIC_BLACK_LEVEL)?.toList()
            val summary=plane?.let{RawFrameMath.summarize(it.buffer,img.width,img.height,it.rowStride,it.pixelStride,white)}
            if(summary==null){complete(null,"Unsupported RAW buffer layout");return}
            complete(Sample(info,summary,actualIso,actualExposure,iso,exposure,timestamp,white,black),
                "RAW data captured; values are uncalibrated digital numbers")
        }
        fun cancel(){if(::worker.isInitialized)worker.post{complete(null,"RAW capture canceled")}}
        private fun complete(sample:Sample?,message:String){
            if(!done.compareAndSet(false,true))return
            try{image?.close()}catch(_:Exception){}
            try{session?.close()}catch(_:Exception){}
            try{device?.close()}catch(_:Exception){}
            try{reader?.close()}catch(_:Exception){}
            if(::worker.isInitialized)worker.removeCallbacksAndMessages(null)
            thread.quitSafely()
            Handler(context.mainLooper).post{finished(sample,message)}
        }
    }
}
