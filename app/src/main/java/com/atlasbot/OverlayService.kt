package com.atlasbot

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var root: View
    private lateinit var statusView: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            statusView.text = BotEngine.status
            handler.postDelayed(this, 500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)
        root = LayoutInflater.from(this).inflate(R.layout.overlay_panel, null)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 220
        }

        statusView = root.findViewById(R.id.status)
        root.findViewById<Button>(R.id.start).setOnClickListener { BotEngine.start(this) }
        root.findViewById<Button>(R.id.stop).setOnClickListener { BotEngine.stop() }

        root.setOnTouchListener(object : View.OnTouchListener {
            private var dx = 0
            private var dy = 0
            private var sx = 0
            private var sy = 0

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        dx = lp.x
                        dy = lp.y
                        sx = e.rawX.toInt()
                        sy = e.rawY.toInt()
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        lp.x = dx + (e.rawX.toInt() - sx)
                        lp.y = dy + (e.rawY.toInt() - sy)
                        wm.updateViewLayout(root, lp)
                        return true
                    }
                }
                return false
            }
        })

        wm.addView(root, lp)
        handler.post(ticker)
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        BotEngine.stop()
        if (::root.isInitialized) wm.removeView(root)
        super.onDestroy()
    }
}
