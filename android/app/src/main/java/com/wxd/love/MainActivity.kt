package com.wxd.love

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.*

class MainActivity : Activity() {
    private val home = "https://wuxian-88.github.io/wxd/"
    private lateinit var web: WebView
    private var files: ValueCallback<Array<Uri>>? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        web = WebView(this)
        setContentView(web)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()
                if (url.startsWith(home)) return false
                try { startActivity(Intent(Intent.ACTION_VIEW, request.url)) } catch (_: ActivityNotFoundException) {}
                return true
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (!request.isForMainFrame) return
                val page = "<meta name='viewport' content='width=device-width'>" +
                    "<body style='background:#fbd5e3;text-align:center;padding-top:40vh;font-family:sans-serif'>" +
                    "No internet connection<br><br><a href='$home'>Try again</a></body>"
                view.loadDataWithBaseURL(null, page, "text/html", "utf-8", null)
            }
        }
        // Also enables the website's alert / confirm popups
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                files?.onReceiveValue(null)
                files = callback
                val pick = Intent(Intent.ACTION_GET_CONTENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("image/*")
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params.mode == FileChooserParams.MODE_OPEN_MULTIPLE)
                return try {
                    startActivityForResult(pick, PICK)
                    true
                } catch (_: ActivityNotFoundException) {
                    files = null
                    false
                }
            }
        }
        if (state == null || web.restoreState(state) == null) web.loadUrl(home)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK) return
        val uris = mutableListOf<Uri>()
        if (resultCode == RESULT_OK) {
            val clip = data?.clipData
            if (clip != null) for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
            else data?.data?.let { uris.add(it) }
        }
        files?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        files = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    // Back: close an open popup, else previous page, else leave the app
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val closePopup = "(function(){var l=document.querySelector('#lb.on');if(l){l.click();return true}return false})()"
        web.evaluateJavascript(closePopup) { closed ->
            if (closed != "true") {
                if (web.canGoBack()) web.goBack() else finish()
            }
        }
    }

    companion object { private const val PICK = 1 }
}
