package com.rajatxo.koma.data

import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Local settings shared by the blocker screens and the accessibility service. */
object BlockerPrefs {
    private const val Prefs = "koma_prefs"
    private const val KeyBlockedApps = "blocked_apps"
    private const val KeyDnsProvider = "dns_provider"
    private const val KeyKeywordFilter = "keyword_filter"

    fun blockedApps(context: Context): Set<String> =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getStringSet(KeyBlockedApps, emptySet())?.toSet().orEmpty()

    fun saveBlockedApps(context: Context, apps: Set<String>) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putStringSet(KeyBlockedApps, apps).apply()
    }

    fun keywordFilter(context: Context): Boolean =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getBoolean(KeyKeywordFilter, false)

    fun saveKeywordFilter(context: Context, enabled: Boolean) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putBoolean(KeyKeywordFilter, enabled).apply()
    }

    fun dnsProvider(context: Context): String? =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getString(KeyDnsProvider, null)

    fun saveDnsProvider(context: Context, id: String) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putString(KeyDnsProvider, id).apply()
    }

    /** The active strict Private DNS host, or null when Private DNS is off/automatic. */
    fun privateDnsHost(context: Context): String? = runCatching {
        val resolver = context.contentResolver
        val mode = Settings.Global.getString(resolver, "private_dns_mode")
        if (mode == "hostname") {
            Settings.Global.getString(resolver, "private_dns_specifier")?.takeIf { it.isNotBlank() }
        } else {
            null
        }
    }.getOrNull()

    fun openPrivateDnsSettings(context: Context) {
        // Hidden Settings action; some ROMs have no direct screen, so fall back to wireless settings.
        runCatching {
            context.startActivity(
                Intent("android.settings.PRIVATE_DNS_SETTINGS")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_WIRELESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
}
