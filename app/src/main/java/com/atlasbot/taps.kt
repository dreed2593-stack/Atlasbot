package com.atlasbot

import android.content.Context
import android.graphics.Point
import android.util.DisplayMetrics
import android.view.WindowManager

object Taps {

 fun screenSize(ctx: Context): Point {
  val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
   val m = DisplayMetrics()
    @Suppress("DEPRECATION")
     wm.defaultDisplay.getRealMetrics(m)
      return Point(m.widthPixels, m.heightPixels)
       }

        fun tapNormalized(ctx: Context, nx: Float, ny: Float) {
         val s = screenSize(ctx)
          val x = nx.coerceIn(0f, 1f) * s.x
           val y = ny.coerceIn(0f, 1f) * s.y
            BotAccessibilityService.tap(x, y)
             }

              fun tapLaneCenter(ctx: Context) {
               val lane = Prefs.lane(ctx)
                tapNormalized(ctx, (lane.left + lane.right) / 2f, (lane.top + lane.bottom) / 2f)
                 }

                  fun tapFromBitmap(ctx: Context, bx: Float, by: Float, bw: Int, bh: Int) {
                   if (bw <= 0 || bh <= 0) return
                    tapNormalized(ctx, bx / bw, by / bh)
                     }
                     }