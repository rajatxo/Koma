package com.rajatxo.koma.data

import android.content.Context
import android.content.Intent
import android.provider.Settings
import java.time.LocalTime

/** Local settings shared by the blocker screens and the accessibility service. */
object BlockerPrefs {
    private const val Prefs = "koma_prefs"
    private const val KeyBlockedApps = "blocked_apps"
    private const val KeyDnsProvider = "dns_provider"
    private const val KeyKeywordFilter = "keyword_filter"
    private const val KeySocialBlockedApps = "social_blocked_apps"
    private const val KeySocialSchedule = "social_schedule"
    private const val KeySocialStart = "social_start_minute"
    private const val KeySocialEnd = "social_end_minute"
    private const val KeySocialFeatures = "social_features"

    const val SocialWhatsAppChannels = "wa_channels"
    const val SocialTelegramSearch = "tg_search"
    const val SocialFacebookSearch = "fb_search"
    const val SocialInstagramSearch = "ig_search"
    const val SocialInstagramReels = "ig_reels"
    const val SocialXSearch = "x_search"
    const val SocialSnapchatSearch = "sc_search"
    const val SocialSnapchatStories = "sc_stories"
    const val SocialYouTubeSearch = "yt_search"
    const val SocialYouTubeShorts = "yt_shorts"
    const val SocialYouTubeIncognito = "yt_incognito"

    fun blockedApps(context: Context): Set<String> =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getStringSet(KeyBlockedApps, emptySet())?.toSet().orEmpty()

    fun saveBlockedApps(context: Context, apps: Set<String>) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putStringSet(KeyBlockedApps, apps).apply()
    }

    fun socialBlockedApps(context: Context): Set<String> =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getStringSet(KeySocialBlockedApps, emptySet())?.toSet().orEmpty()

    fun saveSocialBlockedApps(context: Context, apps: Set<String>) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putStringSet(KeySocialBlockedApps, apps).apply()
    }

    fun socialScheduleEnabled(context: Context): Boolean =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getBoolean(KeySocialSchedule, false)

    fun saveSocialScheduleEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putBoolean(KeySocialSchedule, enabled).apply()
    }

    fun socialStartMinute(context: Context): Int =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getInt(KeySocialStart, 22 * 60)

    fun saveSocialStartMinute(context: Context, minute: Int) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putInt(KeySocialStart, minute).apply()
    }

    fun socialEndMinute(context: Context): Int =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getInt(KeySocialEnd, 7 * 60)

    fun saveSocialEndMinute(context: Context, minute: Int) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putInt(KeySocialEnd, minute).apply()
    }

    fun socialFeatures(context: Context): Set<String> =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .getStringSet(KeySocialFeatures, emptySet())?.toSet().orEmpty()

    fun saveSocialFeatures(context: Context, features: Set<String>) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putStringSet(KeySocialFeatures, features).apply()
    }

    /** Off schedule means all day. Overnight windows like 22:00-07:00 wrap midnight. */
    fun socialBlockActive(context: Context): Boolean {
        if (!socialScheduleEnabled(context)) return true
        val start = socialStartMinute(context)
        val end = socialEndMinute(context)
        if (start == end) return true
        val now = LocalTime.now()
        val minute = now.hour * 60 + now.minute
        return if (start < end) minute in start until end else minute >= start || minute < end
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
