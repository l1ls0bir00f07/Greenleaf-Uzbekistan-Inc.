package com.example.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.memoryCacheSettings
import java.util.concurrent.ConcurrentHashMap

/**
 * Provides FirebaseFirestore configured with memory-only cache so catalog data
 * is strictly loaded from the network and never persisted offline across restarts.
 */
object FirestoreProvider {
    private val configuredDbIds = ConcurrentHashMap.newKeySet<String>()

    fun getInstance(databaseId: String): FirebaseFirestore {
        val db = FirebaseFirestore.getInstance(databaseId)
        if (configuredDbIds.add(databaseId)) {
            runCatching {
                db.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(memoryCacheSettings {})
                }
            }
        }
        return db
    }
}
