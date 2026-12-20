package org.zw.helper.util

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import java.util.Random
import kotlin.math.abs
import kotlin.math.hypot

class DragLockAim(
    private val svc: BotAccessibilityService,
    private val aim: AimController
) {
    private val rng = Random()
    private val gain = 0.32f + rng.nextFloat() * 0.16f
    private val deadzone = 4f + rng.nextFloat() * 4f
    private val reactionDelayMs = 40 + rng.nextInt(70)

    private var anchorX = 0f
    private var anchorY = 0f
    private var anchorSet = false

    @Volatile var running = false
    @Volatile var enabled = true

    private var fingerX = 0f
    private var fingerY = 0f
    private var active = false
    private var stroke: GestureDescription.StrokeDescription? = null
    private var gestureStartWall = 0L
    private var nextStartMs = 0L

    fun setAnchor(x: Float, y: Float) {
        anchorX = x; anchorY = y; anchorSet = true
    }

    fun start() {
        running = true
        Thread {
            while (running) {
                try { tick() } catch (_: Throwable) {}
                Thread.sleep(8)
            }
        }.apply { isDaemon = true }.start()
    }

    fun stop() {
        running = false
        releaseGesture()
    }

    private fun tick() {
        if (!enabled || !aim.shouldProcess()) {
            releaseGesture(); return
        }
        if (!anchorSet) return

        if (active && System.currentTimeMillis() - gestureStartWall > 55_000L) {
            releaseGesture()
        }

        if (!aim.hasTarget) {
            releaseGesture(); return
        }

        val now = System.currentTimeMillis()
        if (now - aim.targetFirstSeenMs < reactionDelayMs) return

        var dx = aim.targetDx.coerceIn(-320f, 320f)
        var dy = aim.targetDy.coerceIn(-320f, 320f)
        if (abs(dx) < deadzone) dx = 0f
        if (abs(dy) < deadzone) dy = 0f

        val jx = (rng.nextFloat() - 0.5f) * 1.5f
        val jy = (rng.nextFloat() - 0.5f) * 1.5f

        val mx = dx * gain + jx
        val my = dy * gain + jy
        val strokeMs = (70 + rng.nextInt(41)).toLong()

        if (!active) {
            fingerX = anchorX
            fingerY = anchorY
            val path = bezierPath(fingerX, fingerY, fingerX + mx, fingerY + my)
            val s = GestureDescription.StrokeDescription(path, 0, strokeMs, true)
            val g = GestureDescription.Builder().addStroke(s).build()
            if (svc.dispatch(g)) {
                stroke = s
                fingerX += mx
                fingerY += my
                active = true
                gestureStartWall = System.currentTimeMillis()
                nextStartMs = strokeMs
            }
            return
        }

        if (aim.targetLastMoveMs > 0 && System.currentTimeMillis() - aim.targetLastMoveMs > 4000L) {
            releaseGesture(); return
        }

        val wallNext = gestureStartWall + nextStartMs
        if (System.currentTimeMillis() >= wallNext - 24) {
            val s = stroke ?: return
            val path = bezierPath(fingerX, fingerY, fingerX + mx, fingerY + my)
            val cont = s.continueStroke(path, nextStartMs, strokeMs, true)
            val g = GestureDescription.Builder().addStroke(cont).build()
            if (svc.dispatch(g)) {
                stroke = cont
                fingerX += mx
                fingerY += my
                nextStartMs += strokeMs
            } else {
                releaseGesture()
            }
        }
    }

    private fun bezierPath(x0: Float, y0: Float, x1: Float, y1: Float): Path {
        val dx = x1 - x0
        val dy = y1 - y0
        val len = hypot(dx, dy)
        if (len < 0.5f) {
            return Path().apply {
                moveTo(x0, y0)
                lineTo(x0 + 0.01f, y0 + 0.01f)
            }
        }
        val perpX = -dy / len
        val perpY = dx / len
        val curve = (rng.nextFloat() - 0.5f) * len * 0.12f
        val cx = (x0 + x1) * 0.5f + perpX * curve
        val cy = (y0 + y1) * 0.5f + perpY * curve
        return Path().apply {
            moveTo(x0, y0)
            quadraticBezierTo(cx, cy, x1, y1)
        }
    }

    private fun releaseGesture() {
        if (!active) return
        val s = stroke
        if (s != null) {
            val endPath = Path().apply {
                moveTo(fingerX, fingerY)
                lineTo(fingerX + 0.01f, fingerY + 0.01f)
            }
            val end = s.continueStroke(endPath, nextStartMs, 16, false)
            svc.dispatch(GestureDescription.Builder().addStroke(end).build())
        }
        active = false
        stroke = null
    }
}
