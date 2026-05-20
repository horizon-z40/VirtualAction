package com.virtualaction

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val refreshHandler = Handler(Looper.getMainLooper())
    private lateinit var statusText: TextView
    private lateinit var connectionText: TextView
    private lateinit var tokenText: TextView
    private lateinit var displayText: TextView

    private val refreshRunnable = object : Runnable {
        override fun run() {
            refresh()
            refreshHandler.postDelayed(this, 1_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TapHttpServer.start(applicationContext)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        refreshHandler.post(refreshRunnable)
    }

    override fun onPause() {
        refreshHandler.removeCallbacks(refreshRunnable)
        super.onPause()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 40, 36, 40)
        }
        val scrollView = ScrollView(this).apply {
            addView(root)
        }

        root.addView(title("VirtualAction"))
        root.addView(section("Accessibility"))
        statusText = body("")
        root.addView(statusText)
        root.addView(button("Open Accessibility Settings") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })

        root.addView(section("Mac Connection"))
        connectionText = body("")
        root.addView(connectionText)

        root.addView(section("Token"))
        tokenText = body("")
        root.addView(tokenText)
        root.addView(button("Copy Token") {
            copyToClipboard("VirtualAction token", TokenStore.token(this))
        })
        root.addView(button("Rotate Token") {
            TokenStore.rotateToken(this)
            refresh()
            Toast.makeText(this, "Token rotated", Toast.LENGTH_SHORT).show()
        })

        root.addView(section("Display"))
        displayText = body("")
        root.addView(displayText)

        root.addView(section("Example"))
        root.addView(
            body(
                "Mac request: POST http://<phone-ip>:${TapHttpServer.PORT}/tap\n" +
                    "Header: Authorization: Bearer <token>\n" +
                    "Body: {\"x\":500,\"y\":1200,\"durationMs\":50}"
            )
        )

        setContentView(scrollView)
        refresh()
    }

    private fun refresh() {
        val ips = NetworkUtils.localIpv4Addresses()
        val serviceEnabled = VirtualActionAccessibilityService.isEnabled()
        val serverStatus = if (TapHttpServer.isRunning()) "running" else "stopped"
        val bounds = DisplayInfo.bounds(this)

        statusText.text = if (serviceEnabled) {
            "Service enabled. Android can perform external taps."
        } else {
            "Service disabled. Open Accessibility Settings and enable VirtualAction Tap Service."
        }
        connectionText.text = if (ips.isEmpty()) {
            "HTTP server: $serverStatus on port ${TapHttpServer.PORT}\nNo LAN IPv4 address detected."
        } else {
            "HTTP server: $serverStatus on port ${TapHttpServer.PORT}\n" +
                ips.joinToString(separator = "\n") { "http://$it:${TapHttpServer.PORT}" }
        }
        tokenText.text = TokenStore.token(this)
        displayText.text = "Current bounds: ${bounds.width} x ${bounds.height} px"
    }

    private fun copyToClipboard(label: String, value: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
    }

    private fun title(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF1F2528.toInt())
            setPadding(0, 0, 0, 24)
        }
    }

    private fun section(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFA6432B.toInt())
            setPadding(0, 28, 0, 8)
        }
    }

    private fun body(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 15f
            setLineSpacing(4f, 1.0f)
            setTextColor(0xFF1F2528.toInt())
            setPadding(0, 0, 0, 10)
        }
    }

    private fun button(text: String, onClick: (View) -> Unit): Button {
        return Button(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            setOnClickListener { view -> onClick(view) }
        }
    }
}
