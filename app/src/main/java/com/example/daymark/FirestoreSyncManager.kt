package com.example.daymark

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class FirestoreSyncManager {
    private val db = FirebaseFirestore.getInstance()
    private var appDataListener: ListenerRegistration? = null
    private var timerHistoryListener: ListenerRegistration? = null
    private var isUploading = false

    fun startSyncing(
        uid: String,
        onAppDataRemote: (AppData) -> Unit,
        onTimerHistoryRemote: (List<FocusSession>) -> Unit
    ) {
        stopSyncing()

        val appDataRef = db.collection("users").document(uid).collection("sync").document("app_data")
        appDataListener = appDataRef.addSnapshotListener { snapshot, error ->
            if (error != null || isUploading) return@addSnapshotListener
            val jsonString = snapshot?.getString("json") ?: return@addSnapshotListener
            try {
                val data = Storage.parseAppDataString(jsonString)
                onAppDataRemote(data)
            } catch (_: Exception) {
            }
        }

        val timerHistoryRef = db.collection("users").document(uid).collection("sync").document("timer_history")
        timerHistoryListener = timerHistoryRef.addSnapshotListener { snapshot, error ->
            if (error != null || isUploading) return@addSnapshotListener
            val jsonString = snapshot?.getString("json") ?: return@addSnapshotListener
            try {
                val history = Storage.parseFocusHistoryString(jsonString)
                onTimerHistoryRemote(history)
            } catch (_: Exception) {
            }
        }
    }

    fun stopSyncing() {
        appDataListener?.remove()
        appDataListener = null
        timerHistoryListener?.remove()
        timerHistoryListener = null
    }

    fun uploadAppData(uid: String, data: AppData) {
        val appDataRef = db.collection("users").document(uid).collection("sync").document("app_data")
        val jsonString = Storage.serializeAppDataString(data)
        isUploading = true
        appDataRef.set(mapOf("json" to jsonString, "updatedAt" to System.currentTimeMillis()))
            .addOnCompleteListener { isUploading = false }
    }

    fun uploadTimerHistory(uid: String, history: List<FocusSession>) {
        val timerHistoryRef = db.collection("users").document(uid).collection("sync").document("timer_history")
        val jsonString = Storage.serializeFocusHistoryString(history)
        isUploading = true
        timerHistoryRef.set(mapOf("json" to jsonString, "updatedAt" to System.currentTimeMillis()))
            .addOnCompleteListener { isUploading = false }
    }
}
