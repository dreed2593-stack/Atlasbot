package com.atlasbot

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService: Service() {

 companion object {
  @Volatile
   var running = false
    private set
     }

      private lateinit var wm: WindowManager
       private lateinit var params: WindowManager.LayoutParams
        private var panel: View? = null
         private lateinit var status: TextView

          private val handler = Handler(Looper.getMainLooper())
           private var bowling = false
            private var lastTapAt = 0L
             private var tapCount = 0

              private val loop = object: Runnable {
               override fun run() {
                if (!bowling) return
                 tick()
                  handler.postDelayed(this, 200L)
                   }
                    }

                     override fun onBind(intent: Intent?): IBinder? = null

                      override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
                       if (panel == null) showPanel()
                        running = true
                         return START_STICKY
                          }

                           override fun onDestroy() {
                            running = false
                             bowling = false
                              handler.removeCallbacks(loop)
                               panel?.let { v ->
                                try {
                                 wm.removeView(v)
                                  } catch (_: Exception) {
                                   }
                                    }
                                     panel = null
                                      super.onDestroy()
                                       }

                                        private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

                                         private fun bg(color: Int, radius: Float): GradientDrawable {
                                          val d = GradientDrawable()
                                           d.setColor(color)
                                            d.cornerRadius = radius
                                             return d
                                              }

                                               @Suppress("DEPRECATION")
                                                private fun showPanel() {
                                                 wm = getSystemService(WINDOW_SERVICE) as WindowManager

                                                  val root = LinearLayout(this)
                                                   root.orientation = LinearLayout.VERTICAL
                                                    root.setPadding(dp(10), dp(8), dp(10), dp(10))
                                                     root.background = bg(0xE6101418.toInt(), dp(12).toFloat())

                                                      val header = TextView(this)
                                                       header.text = "AtlasBot"
                                                        header.setTextColor(Color.WHITE)
                                                         header.textSize = 14f
                                                          header.setPadding(dp(2), dp(2), dp(2), dp(6))

                                                           status = TextView(this)
                                                            status.text = "idle"
                                                             status.setTextColor(0xFF9BE89B.toInt())
                                                              status.textSize = 12f
                                                               status.setPadding(dp(2), 0, dp(2), dp(8))

                                                                val row = LinearLayout(this)
                                                                 row.orientation = LinearLayout.HORIZONTAL

                                                                  val startBtn = Button(this)
                                                                   startBtn.text = "START"
                                                                    startBtn.textSize = 12f
                                                                     startBtn.setOnClickListener { startBowling() }

                                                                      val stopBtn = Button(this)
                                                                       stopBtn.text = "STOP"
                                                                        stopBtn.textSize = 12f
                                                                         stopBtn.setOnClickListener { stopBowling() }

                                                                          val lpStart = LinearLayout.LayoutParams(0, dp(40), 1f)
                                                                           lpStart.rightMargin = dp(6)
                                                                            row.addView(startBtn, lpStart)
                                                                             row.addView(stopBtn, LinearLayout.LayoutParams(0, dp(40), 1f))

                                                                              root.addView(header)
                                                                               root.addView(status)
                                                                                root.addView(row)

                                                                                 val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                                                                                  WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                                                                                   else
                                                                                    WindowManager.LayoutParams.TYPE_PHONE

                                                                                     params = WindowManager.LayoutParams(
                                                                                      WindowManager.LayoutParams.WRAP_CONTENT,
                                                                                       WindowManager.LayoutParams.WRAP_CONTENT,
                                                                                        type,
                                                                                         WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                                                                                          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                                                                                           PixelFormat.TRANSLUCENT
                                                                                            )
                                                                                             params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                                                                                              params.y = dp(48)

                                                                                               header.setOnTouchListener(object: View.OnTouchListener {
                                                                                                private var startX = 0
                                                                                                 private var startY = 0
                                                                                                  private var touchX = 0f
                                                                                                   private var touchY = 0f

                                                                                                    override fun onTouch(v: View, e: MotionEvent): Boolean {
                                                                                                     when (e.action) {
                                                                                                      MotionEvent.ACTION_DOWN -> {
                                                                                                       startX = params.x
                                                                                                        startY = params.y
                                                                                                         touchX = e.rawX
                                                                                                          touchY = e.rawY
                                                                                                           return true
                                                                                                            }
                                                                                                             MotionEvent.ACTION_MOVE -> {
                                                                                                              params.x = startX + (e.rawX - touchX).toInt()
                                                                                                               params.y = startY + (e.rawY - touchY).toInt()
                                                                                                                try {
                                                                                                                 wm.updateViewLayout(root, params)
                                                                                                                  } catch (_: Exception) {
                                                                                                                   }
                                                                                                                    return true
                                                                                                                     }
                                                                                                                      }
                                                                                                                       return false
                                                                                                                        }
                                                                                                                         })

                                                                                                                          try {
                                                                                                                           wm.addView(root, params)
                                                                                                                            panel = root
                                                                                                                             } catch (_: Exception) {
                                                                                                                              }
                                                                                                                               }

                                                                                                                                private fun startBowling() {
                                                                                                                                 if (bowling) return
                                                                                                                                  if (!BotAccessibilityService.connected) {
                                                                                                                                   status.text = "accessibility off"
                                                                                                                                    return
                                                                                                                                     }
                                                                                                                                      if (!ScreenCaptureService.running) {
                                                                                                                                       status.text = "capture off"
                                                                                                                                        return
                                                                                                                                         }
                                                                                                                                          val lane = Prefs.lane(this)
                                                                                                                                           if (lane.right <= lane.left || lane.bottom <= lane.top) {
                                                                                                                                            status.text = "set lane box"
                                                                                                                                             return
                                                                                                                                              }
                                                                                                                                               bowling = true
                                                                                                                                                tapCount = 0
                                                                                                                                                 lastTapAt = 0L
                                                                                                                                                  status.text = "bowling"
                                                                                                                                                   handler.removeCallbacks(loop)
                                                                                                                                                    handler.post(loop)
                                                                                                                                                     }

                                                                                                                                                      private fun stopBowling() {
                                                                                                                                                       bowling = false
                                                                                                                                                        handler.removeCallbacks(loop)
                                                                                                                                                         status.text = "stopped ($tapCount taps)"
                                                                                                                                                          }

                                                                                                                                                           private fun tick() {
                                                                                                                                                            if (!BotAccessibilityService.connected) {
                                                                                                                                                             status.text = "accessibility off"
                                                                                                                                                              return
                                                                                                                                                               }
                                                                                                                                                                if (!ScreenCaptureService.running) {
                                                                                                                                                                 status.text = "capture off"
                                                                                                                                                                  return
                                                                                                                                                                   }
                                                                                                                                                                    val now = System.currentTimeMillis()
                                                                                                                                                                     val cooldown = Prefs.cooldown(this).toLong()
                                                                                                                                                                      if (now - lastTapAt < cooldown) return
                                                                                                                                                                       lastTapAt = now
                                                                                                                                                                        Taps.tapLaneCenter(this)
                                                                                                                                                                         tapCount++
                                                                                                                                                                          val err = BotAccessibilityService.lastGestureError
                                                                                                                                                                           status.text = if (err != null) "bowling · $err" else "bowling · $tapCount"
                                                                                                                                                                            }
                                                                                                                                                                            }