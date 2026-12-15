package com.atlasbot

import android.content.Context
import android.graphics.RectF

object Prefs {
    private const val NAME = "atlasbot"
    private fun sp(c: Context) = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun lane(c: Context): RectF {
        val p = sp(c)
        return RectF(
            p.getFloat("lane_l", 0.05f),
            p.getFloat("lane_t", 0.30f),
            p.getFloat("lane_r", 0.95f),
            p.getFloat("lane_b", 0.92f)
        )
    }

    fun setLane(c: Context, r: RectF) {
        sp(c).edit()
            .putFloat("lane_l", r.left)
            .putFloat("lane_t", r.top)
            .putFloat("lane_r", r.right)
            .putFloat("lane_b", r.bottom)
            .apply()
    }

    fun cooldown(c: Context) = sp(c).getInt("cooldown", 2600).toLong()
    fun setCooldown(c: Context, ms: Int) = sp(c).edit().putInt("cooldown", ms).apply()

    fun minPins(c: Context) = sp(c).getInt("min_pins", 1)
    fun setMinPins(c: Context, n: Int) = sp(c).edit().putInt("min_pins", n).apply()
}
