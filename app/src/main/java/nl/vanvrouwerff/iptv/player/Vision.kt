package nl.vanvrouwerff.iptv.player

import ai.onnxruntime.*
import android.content.Context
import android.graphics.*
import java.nio.*

// The APK stores these assets uncompressed. Map their exact range without a heap copy.
internal fun mappedModel(context: Context, file: String): MappedByteBuffer =
    context.assets.openFd(file).use { asset ->
        asset.createInputStream().use { stream ->
            stream.channel.map(java.nio.channels.FileChannel.MapMode.READ_ONLY, asset.startOffset, asset.length)
        }
    }

// One pair of sessions for the whole process, shared by current and future frames.
internal object Vision {
    private val env by lazy { OrtEnvironment.getEnvironment() }
    private var nano:OrtSession?=null
    private var clip:OrtSession?=null
    // Neutral, kiss, possible killing, physical violence, blood, wounds, partial.
    private val groupSizes = intArrayOf(11, 2, 2, 13, 4, 2, 3)
    private val prompts = FloatArray(groupSizes.sum() * 512)
    private var retryAt=0L
    private val pixels=IntArray(256*256)
    private val input=FloatArray(3*256*256)
    private val tensorBuffer=ByteBuffer.allocateDirect(3*256*256*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val padded=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888)
    private val canvas=Canvas(padded)
    private val paint=Paint(Paint.FILTER_BITMAP_FLAG)
    private val means=floatArrayOf(.48145466f,.4578275f,.40821073f)
    private val deviations=floatArrayOf(.26862954f,.26130258f,.27577711f)

    private fun load(c:Context,file:String):OrtSession {
        val bytes=mappedModel(c,file)
        return OrtSession.SessionOptions().use {
            it.setIntraOpNumThreads(2)
            it.setInterOpNumThreads(1)
            it.addConfigEntry("session.intra_op.allow_spinning", "0")
            env.createSession(bytes,it)
        }
    }
    private fun run(session:OrtSession,image:Bitmap,side:Int):FloatArray {
        val n=side*side
        image.getPixels(pixels,0,side,0,0,side,side)
        for(channel in 0..2){
            val mean=if(side==224)means[channel] else .5f
            val scale=if(side==224)deviations[channel] else .5f
            for(i in 0 until n){
                val component=(pixels[i] ushr (16-8*channel)) and 255
                input[channel*n+i]=(component/255f-mean)/scale
            }
        }
        tensorBuffer.clear()
        tensorBuffer.put(input,0,n*3)
        tensorBuffer.flip()
        OnnxTensor.createTensor(env,tensorBuffer,longArrayOf(1,3,side.toLong(),side.toLong())).use { tensor ->
            session.run(mapOf(session.inputNames.first() to tensor)).use {
                return (it[0] as OnnxTensor).floatBuffer.let { b->FloatArray(b.remaining()).also { values->b.get(values) } }
            }
        }
    }
    private fun margins(vector:FloatArray):FloatArray {
        require(vector.size==512)
        var offset = 0
        val scores = FloatArray(groupSizes.size) { group ->
            var best = Float.NEGATIVE_INFINITY
            repeat(groupSizes[group]) {
                var dot = 0f
                for (value in vector) dot += value * prompts[offset++]
                best = maxOf(best, dot)
            }
            best
        }
        return FloatArray(scores.size - 1) { scores[it + 1] - scores[0] }
    }
    @Synchronized fun classify(c:Context,image:Bitmap,ratio:Float,base:Float):FrameScores {
        val now = android.os.SystemClock.elapsedRealtime()
        if ((nano == null || clip == null) && now >= retryAt) {
            retryAt = now + 30000
            if (nano == null) nano=runCatching { load(c,"Nano-s1-v3-nano-convnext.int8.onnx") }.getOrNull()
            if (clip == null) clip=runCatching {
                ByteBuffer.wrap(c.assets.open("prompts.bin").use { it.readBytes() })
                    .order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(prompts)
                load(c,"vision.onnx")
            }.getOrNull()
        }
        val safety=nano?.let { session->runCatching {
            val w=minOf(256f,256*ratio)
            val h=minOf(256f,256/ratio)
            canvas.drawColor(Color.rgb(128,128,128))
            canvas.drawBitmap(image,null,RectF(128-w/2,128-h/2,128+w/2,128+h/2),paint)
            run(session,padded,256).also { require(it.size==4) }
        }.getOrNull() }
        val scene=clip?.let { runCatching { margins(run(it,image,224)) }.getOrNull() }
        return FrameScores(base,safety,scene)
    }
}
