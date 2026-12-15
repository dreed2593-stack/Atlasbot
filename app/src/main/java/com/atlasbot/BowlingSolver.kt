package com.atlasbot

import android.graphics.Path
import android.graphics.PointF

object BowlingSolver {
    data class Params(
        var aimBias: Float = 0.0f,
        var power: Float = 0.82f,
        var hook: Float = 0.0f,
        var durationMs: Long = 280L
    )

    fun plan(width: Int, height: Int, pins: List<PointF>, p: Params): Path {
        val sorted = pins.sortedBy { it.y }
        val front = sorted.take(3)
        val cx = front.map { it.x }.average().toFloat()
        val cy = front.map { it.y }.average().toFloat()

        val targetX = (cx + p.aimBias * width * 0.14f).coerceIn(width * 0.05f, width * 0.95f)
        val startX = (width * 0.5f + p.hook * width * 0.20f).coerceIn(width * 0.05f, width * 0.95f)
        val startY = height * 0.86f
        val endY = (startY - (startY - cy) * p.power).coerceIn(height * 0.10f, startY - 40f)

        val path = Path()
        path.moveTo(startX, startY)
        val ctrlX = (startX + targetX) / 2f - p.hook * width * 0.28f
        val ctrlY = (startY + endY) / 2f
        path.quadTo(ctrlX, ctrlY, targetX, endY)
        return path
    }
}
