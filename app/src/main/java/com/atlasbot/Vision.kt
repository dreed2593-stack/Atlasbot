package com.atlasbot

import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.RectF
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

object Vision {
    private const val MIN_AREA = 40.0
    private const val MAX_AREA = 4000.0

    fun detectPins(bmp: Bitmap, lane: RectF): List<PointF> {
        val out = ArrayList<PointF>()
        val full = Mat()
        val roi = Mat()
        val hsv = Mat()
        val mask = Mat()
        val contours = ArrayList<MatOfPoint>()
        val hierarchy = Mat()
        try {
            Utils.bitmapToMat(bmp, full)
            val x = (lane.left * full.cols()).toInt().coerceIn(0, full.cols() - 2)
            val y = (lane.top * full.rows()).toInt().coerceIn(0, full.rows() - 2)
            val w = ((lane.right - lane.left) * full.cols()).toInt().coerceAtLeast(2)
            val h = ((lane.bottom - lane.top) * full.rows()).toInt().coerceAtLeast(2)
            val rw = w.coerceAtMost(full.cols() - x)
            val rh = h.coerceAtMost(full.rows() - y)

            full.submat(y, y + rh, x, x + rw).copyTo(roi)
            Imgproc.cvtColor(roi, roi, Imgproc.COLOR_RGBA2RGB)
            Imgproc.cvtColor(roi, hsv, Imgproc.COLOR_RGB2HSV)
            Core.inRange(hsv, Scalar(0.0, 0.0, 165.0), Scalar(180.0, 70.0, 255.0), mask)
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN, Mat.ones(Size(3.0, 3.0), 0))
            Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)

            for (c in contours) {
                val area = Imgproc.contourArea(c)
                if (area < MIN_AREA || area > MAX_AREA) continue
                val r = Imgproc.boundingRect(c)
                val ratio = r.width.toFloat() / r.height.toFloat()
                if (ratio < 0.45f || ratio > 2.2f) continue
                out.add(PointF(x + r.x + r.width / 2f, y + r.y + r.height / 2f))
            }
        } catch (_: Exception) {
        } finally {
            for (c in contours) c.release()
            hierarchy.release()
            mask.release()
            hsv.release()
            roi.release()
            full.release()
        }
        return out
    }
}
