package com.nooremother.nativebridge

import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import org.json.JSONObject

/** JavaScript bridge for the Noor PWA running inside NoorWebActivity. */
class NoorWebBridge(private val activity: FragmentActivity, private val webView: WebView) {
    private var voice: JarvisVoice? = null
    private fun dispatch(name: String, json: String) {
        activity.runOnUiThread { webView.evaluateJavascript("window.dispatchEvent(new CustomEvent('$name',{detail:$json}));", null) }
    }
    @JavascriptInterface fun scheduleMedicine(id: Int, name: String, dose: String, triggerAt: Long) {
        activity.runOnUiThread {
            MedicineAlarmScheduler.schedule(activity, MedicineAlarmStore.Item(id, name.take(100), dose.take(100), triggerAt, true))
        }
    }
    @JavascriptInterface fun cancelMedicine(id: Int) { activity.runOnUiThread { MedicineAlarmScheduler.cancel(activity, id) } }
    @JavascriptInterface fun requestAlarmPermission() { activity.runOnUiThread { ExactAlarmAccess.request(activity); if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7301) } }
    @JavascriptInterface fun biometric() {
        activity.runOnUiThread {
            BiometricGate.authenticate(activity) { ok, error ->
                val detail = if (ok) "{\"ok\":true}" else JSONObject().put("ok", false).put("error", error ?: "Authentication failed").toString()
                dispatch("noor-biometric", detail)
            }
        }
    }
    @JavascriptInterface fun speakBengali(text: String) {
        activity.runOnUiThread {
            if (voice == null) voice = JarvisVoice(activity, { }, { msg -> dispatch("noor-voice-error", JSONObject.quote(msg)) })
            voice?.speakBengali(text.take(4000))
        }
    }
    @JavascriptInterface fun listenBengali() {
        activity.runOnUiThread {
            if (ContextCompat.checkSelfPermission(activity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.RECORD_AUDIO), 7302); return@runOnUiThread }
            if (voice == null) voice = JarvisVoice(activity, { phrase -> dispatch("noor-voice", JSONObject().put("text", phrase).toString()) }, { msg -> dispatch("noor-voice-error", JSONObject().put("message", msg).toString()) })
            voice?.listenOnce()
        }
    }
    fun close() { voice?.close(); voice = null }
}
