package com.yesilekran.zm

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONTokener

/** Ziraat Matriks giriş sayfası (müşteri no + şifre + captcha + SMS). Oturum bilgisini yakalayıp Python'a verir. */
class LoginActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private val handler = Handler(Looper.getMainLooper())
    private var delivered = false
    private var desktop = true

    private val poll = object : Runnable {
        override fun run() {
            check()
            handler.postDelayed(this, 600)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // her girişte temiz profil (masaüstündeki geçici tarayıcı profili gibi)
        CookieManager.getInstance().removeAllCookies(null)
        WebStorage.getInstance().deleteAllData()

        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#14110D"))
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#221D17"))
            setPadding((10 * d).toInt(), (6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt())
        }
        val hint = TextView(this).apply {
            text = "Matriks girişi: müşteri no, şifre, captcha ve SMS kodunu girin. Giriş bitince bu pencere kendiliğinden kapanır."
            setTextColor(Color.parseColor("#EFE7D8"))
            textSize = 12f
        }
        val btnView = Button(this).apply { text = "Görünüm"; textSize = 11f; isAllCaps = false }
        val btnClose = Button(this).apply { text = "Kapat"; textSize = 11f; isAllCaps = false }
        bar.addView(hint, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(btnView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        bar.addView(btnClose, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        web = WebView(this)
        root.addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.allowFileAccess = false
        s.setSupportZoom(true)
        s.builtInZoomControls = true
        s.displayZoomControls = false
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
        applyMode()

        val script = LoginBridge.script
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(web, script, setOf("*"))
        }
        web.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                view.evaluateJavascript(script, null)
            }
            override fun onPageFinished(view: WebView, url: String?) {
                view.evaluateJavascript(script, null)
            }
        }

        btnView.setOnClickListener { desktop = !desktop; applyMode(); web.reload() }
        btnClose.setOnClickListener { finish() }

        web.loadUrl(LoginBridge.url)
        LoginBridge.onStarted()
        handler.postDelayed(poll, 800)
    }

    private fun applyMode() {
        val s = web.settings
        s.userAgentString = if (desktop)
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        else null
        s.useWideViewPort = desktop
        s.loadWithOverviewMode = desktop
    }

    private fun check() {
        if (delivered) return
        val js = "(function(){var c=self.__cap||{};return (c.session&&c.token)?JSON.stringify({session:c.session,token:c.token}):''})()"
        web.evaluateJavascript(js) { v ->
            if (delivered || v == null || v == "null" || v == "\"\"") return@evaluateJavascript
            try {
                val str = JSONTokener(v).nextValue() as? String
                if (!str.isNullOrEmpty()) {
                    delivered = true
                    LoginBridge.finish(str)
                    finish()
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (!delivered) LoginBridge.finish(null)
        CookieManager.getInstance().removeAllCookies(null)
        WebStorage.getInstance().deleteAllData()
        web.destroy()
        super.onDestroy()
    }
}
