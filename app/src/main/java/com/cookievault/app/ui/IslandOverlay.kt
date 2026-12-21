package com.cookievault.app.ui

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * Origin-Island-style floating pill drawn over other apps (needs the
 * "display over other apps" permission). Shows transient truth — copied,
 * valid, expired — without opening Cookie Vault. Pure View code: no Compose
 * in a service, no lifecycle entanglement.
 */
object IslandOverlay {

    private var current: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { hide() }

    fun canDraw(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun show(context: Context, text: String) {
        if (!canDraw(context)) return
        val wm = context.getSystemService(WindowManager::class.java) ?: return
        hide()
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val pill = TextView(context).apply {
            this.text = text
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(10), dp(22), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(100).toFloat()
                setColor(0xE61C1B1F.toInt())
                setStroke(dp(1), 0x33FFFFFF)
            }
            elevation = dp(8).toFloat()
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(36)
        }
        runCatching { wm.addView(pill, params) }
        current = pill
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, 2600)
    }

    fun hide() {
        handler.removeCallbacks(hideRunnable)
        current?.let { view ->
            // Context from the view itself; window manager may already be gone.
            runCatching {
                val wm = view.context.getSystemService(WindowManager::class.java)
                wm?.removeView(view)
            }
        }
        current = null
    }
}
