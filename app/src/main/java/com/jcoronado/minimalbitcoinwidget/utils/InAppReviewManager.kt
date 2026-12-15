package com.jcoronado.minimalbitcoinwidget.utils

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import com.jcoronado.minimalbitcoinwidget.AppDatabase
import com.jcoronado.minimalbitcoinwidget.DebugLog
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.Prefs
import com.jcoronado.minimalbitcoinwidget.viewmodels.PriceViewModel
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LOG_TAG = "InAppReviewManager"

enum class ReviewIneligibilityReason {
    MOCK_UI_ACTIVE,
    MANUALLY_RATED,
    MAX_PROMPTS_REACHED,
    COOLDOWN_ACTIVE,
    NO_PLACED_WIDGET,
    INSUFFICIENT_INSTALL_AGE,
    INSUFFICIENT_LAUNCHES,
    NO_VALID_PRICE_DATA
}

data class ReviewEligibilitySnapshot(
    val isEligible: Boolean,
    val reason: ReviewIneligibilityReason?,
    val appLaunchCount: Int,
    val daysSinceInstall: Long,
    val promptCount: Int,
    val lastPromptTimestamp: Long,
    val manuallyRated: Boolean,
    val hasPlacedWidget: Boolean
)

/**
 * Pure, deterministic eligibility and cooldown policy for Google Play In-App Review.
 * Separated from Android/Play API calls so all rules can be verified directly via JVM unit tests.
 */
class InAppReviewPolicy(
    private val prefs: SharedPreferences,
    private val nowMillis: () -> Long = System::currentTimeMillis
) {

    fun recordAppLaunch(packageFirstInstallTime: Long = 0L) {
        val savedFirstSeen = prefs.getLong(Prefs.REVIEW_FIRST_SEEN_TIMESTAMP, 0L)
        val updatedLaunchCount = prefs.getInt(Prefs.REVIEW_APP_LAUNCH_COUNT, 0) + 1
        prefs.edit {
            putInt(Prefs.REVIEW_APP_LAUNCH_COUNT, updatedLaunchCount)
            if (savedFirstSeen <= 0L) {
                val firstSeen = if (packageFirstInstallTime > 0L) packageFirstInstallTime else nowMillis()
                putLong(Prefs.REVIEW_FIRST_SEEN_TIMESTAMP, firstSeen)
            }
        }
    }

    fun recordPromptAttempt() {
        val updatedPromptCount = prefs.getInt(Prefs.REVIEW_PROMPT_COUNT, 0) + 1
        prefs.edit {
            putInt(Prefs.REVIEW_PROMPT_COUNT, updatedPromptCount)
            putLong(Prefs.REVIEW_LAST_PROMPT_TIMESTAMP, nowMillis())
        }
    }

    fun markManualRateClicked() {
        prefs.edit {
            putBoolean(Prefs.REVIEW_MANUAL_RATE_CLICKED, true)
        }
    }

    fun resetState() {
        prefs.edit {
            remove(Prefs.REVIEW_FIRST_SEEN_TIMESTAMP)
            remove(Prefs.REVIEW_APP_LAUNCH_COUNT)
            remove(Prefs.REVIEW_PROMPT_COUNT)
            remove(Prefs.REVIEW_LAST_PROMPT_TIMESTAMP)
            remove(Prefs.REVIEW_MANUAL_RATE_CLICKED)
        }
    }

    fun evaluate(
        hasPlacedWidget: Boolean,
        hasValidPriceData: Boolean,
        isMockUiEnabled: Boolean,
        packageFirstInstallTime: Long = 0L
    ): ReviewEligibilitySnapshot {
        val now = nowMillis()
        val appLaunchCount = prefs.getInt(Prefs.REVIEW_APP_LAUNCH_COUNT, 0)
        val promptCount = prefs.getInt(Prefs.REVIEW_PROMPT_COUNT, 0)
        val lastPromptTimestamp = prefs.getLong(Prefs.REVIEW_LAST_PROMPT_TIMESTAMP, 0L)
        val manuallyRated = prefs.getBoolean(Prefs.REVIEW_MANUAL_RATE_CLICKED, false)
        val savedFirstSeen = prefs.getLong(Prefs.REVIEW_FIRST_SEEN_TIMESTAMP, 0L)

        val installTimestamp = when {
            packageFirstInstallTime > 0L -> packageFirstInstallTime
            savedFirstSeen > 0L -> savedFirstSeen
            else -> now
        }
        val installAgeMillis = (now - installTimestamp).coerceAtLeast(0L)
        val daysSinceInstall = TimeUnit.MILLISECONDS.toDays(installAgeMillis)

        val cooldownMillis = TimeUnit.DAYS.toMillis(AppConstants.REVIEW_COOLDOWN_DAYS)
        val minInstallAgeMillis = TimeUnit.DAYS.toMillis(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL)

        val ineligibilityReason = when {
            isMockUiEnabled -> ReviewIneligibilityReason.MOCK_UI_ACTIVE
            manuallyRated -> ReviewIneligibilityReason.MANUALLY_RATED
            promptCount >= AppConstants.REVIEW_MAX_LIFETIME_PROMPTS -> ReviewIneligibilityReason.MAX_PROMPTS_REACHED
            lastPromptTimestamp > 0L && (now - lastPromptTimestamp) < cooldownMillis ->
                ReviewIneligibilityReason.COOLDOWN_ACTIVE
            !hasPlacedWidget -> ReviewIneligibilityReason.NO_PLACED_WIDGET
            installAgeMillis < minInstallAgeMillis -> ReviewIneligibilityReason.INSUFFICIENT_INSTALL_AGE
            appLaunchCount < AppConstants.REVIEW_MIN_APP_LAUNCHES -> ReviewIneligibilityReason.INSUFFICIENT_LAUNCHES
            !hasValidPriceData -> ReviewIneligibilityReason.NO_VALID_PRICE_DATA
            else -> null
        }

        return ReviewEligibilitySnapshot(
            isEligible = ineligibilityReason == null,
            reason = ineligibilityReason,
            appLaunchCount = appLaunchCount,
            daysSinceInstall = daysSinceInstall,
            promptCount = promptCount,
            lastPromptTimestamp = lastPromptTimestamp,
            manuallyRated = manuallyRated,
            hasPlacedWidget = hasPlacedWidget
        )
    }
}

/**
 * Coordinates eligibility evaluation, Play In-App Review API calls, session deduplication,
 * and DebugLog reporting.
 */
object InAppReviewManager {

    private val attemptedThisSession = AtomicBoolean(false)

    fun recordAppLaunch(context: Context) {
        val appContext = context.applicationContext
        val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)
        val installTime = getPackageFirstInstallTime(appContext)
        InAppReviewPolicy(prefs).recordAppLaunch(packageFirstInstallTime = installTime)
    }

    fun markManualRateClicked(context: Context) {
        val appContext = context.applicationContext
        val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)
        InAppReviewPolicy(prefs).markManualRateClicked()
        logAppAsync(appContext, "In-App Review: Manual Play Store rating clicked (auto-prompts suppressed)")
    }

    fun resetState(context: Context) {
        val appContext = context.applicationContext
        val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)
        InAppReviewPolicy(prefs).resetState()
        attemptedThisSession.set(false)
        logAppAsync(appContext, "In-App Review: State reset from Developer Options")
    }

    fun getSnapshot(context: Context, hasValidPriceData: Boolean): ReviewEligibilitySnapshot {
        val appContext = context.applicationContext
        val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)
        val isMockUiEnabled = prefs.getBoolean(Prefs.DEBUG_MOCK_UI_ENABLED, false)
        val hasPlacedWidget = PriceViewModel.hasAnyPlacedWidget(appContext)
        val installTime = getPackageFirstInstallTime(appContext)

        return InAppReviewPolicy(prefs).evaluate(
            hasPlacedWidget = hasPlacedWidget,
            hasValidPriceData = hasValidPriceData,
            isMockUiEnabled = isMockUiEnabled,
            packageFirstInstallTime = installTime
        )
    }

    /**
     * Evaluates eligibility and, if all gates pass and no attempt has occurred in this process
     * session, requests and launches the Google Play In-App Review flow.
     *
     * Never throws; all Play API errors fail silently so the user experience is uninterrupted.
     */
    suspend fun maybeRequestReview(
        activity: Activity,
        hasValidPriceData: Boolean,
        trigger: String
    ): Boolean {
        if (attemptedThisSession.get()) return false
        if (activity.isFinishing || activity.isDestroyed) return false

        val appContext = activity.applicationContext
        val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)
        val snapshot = getSnapshot(appContext, hasValidPriceData)
        if (!snapshot.isEligible) return false

        if (!attemptedThisSession.compareAndSet(false, true)) return false

        val policy = InAppReviewPolicy(prefs)
        var launched = false
        return try {
            val reviewManager = ReviewManagerFactory.create(appContext)
            val reviewInfo = reviewManager.requestReview()

            if (activity.isFinishing || activity.isDestroyed) {
                return false
            }

            val nextAttempt = snapshot.promptCount + 1
            launched = true
            policy.recordPromptAttempt()
            logApp(
                appContext,
                "In-App Review: Launching flow (trigger=$trigger, attempt=$nextAttempt/${AppConstants.REVIEW_MAX_LIFETIME_PROMPTS})"
            )

            reviewManager.launchReview(activity, reviewInfo)
            logApp(appContext, "In-App Review: Flow completed (trigger=$trigger)")
            true
        } catch (e: CancellationException) {
            // Allow a later trigger in the same session if coroutine was cancelled before launch
            if (!launched) {
                attemptedThisSession.set(false)
            }
            throw e
        } catch (e: Exception) {
            Log.w(LOG_TAG, "In-App Review request/launch failed (trigger=$trigger)", e)
            logApp(appContext, "In-App Review: Failed (trigger=$trigger) - ${e.message ?: e::class.java.simpleName}")
            false
        }
    }

    /**
     * Developer-only helper to test the Play In-App Review API directly without eligibility checks
     * and without mutating production attempt counters.
     */
    suspend fun launchForcedReview(activity: Activity): Result<Unit> {
        val appContext = activity.applicationContext
        if (activity.isFinishing || activity.isDestroyed) {
            return Result.failure(IllegalStateException("Activity is no longer active"))
        }

        return try {
            logApp(appContext, "In-App Review: Forced trigger requested from Developer Options")
            val reviewManager = ReviewManagerFactory.create(appContext)
            val reviewInfo = reviewManager.requestReview()

            if (activity.isFinishing || activity.isDestroyed) {
                return Result.failure(IllegalStateException("Activity finished before launch"))
            }

            reviewManager.launchReview(activity, reviewInfo)
            logApp(appContext, "In-App Review: Forced flow completed")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Forced In-App Review failed", e)
            logApp(appContext, "In-App Review: Forced flow failed - ${e.message ?: e::class.java.simpleName}")
            Result.failure(e)
        }
    }

    private fun getPackageFirstInstallTime(context: Context): Long {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            packageInfo.firstInstallTime.coerceAtLeast(0L)
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Unable to read package firstInstallTime", e)
            0L
        }
    }

    private suspend fun logApp(context: Context, message: String) {
        try {
            withContext(Dispatchers.IO) {
                AppDatabase.getInstance(context).debugDao().insert(
                    DebugLog(message = message, type = DebugLog.TYPE_APP)
                )
            }
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Failed to insert DebugLog entry", e)
        }
    }

    private fun logAppAsync(context: Context, message: String) {
        CoroutineScope(Dispatchers.IO).launch {
            logApp(context, message)
        }
    }
}
