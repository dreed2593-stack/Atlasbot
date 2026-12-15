package com.atlasbot

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object BotEngine {
    private var scope: CoroutineScope? = null
    private var job: Job? = null

    @Volatile
    var running = false
        private set

    @Volatile
    var status = "idle"
        private set

    fun start(context: Context) {
        if (running) return
        val svc = BotAccessibilityService.instance
        if (svc == null) {
            status = "accessibility off"
            return
        }
        if (!ScreenCaptureService.running) {
            status = "capture off"
            return
        }
        running = true
        status = "running"
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = s
        job = s.launch { loop(context.applicationContext, svc) }
    }

    fun stop() {
        running = false
        status = "stopped"
        job?.cancel()
        scope?.cancel()
        job = null
        scope = null
    }

    private suspend fun loop(context: Context, svc: BotAccessibilityService) {
        var lastShot = 0L
        while (running) {
            try {
                val frame = ScreenCaptureService.latest.get()
                if (frame == null || frame.isRecycled) {
                    delay(250)
                    continue
                }
                val lane = Prefs.lane(context)
                val pins = Vision.detectPins(frame, lane)
                val now = System.currentTimeMillis()
                val ready = pins.size >= Prefs.minPins(context) &&
                    now - lastShot > Prefs.cooldown(context)

                if (ready) {
                    lastShot = now
                    val before = pins.size
                    val params = Tuner.next()
                    val path = BowlingSolver.plan(frame.width, frame.height, pins, params)
                    svc.swipe(path, params.durationMs) {}
                    status = "bowled ${params.durationMs}ms"
                    delay(params.durationMs + 1800L)

                    val after = ScreenCaptureService.latest.get()
                    if (after != null && !after.isRecycled) {
                        val remaining = Vision.detectPins(after, Prefs.lane(context)).size
                        Tuner.record((before - remaining).coerceAtLeast(0))
                        status = Tuner.stats()
                    }
                }
            } catch (_: Exception) {
            }
            delay(320)
        }
    }
}
