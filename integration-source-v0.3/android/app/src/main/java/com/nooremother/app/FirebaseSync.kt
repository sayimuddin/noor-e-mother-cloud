package com.nooremother.app

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

/**
 * Per-user Firestore document store. Never store raw biometric templates or API keys here.
 * Medical files should use Firebase Storage with user-scoped rules and client-side encryption.
 */
class FirebaseSync {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun save(collection: String, documentId: String, values: Map<String, Any>, done: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid == null) { done(false, "Login required"); return }
        db.collection("users").document(uid).collection(collection).document(documentId)
            .set(values, SetOptions.merge())
            .addOnSuccessListener { done(true, null) }
            .addOnFailureListener { done(false, it.localizedMessage) }
    }

    fun load(collection: String, done: (List<Map<String, Any>>) -> Unit) {
        val uid = auth.currentUser?.uid ?: run { done(emptyList()); return }
        db.collection("users").document(uid).collection(collection).get()
            .addOnSuccessListener { done(it.documents.mapNotNull { doc -> doc.data }) }
            .addOnFailureListener { done(emptyList()) }
    }
}
