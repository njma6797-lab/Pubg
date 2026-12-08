package com.example.data

import android.content.Context
import com.example.model.MatchResult
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Safe Firebase compatibility helper:
 * - Never references R.string.default_web_client_id directly (uses dynamic resources.getIdentifier).
 * - Always checks FirebaseApp.getApps(context).isNotEmpty() before touching FirebaseAuth or FirebaseFirestore.
 * - Allows the app to build & run completely locally even when google-services.json is absent (e.g. GitHub builds).
 */
object FirebaseCompatHelper {
    fun isFirebaseConfigured(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    fun getDynamicWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun getSignedInDisplayName(context: Context): String? {
        if (!isFirebaseConfigured(context)) return null
        return runCatching { FirebaseAuth.getInstance().currentUser?.displayName }.getOrNull()
    }

    fun syncMatchRecordIfConfigured(context: Context, callsign: String, result: MatchResult) {
        if (!isFirebaseConfigured(context)) return
        runCatching {
            val user = FirebaseAuth.getInstance().currentUser ?: return
            val db = FirebaseFirestore.getInstance()
            val payload = hashMapOf(
                "uid" to user.uid,
                "callsign" to callsign,
                "mode" to result.mode.name,
                "victory" to result.victory,
                "kills" to result.kills,
                "deaths" to result.deaths,
                "damage" to result.damageDealt,
                "timestamp" to System.currentTimeMillis(),
            )
            db.collection("negm_match_history").add(payload)
        }
    }
}
