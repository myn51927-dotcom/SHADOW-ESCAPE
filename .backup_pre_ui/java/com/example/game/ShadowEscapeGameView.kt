package com.example.game

import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.View

/**
 * Hardware-accelerated native Android View running a smooth Choreographer-driven
 * 60+ FPS game loop cleanly synchronized to display vsync.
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

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        keepScreenOn = true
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
        val dt = if (lastFrameNanos == 0L) {
            1f / 60f
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        }
        lastFrameNanos = frameTimeNanos

        simulation.step(dt)
        invalidate()

        // Emit HUD snapshot smoothly (~20 Hz) to keep Compose overhead minimal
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
