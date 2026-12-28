package cu.todusweb

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var logView: TextView
    private lateinit var urlInput: EditText
    private var webView: WebView? = null
    private var signaling: Signaling? = null
    private var mux: TcpMux? = null

    companion object {
        const val PREFS = "todus_web"
        const val KEY_PHONE = "phone"
        const val KEY_SERVER = "server"
        const val DEFAULT_SERVER = "5353783684"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)

        // Pantalla 1: configuración inicial
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val title = TextView(this).apply {
            text = "ToDus Web"
            textSize = 22f
            setPadding(0, 0, 0, 16)
        }
        root.addView(title)

        root.addView(TextView(this).apply { text = "Tu número ToDus:" })
        val phoneInput = EditText(this).apply {
            hint = "ej: 5353014198"
            setText(prefs.getString(KEY_PHONE, ""))
        }
        root.addView(phoneInput)

        root.addView(TextView(this).apply { text = "Servidor ToDus:" })
        val serverInput = EditText(this).apply {
            setText(prefs.getString(KEY_SERVER, DEFAULT_SERVER))
        }
        root.addView(serverInput)

        val connectBtn = Button(this).apply {
            text = "Conectar y navegar"
            setOnClickListener {
                val phone = phoneInput.text.toString().trim()
                val server = serverInput.text.toString().trim()
                if (phone.isEmpty() || server.isEmpty()) {
                    appendLog("⚠️ Escribe tu número y servidor")
                    return@setOnClickListener
                }
                prefs.edit().putString(KEY_PHONE, phone).putString(KEY_SERVER, server).apply()
                openBrowser(phone, server)
            }
        }
        root.addView(connectBtn)

        logView = TextView(this).apply {
            text = "=== LOG ===\n"
            textSize = 11f
        }
        root.addView(logView)

        setContentView(root)
    }

    private fun openBrowser(phone: String, server: String) {
        // Pantalla 2: navegador
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 0)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(0xFF222222)
            setPadding(8, 8, 8, 8)
        }

        urlInput = EditText(this).apply {
            hint = "URL o búsqueda"
            textSize = 14f
            setSingleLine(true)
            setBackgroundColor(0xFFFFFFFF.toInt())
            setTextColor(0xFF000000.toInt())
            setPadding(12, 8, 12, 8)
        }
        val lp1 = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        urlInput.layoutParams = lp1

        val goBtn = Button(this).apply {
            text = "Ir"
            setOnClickListener {
                val u = urlInput.text.toString().trim()
                if (u.isNotEmpty()) {
                    val fullUrl = if (u.startsWith("http://") || u.startsWith("https://")) u
                                  else if (u.contains(".") && !u.contains(" ")) "http://$u"
                                  else "http://www.google.com/search?q=" + android.net.Uri.encode(u)
                    webView?.loadUrl(fullUrl)
                }
            }
        }

        val logBtn = Button(this).apply {
            text = "Log"
            setOnClickListener { appendLog("--- log abierto ---") }
        }

        topBar.addView(urlInput)
        topBar.addView(goBtn)
        topBar.addView(logBtn)

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                cacheMode = WebSettings.LOAD_NO_CACHE
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                userAgentString = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            }
            webViewClient = TodusWebViewClient(
                muxProvider = { mux },
                log = { msg -> appendLog(msg) }
            )
        }

        root.addView(topBar)
        root.addView(webView)
        setContentView(root)

        appendLog("🔐 Login como $phone...")
        signaling = Signaling(
            context = this,
            apkPhone = phone,
            serverPhone = server,
            log = { msg -> appendLog(msg) },
            onTunnelReady = { m ->
                mux = m
                appendLog("✅ Túnel listo, escribe una URL arriba")
            },
            onTunnelClosed = {
                appendLog("❌ Túnel cerrado")
                mux = null
            },
            onError = { msg ->
                appendLog("❌ $msg")
            }
        )
        signaling?.start()
    }

    private fun appendLog(msg: String) {
        runOnUiThread {
            logView.append("$msg\n")
        }
    }
}
