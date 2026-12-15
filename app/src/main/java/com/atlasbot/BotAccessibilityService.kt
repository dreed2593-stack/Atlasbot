package com.atlasbot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class BotAccessibilityService: AccessibilityService() {

 companion object {
  private const val TAG = "AtlasBotA11y"
   private const val TAP_MS = 60L

    @Volatile
     var instance: BotAccessibilityService? = null
      private set

       @Volatile
        var lastGestureError: String? = null
         private set

          val connected: Boolean get() = instance != null

           fun tap(x: Float, y: Float) {
            val svc = instance
             if (svc == null) {
              lastGestureError = "accessibility service not connected"
               return
                }
                 svc.main.post { svc.dispatch(x, y) }
                  }
                   }

                    private val main = Handler(Looper.getMainLooper())

                     override fun onServiceConnected() {
                      super.onServiceConnected()
                       instance = this
                        lastGestureError = null
                         Log.i(TAG, "connected")
                          }

                           override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

                            override fun onInterrupt() = Unit

                             override fun onUnbind(intent: Intent?): Boolean {
                              instance = null
                               return super.onUnbind(intent)
                                }

                                 override fun onDestroy() {
                                  instance = null
                                   super.onDestroy()
                                    }

                                     private fun dispatch(x: Float, y: Float) {
                                      if (x <= 0f || y <= 0f) {
                                       lastGestureError = "bad coords $x,$y"
                                        return
                                         }
                                          val path = Path().apply { moveTo(x, y) }
                                           val gesture = GestureDescription.Builder()
                                           .addStroke(GestureDescription.StrokeDescription(path, 0L, TAP_MS))
                                           .build()

                                            val accepted = dispatchGesture(gesture, object: GestureResultCallback() {
                                             override fun onCompleted(d: GestureDescription?) {
                                              lastGestureError = null
                                               }

                                                override fun onCancelled(d: GestureDescription?) {
                                                 lastGestureError = "gesture cancelled"
                                                  }
                                                   }, null)

                                                    if (!accepted) lastGestureError = "dispatchGesture rejected"
                                                     }
                                                     }