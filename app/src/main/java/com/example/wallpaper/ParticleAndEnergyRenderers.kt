package com.example.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Renders the 3 Particle & Depth styles and 3 Optical & Energy styles.
 */
internal class ParticleAndEnergyRenderers {

    private data class ParticleNode(
        val normX: Float, val normY: Float, val radiusFrac: Float, val depth: Float,
        val speedY: Float, val driftFreq: Float, val driftAmp: Float, val phase: Float, val colorSlot: Int
    )

    private data class RainStreak(
        val normX: Float, val normY: Float, val lengthFrac: Float,
        val depth: Float, val speed: Float, val colorSlot: Int
    )

    private val starNodes = List(44) { idx ->
        val seed = idx * 1.6180339f
        val depth = when {
            idx < 14 -> 0.18f + (idx % 3) * 0.06f
            idx < 30 -> 0.44f + (idx % 5) * 0.06f
            else -> 0.76f + (idx % 4) * 0.06f
        }
        val radius = when {
            idx < 14 -> 0.044f + (idx % 3) * 0.020f
            idx < 30 -> 0.015f + (idx % 4) * 0.007f
            else -> 0.009f + (idx % 3) * 0.005f
        }
        ParticleNode(
            normX = (seed * 37.3f) % 1.0f,
            normY = (seed * 73.7f) % 1.0f,
            radiusFrac = radius,
            depth = depth,
            speedY = 0.014f + depth * 0.022f,
            driftFreq = 0.45f + (idx % 5) * 0.18f,
            driftAmp = 0.018f + (idx % 3) * 0.012f,
            phase = seed * 2.5f,
            colorSlot = idx % 3
        )
    }

    private val fireflyNodes = List(26) { idx ->
        val seed = (idx + 3) * 2.2360679f
        val depth = 0.28f + (idx % 6) * 0.13f
        ParticleNode(
            normX = (seed * 19.7f) % 1.0f,
            normY = (seed * 41.3f) % 1.0f,
            radiusFrac = 0.012f + depth * 0.014f,
            depth = depth,
            speedY = 0.25f + (idx % 4) * 0.14f,
            driftFreq = 0.35f + (idx % 5) * 0.15f,
            driftAmp = 0.08f + (idx % 3) * 0.04f,
            phase = seed * 3.1f,
            colorSlot = idx % 3
        )
    }

    private val rainStreaks = List(38) { idx ->
        val seed = (idx + 7) * 1.7320508f
        val depth = 0.22f + (idx % 5) * 0.18f
        RainStreak(
            normX = (seed * 29.1f) % 1.0f,
            normY = (seed * 53.9f) % 1.0f,
            lengthFrac = 0.07f + depth * 0.14f,
            depth = depth,
            speed = 0.18f + depth * 0.42f,
            colorSlot = idx % 3
        )
    }

    private val screenX = FloatArray(starNodes.size)
    private val screenY = FloatArray(starNodes.size)

    // 10. Glowing Starfield
    fun drawGlowingStarfield(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val margin = f.minDim * 0.14f
        val spanH = f.h + margin * 2f
        val touchRadius = f.minDim * 0.34f

        for (i in starNodes.indices) {
            val node = starNodes[i]
            val driftX = sin(f.time * node.driftFreq + node.phase) * f.w * node.driftAmp
            val rawY = ((node.normY - f.time * node.speedY) % 1f + 1f) % 1f
            var px = node.normX * f.w + driftX + f.tiltX * f.maxShift * 1.25f * node.depth
            var py = rawY * spanH - margin + f.tiltY * f.maxShift * 1.25f * node.depth

            if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                val dx = px - f.touch.pointerX
                val dy = py - f.touch.pointerY
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                if (dist < touchRadius) {
                    val push = (1f - dist / touchRadius) * f.touch.pointerStrength
                    px += (dx / dist) * f.minDim * 0.11f * node.depth * push
                    py += (dy / dist) * f.minDim * 0.11f * node.depth * push
                }
            }
            screenX[i] = px
            screenY[i] = py
        }

        // Constellation lines
        val linkThreshold = f.minDim * 0.24f
        s.linePaint.strokeWidth = (1.1f * (f.minDim / 420f)).coerceAtLeast(1f)
        for (i in 14 until 30) {
            for (j in i + 1 until 30) {
                val dist = hypot(screenX[i] - screenX[j], screenY[i] - screenY[j])
                if (dist < linkThreshold) {
                    val alpha = s.scaledAlpha(((1f - dist / linkThreshold) * 68f).toInt(), f.palette)
                    s.linePaint.color = ColorUtils.setAlphaComponent(f.palette.primary, alpha)
                    canvas.drawLine(screenX[i], screenY[i], screenX[j], screenY[j], s.linePaint)
                }
            }
        }

        for (i in starNodes.indices) {
            val node = starNodes[i]
            val cx = screenX[i]
            val cy = screenY[i]
            val twinkle = 0.80f + 0.24f * sin(f.time * 2.1f + node.phase)
            val r = node.radiusFrac * f.minDim * twinkle
            val color = s.pickColor(f.palette, node.colorSlot)

            val bloomR = r * if (node.depth < 0.35f) 2.2f else 3.2f
            val centerAlpha = s.scaledAlpha(if (node.depth < 0.35f) 88 else 215, f.palette)

            s.glowPaint.shader = RadialGradient(
                cx, cy, bloomR,
                intArrayOf(
                    ColorUtils.setAlphaComponent(f.palette.highlight, centerAlpha),
                    ColorUtils.setAlphaComponent(color, (centerAlpha * 0.58f).toInt()),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.38f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, bloomR, s.glowPaint)

            if (node.depth >= 0.4f) {
                s.fillPaint.shader = null
                s.fillPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, (150 + node.depth * 90).toInt())
                canvas.drawCircle(cx, cy, r * 0.40f, s.fillPaint)
            }
        }
        s.glowPaint.shader = null
    }

    // 11. Firefly Drift
    fun drawFireflyDrift(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val touchRadius = f.minDim * 0.38f
        s.linePaint.shader = null

        for (fly in fireflyNodes) {
            val color = s.pickColor(f.palette, fly.colorSlot)
            val pulse = 0.5f + 0.5f * sin(f.time * 2.4f + fly.phase)
            val r = fly.radiusFrac * f.minDim * (0.75f + pulse * 0.45f)

            // Draw short fading glow trail behind each firefly
            val trailSteps = 4
            var headX = 0f
            var headY = 0f
            for (step in trailSteps downTo 0) {
                val tSample = f.time - step * 0.08f
                var px = (fly.normX + sin(tSample * fly.driftFreq + fly.phase) * fly.driftAmp) * f.w +
                    f.tiltX * f.maxShift * fly.depth
                var py = (fly.normY + cos(tSample * fly.speedY + fly.phase * 1.3f) * fly.driftAmp) * f.h +
                    f.tiltY * f.maxShift * fly.depth

                if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                    val dx = px - f.touch.pointerX
                    val dy = py - f.touch.pointerY
                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                    if (dist < touchRadius) {
                        val pull = (1f - dist / touchRadius) * f.touch.pointerStrength
                        // Fireflies swirl softly around finger
                        px += (-dy / dist) * f.minDim * 0.06f * pull
                        py += (dx / dist) * f.minDim * 0.06f * pull
                    }
                }
                if (step == 0) {
                    headX = px
                    headY = py
                } else {
                    val trailFrac = 1f - (step.toFloat() / (trailSteps + 1))
                    s.fillPaint.shader = null
                    s.fillPaint.color = ColorUtils.setAlphaComponent(
                        color,
                        s.scaledAlpha((trailFrac * 95f * (0.5f + pulse * 0.5f)).toInt(), f.palette)
                    )
                    canvas.drawCircle(px, py, r * trailFrac * 0.9f, s.fillPaint)
                }
            }

            // Luminous head halo
            val haloAlpha = s.scaledAlpha((130 + pulse * 115).toInt().coerceAtMost(245), f.palette)
            s.glowPaint.shader = RadialGradient(
                headX, headY, r * 3.8f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(f.palette.highlight, haloAlpha),
                    ColorUtils.setAlphaComponent(color, (haloAlpha * 0.55f).toInt()),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(headX, headY, r * 3.8f, s.glowPaint)

            s.fillPaint.shader = null
            s.fillPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, (175 + pulse * 75).toInt())
            canvas.drawCircle(headX, headY, r * 0.45f, s.fillPaint)
        }
        s.glowPaint.shader = null
    }

    // 12. Minimal Rain
    fun drawMinimalRain(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val slantX = f.tiltX * f.minDim * 0.14f
        val touchRadius = f.minDim * 0.32f

        for (drop in rainStreaks) {
            val len = drop.lengthFrac * f.h
            val spanY = f.h + len * 2f
            val progress = ((drop.normY + f.time * drop.speed) % 1f + 1f) % 1f
            var x2 = drop.normX * f.w + f.tiltX * f.maxShift * drop.depth
            val y2 = progress * spanY - len

            if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                val dx = x2 - f.touch.pointerX
                val dy = y2 - f.touch.pointerY
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                if (dist < touchRadius) {
                    val deflect = (1f - dist / touchRadius) * f.touch.pointerStrength
                    x2 += (if (dx >= 0f) 1f else -1f) * f.minDim * 0.08f * deflect
                }
            }

            val x1 = x2 - slantX * drop.depth
            val y1 = y2 - len
            val color = s.pickColor(f.palette, drop.colorSlot)
            val headAlpha = s.scaledAlpha((95 + drop.depth * 145).toInt().coerceAtMost(245), f.palette)

            s.linePaint.strokeWidth = (1.4f + drop.depth * 2.8f) * (f.minDim / 420f).coerceAtLeast(1f)
            s.linePaint.shader = LinearGradient(
                x1, y1, x2, y2,
                intArrayOf(
                    Color.TRANSPARENT,
                    ColorUtils.setAlphaComponent(color, (headAlpha * 0.7f).toInt()),
                    ColorUtils.setAlphaComponent(f.palette.highlight, headAlpha)
                ),
                floatArrayOf(0f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(x1, y1, x2, y2, s.linePaint)

            // Tip droplet glow
            s.fillPaint.shader = null
            s.fillPaint.color = ColorUtils.setAlphaComponent(f.palette.highlight, headAlpha)
            canvas.drawCircle(x2, y2, s.linePaint.strokeWidth * 0.65f, s.fillPaint)
        }
        s.linePaint.shader = null
    }

    // 13. Neon Pulse Rings
    fun drawNeonPulseRings(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val ringCount = 7
        val maxR = max(f.w, f.h) * 0.68f
        val baseCx = f.w * 0.5f
        val baseCy = f.h * 0.48f

        for (i in 0 until ringCount) {
            val phase = ((f.time * 0.24f + i.toFloat() / ringCount) % 1f + 1f) % 1f
            val radius = maxR * (0.06f + phase * phase * 0.94f)
            val depth = 0.25f + phase * 0.75f
            val cx = baseCx + f.tiltX * f.maxShift * depth
            val cy = baseCy + f.tiltY * f.maxShift * depth

            val fade = sin(phase * PI.toFloat()).coerceIn(0f, 1f)
            val c1 = s.pickColor(f.palette, i)
            val c2 = s.pickColor(f.palette, i + 1)
            val alpha = s.scaledAlpha((fade * 215f).toInt(), f.palette)

            // Outer neon bloom ring
            s.strokePaint.strokeWidth = f.minDim * (0.022f + phase * 0.018f)
            s.strokePaint.shader = s.buildGradientShader(
                cx, cy, radius, radius, radius,
                intArrayOf(
                    ColorUtils.setAlphaComponent(c1, (alpha * 0.35f).toInt()),
                    ColorUtils.setAlphaComponent(c2, (alpha * 0.22f).toInt()),
                    ColorUtils.setAlphaComponent(c1, (alpha * 0.35f).toInt())
                ),
                f.palette.gradientType,
                f.palette.gradientAngleDeg + i * 35f,
                f.time,
                s.isFlowAnimated(f.palette)
            )
            canvas.drawCircle(cx, cy, radius, s.strokePaint)

            // Crisp core neon ring
            s.strokePaint.strokeWidth = (1.6f + (1f - phase) * 2.8f) * (f.minDim / 420f).coerceAtLeast(1f)
            s.strokePaint.shader = null
            s.strokePaint.color = ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(c1, f.palette.highlight, 0.45f),
                alpha
            )
            canvas.drawCircle(cx, cy, radius, s.strokePaint)
        }

        // Center energy emitter
        val centerR = f.minDim * 0.14f
        s.glowPaint.shader = RadialGradient(
            baseCx + f.tiltX * f.maxShift * 0.2f,
            baseCy + f.tiltY * f.maxShift * 0.2f,
            centerR,
            intArrayOf(
                ColorUtils.setAlphaComponent(f.palette.highlight, s.scaledAlpha(210, f.palette)),
                ColorUtils.setAlphaComponent(f.palette.primary, s.scaledAlpha(80, f.palette)),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(
            baseCx + f.tiltX * f.maxShift * 0.2f,
            baseCy + f.tiltY * f.maxShift * 0.2f,
            centerR,
            s.glowPaint
        )
        s.clearShaders()
    }

    // 14. Prism Beams
    fun drawPrismBeams(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val beamCount = 7
        val diag = hypot(f.w, f.h) * 1.25f
        val baseAngle = f.palette.gradientAngleDeg + f.tiltX * 26f + sin(f.time * 0.35f) * 8f

        for (i in 0 until beamCount) {
            val ratio = (i.toFloat() / (beamCount - 1)) - 0.5f
            val depth = 0.25f + (i.toFloat() / (beamCount - 1)) * 0.75f
            val beamWidth = f.minDim * (0.09f + (i % 3) * 0.045f)
            val offsetAlongNormal = ratio * f.minDim * 0.95f +
                sin(f.time * (0.45f + i * 0.08f) + i) * f.minDim * 0.05f +
                f.tiltY * f.maxShift * depth

            val c1 = s.pickColor(f.palette, i)
            val c2 = s.pickColor(f.palette, i + 1)
            val alpha = s.scaledAlpha((85 + (1f - kotlin.math.abs(ratio)) * 105f).toInt(), f.palette)

            canvas.save()
            canvas.translate(f.w * 0.5f + f.tiltX * f.maxShift * depth * 0.6f, f.h * 0.5f)
            canvas.rotate(baseAngle + ratio * 16f)

            s.fillPaint.shader = LinearGradient(
                0f, offsetAlongNormal - beamWidth * 0.5f,
                0f, offsetAlongNormal + beamWidth * 0.5f,
                intArrayOf(
                    Color.TRANSPARENT,
                    ColorUtils.setAlphaComponent(c1, alpha),
                    ColorUtils.setAlphaComponent(f.palette.highlight, (alpha * 0.95f).toInt()),
                    ColorUtils.setAlphaComponent(c2, (alpha * 0.75f).toInt()),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.32f, 0.5f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            s.rectF.set(-diag * 0.5f, offsetAlongNormal - beamWidth * 0.5f, diag * 0.5f, offsetAlongNormal + beamWidth * 0.5f)
            canvas.drawRect(s.rectF, s.fillPaint)
            canvas.restore()
        }
        s.fillPaint.shader = null
    }

    // 15. Topographic Contour
    fun drawTopographicContour(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val contourCount = 13
        val steps = 48
        val overshoot = f.maxShift * 1.4f + f.minDim * 0.14f

        s.strokePaint.shader = null
        for (i in 0 until contourCount) {
            val ratio = i.toFloat() / (contourCount - 1)
            val depth = 0.20f + ratio * 0.80f
            val baseY = f.h * (0.08f + ratio * 0.84f) + f.tiltY * f.maxShift * depth
            val shiftX = f.tiltX * f.maxShift * 1.25f * depth

            s.pathA.reset()
            for (step in 0..steps) {
                val u = step.toFloat() / steps
                val x = -overshoot + u * (f.w + overshoot * 2f)
                val wx = x - shiftX
                // Layered elevation harmonics simulating topographic ridges
                var elevation =
                    sin(wx * (2.2f * PI.toFloat() / f.w) + ratio * 4.2f + f.time * 0.42f) * f.minDim * 0.055f +
                    cos(wx * (4.8f * PI.toFloat() / f.w) - ratio * 5.8f - f.time * 0.31f) * f.minDim * 0.028f +
                    sin(wx * (7.5f * PI.toFloat() / f.w) + ratio * 2.5f + f.time * 0.22f) * f.minDim * 0.014f

                if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                    val dist = hypot(x - f.touch.pointerX, (baseY + elevation) - f.touch.pointerY)
                    val radius = f.minDim * 0.36f
                    if (dist < radius) {
                        val peak = (1f - dist / radius) * f.touch.pointerStrength
                        elevation -= f.minDim * 0.065f * peak
                    }
                }

                val y = baseY + elevation
                if (step == 0) s.pathA.moveTo(x, y) else s.pathA.lineTo(x, y)
            }

            val isIndexContour = i % 3 == 0
            val color = ColorUtils.blendARGB(
                s.pickColor(f.palette, i / 4),
                s.pickColor(f.palette, i / 4 + 1),
                (i % 4) / 4f
            )
            val alpha = s.scaledAlpha(if (isIndexContour) 215 else 110, f.palette)
            s.strokePaint.strokeWidth = (if (isIndexContour) 2.6f else 1.25f) * (f.minDim / 420f).coerceAtLeast(1f)
            s.strokePaint.color = ColorUtils.setAlphaComponent(
                if (isIndexContour) ColorUtils.blendARGB(color, f.palette.highlight, 0.35f) else color,
                alpha
            )
            canvas.drawPath(s.pathA, s.strokePaint)
        }
    }
}
