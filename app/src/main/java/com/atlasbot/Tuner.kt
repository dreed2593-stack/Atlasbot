package com.atlasbot

import kotlin.math.max
import kotlin.random.Random

object Tuner {
    private const val WINDOW = 5
    private const val SCALE_START = 0.30f
    private const val SCALE_MIN = 0.04f

    private val samples = ArrayDeque<Int>()
    private var scale = SCALE_START
    private var shots = 0

    var best = BowlingSolver.Params()
        private set
    private var bestAvg = -1.0

    var current = BowlingSolver.Params()
        private set

    fun next(): BowlingSolver.Params {
        current = mutate(best, scale)
        return current
    }

    fun record(pinsDown: Int) {
        shots++
        samples.addLast(pinsDown)
        while (samples.size > WINDOW) samples.removeFirst()
        if (samples.size < WINDOW) return

        val avg = samples.average()
        if (avg > bestAvg) {
            bestAvg = avg
            best = current.copy()
        } else {
            current = best.copy()
        }
        if (shots % 20 == 0) scale = max(SCALE_MIN, scale * 0.8f)
    }

    fun stats(): String =
        "best avg %.2f scale %.2f shots %d".format(bestAvg.coerceAtLeast(0.0), scale, shots)

    private fun mutate(base: BowlingSolver.Params, s: Float): BowlingSolver.Params {
        fun jitter(v: Float, lo: Float, hi: Float) =
            (v + Random.nextFloat() * 2f * s - s).coerceIn(lo, hi)
        return BowlingSolver.Params(
            aimBias = jitter(base.aimBias, -1f, 1f),
            power = jitter(base.power, 0.45f, 1f),
            hook = jitter(base.hook, -1f, 1f),
            durationMs = (base.durationMs + (Random.nextFloat() * 2f * s * 120f - s * 120f))
                .toLong().coerceIn(160L, 520L)
        )
    }
}
