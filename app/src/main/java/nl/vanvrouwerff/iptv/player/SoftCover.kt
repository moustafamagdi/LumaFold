package nl.vanvrouwerff.iptv.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View

/**
 * Opaque privacy layer for both video outputs. Only twelve low-pass colour averages
 * reach the renderer. The capture is never displayed, persisted or sent anywhere.
 */
internal class SoftCover(context: Context) : View(context) {
    private val capture = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888)
    private val field = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
    private val samples = IntArray(32 * 18)
    private val from = IntArray(12)
    private val to = IntArray(12)
    private val current = IntArray(12)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val bounds = Rect()
    private val main = Handler(Looper.getMainLooper())
    private var generation = 0
    private var copying = false
    private var covered = false
    var onFirstDraw: (() -> Unit)? = null
    private var firstDrawPending = false
    private var nextCapture = 0L
    private var transition = 0L
    private var hasColor = false

    init { reset() }

    fun reset() {
        generation++
        covered = false
        animate().cancel()
        visibility = INVISIBLE
        alpha = 1f
        nextCapture = 0
        hasColor = false
        transition = 0
        to.fill(0xff484e59.toInt())
        from.fill(0xff484e59.toInt())
    }

    fun showMask(hide: Boolean, source: View?, now: Long) {
        if (hide != covered) {
            covered = hide
            firstDrawPending = hide
            animate().cancel()
            if (!hide) {
                generation++
                animate().alpha(0f).setDuration(150).withEndAction {
                    if (!covered) visibility = INVISIBLE
                }.start()
                return
            }
            // Never fade in over protected frames.
            alpha = 1f
            visibility = VISIBLE
            nextCapture = 0
            invalidate()
        }
        if (!hide || copying || now < nextCapture || source == null) return
        nextCapture = now + 360
        val epoch = generation
        try {
            when (source) {
                is SurfaceView -> if (source.holder.surface.isValid) {
                    copying = true
                    PixelCopy.request(source, capture, { result ->
                        copying = false
                        if (epoch == generation && result == PixelCopy.SUCCESS) accept()
                    }, main)
                }
                is TextureView -> if (source.isAvailable) {
                    source.getBitmap(capture)
                    accept()
                }
            }
        } catch (_: RuntimeException) {
            // Protected or unavailable surface. Keep the opaque fallback.
            copying = false
        }
    }

    private fun accept() {
        capture.getPixels(samples, 0, 32, 0, 0, 32, 18)
        capture.eraseColor(Color.BLACK)
        if (hasColor) current.copyInto(from)
        for (i in to.indices) {
            // Overlapping windows soften boundaries even before bilinear enlargement.
            val cx = i % 4 * 8 + 4
            val cy = i / 4 * 6 + 3
            var r = 0
            var g = 0
            var b = 0
            var n = 0
            for (y in maxOf(0, cy - 6) until minOf(18, cy + 6)) {
                for (x in maxOf(0, cx - 8) until minOf(32, cx + 8)) {
                    val c = samples[y * 32 + x]
                    r += Color.red(c)
                    g += Color.green(c)
                    b += Color.blue(c)
                    n++
                }
            }
            val grey = (r + g * 2 + b) / (4 * n)
            fun tone(sum: Int) = (sum / n * 6 + grey * 3 + 74) / 10
            to[i] = Color.rgb(tone(r), tone(g), tone(b))
        }
        samples.fill(0)
        if (!hasColor) to.copyInto(from)
        hasColor = true
        transition = SystemClock.elapsedRealtime()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val t = ((SystemClock.elapsedRealtime() - transition) / 340f).coerceIn(0f, 1f)
        for (i in current.indices) {
            current[i] = androidx.core.graphics.ColorUtils.blendARGB(from[i], to[i], t)
        }
        field.setPixels(current, 0, 4, 0, 0, 4, 3)
        bounds.set(0, 0, width, height)
        canvas.drawBitmap(field, null, bounds, paint)
        if (covered && firstDrawPending) {
            firstDrawPending = false
            onFirstDraw?.invoke()
        }
        if (t < 1f && covered) postInvalidateOnAnimation()
    }
}
