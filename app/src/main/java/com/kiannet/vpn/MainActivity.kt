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
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
import java.net.URLDecoder
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val orange = Color.rgb(255, 121, 16)
    private val pageColor = Color.rgb(15, 16, 20)
    private val cardColor = Color.rgb(29, 30, 36)

    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var serverList: LinearLayout
    private lateinit var status: TextView
    private lateinit var countLabel: TextView
    private lateinit var refreshButton: Button

    private data class Server(
        val name: String,
        val protocol: String,
        val host: String,
        val raw: String,
        val source: String
    )

    private val sources = listOf(
        "https://raw.githubusercontent.com/morpheusadam/v2ray-config/main/subs/bundles/mini.txt",
        "https://raw.githubusercontent.com/Parsabrg/free_sub/main/sub.txt"
    )

    private val servers = mutableListOf<Server>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = pageColor
        window.navigationBarColor = pageColor

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pageColor)
            setPadding(20, 20, 20, 12)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(content)

        content.addView(label(
            "⬡  KianNetVPN",
            29f,
            orange,
            Gravity.CENTER
        ).apply {
            typeface = Typeface.DEFAULT_BOLD
        })

        content.addView(label(
            "مدیریت سرورهای عمومی",
            14f,
            Color.LTGRAY,
            Gravity.CENTER
        ))

        status = label(
            "● آماده دریافت سرورها",
            15f,
            orange,
            Gravity.CENTER
        )
        status.setPadding(0, 25, 0, 10)
        content.addView(status)

        countLabel = label(
            "تعداد سرورها: ۰",
            14f,
            Color.WHITE
        )
        content.addView(countLabel)

        refreshButton = Button(this).apply {
            text = "⟳  دریافت و بروزرسانی سرورها"
            setTextColor(Color.WHITE)
            textSize = 15f
            background = rounded(orange, 20)
            setOnClickListener {
                fetchServers()
            }
        }

        content.addView(refreshButton, matchWrap())

        content.addView(space(12))

        content.addView(label(
            "فهرست سرورها",
            20f,
            orange
        ).apply {
            typeface = Typeface.DEFAULT_BOLD
        })

        serverList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        content.addView(serverList, matchWrap())

        val info = card()
        info.addView(label(
            "منبع اطلاعات: مخازن عمومی GitHub",
            13f,
            Color.LTGRAY
        ))
        info.addView(label(
            "سرورها متعلق به اشخاص ثالث هستند و امنیت یا پایداری آن‌ها تضمین نمی‌شود.",
            12f,
            Color.GRAY
        ))
        content.addView(info, matchWrap())

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        root.addView(label(
            "KianNetVPN • نسخه 1.1",
            11f,
            Color.GRAY,
            Gravity.CENTER
        ))

        setContentView(root)

        loadCache()
        fetchServers()
    }

    private fun fetchServers() {
        refreshButton.isEnabled = false
        status.text = "● در حال دریافت اطلاعات از GitHub..."
        status.setTextColor(orange)

        executor.execute {
            val result = mutableListOf<Server>()

            for (source in sources) {
                try {
                    val text = download(source)
                    val entries = decodeSubscription(text)

                    for (entry in entries) {
                        val server = parseServer(entry, source)
                        if (server != null &&
                            result.none { it.raw == server.raw }
                        ) {
                            result.add(server)
                        }
                    }
                } catch (_: Exception) {
                    // منبع ناموفق است؛ منابع دیگر بررسی می‌شوند.
                }
            }

            runOnUiThread {
                refreshButton.isEnabled = true

                if (result.isNotEmpty()) {
                    servers.clear()
                    servers.addAll(result)
                    saveCache()
                    renderServers()

                    status.text = "● دریافت سرورها موفق بود"
                    status.setTextColor(Color.rgb(60, 200, 120))
                } else {
                    if (servers.isNotEmpty()) {
                        status.text = "● دریافت ناموفق؛ فهرست قبلی حفظ شد"
                    } else {
                        status.text = "● سروری دریافت نشد"
                    }

                    status.setTextColor(Color.RED)
                    renderServers()
                }
            }
        }
    }

    private fun download(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 20000
            connection.setRequestProperty(
                "User-Agent",
                "KianNetVPN-Android"
            )

            val code = connection.responseCode

            if (code !in 200..299) {
                throw Exception("HTTP $code")
            }

            return connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText().take(2_000_000) }
        } finally {
            connection.disconnect()
        }
    }

    private fun decodeSubscription(text: String): List<String> {
        val clean = text
            .replace("\uFEFF", "")
            .trim()

        val lines = clean.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val direct = lines.filter { isConfig(it) }

        if (direct.isNotEmpty()) {
            return direct
        }

        return try {
            val decoded = Base64.decode(
                clean.replace("\\s".toRegex(), ""),
                Base64.DEFAULT
            ).toString(Charsets.UTF_8)

            decoded.lines()
                .map { it.trim() }
                .filter { isConfig(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun isConfig(value: String): Boolean {
        val lower = value.lowercase()

        return lower.startsWith("vless://") ||
            lower.startsWith("vmess://") ||
            lower.startsWith("trojan://") ||
            lower.startsWith("ss://")
    }

    private fun parseServer(
        rawValue: String,
        source: String
    ): Server? {
        val raw = rawValue.trim()

        try {
            val protocol = raw.substringBefore("://").uppercase()

            var host = ""
            var name = ""

            if (protocol == "VMESS") {
                val encoded = raw.substringAfter("://")
                    .substringBefore("#")

                val jsonText = Base64.decode(
                    encoded,
                    Base64.DEFAULT
                ).toString(Charsets.UTF_8)

                val json = JSONObject(jsonText)

                host = json.optString("add")
                name = json.optString("ps")
            } else {
                val uri = Uri.parse(raw)
                host = uri.host ?: ""

                name = try {
                    URLDecoder.decode(
                        uri.fragment ?: "",
                        "UTF-8"
                    )
                } catch (_: Exception) {
                    uri.fragment ?: ""
                }
            }

            if (name.isBlank()) {
                name = "$protocol Server"
            }

            return Server(
                name = name,
                protocol = protocol,
                host = host,
                raw = raw,
                source = Uri.parse(source).host ?: "GitHub"
            )
        } catch (_: Exception) {
            return null
        }
    }

    private fun saveCache() {
        try {
            val array = JSONArray()

            servers.forEach {
                array.put(it.raw)
            }

            getSharedPreferences(
                "kiannet_servers",
                MODE_PRIVATE
            ).edit()
                .putString("configs", array.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadCache() {
        try {
            val saved = getSharedPreferences(
                "kiannet_servers",
                MODE_PRIVATE
            ).getString("configs", null) ?: return

            val array = JSONArray(saved)

            for (i in 0 until array.length()) {
                val raw = array.optString(i)
                val parsed = parseServer(raw, "GitHub")

                if (parsed != null &&
                    servers.none { it.raw == parsed.raw }
                ) {
                    servers.add(parsed)
                }
            }

            renderServers()

            if (servers.isNotEmpty()) {
                status.text = "● فهرست ذخیره‌شده بارگذاری شد"
            }
        } catch (_: Exception) {
        }
    }

    private fun renderServers() {
        serverList.removeAllViews()

        countLabel.text = "تعداد سرورها: ${servers.size}"

        if (servers.isEmpty()) {
            serverList.addView(label(
                "هنوز سروری دریافت نشده است.",
                14f,
                Color.LTGRAY
            ))
            return
        }

        servers.take(100).forEachIndexed { index, server ->
            val item = card()

            item.addView(label(
                "${index + 1}. ${server.name}",
                16f,
                Color.WHITE
            ).apply {
                typeface = Typeface.DEFAULT_BOLD
            })

            item.addView(label(
                "پروتکل: ${server.protocol}",
                13f,
                orange
            ))

            item.addView(label(
                if (server.host.isNotBlank()) {
                    "آدرس: ${server.host}"
                } else {
                    "آدرس: در اطلاعات کانفیگ مشخص نشده"
                },
                12f,
                Color.LTGRAY
            ))

            item.addView(label(
                "منبع: ${server.source}",
                11f,
                Color.GRAY
            ))

            item.addView(label(
                "وضعیت اتصال: هنوز آزمایش نشده",
                11f,
                Color.GRAY
            ))

            serverList.addView(item, matchWrap())
        }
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
            setPadding(5, 8, 5, 8)
        }
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(15, 12, 15, 12)
            background = rounded(cardColor, 18)
        }
    }

    private fun rounded(
        color: Int,
        radius: Int
    ): GradientDrawable {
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
            bottomMargin = 12
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, height)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
