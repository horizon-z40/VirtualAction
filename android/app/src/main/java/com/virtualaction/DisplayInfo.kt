package com.virtualaction

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager

data class DisplayBounds(val width: Int, val height: Int) {
    fun contains(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height
}

object DisplayInfo {
    fun bounds(context: Context): DisplayBounds {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds: Rect = windowManager.currentWindowMetrics.bounds
            DisplayBounds(bounds.width(), bounds.height())
        } else {
            @Suppress("DEPRECATION")
            val display = windowManager.defaultDisplay
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            display.getRealMetrics(metrics)
            DisplayBounds(metrics.widthPixels, metrics.heightPixels)
        }
    }
}
