package com.example.ui.renderer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import com.example.data.model.CostumePattern
import com.example.data.model.CustomCostumeConfig
import com.example.data.model.EmblemStyle
import com.example.data.model.TrimStyle
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared fabric texture shader cache, vector costume pattern/trim/emblem drawers,
 * and interactive skeletal bone overlay renderer used by both SceneRenderer2D and SceneRenderer3D.
 */
object CostumeTextureHelper {

    private val bitmapCache = object : LruCache<String, Bitmap>(8) {}

    fun clearCache() {
        bitmapCache.evictAll()
    }

    fun loadTextureBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        bitmapCache.get(path)?.let { if (!it.isRecycled) return it }
        return runCatching {
            val file = File(path)
            if (!file.exists() || file.length() <= 0L) return null
            val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            bitmapCache.put(path, bmp)
            bmp
        }.getOrNull()
    }

    fun createTiledShader(
        costume: CustomCostumeConfig,
        referenceSize: Float
    ): BitmapShader? {
        val bmp = loadTextureBitmap(costume.texturePath) ?: return null
        val shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        val desiredTile = (referenceSize * 0.72f * costume.textureScale.coerceIn(0.5f, 2.5f)).coerceAtLeast(24f)
        val sx = desiredTile / bmp.width.coerceAtLeast(1)
        val sy = desiredTile / bmp.height.coerceAtLeast(1)
        val matrix = Matrix().apply { setScale(sx, sy) }
        shader.setLocalMatrix(matrix)
        return shader
    }

    fun drawPatternOverlay(
        canvas: Canvas,
        bounds: RectF,
        pattern: CostumePattern,
        opacity: Float,
        accentColor: Int,
        paint: Paint
    ) {
        if (pattern == CostumePattern.SOLID || opacity <= 0.02f) return
        val alpha = (opacity.coerceIn(0f, 1f) * 210).toInt()
        val prevColor = paint.color
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth

        canvas.save()
        canvas.clipRect(bounds)
        paint.color = Color.argb(alpha, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))

        val w = bounds.width()
        val h = bounds.height()
        val step = (minOf(w, h) * 0.22f).coerceAtLeast(6f)

        when (pattern) {
            CostumePattern.STRIPES -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = step * 0.28f
                var x = bounds.left - h
                while (x < bounds.right + h) {
                    canvas.drawLine(x, bounds.top, x + h * 0.45f, bounds.bottom, paint)
                    x += step
                }
            }
            CostumePattern.DOTS -> {
                paint.style = Paint.Style.FILL
                var row = 0
                var y = bounds.top + step * 0.4f
                while (y < bounds.bottom + step) {
                    val xOff = if (row % 2 == 0) 0f else step * 0.5f
                    var x = bounds.left + xOff
                    while (x < bounds.right + step) {
                        canvas.drawCircle(x, y, step * 0.16f, paint)
                        x += step
                    }
                    y += step * 0.85f
                    row++
                }
            }
            CostumePattern.DIAMOND -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (step * 0.10f).coerceAtLeast(1.2f)
                var x = bounds.left - h
                while (x < bounds.right + h) {
                    canvas.drawLine(x, bounds.top, x + h, bounds.bottom, paint)
                    canvas.drawLine(x + h, bounds.top, x, bounds.bottom, paint)
                    x += step
                }
            }
            CostumePattern.FLORAL_MOTIF -> {
                paint.style = Paint.Style.FILL
                var row = 0
                var y = bounds.top + step * 0.6f
                while (y < bounds.bottom + step) {
                    val xOff = if (row % 2 == 0) 0f else step * 0.6f
                    var x = bounds.left + step * 0.3f + xOff
                    while (x < bounds.right + step) {
                        val pr = step * 0.14f
                        for (p in 0 until 5) {
                            val ang = p * (2.0 * PI / 5.0)
                            canvas.drawCircle(
                                x + (cos(ang) * pr * 1.15).toFloat(),
                                y + (sin(ang) * pr * 1.15).toFloat(),
                                pr * 0.65f,
                                paint
                            )
                        }
                        paint.color = Color.argb((alpha * 0.9f).toInt(), 255, 255, 255)
                        canvas.drawCircle(x, y, pr * 0.45f, paint)
                        paint.color = Color.argb(alpha, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                        x += step * 1.25f
                    }
                    y += step * 1.15f
                    row++
                }
            }
            CostumePattern.JAMDANI -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (step * 0.08f).coerceAtLeast(1f)
                var row = 0
                var y = bounds.top + step * 0.5f
                while (y < bounds.bottom + step) {
                    val xOff = if (row % 2 == 0) 0f else step * 0.6f
                    var x = bounds.left + xOff
                    while (x < bounds.right + step) {
                        val r = step * 0.34f
                        val path = Path().apply {
                            moveTo(x, y - r)
                            lineTo(x + r * 0.72f, y)
                            lineTo(x, y + r)
                            lineTo(x - r * 0.72f, y)
                            close()
                        }
                        paint.style = Paint.Style.STROKE
                        canvas.drawPath(path, paint)
                        paint.style = Paint.Style.FILL
                        canvas.drawCircle(x, y, r * 0.24f, paint)
                        x += step * 1.2f
                    }
                    y += step * 1.1f
                    row++
                }
            }
            CostumePattern.GRID_TECH -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (step * 0.09f).coerceAtLeast(1f)
                var x = bounds.left
                while (x <= bounds.right) {
                    canvas.drawLine(x, bounds.top, x, bounds.bottom, paint)
                    x += step
                }
                var y = bounds.top
                while (y <= bounds.bottom) {
                    canvas.drawLine(bounds.left, y, bounds.right, y, paint)
                    y += step
                }
                paint.style = Paint.Style.FILL
                var gx = bounds.left
                while (gx <= bounds.right) {
                    var gy = bounds.top
                    while (gy <= bounds.bottom) {
                        canvas.drawCircle(gx, gy, step * 0.10f, paint)
                        gy += step
                    }
                    gx += step
                }
            }
            CostumePattern.SOLID -> {}
        }

        canvas.restore()
        paint.color = prevColor
        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    fun drawTrimOverlay(
        canvas: Canvas,
        bounds: RectF,
        trim: TrimStyle,
        accentColor: Int,
        paint: Paint
    ) {
        if (trim == TrimStyle.NONE) return
        val prevColor = paint.color
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        val w = bounds.width()

        when (trim) {
            TrimStyle.GOLD_BORDER -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (w * 0.07f).coerceAtLeast(2f)
                paint.color = Color.parseColor("#FBBF24")
                canvas.drawLine(bounds.left + 2f, bounds.bottom - w * 0.06f, bounds.right - 2f, bounds.bottom - w * 0.06f, paint)
                paint.strokeWidth = (w * 0.045f).coerceAtLeast(1.5f)
                canvas.drawLine(bounds.left + 2f, bounds.top + w * 0.06f, bounds.right - 2f, bounds.top + w * 0.06f, paint)
            }
            TrimStyle.NEON_EDGE -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (w * 0.08f).coerceAtLeast(2.5f)
                paint.color = Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                canvas.drawRoundRect(bounds, w * 0.14f, w * 0.14f, paint)
                paint.strokeWidth = (w * 0.03f).coerceAtLeast(1.2f)
                paint.color = Color.WHITE
                canvas.drawRoundRect(bounds, w * 0.14f, w * 0.14f, paint)
            }
            TrimStyle.ROYAL_STITCH -> {
                paint.style = Paint.Style.FILL
                paint.color = accentColor
                val count = 6
                val dx = (bounds.width() - w * 0.16f) / (count - 1).coerceAtLeast(1)
                for (i in 0 until count) {
                    val cx = bounds.left + w * 0.08f + i * dx
                    canvas.drawCircle(cx, bounds.bottom - w * 0.08f, (w * 0.032f).coerceAtLeast(1.5f), paint)
                    canvas.drawCircle(cx, bounds.top + w * 0.08f, (w * 0.025f).coerceAtLeast(1.2f), paint)
                }
            }
            TrimStyle.DOUBLE_BAND -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (w * 0.045f).coerceAtLeast(1.5f)
                paint.color = accentColor
                canvas.drawLine(bounds.left + 2f, bounds.bottom - w * 0.06f, bounds.right - 2f, bounds.bottom - w * 0.06f, paint)
                canvas.drawLine(bounds.left + 2f, bounds.bottom - w * 0.16f, bounds.right - 2f, bounds.bottom - w * 0.16f, paint)
            }
            TrimStyle.NONE -> {}
        }

        paint.color = prevColor
        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    fun drawEmblem(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        emblem: EmblemStyle,
        color: Int,
        paint: Paint
    ) {
        if (emblem == EmblemStyle.NONE) return
        val prevColor = paint.color
        val prevStyle = paint.style
        paint.style = Paint.Style.FILL
        paint.color = color

        when (emblem) {
            EmblemStyle.STAR -> {
                val path = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) radius else radius * 0.45f
                    val a = -PI / 2 + i * PI / 5
                    val x = cx + (cos(a) * r).toFloat()
                    val y = cy + (sin(a) * r).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, paint)
            }
            EmblemStyle.LOTUS -> {
                for (i in -2..2) {
                    canvas.save()
                    canvas.translate(cx, cy + radius * 0.25f)
                    canvas.rotate(i * 26f)
                    canvas.drawOval(-radius * 0.24f, -radius * 1.05f, radius * 0.24f, radius * 0.1f, paint)
                    canvas.restore()
                }
                paint.color = Color.WHITE
                canvas.drawCircle(cx, cy + radius * 0.15f, radius * 0.22f, paint)
            }
            EmblemStyle.SHIELD -> {
                val path = Path().apply {
                    moveTo(cx - radius * 0.78f, cy - radius * 0.72f)
                    lineTo(cx + radius * 0.78f, cy - radius * 0.72f)
                    lineTo(cx + radius * 0.68f, cy + radius * 0.15f)
                    lineTo(cx, cy + radius * 0.95f)
                    lineTo(cx - radius * 0.68f, cy + radius * 0.15f)
                    close()
                }
                canvas.drawPath(path, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (radius * 0.16f).coerceAtLeast(1.2f)
                paint.color = Color.WHITE
                canvas.drawPath(path, paint)
            }
            EmblemStyle.LIGHTNING -> {
                val path = Path().apply {
                    moveTo(cx + radius * 0.15f, cy - radius * 0.95f)
                    lineTo(cx - radius * 0.58f, cy + radius * 0.1f)
                    lineTo(cx - radius * 0.05f, cy + radius * 0.1f)
                    lineTo(cx - radius * 0.25f, cy + radius * 0.95f)
                    lineTo(cx + radius * 0.58f, cy - radius * 0.14f)
                    lineTo(cx + radius * 0.06f, cy - radius * 0.14f)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            EmblemStyle.CRESCENT -> {
                val outer = Path().apply { addCircle(cx, cy, radius * 0.85f, Path.Direction.CW) }
                val inner = Path().apply { addCircle(cx + radius * 0.34f, cy - radius * 0.18f, radius * 0.68f, Path.Direction.CW) }
                outer.op(inner, Path.Op.DIFFERENCE)
                canvas.drawPath(outer, paint)
            }
            EmblemStyle.NONE -> {}
        }

        paint.color = prevColor
        paint.style = prevStyle
    }

    /**
     * Draws a crisp rigging bone diamond and glowing joint circles between two projected points.
     */
    fun drawBoneSegment(
        canvas: Canvas,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        highlighted: Boolean,
        paint: Paint
    ) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = kotlin.math.sqrt(dx * dx + dy * dy)
        if (len < 2f) return
        val nx = -dy / len
        val ny = dx / len
        val midX = x1 + dx * 0.28f
        val midY = y1 + dy * 0.28f
        val halfW = (len * 0.11f).coerceIn(3f, 8f)

        val diamond = Path().apply {
            moveTo(x1, y1)
            lineTo(midX + nx * halfW, midY + ny * halfW)
            lineTo(x2, y2)
            lineTo(midX - nx * halfW, midY - ny * halfW)
            close()
        }
        val color = if (highlighted) Color.parseColor("#F59E0B") else Color.parseColor("#22D3EE")
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(if (highlighted) 135 else 85, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawPath(diamond, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = if (highlighted) 2.5f else 1.5f
        paint.color = color
        canvas.drawPath(diamond, paint)

        val jr = if (highlighted) 6.5f else 4.5f
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#0B0D14")
        canvas.drawCircle(x1, y1, jr, paint)
        canvas.drawCircle(x2, y2, jr * 0.85f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = if (highlighted) 2.5f else 1.8f
        paint.color = color
        canvas.drawCircle(x1, y1, jr, paint)
        canvas.drawCircle(x2, y2, jr * 0.85f, paint)
        paint.style = Paint.Style.FILL
    }
}
