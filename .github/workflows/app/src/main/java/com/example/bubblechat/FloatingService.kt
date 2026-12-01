package com.example.bubblechat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import kotlin.math.abs

class FloatingService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var bubble: TextView
    private lateinit var panel: LinearLayout
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private lateinit var panelParams: WindowManager.LayoutParams
    private lateinit var messages: LinearLayout
    private lateinit var scroll: ScrollView
    private var panelOpen = false

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("bubble", "Bubble Chat", NotificationManager.IMPORTANCE_LOW))
        val notif = Notification.Builder(this, "bubble")
            .setContentTitle("Bubble Chat aktif")
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .build()
        startForeground(1, notif)

        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        buildBubble()
        buildPanel()
    }

    private fun buildBubble() {
        bubble = TextView(this).apply {
            text = "💬"; textSize = 26f; gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(Color.parseColor("#6750A4"))
            }
        }
        bubbleParams = WindowManager.LayoutParams(
            dp(56), dp(56),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(16); y = dp(200) }

        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f; var moved = false
        bubble.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = bubbleParams.x; sy = bubbleParams.y
                    tx = e.rawX; ty = e.rawY; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - tx; val dy = e.rawY - ty
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    bubbleParams.x = sx + dx.toInt()
                    bubbleParams.y = sy + dy.toInt()
                    wm.updateViewLayout(bubble, bubbleParams)
                }
                MotionEvent.ACTION_UP -> if (!moved) togglePanel()
            }
            true
        }
        wm.addView(bubble, bubbleParams)
    }

    private fun buildPanel() {
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, 16)
            elevation = dp(8).toFloat()
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#6750A4"))
                cornerRadii = floatArrayOf(dp(16).toFloat(), dp(16).toFloat(),
                    dp(16).toFloat(), dp(16).toFloat(), 0f, 0f, 0f, 0f)
            }
        }
        val title = TextView(this).apply {
            text = "Chat"; setTextColor(Color.WHITE); textSize = 16f
        }
        val close = TextView(this).apply {
            text = "✕"; setTextColor(Color.WHITE); textSize = 18f
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setOnClickListener { togglePanel() }
        }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(close)

        messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        scroll = ScrollView(this).apply { addView(messages) }

        val input = EditText(this).apply { hint = "Ketik pesan..."; maxLines = 3 }
        val send = Button(this).apply { text = "Kirim" }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(4), dp(8), dp(8))
            addView(input, LinearLayout.LayoutParams(0, -2, 1f))
            addView(send)
        }
        send.setOnClickListener {
            val t = input.text.toString().trim()
            if (t.isEmpty()) return@setOnClickListener
            addMessage(t, true); input.setText("")
            Handler(Looper.getMainLooper()).postDelayed({ addMessage(reply(t), false) }, 500)
        }

        panel.addView(header, LinearLayout.LayoutParams(-1, -2))
        panel.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        panel.addView(row, LinearLayout.LayoutParams(-1, -2))

        panelParams = WindowManager.LayoutParams(
            dp(300), dp(420),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        addMessage("Halo! Bubble chat siap 👋", false)
    }

    // Ganti fungsi ini dengan panggilan API / AI kamu
    private fun reply(text: String) = "Kamu bilang: $text"

    private fun addMessage(text: String, mine: Boolean) {
        val tv = TextView(this).apply {
            this.text = text; textSize = 14f
            setTextColor(if (mine) Color.WHITE else Color.BLACK)
            background = rounded(Color.parseColor(if (mine) "#6750A4" else "#E8E0F0"), 12)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val lp = LinearLayout.LayoutParams(-2, -2).apply {
            gravity = if (mine) Gravity.END else Gravity.START
            topMargin = dp(4)
        }
        messages.addView(tv, lp)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun togglePanel() {
        if (panelOpen) wm.removeView(panel) else wm.addView(panel, panelParams)
        panelOpen = !panelOpen
    }

    override fun onDestroy() {
        if (panelOpen) wm.removeView(panel)
        wm.removeView(bubble)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
