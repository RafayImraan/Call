package com.callguardai.client

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

object ScamOverlayManager {
    private var overlayView: View? = null

    fun showWarning(context: Context, label: String, snippet: String) {
        val appContext = context.applicationContext
        val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: return

        dismiss(appContext)

        val layout = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFDC2626.toInt()) // Red warning color
            setPadding(32, 24, 32, 24)
            elevation = 20f
        }

        val titleView = TextView(appContext).apply {
            text = "⚠️ CALLGUARD ALERT: $label SCAM DETECTED!"
            setTextColor(Color.WHITE)
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
        }

        val bodyView = TextView(appContext).apply {
            text = snippet.take(160)
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(0, 8, 0, 0)
        }

        layout.addView(titleView)
        layout.addView(bodyView)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 100
        }

        layout.setOnClickListener {
            dismiss(appContext)
        }

        try {
            windowManager.addView(layout, params)
            overlayView = layout
        } catch (_: Exception) {
            // Overlay permission might not be granted yet
        }
    }

    fun dismiss(context: Context) {
        val view = overlayView ?: return
        val windowManager = context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        }
        overlayView = null
    }
}
