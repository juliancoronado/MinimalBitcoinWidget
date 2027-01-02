package com.jcoronado.minimalbitcoinwidget

import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.utils.InAppReviewPolicy
import com.jcoronado.minimalbitcoinwidget.utils.ReviewIneligibilityReason
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * JVM unit tests for [InAppReviewPolicy] covering install-age, launch-count, widget placement,
 * Mock UI, manual rating suppression, cooldown, lifetime cap, and state reset rules.
 */
class InAppReviewPolicyTest {

    private lateinit var fakePrefs: FakeSharedPreferences
    private var currentTimeMillis: Long = 0L
    private lateinit var policy: InAppReviewPolicy

    private val baseTime = 1_700_000_000_000L

    @Before
    fun setUp() {
        fakePrefs = FakeSharedPreferences()
        currentTimeMillis = baseTime
        policy = InAppReviewPolicy(fakePrefs) { currentTimeMillis }
    }

    private fun advanceDays(days: Long) {
        currentTimeMillis += TimeUnit.DAYS.toMillis(days)
    }

    @Test
    fun freshInstall_isIneligibleDueToInstallAge() {
        policy.recordAppLaunch()

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )

        assertFalse(snapshot.isEligible)
        assertEquals(ReviewIneligibilityReason.INSUFFICIENT_INSTALL_AGE, snapshot.reason)
        assertEquals(1, snapshot.appLaunchCount)
        assertEquals(0L, snapshot.daysSinceInstall)
    }

    @Test
    fun belowMinInstallAge_evenWithEnoughLaunches_isIneligible() {
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES) { policy.recordAppLaunch() }
        advanceDays(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL - 1)

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )

        assertFalse(snapshot.isEligible)
        assertEquals(ReviewIneligibilityReason.INSUFFICIENT_INSTALL_AGE, snapshot.reason)
        assertEquals(2L, snapshot.daysSinceInstall)
    }

    @Test
    fun belowMinLaunches_withAgedInstallAndWidget_isIneligible() {
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES - 1) { policy.recordAppLaunch() }
        advanceDays(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL + 2)

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )

        assertFalse(snapshot.isEligible)
        assertEquals(ReviewIneligibilityReason.INSUFFICIENT_LAUNCHES, snapshot.reason)
        assertEquals(2, snapshot.appLaunchCount)
    }

    @Test
    fun noPlacedWidget_isIneligible() {
        repeat(5) { policy.recordAppLaunch() }
        advanceDays(10)

        val snapshot = policy.evaluate(
            hasPlacedWidget = false,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )

        assertFalse(snapshot.isEligible)
        assertEquals(ReviewIneligibilityReason.NO_PLACED_WIDGET, snapshot.reason)
        assertFalse(snapshot.hasPlacedWidget)
    }

    @Test
    fun noValidPriceData_isIneligible() {
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES) { policy.recordAppLaunch() }
        advanceDays(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL)

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = false,
            isMockUiEnabled = false
        )

        assertFalse(snapshot.isEligible)
        assertEquals(ReviewIneligibilityReason.NO_VALID_PRICE_DATA, snapshot.reason)
    }

    @Test
    fun mockUiActive_isIneligible() {
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES) { policy.recordAppLaunch() }
        advanceDays(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL)

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = true
        )

        assertFalse(snapshot.isEligible)
        assertEquals(ReviewIneligibilityReason.MOCK_UI_ACTIVE, snapshot.reason)
    }

    @Test
    fun allCriteriaMet_isEligible() {
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES) { policy.recordAppLaunch() }
        advanceDays(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL)

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )

        assertTrue(snapshot.isEligible)
        assertNull(snapshot.reason)
        assertEquals(3, snapshot.appLaunchCount)
        assertEquals(3L, snapshot.daysSinceInstall)
        assertEquals(0, snapshot.promptCount)
    }

    @Test
    fun existingUpgrader_withOldPackageFirstInstallTime_isEligibleAfterMinLaunches() {
        val packageInstallTime = baseTime - TimeUnit.DAYS.toMillis(30)
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES) {
            policy.recordAppLaunch(packageFirstInstallTime = packageInstallTime)
        }

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false,
            packageFirstInstallTime = packageInstallTime
        )

        assertTrue(snapshot.isEligible)
        assertNull(snapshot.reason)
        assertEquals(30L, snapshot.daysSinceInstall)
    }

    @Test
    fun cooldown_blocksBefore60Days_andAllowsAt60Days() {
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES) { policy.recordAppLaunch() }
        advanceDays(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL)
        policy.recordPromptAttempt()

        advanceDays(AppConstants.REVIEW_COOLDOWN_DAYS - 1)
        val day59 = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )
        assertFalse(day59.isEligible)
        assertEquals(ReviewIneligibilityReason.COOLDOWN_ACTIVE, day59.reason)
        assertEquals(1, day59.promptCount)

        advanceDays(1)
        val day60 = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )
        assertTrue(day60.isEligible)
        assertNull(day60.reason)
    }

    @Test
    fun lifetimeCap_blocksAfterThreeAttemptsEvenAfterCooldown() {
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES) { policy.recordAppLaunch() }
        advanceDays(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL)

        repeat(AppConstants.REVIEW_MAX_LIFETIME_PROMPTS) {
            policy.recordPromptAttempt()
            advanceDays(AppConstants.REVIEW_COOLDOWN_DAYS + 1)
        }

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )

        assertFalse(snapshot.isEligible)
        assertEquals(ReviewIneligibilityReason.MAX_PROMPTS_REACHED, snapshot.reason)
        assertEquals(AppConstants.REVIEW_MAX_LIFETIME_PROMPTS, snapshot.promptCount)
    }

    @Test
    fun manualRateClicked_suppressesFutureAutoPrompts() {
        repeat(AppConstants.REVIEW_MIN_APP_LAUNCHES) { policy.recordAppLaunch() }
        advanceDays(AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL)
        policy.markManualRateClicked()

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )

        assertFalse(snapshot.isEligible)
        assertEquals(ReviewIneligibilityReason.MANUALLY_RATED, snapshot.reason)
        assertTrue(snapshot.manuallyRated)
    }

    @Test
    fun resetState_clearsCountersTimestampsAndManualFlag() {
        repeat(5) { policy.recordAppLaunch() }
        advanceDays(10)
        policy.recordPromptAttempt()
        policy.markManualRateClicked()

        policy.resetState()

        val snapshot = policy.evaluate(
            hasPlacedWidget = true,
            hasValidPriceData = true,
            isMockUiEnabled = false
        )

        assertEquals(0, snapshot.appLaunchCount)
        assertEquals(0, snapshot.promptCount)
        assertEquals(0L, snapshot.lastPromptTimestamp)
        assertFalse(snapshot.manuallyRated)
        assertEquals(0L, snapshot.daysSinceInstall)
        assertFalse(snapshot.isEligible)
    }
}
