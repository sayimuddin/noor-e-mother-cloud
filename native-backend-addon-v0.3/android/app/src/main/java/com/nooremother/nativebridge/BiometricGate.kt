package com.nooremother.nativebridge

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricGate {
    fun canAuthenticate(activity: FragmentActivity): Boolean {
        val manager = BiometricManager.from(activity)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS
    }
    fun authenticate(activity: FragmentActivity, onResult: (Boolean, String?) -> Unit) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onResult(true, null)
            override fun onAuthenticationError(code: Int, message: CharSequence) = onResult(false, message.toString())
            override fun onAuthenticationFailed() { /* system prompt remains open for retry */ }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Noor-e-Mother নিরাপত্তা")
            .setSubtitle("আঙুলের ছাপ, মুখ অথবা ডিভাইস PIN দিয়ে আনলক করুন")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(info)
    }
}
