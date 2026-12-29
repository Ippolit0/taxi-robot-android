package com.taxirobot.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.SafeBrowsingResponse
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.annotation.RequiresApi
import androidx.activity.result.contract.ActivityResultContracts
import android.webkit.WebChromeClient.FileChooserParams

class MainActivity : ComponentActivity() {

    private lateinit var root: FrameLayout
    private lateinit var webView: WebView
    private lateinit var errorPanel: LinearLayout
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    @Volatile private var trustedPageLoaded = false
    private var pendingDownload: PendingDownload? = null

    private data class PendingDownload(
        val fileName: String,
        val mimeType: String,
        val bytes: ByteArray
    )

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingDownload
        pendingDownload = null
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null && pending != null) {
            runCatching {
                contentResolver.openOutputStream(uri)?.use { it.write(pending.bytes) }
                    ?: error("Cannot open destination")
            }.onSuccess {
                Toast.makeText(this, "Файл сохранён", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(this, "Не удалось сохранить файл", Toast.LENGTH_LONG).show()
            }
        }
    }

    private val websiteUrl = "https://taxi-robot.lovable.app/"

    private val filePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        filePathCallback?.onReceiveValue(if (uri == null) null else arrayOf(uri))
        filePathCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemUi()

        root = FrameLayout(this)
        webView = WebView(this)
        errorPanel = createErrorPanel()

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = false
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            mediaPlaybackRequiresUserGesture = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) safeBrowsingEnabled = true
        }

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)

        webView.addJavascriptInterface(AndroidFileBridge(), "AndroidFileBridge")

        webView.setDownloadListener { url, _, _, _, _ ->
            val uri = runCatching { Uri.parse(url) }.getOrNull()
            if (uri?.scheme == "https") {
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                trustedPageLoaded = TrustedUrlPolicy.isTrusted(url)
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return handleNavigation(request.url)
            }

            @Suppress("DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                return handleNavigation(Uri.parse(url))
            }

            override fun onPageCommitVisible(view: WebView, url: String) {
                errorPanel.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (request.isForMainFrame) showLoadError()
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: android.webkit.WebResourceResponse
            ) {
                if (request.isForMainFrame && errorResponse.statusCode >= 500) showLoadError()
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                handler.cancel()
                showLoadError()
            }

            @RequiresApi(Build.VERSION_CODES.O_MR1)
            override fun onSafeBrowsingHit(
                view: WebView,
                request: WebResourceRequest,
                threatType: Int,
                callback: SafeBrowsingResponse
            ) {
                callback.backToSafety(true)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback
                val mimeType = fileChooserParams.acceptTypes
                    .firstOrNull { it.isNotBlank() } ?: "*/*"
                return try {
                    filePicker.launch(mimeType)
                    true
                } catch (_: Exception) {
                    this@MainActivity.filePathCallback = null
                    filePathCallback.onReceiveValue(null)
                    false
                }
            }
        }

        root.addView(webView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(errorPanel, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        errorPanel.visibility = View.GONE
        setContentView(root)

        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(websiteUrl)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
    }

    private inner class AndroidFileBridge {
        @JavascriptInterface
        fun saveFile(fileName: String, mimeType: String, base64Data: String) {
            if (!trustedPageLoaded || base64Data.length > 22_000_000) return

            val safeMime = when (mimeType.substringBefore(";").trim().lowercase()) {
                "application/json" -> "application/json"
                "text/csv" -> "text/csv"
                "application/pdf" -> "application/pdf"
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" ->
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                else -> return
            }
            val safeName = fileName
                .substringAfterLast("/")
                .substringAfterLast("\\\\")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(100)
                .ifBlank { "taxi-export" }
            val bytes = runCatching { Base64.decode(base64Data, Base64.DEFAULT) }.getOrNull() ?: return
            if (bytes.size > 16 * 1024 * 1024) return

            runOnUiThread {
                pendingDownload = PendingDownload(safeName, safeMime, bytes)
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = safeMime
                    putExtra(Intent.EXTRA_TITLE, safeName)
                }
                runCatching { createDocumentLauncher.launch(intent) }
                    .onFailure {
                        pendingDownload = null
                        Toast.makeText(this@MainActivity, "Не удалось открыть сохранение файла", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    private fun handleNavigation(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase()
        if (TrustedUrlPolicy.isTrusted(uri.toString())) return false

        if (scheme == "https" || scheme == "tel" || scheme == "mailto") {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            return true
        }
        return true
    }

    private fun createErrorPanel(): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(248, 249, 251))
        }
        val title = TextView(this).apply {
            text = "Нет соединения"
            textSize = 22f
            setTextColor(Color.rgb(28, 35, 45))
            gravity = Gravity.CENTER
        }
        val message = TextView(this).apply {
            text = "Проверьте интернет и попробуйте загрузить Taxi Robot ещё раз."
            textSize = 15f
            setTextColor(Color.rgb(90, 98, 110))
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 20)
        }
        val retry = Button(this).apply {
            text = "Повторить"
            setOnClickListener {
                visibility = View.GONE
                webView.reload()
            }
        }
        panel.addView(title)
        panel.addView(message)
        panel.addView(retry)
        return panel
    }

    private fun showLoadError() {
        errorPanel.visibility = View.VISIBLE
    }

    private fun hideSystemUi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        pendingDownload = null
        trustedPageLoaded = false
        webView.stopLoading()
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        webView.destroy()
        super.onDestroy()
    }
}
