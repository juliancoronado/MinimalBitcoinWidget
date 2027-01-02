package com.jcoronado.minimalbitcoinwidget.workers

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.preference.PreferenceManager
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.jcoronado.minimalbitcoinwidget.AppDatabase
import com.jcoronado.minimalbitcoinwidget.DebugLog
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.Prefs
import com.jcoronado.minimalbitcoinwidget.data.PriceRepository
import com.jcoronado.minimalbitcoinwidget.data.Resource
import com.jcoronado.minimalbitcoinwidget.utils.FormatUtils
import com.jcoronado.minimalbitcoinwidget.viewmodels.PriceViewModel
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidget
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetState
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetStateDefinition
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartPriceWidget
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ShapePriceWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val LOG_TAG = "PriceUpdateWorker"

class PriceUpdateWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Log.d(LOG_TAG, "Worker started (doWork())")

        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.debugDao()

        dao.insert(DebugLog(message = "Fetching data"))

        val repository = PriceRepository(applicationContext)

        if (repository.isMockUiEnabled()) {
            dao.insert(DebugLog(message = "Mock UI enabled, bypassing fetch"))
            PriceViewModel.refreshWidgetsFromCacheSuspend(applicationContext)
            return@withContext Result.success()
        }

        if (repository.isCacheFresh(AppConstants.WORKER_CACHE_DURATION_MILLIS)) {
            dao.insert(DebugLog(message = "Skipping fetch (< 15 mins)"))
            Log.d(LOG_TAG, "Data is fresh, skipping fetch")
            PriceViewModel.refreshWidgetsFromCacheSuspend(applicationContext)
            return@withContext Result.success()
        }

        val currencyCode = repository.getSelectedCurrency()
        val resource = repository.fetchPrice(currencyCode, force = true)

        when (resource) {
            is Resource.Success -> {
                PriceViewModel.refreshWidgetsFromCacheSuspend(applicationContext)
                val priceString = FormatUtils.formatPrice(resource.data.currentPrice, currencyCode)
                dao.insert(DebugLog(message = "Data fetched ($priceString)"))
                Result.success()
            }
            is Resource.Error -> {
                val exception = resource.cause as? Exception ?: Exception(resource.message)
                dao.insert(DebugLog(message = "Failed - ${resource.message}"))
                Log.e(LOG_TAG, "Worker fetch error: ${resource.message}", exception)
                handleError(resource.getUserFacingMessage(applicationContext))
            }
            // Included for Kotlin sealed class branch exhaustiveness. fetchPrice() runs to completion on Dispatchers.IO and only returns Success or Error.
            is Resource.Loading -> Result.retry()
        }
    }

    private suspend fun handleError(userMessage: String): Result {
        PriceViewModel.migrateLegacyWidgetStyleIfNeeded(context)
        val manager = GlanceAppWidgetManager(context)
        val priceIds = manager.getGlanceIds(PriceWidget::class.java)
        val chartIds = manager.getGlanceIds(ChartPriceWidget::class.java)
        val shapeIds = manager.getGlanceIds(ShapePriceWidget::class.java)

        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val repository = PriceRepository(context)
        val globalInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
        val cachedPriceData = repository.getCachedPriceData()

        val allIds = priceIds + chartIds + shapeIds
        for (glanceId in allIds) {
            updateAppWidgetState(context, PriceWidgetStateDefinition, glanceId) { currentState ->
                val style = currentState.styleConfig()
                val effectiveInterval = style.timeframe.resolveInterval(globalInterval)
                val cachedSparkline = cachedPriceData?.getSparklineForInterval(effectiveInterval).orEmpty()
                var lastValid = when (currentState) {
                    is PriceWidgetState.Available -> currentState
                    is PriceWidgetState.Error -> currentState.lastValidState
                    is PriceWidgetState.Loading -> null
                }

                if (lastValid != null && lastValid.sparklinePrices.isEmpty() && cachedSparkline.isNotEmpty()) {
                    lastValid = lastValid.copy(sparklinePrices = cachedSparkline)
                }

                PriceWidgetState.Error(
                    message = userMessage,
                    lastValidState = lastValid,
                    fontKey = style.fontKey,
                    priceSizeKey = style.priceSizeKey,
                    colorStyleKey = style.colorStyleKey,
                    themeKey = style.themeKey,
                    transparentBackground = style.transparentBackground,
                    transparentTextColorKey = style.transparentTextColorKey,
                    shapeKey = style.shapeKey,
                    timeframeKey = style.timeframeKey
                )
            }
        }

        if (priceIds.isNotEmpty()) {
            PriceWidget().updateAll(context)
        }
        if (chartIds.isNotEmpty()) {
            ChartPriceWidget().updateAll(context)
        }
        if (shapeIds.isNotEmpty()) {
            ShapePriceWidget().updateAll(context)
        }

        return Result.retry()
    }

    companion object {
        private const val WORK_NAME = "PriceUpdateWork"

        fun enqueue(context: Context, intervalMinutes: Long? = null) {
            val minutesToUse = intervalMinutes ?: run {
                val prefs = PreferenceManager.getDefaultSharedPreferences(context)
                val intervalIndex = prefs.getInt(Prefs.REFRESH_INTERVAL, 1)
                when (intervalIndex) {
                    0 -> 60L
                    1 -> 240L
                    2 -> 480L
                    else -> 240L
                }
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<PriceUpdateWorker>(minutesToUse, TimeUnit.MINUTES)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                val glanceManager = GlanceAppWidgetManager(context)
                val glanceIds = glanceManager.getGlanceIds(PriceWidget::class.java)
                val chartIds = glanceManager.getGlanceIds(ChartPriceWidget::class.java)
                val shapeIds = glanceManager.getGlanceIds(ShapePriceWidget::class.java)

                val appWidgetManager = AppWidgetManager.getInstance(context)
                val legacyIds = appWidgetManager.getAppWidgetIds(ComponentName(context, PriceViewModel.LEGACY_WIDGET_WRAPPER_CLASS))

                if (glanceIds.isEmpty() && chartIds.isEmpty() && shapeIds.isEmpty() && legacyIds.isEmpty()) {
                    Log.d(LOG_TAG, "No widgets left. Cancelling work.")
                    WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
                }
            }
        }
    }
}
