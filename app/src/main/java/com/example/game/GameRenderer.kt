package com.example.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.GraphicsQuality
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Hardware-accelerated native Android Canvas renderer delivering cinematic
 * Ninja Arashi-inspired silhouette depth, layered parallax worlds, fog,
 * volumetric light beams, animated ninja scarf, menacing shadow creatures,
 * and the dramatic Golden Orb dawn transformation.
 */
class GameRenderer {

    @Volatile
    var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH

    private val virtualHeight = 720f

    // Reusable Paints & Paths (zero per-frame allocations in hot loop)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()

    // Cached shaders rebuilt only when needed
    private var lastDawnBucket = -1
    private var lastScreenH = 0
    private var skyShader: LinearGradient? = null

    fun render(canvas: Canvas, width: Int, height: Int, sim: GameSimulation) {
        if (width <= 0 || height <= 0) return
        val dawn = sim.dawnProgress
        val time = sim.worldTime

        // Scale virtual 720px height cleanly to fill any landscape aspect ratio
        val baseScale = height.toFloat() / virtualHeight
        val virtualW = width / baseScale
        val effectiveScale = baseScale * sim.cameraZoom

        // 1. Sky gradient (dark obsidian midnight -> luminous golden sunrise)
        drawSky(canvas, width.toFloat(), height.toFloat(), dawn, time, sim.cameraX)

        // 2. Parallax mountains, distant pagodas, forest silhouettes & drifting fog
        drawParallaxLayers(canvas, width.toFloat(), height.toFloat(), baseScale, sim.cameraX, dawn, time)

        // Apply world camera transform + subtle screen shake
        val shakeX = if (sim.screenShake > 0.1f) sin(time * 75f) * sim.screenShake else 0f
        val shakeY = if (sim.screenShake > 0.1f) cos(time * 62f) * sim.screenShake * 0.7f else 0f

        canvas.save()
        canvas.translate(width * 0.5f + shakeX, height * 0.5f + shakeY)
        canvas.scale(effectiveScale, effectiveScale)
        canvas.translate(-sim.cameraX, -sim.cameraY)

        val viewLeft = sim.cameraX - (virtualW * 0.65f) / sim.cameraZoom
        val viewRight = sim.cameraX + (virtualW * 0.65f) / sim.cameraZoom

        // 3. Background scenery props (trees, gates, columns, statues, lanterns)
        drawScenery(canvas, sim, viewLeft, viewRight, dawn, time)

        // 4. Ladders
        drawLadders(canvas, sim, viewLeft, viewRight, dawn)

        // 5. Hiding spots behind player layer
        drawHidingSpotsBack(canvas, sim, viewLeft, viewRight, dawn, time)

        // 6. Platforms & bridges
        drawPlatforms(canvas, sim, viewLeft, viewRight, dawn)

        // 7. Traps
        drawTraps(canvas, sim, viewLeft, viewRight, dawn, time)

        // 8. Checkpoints
        drawCheckpoints(canvas, sim, viewLeft, viewRight, dawn, time)

        // 9. Collectibles (Coins & Hidden Relics)
        drawCollectibles(canvas, sim, viewLeft, viewRight, time)

        // 10. Golden Orb Sanctuary centerpiece
        drawGoldenOrb(canvas, sim.level.goldenOrb, dawn, time)

        // 11. Shadow Creatures
        drawEnemies(canvas, sim, viewLeft, viewRight, dawn, time)

        // 12. Ninja Player + dynamic flowing scarf
        drawPlayer(canvas, sim.player, dawn, time)

        // 13. Front hiding foliage veil (partially conceals ninja when hidden)
        drawHidingSpotsFront(canvas, sim, viewLeft, viewRight, dawn, time)

        // 14. Secret passage concealing walls (fade open smoothly upon entry)
        drawSecretPassages(canvas, sim, viewLeft, viewRight, dawn)

        // 15. Particles (sparks, dust, shadow wisps, golden embers)
        drawParticles(canvas, sim.particles)

        // 16. Expanding Golden Orb wave illuminating the entire world
        if (sim.level.goldenOrb.expansionProgress > 0.01f) {
            drawOrbShockwave(canvas, sim.level.goldenOrb)
        }

        canvas.restore()

        // 17. Drifting foreground mist & ambient motes (dissolve in sunlight)
        drawAmbientMotes(canvas, width.toFloat(), height.toFloat(), baseScale, sim.ambientMotes, dawn, time)
        drawForegroundMist(canvas, width.toFloat(), height.toFloat(), sim.cameraX, dawn, time)

        // 18. Cinematic screen vignette, shadow-hunt pulse & sunrise glow wash
        drawPostOverlays(canvas, width.toFloat(), height.toFloat(), sim, dawn, time)
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float, dawn: Float, time: Float, camX: Float) {
        val bucket = (dawn * 40f).toInt()
        if (bucket != lastDawnBucket || h.toInt() != lastScreenH || skyShader == null) {
            lastDawnBucket = bucket
            lastScreenH = h.toInt()
            val topCol = blendColor(Color.rgb(4, 7, 15), Color.rgb(46, 118, 188), dawn)
            val midCol = blendColor(Color.rgb(12, 19, 34), Color.rgb(122, 174, 212), dawn)
            val horCol = blendColor(Color.rgb(24, 34, 52), Color.rgb(252, 208, 134), dawn)
            skyShader = LinearGradient(0f, 0f, 0f, h, intArrayOf(topCol, midCol, horCol), floatArrayOf(0f, 0.56f, 1f), Shader.TileMode.CLAMP)
        }
        paint.shader = skyShader
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Subtle twinkling night stars (fade out as dawn arrives)
        val starAlpha = ((1f - dawn * 1.4f).coerceIn(0f, 1f) * 185).toInt()
        if (starAlpha > 5) {
            for (i in 0 until 42) {
                val sx = (((i * 217 + 71) % 1000) / 1000f) * w
                val sy = (((i * 139 + 29) % 520) / 1000f) * h
                val twinkle = 0.45f + 0.55f * sin(time * 1.8f + i * 1.3f)
                paint.color = Color.argb((starAlpha * twinkle).toInt(), 215, 228, 255)
                val r = if (i % 5 == 0) 2.2f else 1.3f
                canvas.drawCircle(sx, sy, r, paint)
            }
        }

        // Moon (fades down) / Radiant Dawn Sun (rises brightly!)
        val celestialX = w * 0.72f - (camX * 0.008f)
        val moonY = h * (0.24f + dawn * 0.30f)
        val moonAlpha = ((1f - dawn * 1.25f).coerceIn(0f, 1f) * 255).toInt()
        if (moonAlpha > 8) {
            glowPaint.shader = RadialGradient(
                celestialX, moonY, h * 0.28f,
                intArrayOf(
                    Color.argb((moonAlpha * 0.45f).toInt(), 185, 205, 240),
                    Color.argb((moonAlpha * 0.14f).toInt(), 110, 140, 195),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(celestialX, moonY, h * 0.28f, glowPaint)
            glowPaint.shader = null

            paint.color = Color.argb(moonAlpha, 224, 232, 248)
            canvas.drawCircle(celestialX, moonY, h * 0.078f, paint)
            // Crescent nuance shadow
            paint.color = Color.argb((moonAlpha * 0.42f).toInt(), 18, 28, 46)
            canvas.drawCircle(celestialX + h * 0.022f, moonY - h * 0.012f, h * 0.068f, paint)
        }

        // Rising golden sun
        if (dawn > 0.08f) {
            val sunA = ((dawn - 0.08f) / 0.92f).coerceIn(0f, 1f)
            val sunX = w * 0.56f
            val sunY = h * (0.76f - sunA * 0.42f)
            val sunGlowR = h * (0.42f + sunA * 0.22f)
            glowPaint.shader = RadialGradient(
                sunX, sunY, sunGlowR,
                intArrayOf(
                    Color.argb((sunA * 220).toInt(), 255, 244, 196),
                    Color.argb((sunA * 110).toInt(), 255, 196, 92),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.36f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(sunX, sunY, sunGlowR, glowPaint)
            glowPaint.shader = null

            paint.color = Color.argb((sunA * 245).toInt(), 255, 246, 206)
            canvas.drawCircle(sunX, sunY, h * 0.092f, paint)

            // Golden god-rays sweeping down diagonally across the new world
            paint.color = Color.argb((sunA * 38).toInt(), 255, 236, 175)
            for (r in 0 until 6) {
                val angle = -0.35f + r * 0.16f + sin(time * 0.25f + r) * 0.03f
                val dx = sin(angle) * h * 1.4f
                val dy = cos(angle) * h * 1.4f
                path.reset()
                path.moveTo(sunX - 18f, sunY)
                path.lineTo(sunX + 18f, sunY)
                path.lineTo(sunX + dx + 85f, sunY + dy)
                path.lineTo(sunX + dx - 85f, sunY + dy)
                path.close()
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun drawParallaxLayers(
        canvas: Canvas, w: Float, h: Float, scale: Float, camX: Float, dawn: Float, time: Float
    ) {
        // Layer 1: Distant majestic mountain silhouette ridge
        val farColor = blendColor(Color.rgb(11, 16, 27), Color.rgb(66, 114, 146), dawn)
        drawMountainBand(canvas, w, h, camX * 0.08f, h * 0.62f, h * 0.20f, 360f * scale, farColor, 1f)

        // Layer 2: Mid-range ridges with subtle pagoda spires
        val midColor = blendColor(Color.rgb(9, 13, 21), Color.rgb(42, 98, 102), dawn)
        drawMountainBand(canvas, w, h, camX * 0.18f, h * 0.72f, h * 0.15f, 250f * scale, midColor, 2.7f)

        // Layer 3: Parallax distant pine/bamboo forest silhouettes
        val treeColor = blendColor(Color.rgb(7, 10, 16), Color.rgb(26, 74, 62), dawn)
        val scroll = (camX * 0.30f) % 210f
        paint.color = treeColor
        var tx = -scroll * scale - 100f
        var idx = 0
        while (tx < w + 160f) {
            val th = h * (0.28f + ((idx * 37) % 10) * 0.024f)
            val tw = 16f * scale + ((idx * 17) % 10) * scale
            canvas.drawRect(tx, h - th, tx + tw * 0.4f, h, paint)
            // Soft pine crown tiers
            for (tier in 0..2) {
                val tierY = h - th + tier * th * 0.18f
                val tierW = (34f + tier * 16f) * scale
                path.reset()
                path.moveTo(tx + tw * 0.2f, tierY - 26f * scale)
                path.lineTo(tx + tw * 0.2f - tierW, tierY + 34f * scale)
                path.lineTo(tx + tw * 0.2f + tierW, tierY + 34f * scale)
                path.close()
                canvas.drawPath(path, paint)
            }
            tx += (115f + ((idx * 23) % 5) * 28f) * scale
            idx++
        }

        // Subtle atmospheric horizon fog band (clears out as Golden Orb transforms world)
        val fogAlpha = ((1f - dawn) * 86f).toInt()
        if (fogAlpha > 4) {
            val drift = (time * 12f) % w
            glowPaint.shader = LinearGradient(
                0f, h * 0.56f, 0f, h * 0.96f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(fogAlpha, 52, 72, 102),
                    Color.argb((fogAlpha * 0.55f).toInt(), 30, 44, 66)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, h * 0.56f, w, h, glowPaint)
            glowPaint.shader = null

            // Faint rolling mist plumes
            paint.color = Color.argb((fogAlpha * 0.35f).toInt(), 110, 138, 175)
            for (m in 0..3) {
                val mx = ((m * 420f + drift) % (w + 460f)) - 230f
                val my = h * (0.70f + (m % 2) * 0.12f)
                rect.set(mx, my - 38f * scale, mx + 360f * scale, my + 48f * scale)
                canvas.drawOval(rect, paint)
            }
        }
    }

    private fun drawMountainBand(
        canvas: Canvas, w: Float, h: Float, offset: Float,
        baseY: Float, amp: Float, segW: Float, color: Int, seed: Float
    ) {
        paint.color = color
        path.reset()
        path.moveTo(-40f, h + 20f)
        var x = -40f
        while (x <= w + segW) {
            val worldSample = (x + offset) / segW
            val n = sin(worldSample * 1.4f + seed) * 0.55f +
                sin(worldSample * 3.1f + seed * 1.8f) * 0.30f +
                cos(worldSample * 5.7f + seed * 0.7f) * 0.15f
            val y = baseY - abs(n) * amp
            path.lineTo(x, y)
            x += 48f
        }
        path.lineTo(w + 40f, h + 20f)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawScenery(
        canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float, time: Float
    ) {
        val silColor = blendColor(Color.rgb(8, 10, 15), Color.rgb(34, 52, 46), dawn)
        val templeColor = blendColor(Color.rgb(18, 22, 30), Color.rgb(92, 76, 62), dawn)
        val gateAccent = blendColor(Color.rgb(58, 20, 26), Color.rgb(184, 56, 48), dawn)
        val leafColor = blendColor(Color.rgb(10, 14, 18), Color.rgb(52, 134, 78), dawn)

        for (p in sim.level.scenery) {
            if (p.x < left - 240f || p.x > right + 240f) continue
            canvas.save()
            canvas.translate(p.x, p.y)
            if (p.flip) canvas.scale(-p.scale, p.scale) else canvas.scale(p.scale, p.scale)

            when (p.type) {
                SceneryType.DEAD_TREE -> {
                    paint.color = silColor
                    // Gnarled trunk
                    path.reset()
                    path.moveTo(-16f, 0f)
                    path.quadTo(-12f, -95f, -6f, -195f)
                    path.lineTo(8f, -195f)
                    path.quadTo(10f, -95f, 18f, 0f)
                    path.close()
                    canvas.drawPath(path, paint)
                    // Dramatic sweeping branches
                    strokePaint.color = silColor
                    strokePaint.strokeWidth = 9f
                    strokePaint.strokeCap = Paint.Cap.ROUND
                    canvas.drawLine(-4f, -135f, -72f, -190f, strokePaint)
                    canvas.drawLine(-48f, -170f, -88f, -155f, strokePaint)
                    canvas.drawLine(4f, -155f, 78f, -215f, strokePaint)
                    canvas.drawLine(50f, -192f, 92f, -182f, strokePaint)
                    canvas.drawLine(0f, -188f, -28f, -250f, strokePaint)
                    canvas.drawLine(3f, -188f, 34f, -262f, strokePaint)
                    // During dawn transformation, lush leaves bloom on the tree!
                    if (dawn > 0.15f) {
                        paint.color = Color.argb(((dawn - 0.15f) / 0.85f * 235).toInt(), 76, 178, 96)
                        canvas.drawCircle(-72f, -194f, 34f, paint)
                        canvas.drawCircle(76f, -218f, 38f, paint)
                        canvas.drawCircle(0f, -245f, 44f, paint)
                    }
                }

                SceneryType.PINE_SILHOUETTE -> {
                    paint.color = leafColor
                    canvas.drawRect(-7f, -210f, 7f, 0f, paint)
                    for (t in 0..3) {
                        val ty = -65f - t * 44f
                        val tw = 64f - t * 12f
                        path.reset()
                        path.moveTo(0f, ty - 54f)
                        path.lineTo(-tw, ty + 16f)
                        path.lineTo(tw, ty + 16f)
                        path.close()
                        canvas.drawPath(path, paint)
                    }
                }

                SceneryType.TORII_GATE -> {
                    paint.color = templeColor
                    canvas.drawRect(-64f, -175f, -46f, 0f, paint)
                    canvas.drawRect(46f, -175f, 64f, 0f, paint)
                    paint.color = gateAccent
                    canvas.drawRect(-78f, -148f, 78f, -132f, paint)
                    path.reset()
                    path.moveTo(-98f, -182f)
                    path.quadTo(0f, -162f, 98f, -182f)
                    path.lineTo(92f, -164f)
                    path.quadTo(0f, -148f, -92f, -164f)
                    path.close()
                    canvas.drawPath(path, paint)
                }

                SceneryType.BROKEN_COLUMN -> {
                    paint.color = templeColor
                    canvas.drawRect(-22f, -110f, 22f, 0f, paint)
                    canvas.drawRect(-28f, -16f, 28f, 0f, paint)
                    path.reset()
                    path.moveTo(-22f, -110f)
                    path.lineTo(-6f, -126f)
                    path.lineTo(8f, -104f)
                    path.lineTo(22f, -118f)
                    path.lineTo(22f, -96f)
                    path.lineTo(-22f, -96f)
                    path.close()
                    canvas.drawPath(path, paint)
                }

                SceneryType.SANCTUARY_PILLAR -> {
                    paint.color = blendColor(Color.rgb(22, 26, 36), Color.rgb(198, 168, 114), dawn)
                    canvas.drawRect(-18f, -260f, 18f, 0f, paint)
                    canvas.drawRect(-28f, -22f, 28f, 0f, paint)
                    canvas.drawRect(-30f, -276f, 30f, -252f, paint)
                    paint.color = Color.argb((120 + dawn * 120).toInt(), 255, 210, 96)
                    canvas.drawRect(-5f, -220f, 5f, -50f, paint)
                }

                SceneryType.STONE_STATUE -> {
                    paint.color = templeColor
                    canvas.drawRect(-28f, -22f, 28f, 0f, paint)
                    rect.set(-20f, -98f, 20f, -20f)
                    canvas.drawRoundRect(rect, 10f, 10f, paint)
                    canvas.drawCircle(0f, -114f, 15f, paint)
                    // Subtle moss gleam
                    paint.color = blendColor(Color.rgb(34, 52, 58), Color.rgb(92, 168, 102), dawn)
                    canvas.drawArc(-15f, -129f, 15f, -99f, 190f, 150f, false, paint)
                }

                SceneryType.RUINED_ARCH -> {
                    strokePaint.color = templeColor
                    strokePaint.strokeWidth = 22f
                    rect.set(-76f, -175f, 76f, 0f)
                    canvas.drawArc(rect, 180f, 180f, false, strokePaint)
                }

                SceneryType.HANGING_VINES -> {
                    strokePaint.color = blendColor(Color.rgb(14, 24, 22), Color.rgb(58, 148, 86), dawn)
                    strokePaint.strokeWidth = 3.5f
                    for (v in -2..2) {
                        val sway = sin(time * 1.5f + p.seed + v) * 8f
                        val len = 85f + abs(v * 28f)
                        path.reset()
                        path.moveTo(v * 18f, 0f)
                        path.quadTo(v * 18f + sway, len * 0.5f, v * 18f + sway * 1.4f, len)
                        canvas.drawPath(path, strokePaint)
                    }
                }

                SceneryType.CAVE_STALACTITE -> {
                    paint.color = blendColor(Color.rgb(14, 18, 28), Color.rgb(56, 72, 82), dawn)
                    path.reset()
                    path.moveTo(-22f, 0f)
                    path.lineTo(22f, 0f)
                    path.lineTo(4f, 72f)
                    path.close()
                    canvas.drawPath(path, paint)
                }

                SceneryType.LANTERN_POST -> {
                    paint.color = templeColor
                    canvas.drawRect(-4f, -96f, 4f, 0f, paint)
                    canvas.drawRect(-14f, -96f, 22f, -90f, paint)
                    val flicker = 0.85f + 0.15f * sin(time * 7f + p.seed)
                    glowPaint.shader = RadialGradient(
                        18f, -72f, 76f * flicker,
                        intArrayOf(
                            Color.argb(145, 255, 198, 86),
                            Color.argb(42, 255, 142, 54),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.42f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(18f, -72f, 76f * flicker, glowPaint)
                    glowPaint.shader = null
                    paint.color = Color.rgb(255, 224, 130)
                    rect.set(11f, -82f, 25f, -62f)
                    canvas.drawRoundRect(rect, 3f, 3f, paint)
                }

                SceneryType.TEMPLE_BRAZIER -> {
                    paint.color = templeColor
                    canvas.drawRect(-18f, -44f, 18f, 0f, paint)
                    path.reset()
                    path.moveTo(-26f, -62f)
                    path.lineTo(26f, -62f)
                    path.lineTo(14f, -42f)
                    path.lineTo(-14f, -42f)
                    path.close()
                    canvas.drawPath(path, paint)
                    val flicker = 0.8f + 0.2f * sin(time * 12f + p.seed)
                    glowPaint.shader = RadialGradient(
                        0f, -76f, 95f * flicker,
                        intArrayOf(
                            Color.argb(175, 255, 186, 66),
                            Color.argb(55, 240, 96, 36),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(0f, -76f, 95f * flicker, glowPaint)
                    glowPaint.shader = null
                    paint.color = Color.rgb(255, 168, 52)
                    path.reset()
                    path.moveTo(-14f, -62f)
                    path.quadTo(0f, -108f * flicker, 14f, -62f)
                    path.close()
                    canvas.drawPath(path, paint)
                }

                SceneryType.STONE_CAIRN -> {
                    paint.color = templeColor
                    canvas.drawOval(-18f, -12f, 18f, 0f, paint)
                    canvas.drawOval(-13f, -22f, 13f, -11f, paint)
                    canvas.drawOval(-8f, -30f, 8f, -21f, paint)
                }

                SceneryType.GRASS_TUFT -> {
                    strokePaint.color = blendColor(Color.rgb(12, 18, 22), Color.rgb(66, 168, 86), dawn)
                    strokePaint.strokeWidth = 2.6f
                    val sway = sin(time * 2.2f + p.seed) * 4f
                    canvas.drawLine(-4f, 0f, -12f + sway, -22f, strokePaint)
                    canvas.drawLine(0f, 0f, sway, -28f, strokePaint)
                    canvas.drawLine(4f, 0f, 12f + sway, -20f, strokePaint)
                    if (dawn > 0.35f) {
                        paint.color = Color.argb(((dawn - 0.35f) / 0.65f * 230).toInt(), 255, 220, 120)
                        canvas.drawCircle(sway, -28f, 3.2f, paint)
                    }
                }
            }
            canvas.restore()
        }
    }

    private fun drawPlatforms(canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float) {
        val groundBody = blendColor(Color.rgb(6, 8, 13), Color.rgb(34, 48, 42), dawn)
        val groundTop = blendColor(Color.rgb(24, 34, 46), Color.rgb(74, 168, 92), dawn)
        val stoneBody = blendColor(Color.rgb(14, 18, 26), Color.rgb(92, 86, 78), dawn)
        val stoneTrim = blendColor(Color.rgb(42, 52, 68), Color.rgb(198, 178, 136), dawn)
        val woodBody = blendColor(Color.rgb(32, 22, 18), Color.rgb(124, 82, 46), dawn)
        val woodTrim = blendColor(Color.rgb(64, 46, 36), Color.rgb(184, 130, 74), dawn)

        for (p in sim.level.platforms) {
            if (p.right < left - 60f || p.x > right + 60f) continue

            when (p.type) {
                PlatformType.GROUND, PlatformType.CAVE_ROCK -> {
                    paint.color = groundBody
                    canvas.drawRect(p.x, p.y, p.right, p.bottom, paint)
                    paint.color = groundTop
                    canvas.drawRect(p.x, p.y, p.right, p.y + 8f, paint)
                }

                PlatformType.CEILING_ROCK -> {
                    paint.color = blendColor(Color.rgb(5, 7, 12), Color.rgb(40, 52, 58), dawn)
                    canvas.drawRect(p.x, p.y, p.right, p.bottom, paint)
                    paint.color = blendColor(Color.rgb(22, 30, 44), Color.rgb(78, 98, 108), dawn)
                    canvas.drawRect(p.x, p.bottom - 6f, p.right, p.bottom, paint)
                }

                PlatformType.RUINED_BRIDGE -> {
                    paint.color = woodBody
                    canvas.drawRect(p.x, p.y, p.right, p.y + 18f, paint)
                    paint.color = woodTrim
                    var plankX = p.x
                    while (plankX < p.right - 8f) {
                        canvas.drawRect(plankX, p.y, min(plankX + 26f, p.right), p.y + 7f, paint)
                        plankX += 32f
                    }
                    // Subtle hanging rope rail
                    strokePaint.color = blendColor(Color.rgb(46, 40, 38), Color.rgb(154, 118, 72), dawn)
                    strokePaint.strokeWidth = 2.5f
                    canvas.drawLine(p.x, p.y + 20f, p.right, p.y + 20f, strokePaint)
                }

                PlatformType.WOOD_PLATFORM, PlatformType.SECRET_FLOOR -> {
                    paint.color = if (p.type == PlatformType.SECRET_FLOOR) {
                        blendColor(Color.rgb(26, 36, 48), Color.rgb(138, 112, 74), dawn)
                    } else woodBody
                    rect.set(p.x, p.y, p.right, p.bottom)
                    canvas.drawRoundRect(rect, 5f, 5f, paint)
                    paint.color = if (p.type == PlatformType.SECRET_FLOOR) {
                        blendColor(Color.rgb(66, 126, 138), Color.rgb(232, 198, 118), dawn)
                    } else woodTrim
                    canvas.drawRect(p.x + 2f, p.y, p.right - 2f, p.y + 5f, paint)
                }

                PlatformType.MOVING_HORIZONTAL, PlatformType.MOVING_VERTICAL -> {
                    // Glowing cyan-gold ancient carved lift slab
                    paint.color = stoneBody
                    rect.set(p.x, p.y, p.right, p.bottom)
                    canvas.drawRoundRect(rect, 6f, 6f, paint)
                    paint.color = Color.argb(185, 110, 196, 216)
                    canvas.drawRect(p.x + 8f, p.y + 10f, p.right - 8f, p.y + 14f, paint)
                    paint.color = stoneTrim
                    canvas.drawRect(p.x, p.y, p.right, p.y + 5f, paint)
                }

                PlatformType.TEMPLE_PILLAR, PlatformType.STONE_LEDGE -> {
                    paint.color = stoneBody
                    canvas.drawRect(p.x, p.y, p.right, p.bottom, paint)
                    paint.color = stoneTrim
                    canvas.drawRect(p.x - 3f, p.y, p.right + 3f, p.y + 9f, paint)
                }
            }
        }
    }

    private fun drawLadders(canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float) {
        val ropeCol = blendColor(Color.rgb(62, 54, 48), Color.rgb(172, 130, 82), dawn)
        val rungCol = blendColor(Color.rgb(88, 72, 58), Color.rgb(210, 168, 108), dawn)
        strokePaint.strokeWidth = 4f
        for (l in sim.level.ladders) {
            if (l.right < left || l.left > right) continue
            strokePaint.color = ropeCol
            canvas.drawLine(l.left + 4f, l.topY, l.left + 4f, l.bottomY, strokePaint)
            canvas.drawLine(l.right - 4f, l.topY, l.right - 4f, l.bottomY, strokePaint)
            strokePaint.color = rungCol
            var ry = l.topY + 18f
            while (ry < l.bottomY - 6f) {
                canvas.drawLine(l.left + 2f, ry, l.right - 2f, ry, strokePaint)
                ry += 24f
            }
        }
    }

    private fun drawHidingSpotsBack(
        canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float, time: Float
    ) {
        for (h in sim.level.hidingSpots) {
            if (h.x + h.width < left || h.x > right) continue
            val isNear = sim.player.canHide && abs(sim.player.centerX - h.centerX) < h.width
            val glowA = if (isNear) (85 + 35 * sin(time * 5f)).toInt() else 0

            when (h.type) {
                HidingType.STONE_ARCH, HidingType.TEMPLE_ALCOVE -> {
                    paint.color = Color.argb(235, 4, 6, 10)
                    rect.set(h.x, h.y, h.x + h.width, h.bottom)
                    canvas.drawRoundRect(rect, 38f, 38f, paint)
                    strokePaint.color = if (isNear) Color.argb(170, 96, 214, 206) else blendColor(Color.rgb(34, 42, 56), Color.rgb(122, 114, 96), dawn)
                    strokePaint.strokeWidth = if (isNear) 3.2f else 6f
                    canvas.drawRoundRect(rect, 38f, 38f, strokePaint)
                }

                HidingType.PILLAR_SHADOW -> {
                    paint.color = Color.argb(215, 5, 7, 12)
                    canvas.drawRect(h.x, h.y, h.x + h.width, h.bottom, paint)
                    if (isNear) {
                        strokePaint.color = Color.argb(glowA + 55, 96, 214, 206)
                        strokePaint.strokeWidth = 2.5f
                        canvas.drawRect(h.x, h.y, h.x + h.width, h.bottom, strokePaint)
                    }
                }

                HidingType.BUSH -> {
                    if (isNear) {
                        glowPaint.shader = RadialGradient(
                            h.centerX, h.y + h.height * 0.55f, h.width * 0.7f,
                            intArrayOf(Color.argb(glowA, 78, 198, 186), Color.TRANSPARENT),
                            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(h.centerX, h.y + h.height * 0.55f, h.width * 0.7f, glowPaint)
                        glowPaint.shader = null
                    }
                }
            }
        }
    }

    private fun drawHidingSpotsFront(
        canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float, time: Float
    ) {
        val bushDark = blendColor(Color.rgb(10, 20, 22), Color.rgb(36, 112, 62), dawn)
        val bushEdge = blendColor(Color.rgb(26, 54, 56), Color.rgb(74, 178, 92), dawn)
        for (h in sim.level.hidingSpots) {
            if (h.x + h.width < left || h.x > right) continue
            if (h.type == HidingType.BUSH) {
                val playerInside = sim.player.hiding && sim.player.activeHidingSpotId == h.id
                val alpha = if (playerInside) 195 else 242
                val sway = sin(time * 2.0f + h.id) * 2.5f
                paint.color = Color.argb(alpha, Color.red(bushDark), Color.green(bushDark), Color.blue(bushDark))
                canvas.drawCircle(h.x + h.width * 0.25f + sway, h.bottom - 28f, 34f, paint)
                canvas.drawCircle(h.x + h.width * 0.52f + sway * 0.7f, h.bottom - 42f, 40f, paint)
                canvas.drawCircle(h.x + h.width * 0.78f + sway, h.bottom - 26f, 32f, paint)
                // Subtle teal/emerald leaf rim so bushes clearly signal safe hiding!
                strokePaint.color = Color.argb(145, Color.red(bushEdge), Color.green(bushEdge), Color.blue(bushEdge))
                strokePaint.strokeWidth = 2.4f
                canvas.drawArc(h.x + h.width * 0.14f + sway, h.bottom - 82f, h.x + h.width * 0.90f + sway, h.bottom - 2f, 205f, 130f, false, strokePaint)
            }
        }
    }

    private fun drawTraps(canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float, time: Float) {
        for (t in sim.level.traps) {
            if (t.x + t.width < left - 180f || t.x > right + 180f) continue

            when (t.type) {
                TrapType.SPIKES -> {
                    val count = max(3, (t.width / 16f).toInt())
                    val sw = t.width / count
                    for (i in 0 until count) {
                        val sx = t.x + i * sw
                        paint.color = Color.rgb(185, 198, 218)
                        path.reset()
                        path.moveTo(sx + 1f, t.y + t.height)
                        path.lineTo(sx + sw * 0.5f, t.y)
                        path.lineTo(sx + sw - 1f, t.y + t.height)
                        path.close()
                        canvas.drawPath(path, paint)
                        // Subtle shadow side
                        paint.color = Color.rgb(52, 62, 78)
                        path.reset()
                        path.moveTo(sx + sw * 0.5f, t.y)
                        path.lineTo(sx + sw - 1f, t.y + t.height)
                        path.lineTo(sx + sw * 0.5f, t.y + t.height)
                        path.close()
                        canvas.drawPath(path, paint)
                    }
                }

                TrapType.PENDULUM_SCYTHE -> {
                    val bx = t.x + sin(t.currentAngle) * t.armLength
                    val by = t.y + cos(t.currentAngle) * t.armLength
                    // Pivot mount
                    paint.color = Color.rgb(74, 82, 96)
                    canvas.drawCircle(t.x, t.y, 12f, paint)
                    // Chain shaft
                    strokePaint.color = Color.rgb(112, 122, 138)
                    strokePaint.strokeWidth = 5f
                    canvas.drawLine(t.x, t.y, bx, by, strokePaint)
                    // Sweeping crescent scythe blade
                    canvas.save()
                    canvas.translate(bx, by)
                    canvas.rotate(-Math.toDegrees(t.currentAngle.toDouble()).toFloat())
                    paint.color = Color.rgb(218, 226, 240)
                    path.reset()
                    path.moveTo(-42f, -6f)
                    path.quadTo(0f, 34f, 42f, -6f)
                    path.quadTo(0f, 8f, -42f, -6f)
                    path.close()
                    canvas.drawPath(path, paint)
                    paint.color = Color.argb(165, 220, 68, 76)
                    canvas.drawCircle(0f, 0f, 8f, paint)
                    canvas.restore()
                }

                TrapType.SHADOW_FLAME -> {
                    val intensity = t.activeRatio * (1f - dawn * 0.7f)
                    // Base grate
                    paint.color = Color.rgb(42, 34, 48)
                    canvas.drawRect(t.x - 4f, t.y + t.height - 8f, t.x + t.width + 4f, t.y + t.height, paint)
                    if (intensity > 0.14f) {
                        val hFlame = t.height * intensity
                        val sway = sin(time * 24f + t.id) * 5f
                        glowPaint.shader = RadialGradient(
                            t.x + t.width * 0.5f, t.y + t.height - hFlame * 0.5f, hFlame * 0.85f,
                            intArrayOf(
                                Color.argb((intensity * 195).toInt(), 235, 72, 92),
                                Color.argb((intensity * 90).toInt(), 116, 28, 128),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(t.x + t.width * 0.5f, t.y + t.height - hFlame * 0.5f, hFlame * 0.85f, glowPaint)
                        glowPaint.shader = null

                        paint.color = Color.argb((intensity * 235).toInt(), 220, 62, 78)
                        path.reset()
                        path.moveTo(t.x + 2f, t.y + t.height - 6f)
                        path.quadTo(t.x + t.width * 0.5f + sway, t.y + t.height - hFlame - 16f, t.x + t.width - 2f, t.y + t.height - 6f)
                        path.close()
                        canvas.drawPath(path, paint)
                    }
                }

                TrapType.FALLING_STALACTITE -> {
                    if (t.resetTimer <= 0f) {
                        val tremble = if (t.triggered && t.fallingVy < 90f) sin(time * 60f) * 3f else 0f
                        paint.color = Color.rgb(122, 134, 152)
                        path.reset()
                        path.moveTo(t.x + tremble, t.fallingY)
                        path.lineTo(t.x + t.width + tremble, t.fallingY)
                        path.lineTo(t.x + t.width * 0.5f + tremble, t.fallingY + t.height)
                        path.close()
                        canvas.drawPath(path, paint)
                    }
                }
            }
        }
    }

    private fun drawCheckpoints(canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float, time: Float) {
        for (cp in sim.level.checkpoints) {
            if (cp.x < left - 90f || cp.x > right + 90f) continue
            // Ancient sanctuary post
            paint.color = blendColor(Color.rgb(36, 42, 56), Color.rgb(142, 128, 108), dawn)
            canvas.drawRect(cp.x - 16f, cp.y - 12f, cp.x + 16f, cp.y, paint)
            canvas.drawRect(cp.x - 7f, cp.y - 76f, cp.x + 7f, cp.y - 12f, paint)
            // Lantern roof
            path.reset()
            path.moveTo(cp.x - 24f, cp.y - 74f)
            path.lineTo(cp.x, cp.y - 98f)
            path.lineTo(cp.x + 24f, cp.y - 74f)
            path.close()
            canvas.drawPath(path, paint)

            val lit = max(cp.glowProgress, dawn * 0.85f)
            if (lit > 0.05f) {
                val pulse = 0.9f + 0.1f * sin(time * 5.2f + cp.index)
                glowPaint.shader = RadialGradient(
                    cp.x, cp.y - 62f, 108f * pulse * lit,
                    intArrayOf(
                        Color.argb((lit * 215).toInt(), 255, 224, 118),
                        Color.argb((lit * 80).toInt(), 245, 168, 48),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cp.x, cp.y - 62f, 108f * pulse * lit, glowPaint)
                glowPaint.shader = null
                paint.color = Color.rgb(255, 232, 138)
            } else {
                paint.color = Color.rgb(54, 68, 86)
            }
            canvas.drawCircle(cp.x, cp.y - 62f, 10f, paint)
        }
    }

    private fun drawCollectibles(canvas: Canvas, sim: GameSimulation, left: Float, right: Float, time: Float) {
        for (c in sim.level.collectibles) {
            if (c.collected || c.x < left - 60f || c.x > right + 60f) continue
            val bob = sin(time * 3.4f + c.bobOffset) * 6f
            val cy = c.y + bob

            if (c.type == CollectibleType.COIN) {
                val spin = abs(cos(time * 3.2f + c.bobOffset)).coerceAtLeast(0.28f)
                glowPaint.shader = RadialGradient(
                    c.x, cy, 26f,
                    intArrayOf(Color.argb(120, 255, 208, 86), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawCircle(c.x, cy, 26f, glowPaint)
                glowPaint.shader = null

                paint.color = Color.rgb(245, 196, 81)
                rect.set(c.x - 11f * spin, cy - 11f, c.x + 11f * spin, cy + 11f)
                canvas.drawOval(rect, paint)
                paint.color = Color.rgb(255, 240, 178)
                rect.set(c.x - 5f * spin, cy - 6f, c.x + 5f * spin, cy + 6f)
                canvas.drawOval(rect, paint)
            } else {
                // Radiant cyan-gold Hidden Relic diamond!
                val pulse = 0.9f + 0.14f * sin(time * 4.5f)
                glowPaint.shader = RadialGradient(
                    c.x, cy, 48f * pulse,
                    intArrayOf(
                        Color.argb(190, 118, 242, 252),
                        Color.argb(65, 255, 212, 92),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawCircle(c.x, cy, 48f * pulse, glowPaint)
                glowPaint.shader = null

                paint.color = Color.rgb(122, 240, 250)
                path.reset()
                path.moveTo(c.x, cy - 18f)
                path.lineTo(c.x + 14f, cy)
                path.lineTo(c.x, cy + 18f)
                path.lineTo(c.x - 14f, cy)
                path.close()
                canvas.drawPath(path, paint)

                paint.color = Color.rgb(255, 246, 214)
                canvas.drawCircle(c.x, cy, 5f, paint)
            }
        }
    }

    private fun drawGoldenOrb(canvas: Canvas, orb: GoldenOrb, dawn: Float, time: Float) {
        val pulse = 1f + 0.08f * sin(time * 2.8f)
        val haloR = orb.radius * (5.2f + dawn * 4.0f) * pulse

        glowPaint.shader = RadialGradient(
            orb.x, orb.y, haloR,
            intArrayOf(
                Color.argb(245, 255, 248, 212),
                Color.argb(165, 255, 198, 66),
                Color.argb(48, 255, 148, 38),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.25f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(orb.x, orb.y, haloR, glowPaint)
        glowPaint.shader = null

        // Rotating celestial golden rings
        strokePaint.color = Color.argb(175, 255, 232, 142)
        strokePaint.strokeWidth = 2.6f
        canvas.save()
        canvas.translate(orb.x, orb.y)
        canvas.rotate(time * 22f)
        rect.set(-orb.radius * 1.55f, -orb.radius * 0.55f, orb.radius * 1.55f, orb.radius * 0.55f)
        canvas.drawOval(rect, strokePaint)
        canvas.rotate(60f)
        rect.set(-orb.radius * 1.38f, -orb.radius * 0.48f, orb.radius * 1.38f, orb.radius * 0.48f)
        canvas.drawOval(rect, strokePaint)
        canvas.restore()

        // Solid luminous Golden Orb core
        paint.color = Color.rgb(255, 224, 118)
        canvas.drawCircle(orb.x, orb.y, orb.radius * pulse, paint)
        paint.color = Color.rgb(255, 252, 230)
        canvas.drawCircle(orb.x - 8f, orb.y - 8f, orb.radius * 0.55f * pulse, paint)
    }

    private fun drawOrbShockwave(canvas: Canvas, orb: GoldenOrb) {
        val p = orb.expansionProgress
        val radius = p * 5400f
        val alpha = ((1f - p * 0.65f) * 210f).toInt().coerceIn(0, 255)
        strokePaint.color = Color.argb(alpha, 255, 236, 152)
        strokePaint.strokeWidth = 34f * (1f - p * 0.5f)
        canvas.drawCircle(orb.x, orb.y, radius, strokePaint)
    }

    private fun drawEnemies(canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float, time: Float) {
        for (e in sim.level.enemies) {
            if (e.vanishAlpha <= 0.02f || e.x + e.width < left - 90f || e.x > right + 90f) continue
            val cx = e.centerX
            val hover = sin(e.animPhase) * 6f
            val baseY = e.y - 4f + hover
            val alpha = (e.vanishAlpha * 245f).toInt()
            val hunting = e.state == EnemyState.CHASING || e.state == EnemyState.ALERTED

            // Menacing shadow aura
            val eyeColor = when {
                dawn > 0.2f -> Color.argb(alpha, 255, 228, 128)
                hunting -> Color.argb(alpha, 255, 58, 68)
                else -> Color.argb(alpha, 196, 128, 255)
            }
            glowPaint.shader = RadialGradient(
                cx, baseY - 40f, 64f,
                intArrayOf(
                    Color.argb((alpha * (if (hunting) 0.35f else 0.22f)).toInt(), if (hunting) 215 else 92, 24, 52),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, baseY - 40f, 64f, glowPaint)
            glowPaint.shader = null

            // Flowing wraith shadow silhouette
            val dir = if (e.facingRight) 1f else -1f
            paint.color = if (e.hitFlashTimer > 0f) Color.argb(alpha, 240, 232, 255) else Color.argb(alpha, 8, 5, 14)
            path.reset()
            path.moveTo(cx - 22f, baseY)
            path.quadTo(cx - 26f, baseY - 42f, cx - 12f + dir * 4f, baseY - 68f)
            path.lineTo(cx + dir * 10f, baseY - 76f) // horned crest
            path.quadTo(cx + 26f, baseY - 40f, cx + 22f, baseY)
            // Wispy bottom cloak tendrils
            for (t in 3 downTo 0) {
                val tx = cx - 22f + t * 14f
                val wave = sin(time * 9f + t * 1.4f + e.wispSeed) * 8f
                path.lineTo(tx, baseY + 6f + wave)
            }
            path.close()
            canvas.drawPath(path, paint)

            // Glowing razor-sharp hunter eyes
            paint.color = eyeColor
            val ex = cx + dir * 8f
            val ey = baseY - 52f
            canvas.drawOval(ex - 7f, ey - 2.5f, ex - 1f, ey + 2.5f, paint)
            canvas.drawOval(ex + 2f, ey - 2.5f, ex + 8f, ey + 2.5f, paint)

            // Sharp crimson alert indicator when spotted!
            if (e.state == EnemyState.ALERTED || e.state == EnemyState.CHASING) {
                paint.color = Color.argb(alpha, 255, 72, 82)
                canvas.drawRect(cx - 2.5f, baseY - 102f, cx + 2.5f, baseY - 86f, paint)
                canvas.drawCircle(cx, baseY - 80f, 3f, paint)
            } else if (e.state == EnemyState.SEARCHING) {
                paint.color = Color.argb(alpha, 245, 206, 102)
                canvas.drawCircle(cx, baseY - 92f, 4f, paint)
            }
        }
    }

    private fun drawPlayer(canvas: Canvas, p: PlayerState, dawn: Float, time: Float) {
        val alpha = when {
            p.hiding -> 125
            p.invulnTimer > 0f && ((p.invulnTimer * 16f).toInt() % 2 == 0) -> 150
            else -> 255
        }

        // Dynamic flowing crimson scarf behind the ninja
        val nodes = p.scarfNodes
        if (nodes.size >= 2) {
            strokePaint.color = Color.argb(alpha, 198, 42, 54)
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeJoin = Paint.Join.ROUND
            for (i in 0 until nodes.size - 1) {
                val widthFactor = 1f - i.toFloat() / nodes.size
                strokePaint.strokeWidth = (9.5f * widthFactor + 2.2f)
                canvas.drawLine(nodes[i].x, nodes[i].y, nodes[i + 1].x, nodes[i + 1].y, strokePaint)
            }
        }

        canvas.save()
        val pivotX = p.centerX
        val pivotY = p.bottom
        canvas.translate(pivotX, pivotY)
        val flip = if (p.facingRight) 1f else -1f
        canvas.scale(flip * p.squashX, p.squashY)

        // Subtle rim glow around ninja so silhouette always pops cleanly against dark terrain
        val bodyCol = if (p.hurtFlashTimer > 0f) Color.argb(alpha, 224, 72, 82) else Color.argb(alpha, 10, 12, 18)
        val rimCol = blendColor(Color.rgb(92, 118, 152), Color.rgb(255, 228, 148), dawn)
        val crouch = if (p.hiding) 10f else 0f
        val moving = abs(p.vx) > 25f
        val runSin = if (moving && p.grounded) sin(p.runAnimPhase) else 0f
        val legSwing = if (p.climbing) sin(p.runAnimPhase) * 8f else runSin * 13f
        val armSwing = -legSwing * 0.85f
        val lean = if (!p.grounded) 0.14f else if (moving) 0.22f else 0f

        canvas.rotate(Math.toDegrees(lean.toDouble()).toFloat())

        // Legs
        strokePaint.color = bodyCol
        strokePaint.strokeWidth = 7.5f
        strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(-3f, -20f + crouch, -6f + legSwing, -2f, strokePaint)
        canvas.drawLine(3f, -20f + crouch, 6f - legSwing, -2f, strokePaint)

        // Back arm
        strokePaint.strokeWidth = 6f
        canvas.drawLine(0f, -38f + crouch, -10f + armSwing, -24f + crouch, strokePaint)

        // Torso
        paint.color = bodyCol
        rect.set(-9f, -43f + crouch, 9f, -18f + crouch)
        canvas.drawRoundRect(rect, 5f, 5f, paint)
        // Subtle crimson sash belt
        paint.color = Color.argb(alpha, 186, 40, 52)
        canvas.drawRect(-9f, -24f + crouch, 9f, -20f + crouch, paint)

        // Front arm
        strokePaint.color = bodyCol
        canvas.drawLine(2f, -38f + crouch, 12f - armSwing, -23f + crouch, strokePaint)

        // Head with subtle moon/sun rim highlight
        paint.color = bodyCol
        canvas.drawCircle(2f, -49f + crouch, 10.5f, paint)
        strokePaint.color = Color.argb((alpha * 0.65f).toInt(), Color.red(rimCol), Color.green(rimCol), Color.blue(rimCol))
        strokePaint.strokeWidth = 1.6f
        canvas.drawArc(-8.5f, -59.5f + crouch, 12.5f, -38.5f + crouch, 200f, 150f, false, strokePaint)

        // Sharp iconic glowing ninja eyes
        paint.color = Color.argb(alpha, 255, 232, 148)
        canvas.drawOval(5f, -52f + crouch, 10.5f, -49f + crouch, paint)

        canvas.restore()

        // Soft stealth shield halo when hidden safely
        if (p.hiding) {
            val hPulse = 0.85f + 0.15f * sin(time * 4f)
            strokePaint.color = Color.argb(110, 96, 214, 206)
            strokePaint.strokeWidth = 2f
            canvas.drawCircle(p.centerX, p.centerY + 4f, 34f * hPulse, strokePaint)
        }

        // Crisp metallic-gold katana slash crescent during Ninja Attack (حمله)
        if (p.attackTimer > 0f) {
            val u = 1f - (p.attackTimer / 0.24f)
            val dir = if (p.facingRight) 1f else -1f
            val alphaSlash = ((1f - u) * 240f).toInt().coerceIn(0, 255)
            canvas.save()
            canvas.translate(p.centerX + dir * 24f, p.centerY + 2f)
            if (!p.facingRight) canvas.scale(-1f, 1f)
            strokePaint.color = Color.argb(alphaSlash, 255, 226, 128)
            strokePaint.strokeWidth = 10f * (1f - u * 0.5f)
            rect.set(-48f, -52f, 64f, 44f)
            canvas.drawArc(rect, -85f + u * 25f, 165f - u * 35f, false, strokePaint)
            strokePaint.color = Color.argb((alphaSlash * 0.85f).toInt(), 255, 255, 255)
            strokePaint.strokeWidth = 3.5f
            canvas.drawArc(rect, -78f + u * 25f, 148f - u * 35f, false, strokePaint)
            canvas.restore()
        }

        // Radiant cyan-gold shockwave aura during Special Ability (قدرت ویژه)
        if (p.specialTimer > 0f) {
            val u = 1f - (p.specialTimer / 0.32f)
            val rWave = 36f + u * 96f
            val alphaWave = ((1f - u) * 225f).toInt().coerceIn(0, 255)
            strokePaint.color = Color.argb(alphaWave, 86, 226, 255)
            strokePaint.strokeWidth = 8f * (1f - u * 0.5f)
            canvas.drawCircle(p.centerX, p.centerY, rWave, strokePaint)
            strokePaint.color = Color.argb((alphaWave * 0.7f).toInt(), 255, 222, 106)
            strokePaint.strokeWidth = 3.5f
            canvas.drawCircle(p.centerX, p.centerY, rWave * 0.72f, strokePaint)
        }
    }

    private fun drawSecretPassages(canvas: Canvas, sim: GameSimulation, left: Float, right: Float, dawn: Float) {
        val veilColor = blendColor(Color.rgb(9, 13, 21), Color.rgb(42, 68, 56), dawn)
        for (sp in sim.level.secretPassages) {
            if (sp.x + sp.width < left || sp.x > right) continue
            val a = (sp.revealAlpha * 238f).toInt().coerceIn(0, 255)
            if (a < 8) continue
            paint.color = Color.argb(a, Color.red(veilColor), Color.green(veilColor), Color.blue(veilColor))
            rect.set(sp.x, sp.y, sp.x + sp.width, sp.y + sp.height)
            canvas.drawRoundRect(rect, 18f, 18f, paint)
            // Tiny subtle glowing fissure hints so observant explorers discover secrets!
            strokePaint.color = Color.argb((a * 0.25f).toInt(), 112, 224, 236)
            strokePaint.strokeWidth = 2f
            canvas.drawLine(sp.x + 26f, sp.y + 30f, sp.x + 42f, sp.y + 66f, strokePaint)
        }
    }

    private fun drawParticles(canvas: Canvas, particles: List<Particle>) {
        for (pt in particles) {
            val ratio = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val baseA = Color.alpha(pt.color)
            val a = (baseA * ratio).toInt().coerceIn(0, 255)
            paint.color = Color.argb(a, Color.red(pt.color), Color.green(pt.color), Color.blue(pt.color))
            val r = pt.size * (0.4f + 0.6f * ratio)
            if (pt.glow && r > 2.2f) {
                glowPaint.color = Color.argb((a * 0.35f).toInt(), Color.red(pt.color), Color.green(pt.color), Color.blue(pt.color))
                canvas.drawCircle(pt.x, pt.y, r * 2.4f, glowPaint)
            }
            canvas.drawCircle(pt.x, pt.y, r, paint)
        }
    }

    private fun drawAmbientMotes(
        canvas: Canvas, w: Float, h: Float, scale: Float, motes: List<AmbientMote>, dawn: Float, time: Float
    ) {
        val step = when (graphicsQuality) {
            GraphicsQuality.HIGH -> 1
            GraphicsQuality.MEDIUM -> 2
            GraphicsQuality.LOW -> 4
        }
        for (i in motes.indices step step) {
            val m = motes[i]
            val sx = (m.x / 1600f) * w
            val sy = (m.y / 720f) * h
            val pulse = 0.45f + 0.55f * sin(time * 2.2f + m.phase)
            val alpha = (pulse * (95 + dawn * 110)).toInt()
            paint.color = if (dawn > 0.3f) {
                Color.argb(alpha, 255, 240, 168)
            } else {
                Color.argb(alpha, 165, 195, 224)
            }
            canvas.drawCircle(sx, sy, m.size * scale * 0.85f, paint)
        }
    }

    private fun drawForegroundMist(canvas: Canvas, w: Float, h: Float, camX: Float, dawn: Float, time: Float) {
        val alpha = ((1f - dawn) * 58f).toInt()
        if (alpha <= 3) return
        val scroll = (camX * 0.55f + time * 18f) % 520f
        paint.color = Color.argb(alpha, 18, 28, 42)
        var x = -scroll - 260f
        while (x < w + 320f) {
            rect.set(x, h * 0.88f, x + 440f, h * 1.15f)
            canvas.drawOval(rect, paint)
            x += 340f
        }
    }

    private fun drawPostOverlays(
        canvas: Canvas, w: Float, h: Float, sim: GameSimulation, dawn: Float, time: Float
    ) {
        // Cinematic dark vignette (dissolves cleanly in golden dawn!)
        val vigAlpha = ((1f - dawn * 0.88f) * 145f).toInt().coerceIn(0, 180)
        if (vigAlpha > 6) {
            glowPaint.shader = RadialGradient(
                w * 0.5f, h * 0.5f, max(w, h) * 0.68f,
                intArrayOf(Color.TRANSPARENT, Color.argb(vigAlpha, 3, 5, 10)),
                floatArrayOf(0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, glowPaint)
            glowPaint.shader = null
        }

        // Tense crimson pulse when detected by a shadow hunter
        if (sim.player.detectedByShadow && sim.phase == GamePhase.PLAYING) {
            val danger = (0.5f + 0.5f * sin(time * 9f)) * 95f
            glowPaint.shader = RadialGradient(
                w * 0.5f, h * 0.5f, max(w, h) * 0.62f,
                intArrayOf(Color.TRANSPARENT, Color.argb(danger.toInt(), 185, 22, 34)),
                floatArrayOf(0.58f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, glowPaint)
            glowPaint.shader = null
        }

        // Warm golden morning wash right as Golden Orb peaks
        if (sim.level.goldenOrb.expansionProgress > 0.01f && sim.level.goldenOrb.expansionProgress < 0.72f) {
            val flash = sin((sim.level.goldenOrb.expansionProgress / 0.72f) * PI).toFloat() * 145f
            canvas.drawColor(Color.argb(flash.toInt(), 255, 238, 178))
        }
    }

    private fun blendColor(from: Int, to: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val r = (Color.red(from) + (Color.red(to) - Color.red(from)) * f).toInt()
        val g = (Color.green(from) + (Color.green(to) - Color.green(from)) * f).toInt()
        val b = (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * f).toInt()
        return Color.rgb(r, g, b)
    }
}
