package ir.farahani.clicker

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import java.time.LocalTime
import java.time.ZoneId

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("farahani", MODE_PRIVATE) }
    private lateinit var hour: EditText
    private lateinit var minute: EditText
    private lateinit var second: EditText
    private lateinit var milli: EditText
    private lateinit var interval: EditText
    private lateinit var count: EditText

    private val navy = Color.rgb(12, 25, 45)
    private val card = Color.rgb(23, 42, 68)
    private val teal = Color.rgb(39, 205, 183)
    private val pale = Color.rgb(231, 241, 250)
    private val muted = Color.rgb(157, 178, 199)

    private fun rounded(color: Int, radius: Float = 22f, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke != 0) setStroke(1, stroke)
        }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun input(hintText: String, value: String): EditText =
        EditText(this).apply {
            hint = hintText
            setText(value)
            textSize = 17f
            gravity = Gravity.CENTER
            setSingleLine(true)
            setTextColor(pale)
            setHintTextColor(muted)
            background = rounded(Color.rgb(34, 57, 85), 16f)
            setPadding(8, 12, 8, 12)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

    private fun cardBox(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(18, 18, 18, 18)
        background = rounded(card, 24f, Color.rgb(42, 65, 91))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(0, 9, 0, 9)
        }
    }

    private fun labelRow(parent: LinearLayout, title: String, hint: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(text(title, 16f, pale, true), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text(hint, 11f, muted))
        parent.addView(row)
    }

    private fun fieldRow(parent: LinearLayout, fields: List<EditText>, labels: List<String>) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
        }
        fields.forEachIndexed { i, field ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            cell.addView(field, LinearLayout.LayoutParams(-1, -2))
            val caption = text(labels[i], 11f, muted)
            caption.gravity = Gravity.CENTER
            caption.setPadding(0, 6, 0, 0)
            cell.addView(caption)
            val lp = LinearLayout.LayoutParams(0, -2, 1f)
            lp.setMargins(4, 10, 4, 0)
            row.addView(cell, lp)
        }
        parent.addView(row)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 24)
            setBackgroundColor(navy)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 12, 4, 22)
        }
        val brandMark = TextView(this).apply {
            text = "F"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(navy)
            setTypeface(typeface, Typeface.BOLD)
            background = rounded(teal, 18f)
        }
        header.addView(brandMark, LinearLayout.LayoutParams(54, 54))
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(13, 0, 0, 0)
        }
        brandText.addView(text("Farahani", 25f, pale, true))
        brandText.addView(text("FLOATING AUTO CLICKER", 10f, muted, true))
        header.addView(brandText)
        val version = text("نسخه ۱.۰", 11f, teal)
        header.addView(version, LinearLayout.LayoutParams(-2, -2).apply {
            gravity = Gravity.CENTER_VERTICAL
            weight = 1f
        })
        content.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
            background = GradientDrawable(
                GradientDrawable.Orientation.RIGHT_LEFT,
                intArrayOf(Color.rgb(23, 83, 112), Color.rgb(27, 52, 86))
            ).apply { cornerRadius = 26f }
        }
        hero.addView(text("کنترل کلیک، ساده و دقیق", 20f, Color.WHITE, true))
        hero.addView(text("زمان شروع و محل نشانگر را تنظیم کن؛ سپس پنل شناور را روی صفحه کنترل کن.", 13f, Color.rgb(215, 232, 244)).apply {
            setPadding(0, 8, 0, 0)
        })
        content.addView(hero)

        val timeCard = cardBox()
        labelRow(timeCard, "زمان شروع", "منطقه زمانی: تهران")
        timeCard.addView(text("ساعت شروع را به وقت ایران وارد کن.", 12f, muted).apply {
            setPadding(0, 6, 0, 0)
        })
        val now = LocalTime.now(ZoneId.of("Asia/Tehran"))
        hour = input("۰۰", prefs.getString("hour", "%02d".format(now.hour))!!)
        minute = input("۰۰", prefs.getString("minute", "%02d".format(now.minute))!!)
        second = input("۰۰", prefs.getString("second", "00")!!)
        milli = input("۰۰۰", prefs.getString("milli", "000")!!)
        fieldRow(timeCard, listOf(hour, minute, second, milli), listOf("ساعت", "دقیقه", "ثانیه", "میلی‌ثانیه"))
        content.addView(timeCard)

        val clickCard = cardBox()
        labelRow(clickCard, "تنظیمات کلیک", "قابل تغییر")
        interval = input("۱۰۰", prefs.getString("interval", "100")!!)
        count = input("۱۰", prefs.getString("count", "10")!!)
        fieldRow(clickCard, listOf(interval, count), listOf("فاصله بین کلیک‌ها (ms)", "تعداد کلیک · صفر = نامحدود"))
        content.addView(clickCard)

        val save = Button(this).apply {
            text = "ذخیره تنظیمات"
            textSize = 15f
            isAllCaps = false
            setTextColor(navy)
            background = rounded(teal, 18f)
            setOnClickListener {
                if (!validInputs()) return@setOnClickListener
                prefs.edit()
                    .putString("hour", hour.text.toString())
                    .putString("minute", minute.text.toString())
                    .putString("second", second.text.toString())
                    .putString("milli", milli.text.toString())
                    .putString("interval", interval.text.toString())
                    .putString("count", count.text.toString())
                    .apply()
                Toast.makeText(this@MainActivity, "تنظیمات ذخیره شد", Toast.LENGTH_SHORT).show()
            }
        }
        content.addView(save, LinearLayout.LayoutParams(-1, 54).apply { setMargins(0, 10, 0, 8) })

        val permissionCard = cardBox()
        permissionCard.addView(text("فعال‌سازی روی صفحه", 16f, pale, true))
        permissionCard.addView(text("برای نمایش نشانگر و پنل شناور، سرویس دسترس‌پذیری Farahani را فقط در صورت تمایل فعال کن.", 12f, muted).apply {
            setPadding(0, 7, 0, 12)
        })
        val access = Button(this).apply {
            text = "رفتن به تنظیمات دسترس‌پذیری"
            isAllCaps = false
            setTextColor(pale)
            background = rounded(Color.rgb(43, 69, 99), 16f)
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        permissionCard.addView(access, LinearLayout.LayoutParams(-1, 50))
        content.addView(permissionCard)

        content.addView(text("راهنمای سریع", 16f, pale, true).apply {
            setPadding(2, 12, 0, 8)
        })
        val instructions = text(
            "۱. تنظیمات زمان و تعداد کلیک را ذخیره کن.\n۲. سرویس Farahani Clicker را در تنظیمات گوشی فعال کن.\n۳. نشانگر آبی را روی نقطه دلخواه بکش.\n۴. از پنل شناور شروع یا توقف را انتخاب کن.",
            12f, muted
        )
        instructions.setLineSpacing(5f, 1f)
        instructions.background = rounded(Color.rgb(18, 34, 55), 18f)
        instructions.setPadding(16, 15, 16, 15)
        content.addView(instructions)
        content.addView(text("Farahani · ساخته‌شده برای اندروید", 10f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(0, 22, 0, 5)
        })

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun validInputs(): Boolean {
        val h = hour.text.toString().toIntOrNull()
        val m = minute.text.toString().toIntOrNull()
        val s = second.text.toString().toIntOrNull()
        val ms = milli.text.toString().toIntOrNull()
        val gap = interval.text.toString().toLongOrNull()
        val clicks = count.text.toString().toIntOrNull()
        if (h == null || h !in 0..23 || m == null || m !in 0..59 ||
            s == null || s !in 0..59 || ms == null || ms !in 0..999 ||
            gap == null || gap < 1 || clicks == null || clicks < 0) {
            Toast.makeText(this, "لطفاً مقادیر معتبر وارد کن.", Toast.LENGTH_LONG).show()
            return false
        }
        return true
    }
}
