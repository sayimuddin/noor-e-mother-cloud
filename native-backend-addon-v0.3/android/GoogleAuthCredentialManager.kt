// Reference integration for a ComponentActivity. Add imports/dependencies from dependencies.gradle.kts.
// Requires Firebase Console Google provider enabled, SHA fingerprints, and default_web_client_id.
package com.nooremother.nativebridge

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class GoogleFirebaseLogin(private val activity: Activity, private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {
    fun signIn(onResult: (Boolean, String?) -> Unit) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val option = GetGoogleIdOption.Builder()
                    .setServerClientId(activity.getString(com.nooremother.R.string.default_web_client_id))
                    .setFilterByAuthorizedAccounts(false)
                    .build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val credential = CredentialManager.create(activity).getCredential(activity, request).credential
                val google = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(google.idToken, null)
                auth.signInWithCredential(firebaseCredential).await()
                onResult(true, null)
            } catch (e: Exception) { onResult(false, e.message ?: "Google sign-in failed") }
        }
    }
}
