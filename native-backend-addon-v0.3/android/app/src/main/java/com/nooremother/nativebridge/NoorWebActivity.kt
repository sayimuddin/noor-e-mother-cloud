package com.nooremother.nativebridge

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import androidx.fragment.app.FragmentActivity

/** Host the deployed Noor-e-Mother PWA and expose only the limited native bridge. */
class NoorWebActivity : FragmentActivity() {
    private lateinit var web: WebView
    private lateinit var bridge: NoorWebBridge
    private var trustedHost: String = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.javaScriptCanOpenWindowsAutomatically = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest): Boolean {
                    val uri = request?.url ?: return true
                    if (uri.scheme == "https" && uri.host == trustedHost) return false
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    return true
                }
            }
            webChromeClient = WebChromeClient()
        }
        bridge = NoorWebBridge(this, web)
        web.addJavascriptInterface(bridge, "NoorNative")
        setContentView(web)
        val pwaUrl = getString(com.nooremother.app.R.string.noor_pwa_url)
        require(pwaUrl.startsWith("https://")) { "noor_pwa_url must use HTTPS" }
        trustedHost = Uri.parse(pwaUrl).host ?: error("Invalid PWA host")
        web.loadUrl(pwaUrl)
    }
    override fun onDestroy() { bridge.close(); web.removeJavascriptInterface("NoorNative"); web.destroy(); super.onDestroy() }
}
