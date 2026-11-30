package com.kiannet.vpn

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val orange = Color.rgb(255, 121, 16)
    private val background = Color.rgb(15, 16, 20)
    private val cardColor = Color.rgb(29, 30, 36)
    private var connected = false
    private lateinit var status: TextView
    private lateinit var connectButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
            setPadding(22, 24, 22, 16)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(content)

        val logo = TextView(this).apply {
            text = "⬡  KianNetVPN"
            textSize = 29f
            setTextColor(orange)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 25, 0, 8)
        }
        content.addView(logo)

        content.addView(label(
            "اتصال آزاد، ساده و سریع",
            14f,
            Color.LTGRAY,
            Gravity.CENTER
        ))

        status = label(
            "●  قطع اتصال",
            18f,
            orange,
            Gravity.CENTER
        )
        status.setPadding(0, 35, 0, 20)
        content.addView(status)

        connectButton = Button(this).apply {
            text = "اتصال"
            setTextColor(Color.WHITE)
            textSize = 18f
            background = rounded(orange, 24)
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "موتور اتصال در مرحله پیاده‌سازی است",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        content.addView(connectButton, matchWrap())

        content.addView(space(28))
        content.addView(sectionTitle("سرورهای رایگان"))

        val serverCard = card()
        serverCard.addView(label("🌐  فهرست سرورها", 17f, Color.WHITE))
        serverCard.addView(space(8))
        serverCard.addView(label(
            "هنوز سروری دریافت نشده است.",
            14f,
            Color.LTGRAY
        ))
        serverCard.addView(label(
            "منبع سرورها: مخازن عمومی GitHub",
            12f,
            Color.GRAY
        ))
        content.addView(serverCard, matchWrap())

        val refresh = Button(this).apply {
            text = "⟳  بروزرسانی سرورها"
            setTextColor(Color.WHITE)
            background = rounded(cardColor, 18)
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "دریافت سرورها در مرحله بعد اضافه می‌شود",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        content.addView(refresh, matchWrap())

        content.addView(space(20))
        content.addView(sectionTitle("امکانات برنامه"))

        val info = card()
        info.addView(label("• دریافت کانفیگ از GitHub", 14f, Color.WHITE))
        info.addView(label("• نمایش کشور و پینگ سرورها", 14f, Color.WHITE))
        info.addView(label("• بروزرسانی خودکار هر یک ساعت", 14f, Color.WHITE))
        info.addView(label("• انتخاب و مدیریت سرورها", 14f, Color.WHITE))
        content.addView(info, matchWrap())

        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val footer = label(
            "KianNetVPN  •  نسخه 1.0",
            11f,
            Color.GRAY,
            Gravity.CENTER
        )
        root.addView(footer)

        setContentView(root)
    }

    private fun label(
        value: String,
        size: Float,
        color: Int,
        gravityValue: Int = Gravity.START
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = gravityValue
            setPadding(4, 9, 4, 9)
        }
    }

    private fun sectionTitle(value: String): TextView {
        return label(value, 19f, orange).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(17, 13, 17, 13)
            background = rounded(cardColor, 20)
        }
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }
    }

    private fun matchWrap(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 14
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, height)
        }
    }
}
