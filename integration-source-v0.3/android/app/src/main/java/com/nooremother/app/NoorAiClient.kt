package com.nooremother.app

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object NoorAiClient {
    fun ask(context: Context, message: String, callback: (String) -> Unit) {
        val user = try { FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
        if (user == null) { callback("Noor AI ব্যবহার করতে আগে Google Login করুন।"); return }
        user.getIdToken(false).addOnSuccessListener { tokenResult ->
            GlobalScope.launch(Dispatchers.IO) {
                val result = try {
                    val url = URL("${BuildConfig.NOOR_API_BASE_URL}/api/ai/chat")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15000
                        readTimeout = 30000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("Authorization", "Bearer ${tokenResult.token}")
                    }
                    conn.outputStream.use { it.write(JSONObject().put("message", message).toString().toByteArray()) }
                    val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                    val body = stream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    if (conn.responseCode in 200..299) json.optString("reply", "উত্তর পাওয়া যায়নি।")
                    else "Noor AI সার্ভার: ${json.optString("error", "সংযোগ ব্যর্থ")}"
                } catch (e: Exception) { "Noor AI সংযোগ করা যায়নি: ${e.localizedMessage ?: "network error"}" }
                withContext(Dispatchers.Main) { callback(result) }
            }
        }.addOnFailureListener { callback("Login token পাওয়া যায়নি: ${it.localizedMessage}") }
    }
}
