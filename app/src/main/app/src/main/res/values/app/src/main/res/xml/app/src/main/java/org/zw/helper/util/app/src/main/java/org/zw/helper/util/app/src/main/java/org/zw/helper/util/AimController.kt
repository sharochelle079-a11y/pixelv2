package org.zw.helper.util

import android.graphics.Bitmap
import android.graphics.Color
import java.util.Random
import kotlin.math.abs
import kotlin.math.hypot

class AimController {
    var outlineR = 255
    var outlineG = 60
    var outlineB = 60
    var tolerance = 60
    var fovRadius = 380f

    private val rng = Random()
    private var aimOffsetX = 0f
    private var aimOffsetY = 0f

    @Volatile var targetDx = 0f
    @Volatile var targetDy = 0f
    @Volatile var hasTarget = false
    @Volatile var targetFirstSeenMs = 0L
    @Volatile var targetLastMoveMs = 0L

    private var lastScanMs = 0L
    private var lastBestX = 0f
    private var lastBestY = 0f

    fun shouldProcess(): Boolean {
        val pkg = BotAccessibilityService.currentPkg.lowercase()
        return pkg.contains("netease") || pkg.contains("g93na")
    }

    fun process(bmp: Bitmap) {
        val now = System.currentTimeMillis()
        if (now - lastScanMs < 40 + rng.nextInt(20)) return
        lastScanMs = now

        val w = bmp.width
        val h = bmp.height
        val cx = w / 2f
        val cy = h / 2f
        val stride = 4 + rng.nextInt(3)

        var bestX = 0f
        var bestY = 0f
        var bestD = fovRadius
        var found = false

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = bmp.getPixel(x, y)
                if (Color.alpha(p) >= 200) {
                    val r = Color.red(p)
                    val g = Color.green(p)
                    val b = Color.blue(p)
                    if (abs(r - outlineR) < tolerance &&
                        abs(g - outlineG) < tolerance &&
                        abs(b - outlineB) < tolerance) {
                        val d = hypot((x - cx).toDouble(), (y - cy).toDouble()).toFloat()
                        if (d < bestD) {
                            bestD = d; bestX = x.toFloat(); bestY = y.toFloat()
                            found = true
                        }
                    }
                }
                x += stride
            }
            y += stride
        }

        if (!found) {
            if (hasTarget) {
                hasTarget = false
                aimOffsetX = 0f; aimOffsetY = 0f
            }
            return
        }

        if (!hasTarget) {
            targetFirstSeenMs = now
            aimOffsetX = (rng.nextFloat() - 0.5f) * 7f
            aimOffsetY = (rng.nextFloat() - 0.5f) * 7f
        }

        if (abs(bestX - lastBestX) > 4 || abs(bestY - lastBestY) > 4) {
            targetLastMoveMs = now
            lastBestX = bestX
            lastBestY = bestY
        }

        hasTarget = true
        targetDx = (bestX - cx) + aimOffsetX
        targetDy = (bestY - cy) + aimOffsetY
    }
}
