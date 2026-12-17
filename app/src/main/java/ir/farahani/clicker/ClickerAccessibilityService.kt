package ir.farahani.clicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.view.accessibility.AccessibilityEvent
import java.time.LocalDateTime
import java.time.ZoneId

class ClickerAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private var target: View? = null
    private var panel: View? = null
    private lateinit var targetParams: WindowManager.LayoutParams
    private lateinit var panelParams: WindowManager.LayoutParams
    private var running = false
    private var done = 0
    private var maxClicks = 0
    private var intervalMs = 100L
    private var targetX = 0
    private var targetY = 0
    private var startAt = 0L
    private var scheduled = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createOverlay()
    }

    private fun overlayParams(x: Int, y: Int) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START; this.x = x; this.y = y }

    private fun createOverlay() {
        val circle = TextView(this).apply {
            text = "●"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 190, 160))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x332D8CFF)
                setStroke(5, 0xFF1769D2.toInt())
            }
            setOnTouchListener(object : View.OnTouchListener {
                var downX = 0f; var downY = 0f; var startX = 0; var startY = 0
                override fun onTouch(v: View, e: MotionEvent): Boolean {
                    when (e.action) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = e.rawX; downY = e.rawY
                            startX = targetParams.x; startY = targetParams.y
                            return true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            targetParams.x = startX + (e.rawX - downX).toInt()
                            targetParams.y = startY + (e.rawY - downY).toInt()
                            targetX = targetParams.x + 27
                            targetY = targetParams.y + 27
                            wm.updateViewLayout(target, targetParams)
                            return true
                        }
                        MotionEvent.ACTION_UP -> return true
                    }
                    return false
                }
            })
        }
        target = circle
        targetParams = overlayParams(120, 420)
        wm.addView(circle, targetParams)
        targetX = targetParams.x + 27
        targetY = targetParams.y + 27

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(7, 8, 7, 8)
            background = GradientDrawable().apply {
                setColor(0xDD30343B.toInt())
                cornerRadius = 24f
            }
        }
        fun action(label: String, callback: () -> Unit) {
            bar.addView(Button(this).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                setOnClickListener { callback() }
            })
        }
        action("⚙ تنظیم") { Toast.makeText(this, "تنظیمات را در صفحه اصلی تغییر دهید.", Toast.LENGTH_SHORT).show() }
        action("▶ شروع") { startClicks() }
        action("■ توقف") { stopClicks() }
        action("× بستن") { stopClicks(); removeOverlay(); disableSelf() }
        panel = bar
        panelParams = overlayParams(0, 360)
        wm.addView(bar, panelParams)
    }

    private fun startClicks() {
        if (running) return
        val p = getSharedPreferences("farahani", MODE_PRIVATE)
        val h = p.getString("hour", "0")!!.toIntOrNull() ?: 0
        val m = p.getString("minute", "0")!!.toIntOrNull() ?: 0
        val s = p.getString("second", "0")!!.toIntOrNull() ?: 0
        val ms = p.getString("milli", "0")!!.toIntOrNull() ?: 0
        intervalMs = (p.getString("interval", "100")!!.toLongOrNull() ?: 100L).coerceAtLeast(1L)
        maxClicks = (p.getString("count", "10")!!.toIntOrNull() ?: 10).coerceAtLeast(0)
        if (h !in 0..23 || m !in 0..59 || s !in 0..59 || ms !in 0..999) {
            Toast.makeText(this, "زمان واردشده معتبر نیست.", Toast.LENGTH_SHORT).show()
            return
        }
        val now = LocalDateTime.now(ZoneId.of("Asia/Tehran"))
        var scheduledTime = now.toLocalDate().atTime(h, m, s, ms * 1_000_000).atZone(ZoneId.of("Asia/Tehran")).toInstant().toEpochMilli()
        if (scheduledTime <= System.currentTimeMillis()) scheduledTime += 24L * 60L * 60L * 1000L
        startAt = scheduledTime
        scheduled = true
        running = true
        done = 0
        handler.post(scheduleRunnable)
        Toast.makeText(this, "زمان شروع بر اساس ساعت تهران تنظیم شد.", Toast.LENGTH_SHORT).show()
    }

    private val scheduleRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            val remaining = startAt - System.currentTimeMillis()
            if (remaining > 0) handler.postDelayed(this, minOf(remaining, 50L))
            else {
                scheduled = false
                performOneClick()
            }
        }
    }

    private fun performOneClick() {
        if (!running) return
        val path = Path().apply { moveTo(targetX.toFloat(), targetY.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 1))
            .build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                done++
                if (maxClicks > 0 && done >= maxClicks) stopClicks()
                else if (running) handler.postDelayed({ performOneClick() }, intervalMs)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (running) handler.postDelayed({ performOneClick() }, intervalMs)
            }
        }, null)
    }

    private fun stopClicks() {
        running = false
        scheduled = false
        handler.removeCallbacks(scheduleRunnable)
        Toast.makeText(this, "کلیک متوقف شد. تعداد اجرا: $done", Toast.LENGTH_SHORT).show()
    }

    private fun removeOverlay() {
        try { target?.let { wm.removeView(it) } } catch (_: Exception) {}
        try { panel?.let { wm.removeView(it) } } catch (_: Exception) {}
        target = null; panel = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { stopClicks() }
    override fun onDestroy() { stopClicks(); if (::wm.isInitialized) removeOverlay(); super.onDestroy() }
}
