package com.nooremother.nativebridge

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.GeolocationPermissions
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import androidx.fragment.app.FragmentActivity
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

/** Host the deployed Noor-e-Mother PWA and expose only the limited native bridge. */
class NoorWebActivity : FragmentActivity() {
    private lateinit var web: WebView
    private lateinit var bridge: NoorWebBridge
    private var trustedHost: String = ""
    private var trustedOrigin: String = ""
    private var pendingGeoCallback: GeolocationPermissions.Callback? = null
    private var pendingGeoOrigin: String? = null
    private lateinit var geoPermissionLauncher: ActivityResultLauncher<Array<String>>
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        geoPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            val allowed = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            pendingGeoCallback?.invoke(pendingGeoOrigin ?: "", allowed, false)
            pendingGeoCallback = null
            pendingGeoOrigin = null
        }
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.setGeolocationEnabled(true)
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
            webChromeClient = object : WebChromeClient() {
                override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: GeolocationPermissions.Callback?) {
                    if (origin == null || origin != trustedOrigin) { callback?.invoke(origin ?: "", false, false); return }
                    val fine = ContextCompat.checkSelfPermission(this@NoorWebActivity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(this@NoorWebActivity, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (fine || coarse) callback?.invoke(origin, true, false)
                    else {
                        pendingGeoOrigin = origin
                        pendingGeoCallback = callback
                        geoPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                }
            }
        }
        bridge = NoorWebBridge(this, web)
        web.addJavascriptInterface(bridge, "NoorNative")
        setContentView(web)
        val pwaUrl = getString(com.nooremother.app.R.string.noor_pwa_url)
        require(pwaUrl.startsWith("https://")) { "noor_pwa_url must use HTTPS" }
        val pwaUri = Uri.parse(pwaUrl)
        trustedHost = pwaUri.host ?: error("Invalid PWA host")
        trustedOrigin = pwaUri.getScheme() + "://" + pwaUri.authority
        web.loadUrl(pwaUrl)
    }
    override fun onDestroy() { bridge.close(); web.removeJavascriptInterface("NoorNative"); web.destroy(); super.onDestroy() }
}
