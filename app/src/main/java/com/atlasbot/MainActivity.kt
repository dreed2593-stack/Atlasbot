package com.atlasbot

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity: AppCompatActivity() {

 private lateinit var preview: ImageView
  private lateinit var status: TextView
   private val handler = Handler(Looper.getMainLooper())

    private val projectionLauncher =
     registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
      val data = res.data
       if (res.resultCode == RESULT_OK && data != null) {
        val i = Intent(this, ScreenCaptureService::class.java)
        .putExtra(ScreenCaptureService.EXTRA_DATA, data)
         ContextCompat.startForegroundService(this, i)
          status.text = "capture starting"
           } else {
            status.text = "capture denied"
             }
              }

               private val notifLauncher =
                registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

                 private val previewTick = object: Runnable {
                  override fun run() {
                   ScreenCaptureService.lastError?.let { status.text = "capture failed: $it" }
                    renderPreview()
                     handler.postDelayed(this, 400)
                      }
                       }

                        override fun onCreate(savedInstanceState: Bundle?) {
                         super.onCreate(savedInstanceState)
                          setContentView(R.layout.activity_main)

                           preview = findViewById(R.id.preview)
                            status = findViewById(R.id.status)

                             if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                              notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                               }

                                findViewById<Button>(R.id.btn_overlay).setOnClickListener {
                                 if (!Settings.canDrawOverlays(this)) {
                                  startActivity(
                                   Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                     Uri.parse("package:$packageName")
                                      )
                                       )
                                        } else {
                                         status.text = "overlay already granted"
                                          }
                                           }

                                            findViewById<Button>(R.id.btn_access).setOnClickListener {
                                             startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                              }

                                               findViewById<Button>(R.id.btn_capture).setOnClickListener {
                                                val mgr = getSystemService(MediaProjectionManager::class.java)
                                                 projectionLauncher.launch(mgr.createScreenCaptureIntent())
                                                  }

                                                   findViewById<Button>(R.id.btn_overlay_start).setOnClickListener {
                                                    if (Settings.canDrawOverlays(this)) {
                                                     startService(Intent(this, OverlayService::class.java))
                                                      status.text = "overlay shown"
                                                       } else {
                                                        status.text = "grant overlay first"
                                                         }
                                                          }

                                                           findViewById<Button>(R.id.btn_overlay_stop).setOnClickListener {
                                                            stopService(Intent(this, OverlayService::class.java))
                                                             status.text = "overlay hidden"
                                                              }

                                                               val lane = Prefs.lane(this)
                                                                bindSlider(R.id.sl_lane_l, lane.left) { v -> val r = Prefs.lane(this); r.left = v; Prefs.setLane(this, r) }
                                                                 bindSlider(R.id.sl_lane_t, lane.top) { v -> val r = Prefs.lane(this); r.top = v; Prefs.setLane(this, r) }
                                                                  bindSlider(R.id.sl_lane_r, lane.right) { v -> val r = Prefs.lane(this); r.right = v; Prefs.setLane(this, r) }
                                                                   bindSlider(R.id.sl_lane_b, lane.bottom) { v -> val r = Prefs.lane(this); r.bottom = v; Prefs.setLane(this, r) }

                                                                    findViewById<SeekBar>(R.id.sl_cooldown).apply {
                                                                     max = 4000
                                                                      progress = Prefs.cooldown(this@MainActivity).toInt()
                                                                       setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                                                                        override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                                                                         if (fromUser) Prefs.setCooldown(this@MainActivity, p.coerceAtLeast(1200))
                                                                          }
                                                                           override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                                                                            override fun onStopTrackingTouch(sb: SeekBar?) = Unit
                                                                             })
                                                                              }
                                                                               }

                                                                                private fun bindSlider(id: Int, initial: Float, apply: (Float) -> Unit) {
                                                                                 val sb = findViewById<SeekBar>(id)
                                                                                  sb.max = 100
                                                                                   sb.progress = (initial * 100f).toInt().coerceIn(0, 100)
                                                                                    sb.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                                                                                     override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                                                                                      if (fromUser) apply(p / 100f)
                                                                                       }
                                                                                        override fun onStartTrackingTouch(s: SeekBar?) = Unit
                                                                                         override fun onStopTrackingTouch(s: SeekBar?) = Unit
                                                                                          })
                                                                                           }

                                                                                            private fun renderPreview() {
                                                                                             val bmp = ScreenCaptureService.latest.get() ?: return
                                                                                              if (bmp.isRecycled) return
                                                                                               val copy = bmp.copy(Bitmap.Config.ARGB_8888, true) ?: return
                                                                                                val c = Canvas(copy)
                                                                                                 val paint = Paint().apply {
                                                                                                  style = Paint.Style.STROKE
                                                                                                   strokeWidth = 3f
                                                                                                    color = Color.GREEN
                                                                                                     }
                                                                                                      val lane = Prefs.lane(this)
                                                                                                       c.drawRect(
                                                                                                        RectF(
                                                                                                         lane.left * copy.width,
                                                                                                          lane.top * copy.height,
                                                                                                           lane.right * copy.width,
                                                                                                            lane.bottom * copy.height
                                                                                                             ),
                                                                                                              paint
                                                                                                               )
                                                                                                                preview.setImageBitmap(copy)
                                                                                                                 }

                                                                                                                  override fun onResume() {
                                                                                                                   super.onResume()
                                                                                                                    handler.post(previewTick)
                                                                                                                     }

                                                                                                                      override fun onPause() {
                                                                                                                       handler.removeCallbacks(previewTick)
                                                                                                                        super.onPause()
                                                                                                                         }
                                                                                                                         }