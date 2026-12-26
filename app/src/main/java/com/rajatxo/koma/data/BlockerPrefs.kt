package com.rajatxo.koma.data

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.rajatxo.koma.service.KomaGuardService

/** Local settings shared by the blocker screens and the accessibility service. */
object BlockerPrefs {
    private const val Prefs = "koma_prefs"
    private const val KeyBlockedApps = "blocked_apps"
    private const val KeyBlockedWebsites = "blocked_websites"
    private const val KeyLegacySocialApps = "social_blocked_apps"
    private const val KeyDnsProvider = "dns_provider"
    private const val KeyKeywordFilter = "keyword_filter"
    private const val KeySocialFeatures = "social_features"

    const val SocialInstagramReels = "ig_reels"
    const val SocialFacebookReels = "fb_reels"
    const val SocialYouTubeShorts = "yt_shorts"
    const val SocialSnapchatReels = "sc_stories"
    const val SocialYouTubeStudy = "yt_study"

    /** Blocker page is parked behind Coming Soon: keep stored settings dormant and all rules off. */
    const val ComingSoonLocked = true

    private val KnownSocialFeatures = setOf(
        SocialInstagramReels, SocialFacebookReels, SocialYouTubeShorts,
        SocialSnapchatReels, SocialYouTubeStudy,
    )

    fun blockedApps(context: Context): Set<String> {
        if (ComingSoonLocked) return emptySet()
        val prefs = context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KeyBlockedApps, emptySet())?.toSet().orEmpty()
        val legacy = prefs.getStringSet(KeyLegacySocialApps, emptySet())?.toSet().orEmpty()
        if (legacy.isEmpty()) return current
        // Older builds kept social app blocks in their own list; fold them into Block apps once.
        val merged = current + legacy
        prefs.edit().putStringSet(KeyBlockedApps, merged).remove(KeyLegacySocialApps).apply()
        return merged
    }

    fun saveBlockedApps(context: Context, apps: Set<String>) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putStringSet(KeyBlockedApps, apps).apply()
        KomaGuardService.sync(context)
    }

    fun blockedWebsites(context: Context): Set<String> =
        if (ComingSoonLocked) emptySet()
        else context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getStringSet(KeyBlockedWebsites, emptySet())?.toSet().orEmpty()

    fun saveBlockedWebsites(context: Context, websites: Set<String>) {
        val clean = websites.mapNotNull { normalizeWebsite(it) }.toSet()
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putStringSet(KeyBlockedWebsites, clean).apply()
        KomaGuardService.sync(context)
    }

    /** Host only, e.g. https://www.Example.com/path -> example.com. */
    fun normalizeWebsite(input: String): String? {
        var value = input.trim().lowercase()
        if (value.isEmpty()) return null
        value = value.substringAfter("://", value)
        value = value.substringAfterLast('@')
        value = value.substringBefore('/').substringBefore('?').substringBefore('#')
        value = value.substringBefore(':')
        value = value.removePrefix("www.").trimEnd('.')
        if (value.isEmpty() || value.length > 253 || !value.contains('.')) return null
        if (value.startsWith('.') || value.contains("..")) return null
        if (value.any { !(it.isLetterOrDigit() || it == '.' || it == '-') }) return null
        return value
    }

    fun isBlockedWebsite(host: String, blocked: Set<String>): Boolean =
        blocked.any { host == it || host.endsWith(".$it") }

    fun socialFeatures(context: Context): Set<String> =
        if (ComingSoonLocked) emptySet()
        else context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getStringSet(KeySocialFeatures, emptySet()).orEmpty()
            .filter { it in KnownSocialFeatures }
            .toSet()

    fun saveSocialFeatures(context: Context, features: Set<String>) {
        val clean = features.filter { it in KnownSocialFeatures }.toSet()
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putStringSet(KeySocialFeatures, clean).apply()
        KomaGuardService.sync(context)
    }

    fun keywordFilter(context: Context): Boolean =
        if (ComingSoonLocked) false
        else context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getBoolean(KeyKeywordFilter, false)

    fun saveKeywordFilter(context: Context, enabled: Boolean) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putBoolean(KeyKeywordFilter, enabled).apply()
        KomaGuardService.sync(context)
    }

    fun anyProtectionEnabled(context: Context): Boolean =
        if (ComingSoonLocked) false
        else blockedApps(context).isNotEmpty() ||
            blockedWebsites(context).isNotEmpty() ||
            socialFeatures(context).isNotEmpty() ||
            keywordFilter(context)

    fun dnsProvider(context: Context): String? =
        if (ComingSoonLocked) null
        else context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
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
