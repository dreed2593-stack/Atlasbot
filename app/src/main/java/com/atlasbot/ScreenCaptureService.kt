package com.atlasbot

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.util.concurrent.atomic.AtomicReference

class ScreenCaptureService: Service() {

 companion object {
  const val EXTRA_DATA = "data"
   private const val CHANNEL = "capture"
    private const val NOTIF_ID = 41
     private const val SCALE = 0.5f
      private const val TAG = "AtlasBotCapture"

       val latest = AtomicReference<Bitmap?>(null)

        @Volatile
         var running = false
          private set

           @Volatile
            var lastError: String? = null
             private set
              }

               private var projection: MediaProjection? = null
                private var virtualDisplay: VirtualDisplay? = null
                 private var reader: ImageReader? = null

                  override fun onBind(intent: Intent?): IBinder? = null

                   override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
                    val data = intent?.getParcelableExtra<Intent>(EXTRA_DATA)
                     if (data == null) {
                      lastError = "no projection data"
                       stopSelf()
                        return START_NOT_STICKY
                         }

                          try {
                           startForegroundWithType()

                            val mgr = getSystemService(MediaProjectionManager::class.java)
                             projection = mgr.getMediaProjection(Activity.RESULT_OK, data)

                              val metrics = DisplayMetrics()
                               val dm = getSystemService(DisplayManager::class.java)
                                val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
                                 @Suppress("DEPRECATION")
                                  display.getRealMetrics(metrics)

                                   val w = (metrics.widthPixels * SCALE).toInt().coerceAtLeast(2)
                                    val h = (metrics.heightPixels * SCALE).toInt().coerceAtLeast(2)

                                     reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
                                      reader?.setOnImageAvailableListener({ r ->
                                       val image = r.acquireLatestImage() ?: return@setOnImageAvailableListener
                                        try {
                                         val plane = image.planes[0]
                                          val rowPadding = plane.rowStride - plane.pixelStride * w
                                           val paddedWidth = w + rowPadding / plane.pixelStride
                                            val padded = Bitmap.createBitmap(paddedWidth, h, Bitmap.Config.ARGB_8888)
                                             padded.copyPixelsFromBuffer(plane.buffer)
                                              val cropped = Bitmap.createBitmap(padded, 0, 0, w, h)
                                               latest.getAndSet(cropped)?.recycle()
                                                if (padded !== cropped) padded.recycle()
                                                 } catch (e: Exception) {
                                                  Log.e(TAG, "frame copy failed", e)
                                                   } finally {
                                                    image.close()
                                                     }
                                                      }, Handler(Looper.getMainLooper()))

                                                       virtualDisplay = projection?.createVirtualDisplay(
                                                        "atlasbot",
                                                         w, h, metrics.densityDpi,
                                                          DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                                                           reader?.surface, null, null
                                                            )

                                                             running = true
                                                              lastError = null
                                                               return START_STICKY
                                                                } catch (e: Exception) {
                                                                 Log.e(TAG, "capture start failed", e)
                                                                  lastError = e.javaClass.simpleName + ": " + (e.message ?: "")
                                                                   running = false
                                                                    stopSelf()
                                                                     return START_NOT_STICKY
                                                                      }
                                                                       }

                                                                        private fun startForegroundWithType() {
                                                                         val notification = buildNotification()
                                                                          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                                           ServiceCompat.startForeground(
                                                                            this,
                                                                             NOTIF_ID,
                                                                              notification,
                                                                               ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                                                                                )
                                                                                 } else {
                                                                                  startForeground(NOTIF_ID, notification)
                                                                                   }
                                                                                    }

                                                                                     override fun onDestroy() {
                                                                                      running = false
                                                                                       virtualDisplay?.release()
                                                                                        reader?.close()
                                                                                         projection?.stop()
                                                                                          latest.getAndSet(null)?.recycle()
                                                                                           super.onDestroy()
                                                                                            }

                                                                                             private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL)
                                                                                             .setContentTitle("AtlasBot")
                                                                                             .setContentText("Screen capture active")
                                                                                             .setSmallIcon(android.R.drawable.ic_menu_camera)
                                                                                             .setOngoing(true)
                                                                                             .build()

                                                                                              override fun onCreate() {
                                                                                               super.onCreate()
                                                                                                val nm = getSystemService(NotificationManager::class.java)
                                                                                                 if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                                                                  nm.createNotificationChannel(
                                                                                                   NotificationChannel(CHANNEL, "Capture", NotificationManager.IMPORTANCE_LOW)
                                                                                                    )
                                                                                                     }
                                                                                                      }
                                                                                                      }