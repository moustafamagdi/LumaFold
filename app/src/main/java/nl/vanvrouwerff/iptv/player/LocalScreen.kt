package nl.vanvrouwerff.iptv.player

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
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
    internal val inFlight: Boolean get() = busy
    private var closed=false
    private var retryAt = 0L
    private var baseRetryAt = 0L

    fun sample(view: View?, receive: (FrameScores?, String?) -> Unit) {
        if (closed || busy || android.os.SystemClock.elapsedRealtime() < retryAt) return
        fun fail(reason: String) {
            busy = false
            retryAt = android.os.SystemClock.elapsedRealtime() + 1200
            receive(null, reason)
        }
        if (view == null || view.width == 0 || view.height == 0) return fail("Video surface not ready")
        val ratio = view.width.toFloat() / view.height
        fun classify() {
            worker.execute {
                val result = runCatching { predict(ratio) }.getOrNull()
                main.post {
                    if (!closed) {
                        busy = false
                        if (result == null) fail("No model returned a score")
                        else receive(result, null)
                    }
                }
            }
        }
        busy = true
        try {
            when (view) {
                is TextureView -> {
                    if (!view.isAvailable || view.getBitmap(bitmap) == null) return fail("Texture frame unavailable")
                    classify()
                }
                is SurfaceView -> {
                    if (!view.holder.surface.isValid) return fail("Waiting for video surface")
                    PixelCopy.request(view, bitmap, { code ->
                        if (!closed) when (code) {
                            PixelCopy.SUCCESS -> classify()
                            PixelCopy.ERROR_SOURCE_NO_DATA -> fail("No video frame available")
                            PixelCopy.ERROR_TIMEOUT -> fail("Frame capture timed out")
                            PixelCopy.ERROR_SOURCE_INVALID -> fail("Video surface not readable")
                            else -> fail("Frame capture error " + code)
                        }
                    }, main)
                }
                else -> fail("Unsupported video surface")
            }
        } catch (_: RuntimeException) {
            fail("Video frame capture failed")
        }
    }

    @Volatile private var frames:FutureFrames?=null
    fun ahead(url:String,target:Long,receive:(FrameScores?)->Unit){
        if(closed || busy)return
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

    // A failed TFLite load must not suppress violence detection via ONNX.
    private fun predict(ratio: Float): FrameScores? {
        val now = android.os.SystemClock.elapsedRealtime()
        val base = if (now < baseRetryAt) Float.NaN else runCatching { baseScore() }.getOrElse {
            baseRetryAt = now + 15000
            runCatching { model?.close() }
            model = null
            Float.NaN
        }
        val scores = runCatching { Vision.classify(context, bitmap, ratio, base) }
            .getOrElse { FrameScores(base, null, null) }
        return scores.takeIf { it.nsfw.isFinite() || it.nano != null || it.fightMargin != null }
    }

    private fun baseScore(): Float {
        val interpreter=model ?: run {
            val buffer=mappedModel(context,"nsfw.tflite")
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
        return scores[0][1]
    }

    fun close(){
        closed=true
        frames?.cancel()
        worker.execute { frames?.release();frames=null;model?.close();model=null }
        worker.shutdown()
    }
}
