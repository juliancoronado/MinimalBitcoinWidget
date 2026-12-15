package com.jcoronado.minimalbitcoinwidget.classes

import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import com.jcoronado.minimalbitcoinwidget.BuildConfig
import java.util.concurrent.TimeUnit

/**
 * Contains SharedPreferences keys used throughout the application.
 */
object Prefs {
    /** Key for storing the timestamp of the last successful API call. */
    const val LAST_API_CALL_TIMESTAMP = "app_last_api_call_timestamp"
    /** Key for storing the cached Bitcoin price data. */
    const val CACHED_PRICE_DATA = "app_cached_price_data_v1"
    /** Key for storing the user's selected currency preference. */
    const val SELECTED_CURRENCY = "currency"
    const val DYNAMIC_COLORS = "dynamic_colors"
    const val SELECTED_THEME = "selected_theme"
    const val REFRESH_INTERVAL = "refresh_interval"
    const val SELECTED_CHANGE_PERCENTAGE = "selected_change_percentage"
    const val SHOW_SPARKLINE = "show_sparkline"
    /** Legacy global widget style keys kept for one-time migration into per-widget DataStore. */
    const val SELECTED_WIDGET_FONT = "selected_widget_font"
    const val WIDGET_PRICE_SIZE = "widget_price_size"
    const val WIDGET_COLOR_STYLE = "widget_color_style"
    const val WIDGET_THEME = "widget_theme"
    const val WIDGET_TRANSPARENT_TEXT_COLOR = "widget_transparent_text_color"
    const val MIGRATED_PER_WIDGET_STYLE_V1 = "migrated_per_widget_style_v1"
    const val DEVELOPER_MODE_ENABLED = "developer_mode_enabled"
    /** Key for storing the app version code to detect updates. */
    const val LAST_VERSION_CODE = "last_version_code"

    const val DEBUG_MOCK_UI_ENABLED = "debug_mock_ui_enabled"
    const val DEBUG_MOCK_PRICE = "debug_mock_price"
    const val DEBUG_MOCK_PERCENT_CHANGE = "debug_mock_percent_change"
    const val DEBUG_MOCK_CURRENCY = "debug_mock_currency"

    // In-App Review tracking keys
    const val REVIEW_FIRST_SEEN_TIMESTAMP = "review_first_seen_timestamp"
    const val REVIEW_APP_LAUNCH_COUNT = "review_app_launch_count"
    const val REVIEW_PROMPT_COUNT = "review_prompt_count"
    const val REVIEW_LAST_PROMPT_TIMESTAMP = "review_last_prompt_timestamp"
    const val REVIEW_MANUAL_RATE_CLICKED = "review_manual_rate_clicked"

    /**
     * Checks if the app was updated from a pre-v3.0.0 release (versionCode < 12 or legacy prefs exist
     * without a recorded version code) and invalidates the cache if so.
     * For modern v3.x updates, it updates the saved version code without wiping the cache.
     */
    fun checkAppUpdateAndInvalidateCache(prefs: SharedPreferences) {
        val currentVersionCode = BuildConfig.VERSION_CODE
        val lastVersionCode = prefs.getInt(LAST_VERSION_CODE, 0)

        // Pre-v3.0.0 builds didn't store LAST_VERSION_CODE. If lastVersionCode is 0 but legacy
        // preferences exist, or if lastVersionCode is 1..11, it's a legacy pre-v3.0.0 upgrade.
        val isLegacyUpgrade = (lastVersionCode in 1..11) || 
                (lastVersionCode == 0 && prefs.contains(LAST_API_CALL_TIMESTAMP))

        if (isLegacyUpgrade) {
            Log.i("Prefs", "Upgrading from pre-v3.0.0 ($lastVersionCode -> $currentVersionCode). Invalidating price cache.")
            prefs.edit(commit = true) {
                putLong(LAST_API_CALL_TIMESTAMP, 0L)
                remove(CACHED_PRICE_DATA)
                putInt(LAST_VERSION_CODE, currentVersionCode)
            }
        } else if (currentVersionCode > lastVersionCode) {
            // Keep tracked version code updated without wiping cache for modern v3.x updates
            prefs.edit(commit = true) {
                putInt(LAST_VERSION_CODE, currentVersionCode)
            }
        }
    }
}

/**
 * Contains general application constants.
 */
object AppConstants {
    /** Default currency used if none is selected. */
    const val CURRENCY_DEFAULT = "usd"
    /** Internal cache duration in minutes for the companion app. */
    const val CACHE_DURATION_MINUTES = 30L
    /** Duration in milliseconds for which the cached price data is considered valid in the companion app. */
    val CACHE_DURATION_MILLIS = TimeUnit.MINUTES.toMillis(CACHE_DURATION_MINUTES)
    /** Cache duration in minutes for the background widget worker. */
    const val WORKER_CACHE_DURATION_MINUTES = 15L
    /** Duration in milliseconds for which the background widget worker considers cached price data valid. */
    val WORKER_CACHE_DURATION_MILLIS = TimeUnit.MINUTES.toMillis(WORKER_CACHE_DURATION_MINUTES)
    const val PREVIEW_PLACEHOLDER_PRICE = 52849.10
    const val PREVIEW_PLACEHOLDER_PERCENT_CHANGE = 2.03
    const val DEBUG_MOCK_PRICE_DEFAULT = "52849.10"
    const val DEBUG_MOCK_PERCENT_CHANGE_DEFAULT = "2.03"
    const val DEBUG_MOCK_CURRENCY_DEFAULT = "EUR"
    /** Default change percentage interval index (1 for 7D). */
    const val CHANGE_PERCENTAGE_DEFAULT = 1

    // In-App Review eligibility and timing constants
    const val REVIEW_MIN_DAYS_SINCE_INSTALL = 3L
    const val REVIEW_MIN_APP_LAUNCHES = 3
    const val REVIEW_COOLDOWN_DAYS = 60L
    const val REVIEW_MAX_LIFETIME_PROMPTS = 3
    const val REVIEW_DASHBOARD_SETTLE_DELAY_MS = 1500L
    const val REVIEW_POST_SAVE_DELAY_MS = 500L

    /**
     * Synthetic default sparkline curve points used when live data is unavailable (e.g. 30D interval or initial load)
     * and for mock UI mode.
     */
    val PLACEHOLDER_SPARKLINE_PRICES: List<Double> = listOf(
        18.0, 20.0, 28.0, 50.0, 75.0,
        88.0, 90.0, 78.0, 56.0, 28.0,
        10.0, 2.0, 0.0, 4.0, 18.0,
        44.0, 74.0, 96.0, 100.0, 92.0,
        60.0, 44.0, 43.0, 52.0, 70.0
    )
}

/**
 * Contains API related constants and URL construction.
 */
object Api {
    /** Complete URL for fetching Bitcoin price data from the API proxy. */
    val BITCOIN_PRICE_API_URL: String = if (BuildConfig.DEBUG) {
        "https://mbw-price-api.web.app/api/bitcoinPriceTest?vs_currency="
    } else {
        "https://mbw-price-api.web.app/api/bitcoinPrice?vs_currency="
    }

    @Deprecated("Renamed to BITCOIN_PRICE_API_URL", ReplaceWith("BITCOIN_PRICE_API_URL"))
    val COINGECKO_API_URL = BITCOIN_PRICE_API_URL
}
