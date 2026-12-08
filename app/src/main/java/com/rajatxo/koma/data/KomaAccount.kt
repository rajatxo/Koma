package com.rajatxo.koma.data

import android.content.Context
import android.util.Base64
import org.json.JSONObject

/** The identity onboarding collected. Lives on the phone only. */
data class KomaAccount(val provider: String, val email: String?, val name: String?)

/**
 * Stores who signed in. There is no backend yet, so nothing is uploaded or
 * downloaded — this only remembers the account on this device.
 */
object KomaAccountStore {
    private const val PREFS = "koma_account"
    private const val PROVIDER = "provider"
    private const val EMAIL = "email"
    private const val NAME = "name"

    fun current(context: Context): KomaAccount? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val provider = prefs.getString(PROVIDER, null) ?: return null
        return KomaAccount(provider, prefs.getString(EMAIL, null), prefs.getString(NAME, null))
    }

    // shortcut: no server, so the ID token is only decoded, never verified.
    // Verify it server-side once accounts start carrying data.
    fun signInWithGoogle(context: Context, idToken: String): Result<Unit> = runCatching {
        val payload = idToken.split('.').getOrNull(1) ?: error("Malformed Google credential")
        val json = JSONObject(
            String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
        )
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(PROVIDER, "google")
            .putString(EMAIL, json.optString("email").ifEmpty { null })
            .putString(NAME, json.optString("name").ifEmpty { null })
            .apply()
    }
}
