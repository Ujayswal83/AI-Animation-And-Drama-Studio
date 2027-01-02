package com.example.ui.renderer

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.BackgroundTheme
import kotlin.math.sin

/**
 * Dedicated procedural 2D renderer for authentic Bangladeshi urban and rural scenes
 * (homes, village nature, earthen roads, river ghat, school, college, Dhaka street,
 * apartment living room, tea stall, and bazar lane).
 */
internal object BangladeshiBackgroundPainter {

    fun drawIfSupported(
        canvas: Canvas,
        w: Float,
        h: Float,
        theme: BackgroundTheme,
        groundY: Float,
        accent: Int,
        timeSec: Float,
        paint: Paint
    ): Boolean {
        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.alpha = 255
        return when (theme) {
            BackgroundTheme.KUREGHOR -> {
                drawKureghor(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.GREEN_FIELD -> {
                drawGreenField(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.POHELA_BOISHAKH -> {
                drawPohelaBoishakh(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.EID_FESTIVAL -> {
                drawEidFestival(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.MONSOON_RAIN -> {
                drawMonsoonRain(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.WINTER_MORNING -> {
                drawWinterMorning(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.VILLAGE_HOMESTEAD -> {
                drawVillageHomestead(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.PADDY_FIELD -> {
                drawPaddyField(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.VILLAGE_ROAD -> {
                drawVillageRoad(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.RIVER_GHAT -> {
                drawRiverGhat(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.BANGLADESH_SCHOOL -> {
                drawBangladeshSchool(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.COLLEGE_CAMPUS -> {
                drawCollegeCampus(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.DHAKA_STREET -> {
                drawDhakaStreet(canvas, w, h, groundY, accent, timeSec, paint); true
            }
            BackgroundTheme.URBAN_APARTMENT -> {
                drawUrbanApartment(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.TEA_STALL -> {
                drawTeaStall(canvas, w, h, groundY, timeSec, paint); true
            }
            BackgroundTheme.BAZAR_LANE -> {
                drawBazarLane(canvas, w, h, groundY, timeSec, paint); true
            }
            else -> false
        }
    }

    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, r: Float, coreColor: Int, glowColor: Int, paint: Paint) {
        val safeR = (r * 2.1f).coerceAtLeast(1f)
        paint.shader = RadialGradient(
            cx, cy, safeR,
            intArrayOf(glowColor, Color.argb(0, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor))),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, safeR, paint)
        paint.shader = null
        paint.color = coreColor
        canvas.drawCircle(cx, cy, r.coerceAtLeast(1f), paint)
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, scale: Float, alpha: Int, paint: Paint) {
        paint.color = Color.argb(alpha.coerceIn(0, 255), 255, 252, 245)
        canvas.drawCircle(cx - scale * 0.6f, cy, scale * 0.42f, paint)
        canvas.drawCircle(cx, cy - scale * 0.16f, scale * 0.56f, paint)
        canvas.drawCircle(cx + scale * 0.64f, cy + scale * 0.04f, scale * 0.40f, paint)
    }

    private fun drawBirds(canvas: Canvas, w: Float, h: Float, timeSec: Float, color: Int, paint: Paint) {
        paint.style = Paint.Style.STROKE
        paint.color = color
        paint.strokeWidth = (w * 0.005f).coerceAtLeast(1.8f)
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0..3) {
            val drift = ((timeSec * 16f + i * w * 0.24f) % (w + 80f)) - 40f
            val by = h * (0.15f + (i % 3) * 0.055f) + sin(timeSec * 2.6f + i) * 4f
            val wing = w * 0.018f
            val flap = sin(timeSec * 7f + i * 1.4f) * wing * 0.45f
            val path = Path().apply {
                moveTo(drift - wing, by + flap)
                quadTo(drift - wing * 0.45f, by - wing * 0.45f, drift, by)
                quadTo(drift + wing * 0.45f, by - wing * 0.45f, drift + wing, by + flap)
            }
            canvas.drawPath(path, paint)
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawTreeLine(canvas: Canvas, w: Float, baseY: Float, maxH: Float, color: Int, paint: Paint) {
        paint.color = color
        val path = Path().apply {
            moveTo(0f, baseY)
            val steps = 10
            val sw = w / steps
            for (i in 0 until steps) {
                val x1 = i * sw + sw * 0.5f
                val peak = baseY - maxH * (0.55f + ((i * 37) % 5) * 0.11f)
                quadTo(x1, peak, (i + 1) * sw, baseY - maxH * 0.25f)
            }
            lineTo(w, baseY)
            close()
        }
        canvas.drawPath(path, paint)
    }

    private fun drawPalmTree(canvas: Canvas, baseX: Float, baseY: Float, height: Float, lean: Float, paint: Paint, sway: Float) {
        val topX = baseX + lean + sway * 6f
        val topY = baseY - height
        paint.style = Paint.Style.STROKE
        paint.color = Color.parseColor("#5C4033")
        paint.strokeWidth = (height * 0.055f).coerceAtLeast(4f)
        paint.strokeCap = Paint.Cap.ROUND
        val trunk = Path().apply {
            moveTo(baseX, baseY)
            quadTo(baseX + lean * 0.3f, baseY - height * 0.55f, topX, topY)
        }
        canvas.drawPath(trunk, paint)
        paint.style = Paint.Style.FILL

        val frondColors = intArrayOf(Color.parseColor("#1E6F3A"), Color.parseColor("#2A8C4A"))
        val angles = floatArrayOf(-2.7f, -2.0f, -1.1f, -0.35f, 0.35f, 1.0f)
        angles.forEachIndexed { idx, a ->
            val len = height * 0.34f
            val tipX = topX + kotlin.math.cos(a.toDouble()).toFloat() * len + sway * 4f
            val tipY = topY + kotlin.math.sin(a.toDouble()).toFloat() * len + len * 0.28f
            val midX = (topX + tipX) * 0.5f
            val midY = minOf(topY, tipY) - len * 0.18f
            paint.color = frondColors[idx % 2]
            val frond = Path().apply {
                moveTo(topX, topY)
                quadTo(midX, midY, tipX, tipY)
                quadTo(midX, midY + len * 0.14f, topX, topY)
                close()
            }
            canvas.drawPath(frond, paint)
        }
    }

    private fun drawKureghor(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawSun(canvas, w * 0.22f, h * 0.22f, w * 0.08f, Color.parseColor("#FEF08A"), Color.argb(105, 251, 191, 36), paint)
        drawCloud(canvas, ((w * 0.54f + timeSec * 5f) % (w + 90f)) - 45f, h * 0.16f, w * 0.068f, 180, paint)
        drawCloud(canvas, ((w * 0.85f + timeSec * 4f) % (w + 90f)) - 45f, h * 0.22f, w * 0.052f, 145, paint)
        drawBirds(canvas, w, h, timeSec, Color.argb(160, 50, 38, 28), paint)

        drawTreeLine(canvas, w, groundY, h * 0.17f, Color.parseColor("#235D3A"), paint)
        val sway = sin(timeSec * 1.4f)
        drawPalmTree(canvas, w * 0.10f, groundY, h * 0.36f, -w * 0.03f, paint, sway)

        // Bamboo grove behind right side of cottage
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (w * 0.01f).coerceAtLeast(2.5f)
        for (i in 0..3) {
            val bx = w * (0.80f + i * 0.042f)
            paint.color = if (i % 2 == 0) Color.parseColor("#3F6212") else Color.parseColor("#4D7C0F")
            canvas.drawLine(bx, groundY, bx + sway * 4f + (i - 1.5f) * 6f, groundY - h * (0.31f + (i % 2) * 0.06f), paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#1E6B3A")
        canvas.drawCircle(w * 0.87f, groundY - h * 0.29f, w * 0.10f, paint)

        // Raised mud plinth (মাটির ভিটা)
        val hutL = w * 0.23f
        val hutR = w * 0.75f
        val wallTop = groundY - h * 0.165f
        paint.color = Color.parseColor("#78552B")
        canvas.drawRoundRect(hutL - w * 0.035f, groundY - h * 0.036f, hutR + w * 0.035f, groundY + 4f, 6f, 6f, paint)

        // Mud-plastered wall (মাটির দেয়াল)
        paint.color = Color.parseColor("#EAD7B7")
        canvas.drawRect(hutL, wallTop, hutR, groundY - h * 0.034f, paint)
        paint.color = Color.argb(65, 92, 58, 33)
        canvas.drawRect(hutL, wallTop, hutR, wallTop + h * 0.026f, paint)

        // Bamboo veranda pillars
        paint.color = Color.parseColor("#8D6E63")
        canvas.drawRect(hutL + w * 0.02f - 3f, wallTop, hutL + w * 0.02f + 3f, groundY - h * 0.032f, paint)
        canvas.drawRect(hutR - w * 0.02f - 3f, wallTop, hutR - w * 0.02f + 3f, groundY - h * 0.032f, paint)

        // Curved golden thatched roof (খড়ের চাল)
        val thatchRoof = Path().apply {
            moveTo(hutL - w * 0.065f, wallTop + h * 0.022f)
            quadTo(w * 0.36f, wallTop - h * 0.105f, w * 0.49f, wallTop - h * 0.145f)
            quadTo(w * 0.62f, wallTop - h * 0.105f, hutR + w * 0.065f, wallTop + h * 0.022f)
            quadTo(w * 0.49f, wallTop - h * 0.004f, hutL - w * 0.065f, wallTop + h * 0.022f)
            close()
        }
        paint.color = Color.parseColor("#C68B2C")
        canvas.drawPath(thatchRoof, paint)
        paint.color = Color.parseColor("#92621A")
        paint.strokeWidth = (h * 0.012f).coerceAtLeast(3f)
        paint.style = Paint.Style.STROKE
        val ridge = Path().apply {
            moveTo(w * 0.43f, wallTop - h * 0.128f)
            quadTo(w * 0.49f, wallTop - h * 0.150f, w * 0.55f, wallTop - h * 0.128f)
        }
        canvas.drawPath(ridge, paint)
        paint.strokeWidth = 2f
        paint.color = Color.parseColor("#E3B448")
        for (i in 0..10) {
            val t = i / 10f
            val bx = (hutL - w * 0.04f) + (hutR - hutL + w * 0.08f) * t
            canvas.drawLine(w * 0.49f + (t - 0.5f) * w * 0.10f, wallTop - h * 0.12f, bx, wallTop + h * 0.014f, paint)
        }
        paint.style = Paint.Style.FILL

        // Warm arched doorway & glowing interior
        paint.color = Color.parseColor("#4E342E")
        canvas.drawRoundRect(w * 0.445f, wallTop + h * 0.045f, w * 0.535f, groundY - h * 0.034f, 10f, 10f, paint)
        paint.color = Color.argb(145, 253, 224, 71)
        canvas.drawRect(w * 0.46f, wallTop + h * 0.062f, w * 0.52f, groundY - h * 0.042f, paint)

        // Small bamboo-framed window
        paint.color = Color.parseColor("#5D4037")
        canvas.drawRect(w * 0.30f, wallTop + h * 0.052f, w * 0.375f, wallTop + h * 0.108f, paint)
        paint.color = Color.parseColor("#FDE68A")
        canvas.drawRect(w * 0.308f, wallTop + h * 0.06f, w * 0.367f, wallTop + h * 0.10f, paint)

        // Terracotta water pitcher (কলস) on plinth
        paint.color = Color.parseColor("#B45309")
        canvas.drawCircle(w * 0.67f, groundY - h * 0.055f, w * 0.024f, paint)
        paint.color = Color.parseColor("#92400E")
        canvas.drawRect(w * 0.662f, groundY - h * 0.088f, w * 0.678f, groundY - h * 0.072f, paint)

        // Green lawn + warm earthen courtyard path
        paint.color = Color.parseColor("#3F6212")
        canvas.drawRect(0f, groundY, w, h, paint)
        val yard = Path().apply {
            moveTo(hutL - w * 0.02f, groundY)
            lineTo(hutR + w * 0.02f, groundY)
            lineTo(w * 0.92f, h)
            lineTo(w * 0.08f, h)
            close()
        }
        paint.color = Color.parseColor("#A47E52")
        canvas.drawPath(yard, paint)
        for (i in 0..5) {
            val fx = w * (0.08f + i * 0.03f)
            val fy = groundY + h * (0.05f + (i % 2) * 0.04f)
            paint.color = Color.parseColor("#F59E0B")
            canvas.drawCircle(fx, fy, 4f, paint)
        }
    }

    private fun drawGreenField(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawSun(canvas, w * 0.76f, h * 0.19f, w * 0.072f, Color.parseColor("#FEF9C3"), Color.argb(95, 253, 224, 71), paint)
        drawCloud(canvas, ((w * 0.22f + timeSec * 7f) % (w + 100f)) - 50f, h * 0.14f, w * 0.082f, 200, paint)
        drawCloud(canvas, ((w * 0.56f + timeSec * 5f) % (w + 100f)) - 50f, h * 0.21f, w * 0.062f, 170, paint)
        drawBirds(canvas, w, h, timeSec, Color.argb(175, 25, 55, 45), paint)

        // Soaring colorful kite (ঘুড়ি) drifting in the open sky
        val kiteX = w * 0.36f + sin(timeSec * 0.9f) * w * 0.06f
        val kiteY = h * 0.26f + sin(timeSec * 1.8f) * h * 0.025f
        val kiteR = (w * 0.032f).coerceAtLeast(10f)
        val kitePath = Path().apply {
            moveTo(kiteX, kiteY - kiteR)
            lineTo(kiteX + kiteR * 0.85f, kiteY)
            lineTo(kiteX, kiteY + kiteR * 1.1f)
            lineTo(kiteX - kiteR * 0.85f, kiteY)
            close()
        }
        paint.color = Color.parseColor("#EF4444")
        canvas.drawPath(kitePath, paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.argb(170, 255, 255, 255)
        paint.strokeWidth = 1.6f
        val kiteString = Path().apply {
            moveTo(kiteX, kiteY + kiteR * 1.1f)
            quadTo(kiteX - w * 0.08f, h * 0.52f, w * 0.16f, groundY)
        }
        canvas.drawPath(kiteString, paint)
        paint.style = Paint.Style.FILL

        // Rolling green horizon hills & distant treeline
        val hills = Path().apply {
            moveTo(0f, groundY)
            quadTo(w * 0.28f, groundY - h * 0.11f, w * 0.58f, groundY - h * 0.03f)
            quadTo(w * 0.82f, groundY - h * 0.10f, w, groundY)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        paint.color = Color.parseColor("#2E7D32")
        canvas.drawPath(hills, paint)
        drawTreeLine(canvas, w, groundY - h * 0.01f, h * 0.08f, Color.parseColor("#1B5E20"), paint)

        // Iconic sprawling banyan tree (বটগাছ) with aerial roots
        val tx = w * 0.20f
        val trunkW = w * 0.048f
        paint.color = Color.parseColor("#5D4037")
        canvas.drawRect(tx - trunkW * 0.5f, groundY - h * 0.20f, tx + trunkW * 0.5f, groundY + h * 0.01f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.parseColor("#6D4C41")
        paint.strokeWidth = 2.5f
        for (r in -2..2) {
            if (r == 0) continue
            val rx = tx + r * w * 0.032f
            canvas.drawLine(rx, groundY - h * 0.18f, rx + sin(timeSec * 1.4f + r) * 3f, groundY, paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#166534")
        canvas.drawCircle(tx - w * 0.08f, groundY - h * 0.21f, w * 0.10f, paint)
        canvas.drawCircle(tx + w * 0.09f, groundY - h * 0.20f, w * 0.095f, paint)
        paint.color = Color.parseColor("#228B22")
        canvas.drawCircle(tx, groundY - h * 0.25f, w * 0.12f, paint)
        paint.color = Color.argb(65, 10, 45, 20)
        canvas.drawOval(RectF(tx - w * 0.16f, groundY - h * 0.01f, tx + w * 0.18f, groundY + h * 0.045f), paint)

        // Wide emerald open field (সবুজ মাঠ)
        paint.color = Color.parseColor("#43A047")
        canvas.drawRect(0f, groundY, w, h, paint)
        paint.color = Color.parseColor("#66BB6A")
        canvas.drawRect(0f, groundY + h * 0.06f, w, groundY + h * 0.14f, paint)

        // Swaying fresh grass blades & wildflowers
        paint.strokeWidth = 2.5f
        for (i in 0..16) {
            val gx = (i / 16f) * w
            val gy = groundY + h * (0.04f + (i % 3) * 0.06f)
            val sway = sin(timeSec * 2.5f + i) * 4f
            paint.color = Color.parseColor("#1B5E20")
            canvas.drawLine(gx, gy, gx + sway, gy - h * 0.03f, paint)
            if (i % 3 == 1) {
                paint.color = if (i % 2 == 0) Color.parseColor("#FDE047") else Color.parseColor("#FFFFFF")
                canvas.drawCircle(gx + sway, gy - h * 0.032f, 3.5f, paint)
            }
        }
    }

    private fun drawVillageHomestead(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawSun(canvas, w * 0.78f, h * 0.24f, w * 0.075f, Color.parseColor("#FEF08A"), Color.argb(95, 253, 224, 71), paint)
        drawCloud(canvas, ((w * 0.18f + timeSec * 7f) % (w + 90f)) - 45f, h * 0.16f, w * 0.07f, 170, paint)
        drawCloud(canvas, ((w * 0.62f + timeSec * 5f) % (w + 90f)) - 45f, h * 0.21f, w * 0.055f, 140, paint)
        drawBirds(canvas, w, h, timeSec, Color.argb(170, 35, 45, 55), paint)

        drawTreeLine(canvas, w, groundY, h * 0.16f, Color.parseColor("#245C36"), paint)
        val sway = sin(timeSec * 1.4f)
        drawPalmTree(canvas, w * 0.14f, groundY, h * 0.34f, -w * 0.04f, paint, sway)
        drawPalmTree(canvas, w * 0.88f, groundY, h * 0.30f, w * 0.03f, paint, -sway)

        // Traditional Bangladeshi tin-roof cottage (কুড়েঘর / টিনের চাল)
        val houseL = w * 0.26f
        val houseR = w * 0.72f
        val houseTop = groundY - h * 0.18f
        // Raised mud plinth (ভিটা)
        paint.color = Color.parseColor("#8C6239")
        canvas.drawRect(houseL - w * 0.03f, groundY - h * 0.028f, houseR + w * 0.03f, groundY, paint)
        // Wall
        paint.color = Color.parseColor("#F5E6C8")
        canvas.drawRect(houseL, houseTop, houseR, groundY - h * 0.028f, paint)
        // Wall shadow under roof eave
        paint.color = Color.argb(55, 70, 40, 20)
        canvas.drawRect(houseL, houseTop, houseR, houseTop + h * 0.022f, paint)
        // Sloped corrugated roof
        val roofPath = Path().apply {
            moveTo(houseL - w * 0.05f, houseTop + h * 0.015f)
            lineTo(w * 0.49f, houseTop - h * 0.11f)
            lineTo(houseR + w * 0.05f, houseTop + h * 0.015f)
            close()
        }
        paint.color = Color.parseColor("#9A3412")
        canvas.drawPath(roofPath, paint)
        paint.color = Color.parseColor("#B45309")
        paint.strokeWidth = 2f
        for (i in 1..6) {
            val rx = houseL + (houseR - houseL) * (i / 7f)
            canvas.drawLine(w * 0.49f, houseTop - h * 0.105f, rx, houseTop + h * 0.015f, paint)
        }
        // Wooden door & window
        paint.color = Color.parseColor("#5C3A21")
        canvas.drawRect(w * 0.44f, houseTop + h * 0.055f, w * 0.54f, groundY - h * 0.028f, paint)
        paint.color = Color.parseColor("#78350F")
        canvas.drawRect(w * 0.31f, houseTop + h * 0.05f, w * 0.39f, houseTop + h * 0.11f, paint)
        paint.color = Color.parseColor("#FDE68A")
        canvas.drawRect(w * 0.32f, houseTop + h * 0.058f, w * 0.38f, houseTop + h * 0.102f, paint)
        // Haystack (খড়ের গাদা)
        val hayPath = Path().apply {
            moveTo(w * 0.74f, groundY)
            quadTo(w * 0.80f, groundY - h * 0.13f, w * 0.86f, groundY)
            close()
        }
        paint.color = Color.parseColor("#D4A017")
        canvas.drawPath(hayPath, paint)
        // Bamboo fence
        paint.color = Color.parseColor("#A47551")
        paint.strokeWidth = 3f
        canvas.drawLine(0f, groundY - h * 0.03f, houseL - w * 0.02f, groundY - h * 0.03f, paint)
        canvas.drawLine(0f, groundY - h * 0.055f, houseL - w * 0.02f, groundY - h * 0.055f, paint)
        var fx = w * 0.04f
        while (fx < houseL - w * 0.02f) {
            canvas.drawLine(fx, groundY - h * 0.07f, fx, groundY, paint)
            fx += w * 0.045f
        }
        // Courtyard path on ground
        paint.color = Color.parseColor("#2D5A27")
        canvas.drawRect(0f, groundY, w, h, paint)
        val courtyard = Path().apply {
            moveTo(houseL, groundY)
            lineTo(houseR, groundY)
            lineTo(w * 0.90f, h)
            lineTo(w * 0.12f, h)
            close()
        }
        paint.color = Color.parseColor("#9C7A54")
        canvas.drawPath(courtyard, paint)
    }

    private fun drawPaddyField(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawSun(canvas, w * 0.22f, h * 0.20f, w * 0.07f, Color.parseColor("#FEF9C3"), Color.argb(95, 254, 240, 138), paint)
        drawCloud(canvas, ((w * 0.45f + timeSec * 8f) % (w + 100f)) - 50f, h * 0.15f, w * 0.08f, 185, paint)
        drawCloud(canvas, ((w * 0.80f + timeSec * 6f) % (w + 100f)) - 50f, h * 0.22f, w * 0.06f, 155, paint)
        drawBirds(canvas, w, h, timeSec, Color.argb(180, 30, 50, 40), paint)

        drawTreeLine(canvas, w, groundY - h * 0.06f, h * 0.12f, Color.parseColor("#1D4E31"), paint)
        val sway = sin(timeSec * 1.8f)
        drawPalmTree(canvas, w * 0.12f, groundY - h * 0.04f, h * 0.24f, -w * 0.02f, paint, sway)
        drawPalmTree(canvas, w * 0.86f, groundY - h * 0.05f, h * 0.22f, w * 0.025f, paint, -sway)

        // Layered rice paddies
        paint.color = Color.parseColor("#4D9A3F")
        canvas.drawRect(0f, groundY - h * 0.06f, w, groundY + h * 0.04f, paint)
        paint.color = Color.parseColor("#74B743")
        canvas.drawRect(0f, groundY + h * 0.02f, w, h, paint)

        // Swaying golden-green crop stripes
        paint.strokeWidth = 3f
        for (i in 0..22) {
            val sx = (i / 22f) * w
            val tilt = sin(timeSec * 2.2f + i * 0.6f) * 6f
            paint.color = if (i % 3 == 0) Color.parseColor("#C5D86D") else Color.parseColor("#3B7A2D")
            canvas.drawLine(sx, groundY + h * 0.04f, sx + tilt, groundY - h * 0.015f, paint)
        }

        // Narrow earthen ail (আইল) leading toward the horizon
        val ail = Path().apply {
            moveTo(w * 0.47f, groundY - h * 0.05f)
            lineTo(w * 0.53f, groundY - h * 0.05f)
            quadTo(w * 0.60f, groundY + h * 0.10f, w * 0.64f, h)
            lineTo(w * 0.34f, h)
            quadTo(w * 0.42f, groundY + h * 0.10f, w * 0.47f, groundY - h * 0.05f)
            close()
        }
        paint.color = Color.parseColor("#A47E52")
        canvas.drawPath(ail, paint)
    }

    private fun drawVillageRoad(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawSun(canvas, w * 0.50f, h * 0.36f, w * 0.10f, Color.parseColor("#FDE047"), Color.argb(100, 251, 146, 60), paint)
        drawBirds(canvas, w, h, timeSec, Color.argb(165, 60, 40, 25), paint)

        // Rolling green hills
        val hill = Path().apply {
            moveTo(0f, groundY)
            quadTo(w * 0.25f, groundY - h * 0.16f, w * 0.55f, groundY - h * 0.05f)
            quadTo(w * 0.80f, groundY - h * 0.15f, w, groundY)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        paint.color = Color.parseColor("#2E5E35")
        canvas.drawPath(hill, paint)

        val sway = sin(timeSec * 1.5f)
        drawPalmTree(canvas, w * 0.15f, groundY + h * 0.02f, h * 0.36f, w * 0.04f, paint, sway)
        drawPalmTree(canvas, w * 0.84f, groundY + h * 0.02f, h * 0.34f, -w * 0.04f, paint, -sway)

        // Grassy base
        paint.color = Color.parseColor("#4A6B3B")
        canvas.drawRect(0f, groundY, w, h, paint)
        // Winding earthen village road (মেঠোপথ)
        val road = Path().apply {
            moveTo(w * 0.44f, groundY)
            lineTo(w * 0.56f, groundY)
            quadTo(w * 0.66f, groundY + h * 0.12f, w * 0.78f, h)
            lineTo(w * 0.20f, h)
            quadTo(w * 0.35f, groundY + h * 0.12f, w * 0.44f, groundY)
            close()
        }
        paint.color = Color.parseColor("#B08968")
        canvas.drawPath(road, paint)
        paint.color = Color.parseColor("#8A6240")
        paint.strokeWidth = 3f
        val wheelTrack = Path().apply {
            moveTo(w * 0.48f, groundY)
            quadTo(w * 0.46f, groundY + h * 0.12f, w * 0.38f, h)
        }
        paint.style = Paint.Style.STROKE
        canvas.drawPath(wheelTrack, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawRiverGhat(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawSun(canvas, w * 0.52f, groundY - h * 0.14f, w * 0.095f, Color.parseColor("#FDE68A"), Color.argb(110, 249, 115, 22), paint)
        drawBirds(canvas, w, h, timeSec, Color.argb(165, 50, 35, 30), paint)

        // Distant river bank treeline
        drawTreeLine(canvas, w, groundY - h * 0.09f, h * 0.09f, Color.parseColor("#1B3B33"), paint)

        // Shimmering river water
        paint.color = Color.parseColor("#134E5E")
        canvas.drawRect(0f, groundY - h * 0.09f, w, h, paint)
        for (i in 0..8) {
            val ry = groundY - h * 0.06f + i * h * 0.036f
            val shift = sin(timeSec * 2f + i) * 14f
            paint.color = if (i % 2 == 0) Color.argb(90, 253, 186, 116) else Color.argb(65, 125, 211, 252)
            canvas.drawRoundRect(w * 0.34f + shift - i * 8f, ry, w * 0.68f + shift + i * 8f, ry + 5f, 4f, 4f, paint)
        }

        // Wooden country boat (কাঠের নৌকা)
        val boatX = w * 0.30f + sin(timeSec * 0.7f) * w * 0.035f
        val boatY = groundY - h * 0.02f + sin(timeSec * 2.2f) * 4f
        val hull = Path().apply {
            moveTo(boatX - w * 0.12f, boatY - h * 0.015f)
            quadTo(boatX, boatY + h * 0.045f, boatX + w * 0.12f, boatY - h * 0.015f)
            quadTo(boatX, boatY + h * 0.015f, boatX - w * 0.12f, boatY - h * 0.015f)
            close()
        }
        paint.color = Color.parseColor("#5C3A21")
        canvas.drawPath(hull, paint)
        // Sail (পাল)
        val sail = Path().apply {
            moveTo(boatX, boatY - h * 0.14f)
            quadTo(boatX + w * 0.08f, boatY - h * 0.07f, boatX + w * 0.02f, boatY - h * 0.01f)
            lineTo(boatX - w * 0.02f, boatY - h * 0.01f)
            close()
        }
        paint.color = Color.parseColor("#F59E0B")
        canvas.drawPath(sail, paint)

        // Foreground earthen bank & bamboo ghat steps
        val bank = Path().apply {
            moveTo(0f, groundY + h * 0.04f)
            lineTo(w * 0.65f, groundY + h * 0.08f)
            lineTo(w, groundY + h * 0.03f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        paint.color = Color.parseColor("#2A5934")
        canvas.drawPath(bank, paint)
        // Kashful white reeds
        paint.color = Color.parseColor("#F8FAFC")
        for (i in 0..5) {
            val kx = w * (0.06f + i * 0.04f)
            val sway = sin(timeSec * 2.4f + i) * 5f
            paint.strokeWidth = 2.5f
            paint.color = Color.parseColor("#4D7C0F")
            canvas.drawLine(kx, groundY + h * 0.08f, kx + sway, groundY - h * 0.02f, paint)
            paint.color = Color.parseColor("#F1F5F9")
            canvas.drawOval(RectF(kx + sway - 5f, groundY - h * 0.055f, kx + sway + 5f, groundY - h * 0.01f), paint)
        }
    }

    private fun drawBangladeshSchool(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawCloud(canvas, ((w * 0.20f + timeSec * 6f) % (w + 90f)) - 45f, h * 0.14f, w * 0.07f, 195, paint)
        drawCloud(canvas, ((w * 0.72f + timeSec * 5f) % (w + 90f)) - 45f, h * 0.18f, w * 0.06f, 175, paint)
        drawTreeLine(canvas, w, groundY, h * 0.14f, Color.parseColor("#2D6A4F"), paint)

        // Classic Bangladeshi brick/white school building
        val bl = w * 0.14f
        val br = w * 0.80f
        val bt = groundY - h * 0.24f
        paint.color = Color.parseColor("#F8FAFC")
        canvas.drawRect(bl, bt, br, groundY, paint)
        // Red brick lower dado
        paint.color = Color.parseColor("#B45309")
        canvas.drawRect(bl, groundY - h * 0.07f, br, groundY, paint)
        // Sloped roof
        val roof = Path().apply {
            moveTo(bl - w * 0.03f, bt + h * 0.01f)
            lineTo(bl + w * 0.03f, bt - h * 0.07f)
            lineTo(br - w * 0.03f, bt - h * 0.07f)
            lineTo(br + w * 0.03f, bt + h * 0.01f)
            close()
        }
        paint.color = Color.parseColor("#991B1B")
        canvas.drawPath(roof, paint)
        // Veranda windows & classroom doors
        for (i in 0..3) {
            val wx = bl + (br - bl) * (0.10f + i * 0.22f)
            paint.color = if (i == 1) Color.parseColor("#0F766E") else Color.parseColor("#1E3A5F")
            val wyTop = if (i == 1) bt + h * 0.08f else bt + h * 0.07f
            val wyBot = if (i == 1) groundY else bt + h * 0.15f
            canvas.drawRoundRect(wx, wyTop, wx + w * 0.09f, wyBot, 4f, 4f, paint)
        }
        // School signboard strip
        paint.color = Color.parseColor("#065F46")
        canvas.drawRect(w * 0.31f, bt + h * 0.018f, w * 0.63f, bt + h * 0.056f, paint)

        // Flagpole with waving Bangladesh flag!
        val poleX = w * 0.87f
        paint.color = Color.parseColor("#CBD5E1")
        paint.strokeWidth = 5f
        canvas.drawLine(poleX, groundY, poleX, groundY - h * 0.38f, paint)
        val wave = sin(timeSec * 4.5f) * 5f
        val flagTop = groundY - h * 0.37f
        val flagH = h * 0.075f
        val flagW = w * 0.11f
        val flagPath = Path().apply {
            moveTo(poleX, flagTop)
            quadTo(poleX - flagW * 0.5f, flagTop + wave, poleX - flagW, flagTop - wave * 0.5f)
            lineTo(poleX - flagW, flagTop + flagH - wave * 0.5f)
            quadTo(poleX - flagW * 0.5f, flagTop + flagH + wave, poleX, flagTop + flagH)
            close()
        }
        paint.color = Color.parseColor("#006A4E")
        canvas.drawPath(flagPath, paint)
        paint.color = Color.parseColor("#F42A41")
        canvas.drawCircle(poleX - flagW * 0.45f, flagTop + flagH * 0.5f + wave * 0.3f, flagH * 0.28f, paint)

        // Green playground grass
        paint.color = Color.parseColor("#3B6E38")
        canvas.drawRect(0f, groundY, w, h, paint)
        paint.color = Color.parseColor("#4D8547")
        canvas.drawRect(0f, groundY + h * 0.02f, w, groundY + h * 0.05f, paint)
    }

    private fun drawCollegeCampus(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawCloud(canvas, ((w * 0.30f + timeSec * 5f) % (w + 100f)) - 50f, h * 0.14f, w * 0.08f, 185, paint)
        // Shade trees framing the campus
        paint.color = Color.parseColor("#1B4332")
        canvas.drawCircle(w * 0.08f, groundY - h * 0.16f, w * 0.14f, paint)
        canvas.drawCircle(w * 0.92f, groundY - h * 0.17f, w * 0.14f, paint)
        paint.color = Color.parseColor("#2D6A4F")
        canvas.drawCircle(w * 0.11f, groundY - h * 0.19f, w * 0.11f, paint)
        canvas.drawCircle(w * 0.89f, groundY - h * 0.20f, w * 0.11f, paint)

        // Grand 2-story college building with central pediment
        val bl = w * 0.12f
        val br = w * 0.88f
        val bt = groundY - h * 0.30f
        paint.color = Color.parseColor("#EDE0D4")
        canvas.drawRect(bl, bt, br, groundY, paint)
        paint.color = Color.parseColor("#7F1D1D")
        canvas.drawRect(bl - w * 0.02f, bt - h * 0.02f, br + w * 0.02f, bt + h * 0.015f, paint)
        // Central tower pediment & clock circle
        val ped = Path().apply {
            moveTo(w * 0.34f, bt)
            lineTo(w * 0.50f, bt - h * 0.11f)
            lineTo(w * 0.66f, bt)
            close()
        }
        paint.color = Color.parseColor("#D6C2B0")
        canvas.drawPath(ped, paint)
        paint.color = Color.parseColor("#FFFFFF")
        canvas.drawCircle(w * 0.50f, bt - h * 0.04f, w * 0.032f, paint)
        paint.color = Color.parseColor("#1E293B")
        paint.strokeWidth = 2.5f
        canvas.drawLine(w * 0.50f, bt - h * 0.04f, w * 0.50f, bt - h * 0.058f, paint)
        canvas.drawLine(w * 0.50f, bt - h * 0.04f, w * 0.516f, bt - h * 0.036f, paint)

        // Upper windows
        for (i in 0..5) {
            val wx = bl + (br - bl) * (0.06f + i * 0.15f)
            paint.color = Color.parseColor("#1E3A5F")
            canvas.drawRoundRect(wx, bt + h * 0.04f, wx + w * 0.08f, bt + h * 0.12f, 6f, 6f, paint)
        }
        // Lower colonnade arches
        for (i in 0..4) {
            val ax = bl + (br - bl) * (0.08f + i * 0.18f)
            paint.color = Color.parseColor("#2B3A4A")
            canvas.drawRoundRect(ax, groundY - h * 0.14f, ax + w * 0.10f, groundY, 22f, 22f, paint)
        }

        // Campus lawn + wide central stone walkway
        paint.color = Color.parseColor("#2F5233")
        canvas.drawRect(0f, groundY, w, h, paint)
        val walkway = Path().apply {
            moveTo(w * 0.40f, groundY)
            lineTo(w * 0.60f, groundY)
            lineTo(w * 0.80f, h)
            lineTo(w * 0.20f, h)
            close()
        }
        paint.color = Color.parseColor("#CBD5E1")
        canvas.drawPath(walkway, paint)
    }

    private fun drawDhakaStreet(canvas: Canvas, w: Float, h: Float, groundY: Float, accent: Int, timeSec: Float, paint: Paint) {
        // Multi-story Dhaka apartment skyline
        val bColors = intArrayOf(
            Color.parseColor("#3B4252"),
            Color.parseColor("#7C4D3A"),
            Color.parseColor("#2E4057"),
            Color.parseColor("#5A6978"),
            Color.parseColor("#6D4C41")
        )
        val heights = floatArrayOf(0.32f, 0.40f, 0.28f, 0.44f, 0.34f)
        val bw = w / heights.size
        heights.forEachIndexed { i, hf ->
            val bh = h * hf
            paint.color = bColors[i % bColors.size]
            canvas.drawRect(i * bw + 2f, groundY - bh, (i + 1) * bw - 2f, groundY, paint)
            for (r in 0..4) {
                for (c in 0..1) {
                    val wx = i * bw + bw * (0.18f + c * 0.40f)
                    val wy = groundY - bh + h * 0.03f + r * (bh / 6f)
                    paint.color = if ((r + i + c) % 3 == 0) Color.parseColor("#FDE68A") else Color.parseColor("#1E293B")
                    canvas.drawRect(wx, wy, wx + bw * 0.24f, wy + h * 0.025f, paint)
                }
            }
        }
        // Overhead Dhaka cables
        paint.style = Paint.Style.STROKE
        paint.color = Color.argb(135, 15, 23, 42)
        paint.strokeWidth = 2f
        val wire = Path().apply {
            moveTo(0f, groundY - h * 0.22f)
            quadTo(w * 0.5f, groundY - h * 0.14f, w, groundY - h * 0.21f)
        }
        canvas.drawPath(wire, paint)
        paint.style = Paint.Style.FILL

        // Warm streetlamps
        val lampXs = floatArrayOf(w * 0.16f, w * 0.84f)
        lampXs.forEach { lx ->
            paint.color = Color.parseColor("#1F2937")
            canvas.drawRect(lx - 3f, groundY - h * 0.20f, lx + 3f, groundY, paint)
            drawSun(canvas, lx, groundY - h * 0.20f, w * 0.025f, Color.parseColor("#FEF08A"), Color.argb(75, 251, 191, 36), paint)
        }

        // Asphalt road & sidewalk
        paint.color = Color.parseColor("#94A3B8")
        canvas.drawRect(0f, groundY - h * 0.02f, w, groundY + h * 0.015f, paint)
        paint.color = Color.parseColor("#2C303A")
        canvas.drawRect(0f, groundY + h * 0.015f, w, h, paint)
        // Dashed lane markings
        paint.color = Color.parseColor("#F8FAFC")
        for (i in 0..5) {
            val dx = i * w * 0.20f - ((timeSec * 36f) % (w * 0.20f))
            canvas.drawRect(dx, groundY + h * 0.11f, dx + w * 0.10f, groundY + h * 0.125f, paint)
        }
        // Iconic colorful rickshaw silhouette cruising softly in background
        val rx = ((timeSec * 28f) % (w + 160f)) - 80f
        val ry = groundY + h * 0.005f
        paint.color = Color.parseColor("#E11D48")
        val hood = Path().apply {
            moveTo(rx - 22f, ry - 48f)
            quadTo(rx + 2f, ry - 68f, rx + 24f, ry - 44f)
            lineTo(rx + 18f, ry - 20f)
            lineTo(rx - 22f, ry - 20f)
            close()
        }
        canvas.drawPath(hood, paint)
        paint.color = Color.parseColor("#FACC15")
        canvas.drawRect(rx - 18f, ry - 22f, rx + 20f, ry - 12f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = accent
        paint.strokeWidth = 3f
        canvas.drawCircle(rx - 14f, ry - 8f, 12f, paint)
        canvas.drawCircle(rx + 28f, ry - 8f, 12f, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawUrbanApartment(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        // Warm indoor cream-blue wall paneling
        paint.color = Color.parseColor("#2A3F54")
        canvas.drawRect(0f, 0f, w, groundY, paint)
        paint.color = Color.parseColor("#1F3042")
        canvas.drawRect(0f, groundY - h * 0.12f, w, groundY, paint)

        // Wide balcony window looking out at evening Dhaka skyline
        val winL = w * 0.22f
        val winR = w * 0.78f
        val winT = h * 0.14f
        val winB = h * 0.50f
        paint.color = Color.parseColor("#0F172A")
        canvas.drawRoundRect(winL, winT, winR, winB, 14f, 14f, paint)
        // Tiny twinkling city buildings inside window
        for (i in 0..5) {
            val bx = winL + (winR - winL) * (i / 6f) + 4f
            val bh = (winB - winT) * (0.35f + (i % 3) * 0.18f)
            paint.color = Color.parseColor("#1E293B")
            canvas.drawRect(bx, winB - bh, bx + (winR - winL) / 7f, winB, paint)
            paint.color = if ((i + (timeSec * 0.8f).toInt()) % 2 == 0) Color.parseColor("#FDE68A") else Color.parseColor("#38BDF8")
            canvas.drawRect(bx + 6f, winB - bh + 10f, bx + 14f, winB - bh + 16f, paint)
        }
        paint.style = Paint.Style.STROKE
        paint.color = Color.parseColor("#94A3B8")
        paint.strokeWidth = 6f
        canvas.drawRoundRect(winL, winT, winR, winB, 14f, 14f, paint)
        canvas.drawLine(w * 0.5f, winT, w * 0.5f, winB, paint)
        paint.style = Paint.Style.FILL
        // Curtains
        paint.color = Color.parseColor("#9F1239")
        canvas.drawRect(winL - w * 0.05f, winT - 8f, winL + w * 0.05f, winB + h * 0.04f, paint)
        canvas.drawRect(winR - w * 0.05f, winT - 8f, winR + w * 0.05f, winB + h * 0.04f, paint)

        // Warm pendant ceiling lamp
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRect(w * 0.5f - 2f, 0f, w * 0.5f + 2f, h * 0.09f, paint)
        drawSun(canvas, w * 0.5f, h * 0.10f, w * 0.032f, Color.parseColor("#FEF08A"), Color.argb(65, 253, 224, 71), paint)

        // Sofa silhouette
        paint.color = Color.parseColor("#6D4C41")
        canvas.drawRoundRect(w * 0.24f, groundY - h * 0.09f, w * 0.76f, groundY, 16f, 16f, paint)

        // Hardwood floor
        paint.color = Color.parseColor("#3B2F2F")
        canvas.drawRect(0f, groundY, w, h, paint)
        paint.color = Color.parseColor("#4E3D3D")
        paint.strokeWidth = 2f
        for (i in 1..4) {
            val fy = groundY + i * (h - groundY) * 0.22f
            canvas.drawLine(0f, fy, w, fy, paint)
        }
    }

    private fun drawTeaStall(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        // Overhead shade tree canopy
        paint.color = Color.parseColor("#132A13")
        canvas.drawCircle(w * 0.18f, h * 0.20f, w * 0.22f, paint)
        canvas.drawCircle(w * 0.85f, h * 0.24f, w * 0.18f, paint)

        // Wooden tea stall (টং দোকান)
        val sl = w * 0.20f
        val sr = w * 0.80f
        val st = groundY - h * 0.26f
        paint.color = Color.parseColor("#4A3222")
        canvas.drawRect(sl, st, sr, groundY, paint)
        // Tin awning
        val awning = Path().apply {
            moveTo(sl - w * 0.06f, st + h * 0.04f)
            lineTo(sl + w * 0.02f, st - h * 0.05f)
            lineTo(sr - w * 0.02f, st - h * 0.05f)
            lineTo(sr + w * 0.06f, st + h * 0.04f)
            close()
        }
        paint.color = Color.parseColor("#334155")
        canvas.drawPath(awning, paint)
        // Glowing warm hanging bulb
        val sway = sin(timeSec * 2.1f) * 3f
        val bx = w * 0.5f + sway
        val by = st + h * 0.09f
        paint.color = Color.parseColor("#0F172A")
        paint.strokeWidth = 2.5f
        canvas.drawLine(w * 0.5f, st + h * 0.03f, bx, by, paint)
        drawSun(canvas, bx, by, w * 0.028f, Color.parseColor("#FEF08A"), Color.argb(120, 245, 158, 11), paint)

        // Tea counter & kettle
        paint.color = Color.parseColor("#6F4E37")
        canvas.drawRect(sl + w * 0.03f, groundY - h * 0.09f, sr - w * 0.03f, groundY - h * 0.065f, paint)
        paint.color = Color.parseColor("#CBD5E1")
        canvas.drawRoundRect(w * 0.42f, groundY - h * 0.13f, w * 0.49f, groundY - h * 0.09f, 8f, 8f, paint)
        paint.color = Color.parseColor("#F59E0B")
        canvas.drawRect(w * 0.55f, groundY - h * 0.115f, w * 0.58f, groundY - h * 0.09f, paint)

        // Street ground & bench
        paint.color = Color.parseColor("#2B2D2F")
        canvas.drawRect(0f, groundY, w, h, paint)
        paint.color = Color.parseColor("#5C4033")
        canvas.drawRect(w * 0.12f, groundY + h * 0.02f, w * 0.88f, groundY + h * 0.045f, paint)
    }

    private fun drawBazarLane(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        val shopColors = intArrayOf(
            Color.parseColor("#047857"),
            Color.parseColor("#B91C1C"),
            Color.parseColor("#D97706"),
            Color.parseColor("#0E7490")
        )
        val sw = w / shopColors.size
        shopColors.forEachIndexed { i, col ->
            val lx = i * sw
            paint.color = Color.parseColor("#3E2F2F")
            canvas.drawRect(lx + 4f, groundY - h * 0.28f, lx + sw - 4f, groundY, paint)
            // Warm glowing shop interior
            paint.color = Color.argb(115, 251, 191, 36)
            canvas.drawRect(lx + 12f, groundY - h * 0.18f, lx + sw - 12f, groundY, paint)
            // Colorful market awning
            val awn = Path().apply {
                moveTo(lx, groundY - h * 0.20f)
                lineTo(lx + 8f, groundY - h * 0.26f)
                lineTo(lx + sw - 8f, groundY - h * 0.26f)
                lineTo(lx + sw, groundY - h * 0.20f)
                close()
            }
            paint.color = col
            canvas.drawPath(awn, paint)
        }
        // Festive hanging lights string across lane
        paint.style = Paint.Style.STROKE
        paint.color = Color.parseColor("#1E293B")
        paint.strokeWidth = 2f
        val cable = Path().apply {
            moveTo(0f, groundY - h * 0.34f)
            quadTo(w * 0.5f, groundY - h * 0.27f, w, groundY - h * 0.34f)
        }
        canvas.drawPath(cable, paint)
        paint.style = Paint.Style.FILL
        for (i in 1..7) {
            val t = i / 8f
            val bx = w * t
            val by = groundY - h * (0.34f - 0.07f * 4f * t * (1f - t))
            val pulse = if ((i + (timeSec * 2f).toInt()) % 2 == 0) Color.parseColor("#FEF08A") else Color.parseColor("#FB923C")
            drawSun(canvas, bx, by + 4f, w * 0.012f, pulse, Color.argb(80, 253, 224, 71), paint)
        }

        // Cobblestone lane
        paint.color = Color.parseColor("#302B27")
        canvas.drawRect(0f, groundY, w, h, paint)
    }

    private fun drawPohelaBoishakh(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        drawSun(canvas, w * 0.50f, h * 0.24f, w * 0.11f, Color.parseColor("#FEF08A"), Color.argb(120, 239, 68, 68), paint)
        drawBirds(canvas, w, h, timeSec, Color.argb(180, 127, 29, 29), paint)

        // Festive red-and-white triangular buntings (বৈশাখী পতাকা)
        paint.style = Paint.Style.STROKE
        paint.color = Color.parseColor("#7F1D1D")
        paint.strokeWidth = 2.5f
        val rope = Path().apply {
            moveTo(0f, h * 0.18f)
            quadTo(w * 0.5f, h * 0.26f, w, h * 0.18f)
        }
        canvas.drawPath(rope, paint)
        paint.style = Paint.Style.FILL
        for (i in 0..8) {
            val t = (i + 0.5f) / 9f
            val bx = w * t
            val by = h * (0.18f + 0.08f * 4f * t * (1f - t))
            val sway = sin(timeSec * 3.5f + i) * 4f
            val flag = Path().apply {
                moveTo(bx - 12f, by)
                lineTo(bx + 12f, by)
                lineTo(bx + sway, by + 26f)
                close()
            }
            paint.color = if (i % 2 == 0) Color.parseColor("#FFFFFF") else Color.parseColor("#DC2626")
            canvas.drawPath(flag, paint)
        }

        // Traditional Mangal Shobhajatra arch backdrop
        paint.color = Color.parseColor("#FFFFFF")
        canvas.drawRect(w * 0.14f, groundY - h * 0.28f, w * 0.19f, groundY, paint)
        canvas.drawRect(w * 0.81f, groundY - h * 0.28f, w * 0.86f, groundY, paint)
        paint.color = Color.parseColor("#DC2626")
        canvas.drawRoundRect(w * 0.11f, groundY - h * 0.34f, w * 0.89f, groundY - h * 0.25f, 12f, 12f, paint)
        paint.color = Color.parseColor("#FDE047")
        for (i in 0..5) {
            canvas.drawCircle(w * (0.20f + i * 0.12f), groundY - h * 0.295f, w * 0.018f, paint)
        }

        // Warm festive ground with white alpana circle motifs
        paint.color = Color.parseColor("#7C2D12")
        canvas.drawRect(0f, groundY, w, h, paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.argb(200, 255, 255, 255)
        paint.strokeWidth = 3.5f
        canvas.drawOval(RectF(w * 0.18f, groundY + h * 0.03f, w * 0.82f, groundY + h * 0.20f), paint)
        canvas.drawOval(RectF(w * 0.30f, groundY + h * 0.06f, w * 0.70f, groundY + h * 0.17f), paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawEidFestival(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        // Twinkling night stars
        for (i in 0..22) {
            val sx = ((i * 83f) % w)
            val sy = ((i * 47f) % (h * 0.42f))
            val pulse = (140 + 115 * sin(timeSec * 3.2f + i)).toInt().coerceIn(60, 255)
            paint.color = Color.argb(pulse, 254, 240, 138)
            canvas.drawCircle(sx, sy, if (i % 3 == 0) 3.5f else 2f, paint)
        }
        // Crescent Eid moon
        val mx = w * 0.74f
        val my = h * 0.20f
        val mr = w * 0.085f
        drawSun(canvas, mx, my, mr, Color.parseColor("#FEF08A"), Color.argb(85, 253, 224, 71), paint)
        paint.color = Color.parseColor("#062C43")
        canvas.drawCircle(mx + mr * 0.38f, my - mr * 0.14f, mr * 0.86f, paint)

        // Mosque dome & twin minarets silhouette
        paint.color = Color.parseColor("#0F2933")
        canvas.drawRect(w * 0.20f, groundY - h * 0.18f, w * 0.80f, groundY, paint)
        canvas.drawArc(RectF(w * 0.32f, groundY - h * 0.34f, w * 0.68f, groundY - h * 0.06f), 180f, 180f, true, paint)
        canvas.drawRect(w * 0.14f, groundY - h * 0.36f, w * 0.19f, groundY, paint)
        canvas.drawRect(w * 0.81f, groundY - h * 0.36f, w * 0.86f, groundY, paint)
        paint.color = Color.parseColor("#F59E0B")
        canvas.drawCircle(w * 0.50f, groundY - h * 0.35f, w * 0.016f, paint)

        // Glowing Eid lanterns hanging across top
        for (i in 0..4) {
            val lx = w * (0.14f + i * 0.18f)
            val ly = h * (0.11f + (i % 2) * 0.04f) + sin(timeSec * 2.2f + i) * 3f
            paint.color = Color.parseColor("#F59E0B")
            paint.strokeWidth = 2f
            canvas.drawLine(lx, 0f, lx, ly, paint)
            drawSun(canvas, lx, ly + 8f, w * 0.018f, Color.parseColor("#FEF9C3"), Color.argb(110, 245, 158, 11), paint)
        }
        paint.color = Color.parseColor("#132A13")
        canvas.drawRect(0f, groundY, w, h, paint)
    }

    private fun drawMonsoonRain(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        // Dark lush monsoon rain clouds
        paint.color = Color.argb(190, 51, 65, 85)
        drawCloud(canvas, ((w * 0.24f + timeSec * 10f) % (w + 110f)) - 55f, h * 0.15f, w * 0.13f, 200, paint)
        drawCloud(canvas, ((w * 0.72f + timeSec * 8f) % (w + 110f)) - 55f, h * 0.18f, w * 0.12f, 200, paint)
        drawTreeLine(canvas, w, groundY, h * 0.18f, Color.parseColor("#064E3B"), paint)

        // Kadam flower tree (কদম গাছ) on the left
        paint.color = Color.parseColor("#3E2723")
        canvas.drawRect(w * 0.13f, groundY - h * 0.25f, w * 0.18f, groundY, paint)
        paint.color = Color.parseColor("#14532D")
        canvas.drawCircle(w * 0.155f, groundY - h * 0.28f, w * 0.12f, paint)
        paint.color = Color.parseColor("#FACC15")
        canvas.drawCircle(w * 0.11f, groundY - h * 0.27f, 7f, paint)
        canvas.drawCircle(w * 0.19f, groundY - h * 0.30f, 8f, paint)
        canvas.drawCircle(w * 0.16f, groundY - h * 0.22f, 6f, paint)

        // Rain-soaked shimmering ground & puddles
        paint.color = Color.parseColor("#1E3A2F")
        canvas.drawRect(0f, groundY, w, h, paint)
        paint.color = Color.argb(120, 125, 211, 252)
        val ripple = sin(timeSec * 5f) * 6f
        canvas.drawOval(RectF(w * 0.30f - ripple, groundY + h * 0.08f, w * 0.70f + ripple, groundY + h * 0.15f), paint)

        // Diagonal rain streaks
        paint.strokeWidth = 2.2f
        paint.color = Color.argb(145, 186, 230, 253)
        for (i in 0..34) {
            val rx = ((i * 53f + timeSec * 140f) % (w + 40f)) - 20f
            val ry = ((i * 67f + timeSec * 420f) % h)
            canvas.drawLine(rx, ry, rx - 8f, ry + 26f, paint)
        }
    }

    private fun drawWinterMorning(canvas: Canvas, w: Float, h: Float, groundY: Float, timeSec: Float, paint: Paint) {
        // Soft misty golden winter sun
        drawSun(canvas, w * 0.68f, h * 0.28f, w * 0.10f, Color.parseColor("#FEF3C7"), Color.argb(95, 253, 230, 138), paint)
        drawTreeLine(canvas, w, groundY, h * 0.14f, Color.argb(150, 71, 85, 105), paint)

        val sway = sin(timeSec * 1.1f)
        // Date palm tree (খেজুর গাছ) with sap pot (রসের হাঁড়ি)
        drawPalmTree(canvas, w * 0.20f, groundY, h * 0.36f, w * 0.05f, paint, sway)
        paint.color = Color.parseColor("#92400E")
        canvas.drawCircle(w * 0.235f, groundY - h * 0.25f, w * 0.024f, paint)

        // Bright golden mustard flower field (সরিষা ফুলের ক্ষেত)
        paint.color = Color.parseColor("#65A30D")
        canvas.drawRect(0f, groundY, w, h, paint)
        paint.color = Color.parseColor("#FACC15")
        canvas.drawRect(0f, groundY + h * 0.02f, w, h * 0.90f, paint)
        for (i in 0..18) {
            val fx = (i / 18f) * w
            val fy = groundY + h * (0.04f + (i % 3) * 0.045f)
            paint.color = Color.parseColor("#FEF08A")
            canvas.drawCircle(fx, fy, 4.5f, paint)
        }

        // Drifting morning mist bands (কুয়াশা)
        for (m in 0..2) {
            val my = groundY - h * (0.02f + m * 0.06f)
            val mx = sin(timeSec * 0.5f + m) * w * 0.06f
            paint.color = Color.argb(72 - m * 14, 241, 245, 249)
            canvas.drawOval(RectF(-w * 0.15f + mx, my - 24f, w * 1.15f + mx, my + 24f), paint)
        }
    }
}
