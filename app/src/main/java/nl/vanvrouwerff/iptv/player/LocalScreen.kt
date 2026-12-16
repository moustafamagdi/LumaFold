package nl.vanvrouwerff.iptv.player

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import org.tensorflow.lite.Interpreter

// One in-flight sample. Never store or transmit video frames.
class LocalScreen(private val context:Context) {
    private val worker=Executors.newSingleThreadExecutor()
    private val main=Handler(Looper.getMainLooper())
    private var model:Interpreter?=null
    private val bitmap=Bitmap.createBitmap(224,224,Bitmap.Config.ARGB_8888)
    private val pixels=IntArray(224*224)
    private val input=ByteBuffer.allocateDirect(pixels.size*12).order(ByteOrder.nativeOrder())
    private var busy=false
    private var closed=false
    private var failed=false

    fun sample(view:SurfaceView?, receive:(FrameScores?)->Unit) {
        if(closed || busy || failed)return
        if(view==null || !view.holder.surface.isValid){receive(null);return}
        busy=true
        try {
            val ratio=view.width.toFloat()/view.height.coerceAtLeast(1)
            PixelCopy.request(view,bitmap,{ status ->
                if(closed)return@request
                if(status!=PixelCopy.SUCCESS){busy=false;receive(null);return@request}
                worker.execute {
                    val result=runCatching { predict(ratio) }.getOrNull()
                    main.post {
                        busy=false
                        failed=result==null
                        if(!closed)receive(result)
                    }
                }
            },main)
        } catch (_:IllegalArgumentException){busy=false;receive(null)}
    }

    @Volatile private var frames:FutureFrames?=null
    fun ahead(url:String,target:Long,receive:(FrameScores?)->Unit){
        if(closed || busy || failed)return
        busy=true
        worker.execute {
            val score=runCatching {
                val reader=frames ?: FutureFrames(context,url).also { frames=it }
                val frame=reader.frame(target)
                val ratio=frame.width.toFloat()/frame.height
                try {
                    android.graphics.Canvas(bitmap).drawBitmap(frame,null,android.graphics.Rect(0,0,224,224),null)
                } finally { frame.recycle() }
                predict(ratio)
            }.getOrNull()
            main.post {
                busy=false
                if(!closed)receive(score)
            }
        }
    }

    private fun predict(ratio:Float):FrameScores {
        val interpreter=model ?: run {
            val bytes=context.assets.open("nsfw.tflite").use { it.readBytes() }
            val buffer=ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
            buffer.put(bytes)
            buffer.rewind()
            Interpreter(buffer,Interpreter.Options().setNumThreads(1)).also { model=it }
        }
        bitmap.getPixels(pixels,0,224,0,0,224,224)
        input.rewind()
        for(color in pixels){
            input.putFloat((color and 255)-104f)
            input.putFloat(((color shr 8) and 255)-117f)
            input.putFloat(((color shr 16) and 255)-123f)
        }
        input.rewind()
        val scores=arrayOf(FloatArray(2))
        interpreter.run(input,scores)
        return Vision.classify(context,bitmap,ratio,scores[0][1])
    }

    fun close(){
        closed=true
        frames?.cancel()
        worker.execute { frames?.release();frames=null;model?.close();model=null }
        worker.shutdown()
    }
}
