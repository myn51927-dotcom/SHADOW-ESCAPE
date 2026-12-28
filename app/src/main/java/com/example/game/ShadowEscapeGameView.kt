package com.example.game

import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.View
import com.example.data.GraphicsQuality

/**
 * Hardware-accelerated native Android View running a smooth Choreographer-driven
 * game loop respecting the user's selected FPS cap (30 / 60) and graphics quality.
 */
class ShadowEscapeGameView(
    context: Context,
    private val simulation: GameSimulation,
    private val onHudSnapshot: (GameHudSnapshot) -> Unit
) : View(context), Choreographer.FrameCallback {

    private val renderer = GameRenderer()
    private val choreographer = Choreographer.getInstance()
    private var running = false
    private var lastFrameNanos = 0L
    private var hudEmitAccum = 0f

    @Volatile
    var targetFps: Int = 60

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        keepScreenOn = true
    }

    fun applyGraphicsQuality(quality: GraphicsQuality) {
        renderer.graphicsQuality = quality
    }

    fun startLoop() {
        if (running) return
        running = true
        lastFrameNanos = 0L
        choreographer.postFrameCallback(this)
    }

    fun stopLoop() {
        running = false
        choreographer.removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return

        // Pace smoothly if user chose 30 FPS in Settings
        val minIntervalNs = if (targetFps <= 30) 31_000_000L else 0L
        if (lastFrameNanos != 0L && minIntervalNs > 0L && (frameTimeNanos - lastFrameNanos) < minIntervalNs) {
            choreographer.postFrameCallback(this)
            return
        }

        val dt = if (lastFrameNanos == 0L) {
            1f / targetFps.coerceAtLeast(30)
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        }
        lastFrameNanos = frameTimeNanos

        simulation.step(dt)
        invalidate()

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.05f) {
            hudEmitAccum = 0f
            onHudSnapshot(
                simulation.buildSnapshot(
                    hasSave = false,
                    bestCoins = 0,
                    bestRelics = 0,
                    bestTimeSeconds = 0f,
                    completed = false
                )
            )
        }

        choreographer.postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        renderer.render(canvas, width, height, simulation)
    }

    override fun onDetachedFromWindow() {
        stopLoop()
        super.onDetachedFromWindow()
    }
}
