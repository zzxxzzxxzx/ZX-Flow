package com.example.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import com.example.data.GradientType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renders the 4 Organic & Flow styles and 5 Geometric & Material 3 styles.
 */
internal object OrganicAndGeometricRenderers {

    private data class ShapeNode(
        val normX: Float, val normY: Float, val radiusFrac: Float, val depth: Float,
        val kind: Int, val baseAngle: Float, val rotSpeed: Float, val phase: Float, val colorSlot: Int
    )

    private data class BlobNode(
        val normX: Float, val normY: Float, val radiusFrac: Float, val depth: Float,
        val freqX: Float, val freqY: Float, val phase: Float, val colorSlot: Int
    )

    private data class OrbitRingNode(
        val radiusFrac: Float, val depth: Float, val strokeFrac: Float,
        val tiltSkew: Float, val speed: Float, val nodeCount: Int, val phase: Float, val colorSlot: Int
    )

    private val shapeNodes = listOf(
        ShapeNode(0.20f, 0.22f, 0.22f, 0.20f, 3, 0f, 0.05f, 0.2f, 1),
        ShapeNode(0.82f, 0.72f, 0.26f, 0.24f, 3, 0f, -0.04f, 1.4f, 2),
        ShapeNode(0.55f, 0.48f, 0.20f, 0.28f, 2, 15f, 0.08f, 2.1f, 0),
        ShapeNode(0.26f, 0.56f, 0.14f, 0.46f, 0, 18f, 0.10f, 0.7f, 0),
        ShapeNode(0.75f, 0.28f, 0.15f, 0.52f, 1, -34f, -0.09f, 1.9f, 1),
        ShapeNode(0.50f, 0.80f, 0.13f, 0.55f, 4, 45f, 0.11f, 3.0f, 2),
        ShapeNode(0.16f, 0.84f, 0.09f, 0.58f, 2, 0f, -0.14f, 4.2f, 0),
        ShapeNode(0.85f, 0.49f, 0.10f, 0.62f, 0, -22f, 0.12f, 5.1f, 2),
        ShapeNode(0.38f, 0.33f, 0.115f, 0.80f, 1, 32f, 0.14f, 0.9f, 0),
        ShapeNode(0.67f, 0.61f, 0.105f, 0.88f, 4, 24f, -0.15f, 2.6f, 1),
        ShapeNode(0.28f, 0.71f, 0.075f, 0.94f, 3, 0f, 0.16f, 3.8f, 2),
        ShapeNode(0.61f, 0.21f, 0.068f, 0.98f, 2, 10f, -0.18f, 4.7f, 0)
    )

    private val blobNodes = listOf(
        BlobNode(0.26f, 0.28f, 0.30f, 0.30f, 0.42f, 0.31f, 0.4f, 0),
        BlobNode(0.74f, 0.34f, 0.28f, 0.48f, 0.35f, 0.46f, 1.6f, 1),
        BlobNode(0.48f, 0.62f, 0.33f, 0.62f, 0.29f, 0.39f, 2.8f, 2),
        BlobNode(0.24f, 0.76f, 0.24f, 0.78f, 0.51f, 0.33f, 4.0f, 1),
        BlobNode(0.78f, 0.74f, 0.26f, 0.92f, 0.44f, 0.48f, 5.1f, 0)
    )

    private val orbitRings = listOf(
        OrbitRingNode(0.44f, 0.24f, 0.006f, 0.92f, 0.18f, 2, 0.3f, 2),
        OrbitRingNode(0.35f, 0.42f, 0.008f, 0.88f, -0.26f, 3, 1.4f, 1),
        OrbitRingNode(0.26f, 0.62f, 0.010f, 0.94f, 0.38f, 2, 2.7f, 0),
        OrbitRingNode(0.17f, 0.82f, 0.012f, 0.90f, -0.52f, 2, 4.1f, 2),
        OrbitRingNode(0.09f, 0.96f, 0.014f, 0.96f, 0.68f, 1, 5.2f, 0)
    )

    // 1. Aurora Flow
    fun drawAuroraFlow(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val ribbonCount = 5
        val steps = 36
        val overshoot = f.maxShift * 1.5f + f.minDim * 0.16f

        for (i in 0 until ribbonCount) {
            val depth = 0.25f + (i.toFloat() / (ribbonCount - 1)) * 0.75f
            val centerY = f.h * (0.20f + i * 0.145f) + f.tiltY * f.maxShift * depth
            val shiftX = f.tiltX * f.maxShift * 1.15f * depth
            val bandHeight = f.minDim * (0.22f + (i % 2) * 0.08f)

            val c1 = s.pickColor(f.palette, i)
            val c2 = s.pickColor(f.palette, i + 1)
            val c3 = s.pickColor(f.palette, i + 2)

            s.pathA.reset()
            for (step in 0..steps) {
                val t = step.toFloat() / steps
                val x = -overshoot + t * (f.w + overshoot * 2f)
                val wx = x - shiftX
                var y = centerY +
                    sin(wx * (2.1f * PI.toFloat() / f.w) + f.time * (0.42f + i * 0.09f) + i * 1.1f) * f.minDim * 0.09f +
                    cos(wx * (3.7f * PI.toFloat() / f.w) - f.time * 0.33f + i) * f.minDim * 0.04f

                if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                    val dist = hypot(x - f.touch.pointerX, y - f.touch.pointerY)
                    val radius = f.minDim * 0.4f
                    if (dist < radius) {
                        val wave = (1f - dist / radius) * f.touch.pointerStrength
                        y += sin(dist * 0.03f - f.time * 5f) * f.minDim * 0.035f * wave
                    }
                }
                if (step == 0) s.pathA.moveTo(x, y - bandHeight * 0.5f)
                else s.pathA.lineTo(x, y - bandHeight * 0.5f)
            }
            for (step in steps downTo 0) {
                val t = step.toFloat() / steps
                val x = -overshoot + t * (f.w + overshoot * 2f)
                val wx = x - shiftX
                val y = centerY +
                    sin(wx * (2.1f * PI.toFloat() / f.w) + f.time * (0.42f + i * 0.09f) + i * 1.1f) * f.minDim * 0.09f +
                    cos(wx * (3.7f * PI.toFloat() / f.w) - f.time * 0.33f + i) * f.minDim * 0.04f
                s.pathA.lineTo(x, y + bandHeight * 0.5f)
            }
            s.pathA.close()

            val alphaMain = s.scaledAlpha((105 + i * 18).coerceAtMost(185), f.palette)
            val gradColors = if (f.palette.useThreeStops) {
                intArrayOf(
                    ColorUtils.setAlphaComponent(c1, 18),
                    ColorUtils.setAlphaComponent(c2, alphaMain),
                    ColorUtils.setAlphaComponent(c3, (alphaMain * 0.9f).toInt()),
                    ColorUtils.setAlphaComponent(c1, 18)
                )
            } else {
                intArrayOf(
                    ColorUtils.setAlphaComponent(c1, 18),
                    ColorUtils.setAlphaComponent(c2, alphaMain),
                    ColorUtils.setAlphaComponent(c1, 18)
                )
            }

            s.fillPaint.shader = s.buildGradientShader(
                cx = f.w * 0.5f + shiftX * 0.3f,
                cy = centerY,
                halfW = f.w * 0.55f,
                halfH = bandHeight * 0.7f,
                radius = f.w * 0.65f,
                colors = gradColors,
                type = f.palette.gradientType,
                angleDeg = f.palette.gradientAngleDeg + i * 18f,
                timeSec = f.time,
                animatedFlow = s.isFlowAnimated(f.palette)
            )
            canvas.drawPath(s.pathA, s.fillPaint)
        }
        s.fillPaint.shader = null
    }

    // 2. Layered Sine Waves
    fun drawLayeredSineWaves(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val layerCount = 6
        val steps = 42
        val overshoot = f.maxShift * 1.4f + f.minDim * 0.12f

        for (layer in 0 until layerCount) {
            val depth = 0.22f + (layer.toFloat() / (layerCount - 1)) * 0.78f
            val baseY = f.h * (0.24f + layer * 0.12f) + f.tiltY * f.maxShift * depth
            val shiftX = f.tiltX * f.maxShift * 1.2f * depth

            val c1 = s.pickColor(f.palette, layer)
            val c2 = s.pickColor(f.palette, layer + 1)
            val topColor = ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(c1, f.palette.highlight, 0.18f),
                s.scaledAlpha((118 + layer * 20).coerceAtMost(232), f.palette)
            )
            val bottomColor = ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(c2, f.palette.backgroundBottom, 0.55f),
                s.scaledAlpha((165 + layer * 14).coerceAtMost(242), f.palette)
            )

            val amp1 = f.minDim * (0.042f + layer * 0.008f)
            val amp2 = f.minDim * 0.022f
            val freq1 = (1.6f + layer * 0.35f) * PI.toFloat() / f.w
            val freq2 = (2.8f + layer * 0.4f) * PI.toFloat() / f.w
            val speed = 0.55f + layer * 0.14f
            val phase = layer * 1.25f

            s.pathA.reset()
            s.pathB.reset()

            for (step in 0..steps) {
                val t = step.toFloat() / steps
                val x = -overshoot + t * (f.w + overshoot * 2f)
                val wx = x - shiftX
                var y = baseY +
                    sin(wx * freq1 + f.time * speed + phase) * amp1 +
                    cos(wx * freq2 - f.time * speed * 0.7f + phase * 0.6f) * amp2

                if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                    val dist = hypot(x - f.touch.pointerX, y - f.touch.pointerY)
                    val influence = f.minDim * 0.36f
                    if (dist < influence) {
                        val lift = (1f - dist / influence) * f.touch.pointerStrength
                        y -= f.minDim * 0.045f * depth * lift
                    }
                }
                if (step == 0) {
                    s.pathA.moveTo(x, y)
                    s.pathB.moveTo(x, y)
                } else {
                    s.pathA.lineTo(x, y)
                    s.pathB.lineTo(x, y)
                }
            }
            s.pathA.lineTo(f.w + overshoot, f.h + overshoot)
            s.pathA.lineTo(-overshoot, f.h + overshoot)
            s.pathA.close()

            s.fillPaint.shader = s.buildGradientShader(
                cx = f.w * 0.5f,
                cy = (baseY + f.h) * 0.5f,
                halfW = f.w * 0.5f,
                halfH = (f.h - baseY).coerceAtLeast(f.minDim * 0.2f) * 0.5f,
                radius = max(f.w, f.h) * 0.65f,
                colors = intArrayOf(topColor, bottomColor),
                type = if (f.palette.gradientType == GradientType.SWEEP) GradientType.LINEAR else f.palette.gradientType,
                angleDeg = f.palette.gradientAngleDeg,
                timeSec = f.time,
                animatedFlow = s.isFlowAnimated(f.palette)
            )
            canvas.drawPath(s.pathA, s.fillPaint)

            s.strokePaint.shader = null
            s.strokePaint.strokeWidth = (1.6f + depth * 2.1f) * (f.minDim / 420f).coerceAtLeast(1f)
            s.strokePaint.color = ColorUtils.setAlphaComponent(
                f.palette.highlight,
                s.scaledAlpha((85 + layer * 22).coerceAtMost(215), f.palette)
            )
            canvas.drawPath(s.pathB, s.strokePaint)
        }
        s.fillPaint.shader = null
    }

    // 3. Liquid Blobs
    fun drawLiquidBlobs(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val touchRadius = f.minDim * 0.42f
        val segments = 32

        for (blob in blobNodes) {
            val driftX = sin(f.time * blob.freqX + blob.phase) * f.minDim * 0.08f
            val driftY = cos(f.time * blob.freqY + blob.phase * 1.2f) * f.minDim * 0.09f
            var cx = blob.normX * f.w + f.tiltX * f.maxShift * blob.depth + driftX
            var cy = blob.normY * f.h + f.tiltY * f.maxShift * blob.depth + driftY
            var baseR = blob.radiusFrac * f.minDim

            if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                val dx = cx - f.touch.pointerX
                val dy = cy - f.touch.pointerY
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                if (dist < touchRadius) {
                    val push = (1f - dist / touchRadius) * f.touch.pointerStrength
                    cx += (dx / dist) * f.minDim * 0.075f * push
                    cy += (dy / dist) * f.minDim * 0.075f * push
                    baseR *= (1f + 0.14f * push)
                }
            }

            val c1 = s.pickColor(f.palette, blob.colorSlot)
            val c2 = s.pickColor(f.palette, blob.colorSlot + 1)

            // Soft organic ambient halo
            s.glowPaint.shader = RadialGradient(
                cx, cy, baseR * 1.65f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(c1, s.scaledAlpha(72, f.palette)),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, baseR * 1.65f, s.glowPaint)

            // Deformed organic metaball contour
            s.pathA.reset()
            for (i in 0..segments) {
                val theta = (i.toFloat() / segments) * (2f * PI.toFloat())
                val wobble = 1f +
                    0.14f * sin(theta * 3f + f.time * 1.1f + blob.phase) +
                    0.09f * cos(theta * 4f - f.time * 0.85f + blob.phase * 0.7f)
                val r = baseR * wobble
                val px = cx + cos(theta) * r
                val py = cy + sin(theta) * r
                if (i == 0) s.pathA.moveTo(px, py) else s.pathA.lineTo(px, py)
            }
            s.pathA.close()

            val fillAlpha = s.scaledAlpha((135 + blob.depth * 80).toInt().coerceAtMost(220), f.palette)
            s.fillPaint.shader = s.buildGradientShader(
                cx = cx - baseR * 0.15f,
                cy = cy - baseR * 0.15f,
                halfW = baseR,
                halfH = baseR,
                radius = baseR * 1.35f,
                colors = intArrayOf(
                    ColorUtils.setAlphaComponent(ColorUtils.blendARGB(c1, f.palette.highlight, 0.25f), fillAlpha),
                    ColorUtils.setAlphaComponent(c2, (fillAlpha * 0.65f).toInt())
                ),
                type = f.palette.gradientType,
                angleDeg = f.palette.gradientAngleDeg + blob.phase * 40f,
                timeSec = f.time,
                animatedFlow = s.isFlowAnimated(f.palette)
            )
            canvas.drawPath(s.pathA, s.fillPaint)
        }
        s.fillPaint.shader = null
        s.glowPaint.shader = null
    }

    // 4. Silk Mesh
    fun drawSilkMesh(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val strandCount = 16
        val steps = 38
        val overshoot = f.maxShift * 1.2f + f.minDim * 0.1f

        for (i in 0 until strandCount) {
            val ratio = i.toFloat() / (strandCount - 1)
            val depth = 0.25f + ratio * 0.75f
            val baseY = f.h * (0.14f + ratio * 0.72f) + f.tiltY * f.maxShift * depth
            val shiftX = f.tiltX * f.maxShift * 1.3f * depth

            s.pathA.reset()
            for (step in 0..steps) {
                val u = step.toFloat() / steps
                val x = -overshoot + u * (f.w + overshoot * 2f)
                val wx = x - shiftX
                val envelope = sin(u * PI.toFloat())
                var y = baseY +
                    sin(wx * (2.6f * PI.toFloat() / f.w) + f.time * 0.75f + ratio * 3.8f) * f.minDim * 0.11f * envelope +
                    cos(wx * (4.2f * PI.toFloat() / f.w) - f.time * 0.55f - ratio * 2.2f) * f.minDim * 0.045f

                if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                    val dist = hypot(x - f.touch.pointerX, y - f.touch.pointerY)
                    val radius = f.minDim * 0.36f
                    if (dist < radius) {
                        val lift = (1f - dist / radius) * f.touch.pointerStrength
                        y += (if (y < f.touch.pointerY) -1f else 1f) * f.minDim * 0.055f * lift
                    }
                }
                if (step == 0) s.pathA.moveTo(x, y) else s.pathA.lineTo(x, y)
            }

            val c1 = s.pickColor(f.palette, i)
            val c2 = s.pickColor(f.palette, i + 1)
            val alpha = s.scaledAlpha((65 + (sin(ratio * PI.toFloat()) * 145f).toInt()), f.palette)

            // Silky soft glow pass
            s.strokePaint.strokeWidth = f.minDim * 0.022f
            s.strokePaint.shader = LinearGradient(
                0f, baseY, f.w, baseY,
                intArrayOf(
                    ColorUtils.setAlphaComponent(c1, 0),
                    ColorUtils.setAlphaComponent(c1, (alpha * 0.35f).toInt()),
                    ColorUtils.setAlphaComponent(c2, (alpha * 0.35f).toInt()),
                    ColorUtils.setAlphaComponent(c2, 0)
                ),
                floatArrayOf(0f, 0.3f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(s.pathA, s.strokePaint)

            // Crisp silk thread highlight
            s.strokePaint.strokeWidth = (1.3f + depth * 1.5f) * (f.minDim / 420f).coerceAtLeast(1f)
            s.strokePaint.shader = LinearGradient(
                0f, baseY, f.w, baseY,
                intArrayOf(
                    ColorUtils.setAlphaComponent(f.palette.highlight, 0),
                    ColorUtils.setAlphaComponent(f.palette.highlight, alpha),
                    ColorUtils.setAlphaComponent(c2, alpha),
                    ColorUtils.setAlphaComponent(c2, 0)
                ),
                floatArrayOf(0f, 0.35f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(s.pathA, s.strokePaint)
        }
        s.strokePaint.shader = null
    }

    // 5. Floating Material Shapes
    fun drawFloatingShapes(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val touchRadius = f.minDim * 0.38f

        for (node in shapeNodes) {
            val mainColor = s.pickColor(f.palette, node.colorSlot)
            val altColor = s.pickColor(f.palette, node.colorSlot + 1)
            val thirdColor = s.pickColor(f.palette, node.colorSlot + 2)

            val bobX = sin(f.time * 0.55f + node.phase) * f.minDim * 0.018f * node.depth
            val bobY = cos(f.time * 0.48f + node.phase * 1.3f) * f.minDim * 0.022f * node.depth

            var cx = node.normX * f.w + f.tiltX * f.maxShift * node.depth + bobX
            var cy = node.normY * f.h + f.tiltY * f.maxShift * node.depth + bobY
            var r = node.radiusFrac * f.minDim

            if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                val dx = cx - f.touch.pointerX
                val dy = cy - f.touch.pointerY
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                if (dist < touchRadius) {
                    val push = (1f - dist / touchRadius) * f.touch.pointerStrength
                    cx += (dx / dist) * f.minDim * 0.07f * node.depth * push
                    cy += (dy / dist) * f.minDim * 0.07f * node.depth * push
                    r *= (1f + 0.14f * push)
                }
            }

            val angle = node.baseAngle + sin(f.time * 0.35f + node.phase) * 14f + f.time * node.rotSpeed * 12f
            val haloAlpha = s.scaledAlpha((38 + node.depth * 32).toInt().coerceIn(20, 90), f.palette)
            s.glowPaint.shader = RadialGradient(
                cx, cy, r * 1.85f,
                intArrayOf(ColorUtils.setAlphaComponent(mainColor, haloAlpha), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r * 1.85f, s.glowPaint)

            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(angle)

            val fillAlpha = s.scaledAlpha((148 + node.depth * 82).toInt().coerceIn(115, 240), f.palette)
            val gradStart = ColorUtils.setAlphaComponent(ColorUtils.blendARGB(mainColor, Color.WHITE, 0.15f), fillAlpha)
            val gradMid = ColorUtils.setAlphaComponent(altColor, (fillAlpha * 0.85f).toInt())
            val gradEnd = ColorUtils.setAlphaComponent(thirdColor, (fillAlpha * 0.72f).toInt())

            val shaderColors = if (f.palette.useThreeStops) {
                intArrayOf(gradStart, gradMid, gradEnd)
            } else {
                intArrayOf(gradStart, gradMid)
            }
            s.fillPaint.shader = s.buildGradientShader(
                0f, 0f, r, r, r * 1.3f,
                shaderColors,
                f.palette.gradientType,
                f.palette.gradientAngleDeg + node.baseAngle,
                f.time,
                s.isFlowAnimated(f.palette)
            )

            s.strokePaint.shader = null
            s.strokePaint.strokeWidth = (1.2f + node.depth * 1.8f) * (f.minDim / 400f).coerceAtLeast(1f)
            s.strokePaint.color = ColorUtils.setAlphaComponent(f.palette.highlight, (90 + node.depth * 90).toInt())

            when (node.kind) {
                0 -> {
                    s.rectF.set(-r, -r, r, r)
                    val corner = r * 0.56f
                    canvas.drawRoundRect(s.rectF, corner, corner, s.fillPaint)
                    canvas.drawRoundRect(s.rectF, corner, corner, s.strokePaint)
                }
                1 -> {
                    val pw = r * 1.45f
                    val ph = r * 0.62f
                    s.rectF.set(-pw, -ph, pw, ph)
                    canvas.drawRoundRect(s.rectF, ph, ph, s.fillPaint)
                    canvas.drawRoundRect(s.rectF, ph, ph, s.strokePaint)
                }
                2 -> {
                    s.strokePaint.strokeWidth = r * 0.28f
                    s.strokePaint.shader = s.fillPaint.shader
                    canvas.drawCircle(0f, 0f, r * 0.78f, s.strokePaint)
                    s.strokePaint.shader = null
                    s.strokePaint.strokeWidth = 1.5f * (f.minDim / 400f).coerceAtLeast(1f)
                    s.strokePaint.color = ColorUtils.setAlphaComponent(Color.WHITE, 95)
                    canvas.drawCircle(0f, 0f, r * 0.92f, s.strokePaint)
                }
                3 -> {
                    s.fillPaint.shader = RadialGradient(
                        -r * 0.28f, -r * 0.28f, r * 1.35f,
                        intArrayOf(
                            ColorUtils.setAlphaComponent(f.palette.highlight, fillAlpha),
                            ColorUtils.setAlphaComponent(mainColor, (fillAlpha * 0.75f).toInt()),
                            ColorUtils.setAlphaComponent(altColor, 30)
                        ),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(0f, 0f, r, s.fillPaint)
                }
                else -> {
                    val dr = r * 0.92f
                    s.rectF.set(-dr, -dr, dr, dr)
                    val corner = dr * 0.36f
                    canvas.drawRoundRect(s.rectF, corner, corner, s.fillPaint)
                    canvas.drawRoundRect(s.rectF, corner, corner, s.strokePaint)
                }
            }
            canvas.restore()
        }
        s.fillPaint.shader = null
        s.glowPaint.shader = null
    }

    // 6. Concentric Orbits
    fun drawConcentricOrbits(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val baseCx = f.w * 0.5f
        val baseCy = f.h * 0.48f

        val coreCx = baseCx + f.tiltX * f.maxShift * 0.22f
        val coreCy = baseCy + f.tiltY * f.maxShift * 0.22f
        val coreR = f.minDim * 0.08f
        s.glowPaint.shader = RadialGradient(
            coreCx, coreCy, coreR * 2.8f,
            intArrayOf(
                ColorUtils.setAlphaComponent(f.palette.highlight, s.scaledAlpha(210, f.palette)),
                ColorUtils.setAlphaComponent(f.palette.primary, s.scaledAlpha(90, f.palette)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(coreCx, coreCy, coreR * 2.8f, s.glowPaint)

        for (ring in orbitRings) {
            var cx = baseCx + f.tiltX * f.maxShift * ring.depth
            var cy = baseCy + f.tiltY * f.maxShift * ring.depth
            var radius = ring.radiusFrac * f.minDim

            if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                val dist = hypot(cx - f.touch.pointerX, cy - f.touch.pointerY)
                val maxD = f.minDim * 0.6f
                if (dist < maxD) {
                    val pulse = (1f - dist / maxD) * f.touch.pointerStrength
                    radius *= (1f + 0.06f * ring.depth * pulse)
                    cx += (cx - f.touch.pointerX) * 0.03f * pulse
                    cy += (cy - f.touch.pointerY) * 0.03f * pulse
                }
            }

            val ringColor = s.pickColor(f.palette, ring.colorSlot)
            val altColor = s.pickColor(f.palette, ring.colorSlot + 1)
            s.strokePaint.strokeWidth = ring.strokeFrac * f.minDim
            s.strokePaint.shader = s.buildGradientShader(
                cx, cy, radius, radius, radius,
                intArrayOf(
                    ColorUtils.setAlphaComponent(ringColor, s.scaledAlpha(195, f.palette)),
                    ColorUtils.setAlphaComponent(altColor, s.scaledAlpha(65, f.palette)),
                    ColorUtils.setAlphaComponent(ringColor, s.scaledAlpha(195, f.palette))
                ),
                if (f.palette.gradientType == GradientType.RADIAL) GradientType.SWEEP else f.palette.gradientType,
                f.palette.gradientAngleDeg + f.time * ring.speed * 42f,
                f.time,
                true
            )

            canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(1f, ring.tiltSkew)
            canvas.drawCircle(0f, 0f, radius, s.strokePaint)

            for (n in 0 until ring.nodeCount) {
                val theta = f.time * ring.speed + ring.phase + (n * (2f * PI.toFloat() / ring.nodeCount))
                val nx = cos(theta) * radius
                val ny = sin(theta) * radius
                val nodeR = f.minDim * (0.014f + ring.depth * 0.014f)

                s.glowPaint.shader = RadialGradient(
                    nx, ny, nodeR * 2.6f,
                    intArrayOf(
                        ColorUtils.setAlphaComponent(f.palette.highlight, s.scaledAlpha(220, f.palette)),
                        ColorUtils.setAlphaComponent(ringColor, s.scaledAlpha(95, f.palette)),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(nx, ny, nodeR * 2.6f, s.glowPaint)

                s.fillPaint.shader = null
                s.fillPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, 235)
                canvas.drawCircle(nx, ny, nodeR * 0.55f, s.fillPaint)
            }
            canvas.restore()
        }
        s.clearShaders()
    }

    // 7. Interactive Dot Matrix
    fun drawDotMatrix(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val spacing = (f.minDim / 13f).coerceAtLeast(24f)
        val cols = (f.w / spacing).toInt() + 3
        val rows = (f.h / spacing).toInt() + 3
        val offsetX = (f.w - (cols - 1) * spacing) * 0.5f + f.tiltX * f.maxShift * 0.55f
        val offsetY = (f.h - (rows - 1) * spacing) * 0.5f + f.tiltY * f.maxShift * 0.55f

        val baseRadius = spacing * 0.14f
        val touchRadius = f.minDim * 0.35f
        val angleRad = Math.toRadians(f.palette.gradientAngleDeg.toDouble())
        val dirX = cos(angleRad).toFloat()
        val dirY = sin(angleRad).toFloat()

        s.fillPaint.shader = null
        for (r in 0 until rows) {
            val ny = r.toFloat() / (rows - 1).coerceAtLeast(1)
            for (c in 0 until cols) {
                val nx = c.toFloat() / (cols - 1).coerceAtLeast(1)
                var x = offsetX + c * spacing
                var y = offsetY + r * spacing

                val proj = (nx - 0.5f) * dirX + (ny - 0.5f) * dirY
                val wave = 0.5f + 0.5f * sin(proj * 6.5f - f.time * 2.1f + (f.tiltX + f.tiltY) * 1.8f)

                var scale = 0.65f + wave * 0.85f
                var alpha = s.scaledAlpha((75 + wave * 145).toInt().coerceIn(50, 240), f.palette)
                var dotColor = ColorUtils.blendARGB(f.palette.secondary, f.palette.primary, wave)

                if (f.palette.useThreeStops && wave > 0.72f) {
                    val t = ((wave - 0.72f) / 0.28f).coerceIn(0f, 1f)
                    dotColor = ColorUtils.blendARGB(dotColor, f.palette.tertiary, t)
                }

                if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                    val dx = x - f.touch.pointerX
                    val dy = y - f.touch.pointerY
                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                    if (dist < touchRadius) {
                        val factor = (1f - dist / touchRadius) * f.touch.pointerStrength
                        x += (dx / dist) * spacing * 0.55f * factor
                        y += (dy / dist) * spacing * 0.55f * factor
                        scale += factor * 1.45f
                        alpha = (alpha + (factor * 130).toInt()).coerceAtMost(255)
                        dotColor = ColorUtils.blendARGB(dotColor, f.palette.highlight, factor * 0.7f)
                    }
                }

                s.fillPaint.color = ColorUtils.setAlphaComponent(dotColor, alpha)
                canvas.drawCircle(x, y, baseRadius * scale, s.fillPaint)
            }
        }
    }

    // 8. Hexagon Grid
    fun drawHexagonGrid(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val hexR = (f.minDim / 9.2f).coerceAtLeast(28f)
        val hexW = sqrt(3f) * hexR
        val hexH = hexR * 1.5f
        val cols = (f.w / hexW).toInt() + 4
        val rows = (f.h / hexH).toInt() + 4

        val lightX = f.w * 0.5f + f.tiltX * f.w * 0.45f
        val lightY = f.h * 0.5f + f.tiltY * f.h * 0.45f
        val parallaxX = f.tiltX * f.maxShift * 0.42f
        val parallaxY = f.tiltY * f.maxShift * 0.42f
        val touchRadius = f.minDim * 0.34f

        s.fillPaint.shader = null
        s.strokePaint.shader = null
        s.strokePaint.strokeWidth = (1.3f * (f.minDim / 420f)).coerceAtLeast(1f)

        for (row in -1 until rows) {
            val rowOffset = if (row % 2 != 0) hexW * 0.5f else 0f
            for (col in -1 until cols) {
                val cx = col * hexW + rowOffset + parallaxX
                val cy = row * hexH + parallaxY

                val distToLight = hypot(cx - lightX, cy - lightY)
                val lightFalloff = (1f - (distToLight / (f.minDim * 0.95f))).coerceIn(0f, 1f)
                val shimmer = 0.5f + 0.5f * sin((col * 0.65f + row * 0.55f) - f.time * 1.4f)
                var energy = (lightFalloff * 0.72f + shimmer * 0.28f).coerceIn(0f, 1f)

                if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                    val td = hypot(cx - f.touch.pointerX, cy - f.touch.pointerY)
                    if (td < touchRadius) {
                        energy = (energy + (1f - td / touchRadius) * f.touch.pointerStrength * 0.75f).coerceAtMost(1f)
                    }
                }

                val rDraw = hexR * (0.86f + energy * 0.08f)
                s.pathA.reset()
                for (corner in 0 until 6) {
                    val a = Math.toRadians((60 * corner - 30).toDouble())
                    val px = cx + (cos(a) * rDraw).toFloat()
                    val py = cy + (sin(a) * rDraw).toFloat()
                    if (corner == 0) s.pathA.moveTo(px, py) else s.pathA.lineTo(px, py)
                }
                s.pathA.close()

                val cellColor = ColorUtils.blendARGB(f.palette.secondary, f.palette.primary, energy)
                val fillAlpha = s.scaledAlpha((18 + energy * 115).toInt(), f.palette)
                s.fillPaint.color = ColorUtils.setAlphaComponent(cellColor, fillAlpha)
                canvas.drawPath(s.pathA, s.fillPaint)

                val strokeAlpha = s.scaledAlpha((42 + energy * 165).toInt(), f.palette)
                s.strokePaint.color = ColorUtils.setAlphaComponent(
                    ColorUtils.blendARGB(cellColor, f.palette.highlight, energy * 0.55f),
                    strokeAlpha
                )
                canvas.drawPath(s.pathA, s.strokePaint)
            }
        }
    }

    // 9. Isometric Tiles
    fun drawIsometricTiles(canvas: Canvas, s: RenderScratch, f: FrameParams) {
        val tileR = (f.minDim / 7.8f).coerceAtLeast(32f)
        val dx = tileR * 0.8660254f
        val dy = tileR * 0.5f
        val stepX = dx * 2f
        val stepY = tileR * 1.5f

        val cols = (f.w / stepX).toInt() + 4
        val rows = (f.h / stepY).toInt() + 4
        val shiftX = f.tiltX * f.maxShift * 0.48f
        val shiftY = f.tiltY * f.maxShift * 0.48f
        val touchRadius = f.minDim * 0.35f

        s.fillPaint.shader = null
        s.strokePaint.shader = null
        s.strokePaint.strokeWidth = 1.1f

        for (row in -1 until rows) {
            val rowShift = if (row % 2 != 0) dx else 0f
            for (col in -1 until cols) {
                val cx = col * stepX + rowShift + shiftX
                var cy = row * stepY + shiftY

                val wave = 0.5f + 0.5f * sin(col * 0.7f - row * 0.5f + f.time * 1.25f + f.tiltX * 2f)
                var lift = wave * tileR * 0.24f

                if (f.touch != null && f.touch.pointerStrength > 0.01f) {
                    val td = hypot(cx - f.touch.pointerX, cy - f.touch.pointerY)
                    if (td < touchRadius) {
                        lift += (1f - td / touchRadius) * f.touch.pointerStrength * tileR * 0.45f
                    }
                }
                cy -= lift

                val baseColor = ColorUtils.blendARGB(f.palette.secondary, f.palette.primary, wave)
                val tiltLight = (0.5f + f.tiltX * 0.35f).coerceIn(0.15f, 0.9f)

                // Top diamond face
                s.pathA.reset()
                s.pathA.moveTo(cx, cy - tileR)
                s.pathA.lineTo(cx + dx, cy - dy)
                s.pathA.lineTo(cx, cy)
                s.pathA.lineTo(cx - dx, cy - dy)
                s.pathA.close()
                s.fillPaint.color = ColorUtils.setAlphaComponent(
                    ColorUtils.blendARGB(baseColor, f.palette.highlight, 0.28f + wave * 0.25f),
                    s.scaledAlpha((105 + wave * 115).toInt(), f.palette)
                )
                canvas.drawPath(s.pathA, s.fillPaint)

                // Left face
                s.pathA.reset()
                s.pathA.moveTo(cx - dx, cy - dy)
                s.pathA.lineTo(cx, cy)
                s.pathA.lineTo(cx, cy + tileR)
                s.pathA.lineTo(cx - dx, cy + dy)
                s.pathA.close()
                s.fillPaint.color = ColorUtils.setAlphaComponent(
                    ColorUtils.blendARGB(baseColor, Color.BLACK, 0.38f + (1f - tiltLight) * 0.28f),
                    s.scaledAlpha((95 + wave * 90).toInt(), f.palette)
                )
                canvas.drawPath(s.pathA, s.fillPaint)

                // Right face
                s.pathA.reset()
                s.pathA.moveTo(cx + dx, cy - dy)
                s.pathA.lineTo(cx, cy)
                s.pathA.lineTo(cx, cy + tileR)
                s.pathA.lineTo(cx + dx, cy + dy)
                s.pathA.close()
                s.fillPaint.color = ColorUtils.setAlphaComponent(
                    ColorUtils.blendARGB(f.palette.tertiary, Color.BLACK, 0.28f + tiltLight * 0.28f),
                    s.scaledAlpha((95 + wave * 90).toInt(), f.palette)
                )
                canvas.drawPath(s.pathA, s.fillPaint)

                // Crisp specular ridge on top edge
                s.strokePaint.color = ColorUtils.setAlphaComponent(
                    f.palette.highlight,
                    s.scaledAlpha((50 + wave * 110).toInt(), f.palette)
                )
                canvas.drawLine(cx - dx, cy - dy, cx, cy - tileR, s.strokePaint)
                canvas.drawLine(cx, cy - tileR, cx + dx, cy - dy, s.strokePaint)
            }
        }
    }
}
