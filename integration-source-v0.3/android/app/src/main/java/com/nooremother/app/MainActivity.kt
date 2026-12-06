
package com.nooremother.app

import android.os.Bundle
import android.speech.SpeechRecognizer
import android.speech.RecognizerIntent
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var auth: FirebaseAuth? = null
    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private var speechRecognizer: SpeechRecognizer? = null
    private var pendingGreeting: String = ""
    private var hasOpenedPwa = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = try {
            FirebaseApp.initializeApp(this)?.let {
                FirebaseAuth.getInstance(it)
            }
        } catch (_: Exception) {
            null
        }

        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 64, 32, 32)
        }

        status = TextView(this).apply {
            text = "Noor-e-Mother • নিরাপদ মাতৃত্ব ও ঈমানের সঙ্গী"
        }

        layout.addView(status)

        layout.addView(Button(this).apply {
            text = "Open Noor-e-Mother App"
            setOnClickListener {
                openNoorApp()
            }
        })

        layout.addView(Button(this).apply {
            text = "Google Login"
            setOnClickListener {
                signInWithGoogle()
            }
        })

        layout.addView(Button(this).apply {
            text = "Biometric Lock"
            setOnClickListener {
                authenticateBiometric()
            }
        })

        layout.addView(Button(this).apply {
            text = "JARVIS কথা বলুন"
            setOnClickListener {
                startListening()
            }
        })

        layout.addView(Button(this).apply {
            text = "Test Medicine Alarm (1 minute)"
            setOnClickListener {
                MedicineAlarmScheduler.schedule(
                    this@MainActivity,
                    "demo-dose",
                    System.currentTimeMillis() + 60_000L
                )
                status.text = "১ মিনিট পরে Test Alarm বাজবে"
            }
        })

        setContentView(layout)

        status.text = if (auth?.currentUser != null) {
            "স্বাগতম, ${auth?.currentUser?.displayName ?: "মা"}"
        } else {
            "Noor-e-Mother প্রস্তুত · Firebase সেটআপ ঐচ্ছিক"
        }

        // Daily greeting
        val prefs = getSharedPreferences("noor_jarvis", MODE_PRIVATE)

        val today = java.text.SimpleDateFormat(
            "yyyyMMdd",
            Locale.US
        ).format(java.util.Date())

        val lastDay = prefs.getString("last_greeting_day", "")

        pendingGreeting = if (lastDay != today) {

            prefs.edit()
                .putString("last_greeting_day", today)
                .apply()

            "আসসালামু আলাইকুম! Noor-e-Mother-এ স্বাগতম। আজ আপনার গর্ভাবস্থার নতুন দিনের যত্ন নিতে আমি প্রস্তুত। আপনার ওষুধ খাওয়ার সময়ও আমি মনে করিয়ে দেব।"

        } else {

            listOf(
                "আবার স্বাগতম! আমি আপনার পাশে আছি।",
                "কেমন আছেন আজ? Noor-e-Mother আপনার যত্নে প্রস্তুত।",
                "চলুন, আজকের যত্নের কাজগুলো দেখে নিই।"
            ).random()
        }
    }

    private fun openNoorApp() {
        startActivity(
            Intent(
                this,
                com.nooremother.nativebridge.NoorWebActivity::class.java
            )
        )
    }

    // Google Login
    private fun signInWithGoogle() {

        val firebaseAuth = auth

        if (firebaseAuth == null) {
            status.text = "Firebase google-services.json যোগ করে আবার Build করুন"
            return
        }

        val clientIdRes = resources.getIdentifier(
            "default_web_client_id",
            "string",
            packageName
        )

        if (clientIdRes == 0) {
            status.text = "Firebase Web Client ID সেটআপ হয়নি"
            return
        }

        val webClientId = getString(clientIdRes)

        if (webClientId.isBlank()) {
            status.text = "Firebase Web Client ID খালি"
            return
        }

        val option = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        val manager = CredentialManager.create(this)

        lifecycleScope.launch {

            try {

                val result = manager.getCredential(
                    this@MainActivity,
                    request
                )

                val credential = result.credential

                val googleIdToken = GoogleIdTokenCredential
                    .createFrom(credential.data)
                    .idToken

                val firebaseCredential =
                    GoogleAuthProvider.getCredential(
                        googleIdToken,
                        null
                    )

                firebaseAuth.signInWithCredential(firebaseCredential)
                    .addOnCompleteListener { task ->

                        status.text = if (task.isSuccessful) {
                            "Google Login সফল"
                        } else {
                            "Login ব্যর্থ: ${task.exception?.localizedMessage}"
                        }
                    }

            } catch (e: GetCredentialException) {

                status.text =
                    "Google Login বাতিল/ব্যর্থ: ${e.localizedMessage}"

            } catch (e: Exception) {

                status.text =
                    "Login error: ${e.localizedMessage}"
            }
        }
    }

    // Biometric Authentication
    private fun authenticateBiometric() {

        val executor = ContextCompat.getMainExecutor(this)

        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    super.onAuthenticationSucceeded(result)

                    status.text = "অ্যাপ আনলক হয়েছে"

                    tts.speak(
                        "আসসালামু আলাইকুম। Noor-e-Mother প্রস্তুত।",
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "welcome"
                    )
                }

                override fun onAuthenticationError(
                    code: Int,
                    message: CharSequence
                ) {
                    super.onAuthenticationError(code, message)
                    status.text = "Unlock ব্যর্থ: $message"
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Noor-e-Mother Unlock")
            .setSubtitle("Fingerprint / Face / Device PIN")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        prompt.authenticate(info)
    }

    // Voice Recognition
    private fun startListening() {

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "এই ডিভাইসে Speech Recognition নেই"
            return
        }

        speechRecognizer?.destroy()

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {

            setRecognitionListener(
                object : android.speech.RecognitionListener {

                    override fun onResults(results: Bundle?) {

                        val phrase = results
                            ?.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            )
                            ?.firstOrNull()
                            .orEmpty()

                        status.text = "আপনি বলেছেন: $phrase"

                        if (phrase.isNotBlank()) {

                            tts.speak(
                                "একটু অপেক্ষা করুন।",
                                TextToSpeech.QUEUE_FLUSH,
                                null,
                                "ack"
                            )

                            NoorAiClient.ask(
                                this@MainActivity,
                                phrase
                            ) { answer ->

                                runOnUiThread {

                                    status.text = answer

                                    tts.speak(
                                        answer,
                                        TextToSpeech.QUEUE_FLUSH,
                                        null,
                                        "noor-answer"
                                    )
                                }
                            }
                        }
                    }

                    override fun onError(error: Int) {
                        status.text = "Voice error: $error"
                    }

                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                }
            )

            val intent = Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            ).apply {

                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )

                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    "bn-IN"
                )

                putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    "বলুন, আমি শুনছি"
                )
            }

            startListening(intent)
        }
    }

    // Text To Speech
    override fun onInit(statusCode: Int) {

        if (statusCode == TextToSpeech.SUCCESS) {

            val languageResult = tts.setLanguage(
                Locale("bn", "IN")
            )

            if (
                languageResult >= TextToSpeech.LANG_AVAILABLE &&
                pendingGreeting.isNotBlank()
            ) {

                tts.speak(
                    pendingGreeting,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "daily-welcome"
                )
            }

            if (!hasOpenedPwa) {

                hasOpenedPwa = true

                android.os.Handler(mainLooper).postDelayed({

                    openNoorApp()

                }, 1800L)
            }
        }
    }

    override fun onDestroy() {

        speechRecognizer?.destroy()

        tts.stop()
        tts.shutdown()

        super.onDestroy()
    }
}
