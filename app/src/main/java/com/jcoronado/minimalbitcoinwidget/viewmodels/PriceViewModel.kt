package com.jcoronado.minimalbitcoinwidget.viewmodels

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.RemoteViews
import androidx.core.content.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.preference.PreferenceManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.Prefs
import com.jcoronado.minimalbitcoinwidget.classes.PriceData
import com.jcoronado.minimalbitcoinwidget.classes.PriceUiState
import com.jcoronado.minimalbitcoinwidget.classes.WidgetStyleConfig
import com.jcoronado.minimalbitcoinwidget.data.PriceRepository
import com.jcoronado.minimalbitcoinwidget.data.Resource
import com.jcoronado.minimalbitcoinwidget.screens.PreviewWidgetType
import com.jcoronado.minimalbitcoinwidget.utils.FormatUtils
import com.jcoronado.minimalbitcoinwidget.utils.TimeInterval
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PlacedWidgetInfo
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidget
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetReceiver
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetState
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PriceWidgetStateDefinition
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartPriceWidget
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ChartPriceWidgetReceiver
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ShapePriceWidget
import com.jcoronado.minimalbitcoinwidget.widgets.glance.ShapePriceWidgetReceiver
import com.jcoronado.minimalbitcoinwidget.widgets.glance.WidgetPreviewSizeUtils
import com.jcoronado.minimalbitcoinwidget.widgets.legacy.getCurrencyInfo
import com.jcoronado.minimalbitcoinwidget.widgets.legacy.setWidgetViews
import com.jcoronado.minimalbitcoinwidget.workers.PriceUpdateWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

import com.jcoronado.minimalbitcoinwidget.AppDatabase
import com.jcoronado.minimalbitcoinwidget.DebugDao
import com.jcoronado.minimalbitcoinwidget.DebugLog
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

private const val LOG_TAG = "PriceViewModel"

class PriceViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: PriceRepository = PriceRepository(application),
    private val debugDao: DebugDao = AppDatabase.getInstance(application).debugDao()
) : AndroidViewModel(application) {

    private fun logApp(message: String) {
        viewModelScope.launch(Dispatchers.IO) {
            debugDao.insert(DebugLog(message = message, type = DebugLog.TYPE_APP))
        }
    }

    private val _uiState = MutableStateFlow(PriceUiState(isLoading = true))

    // read-only state
    val uiState: StateFlow<PriceUiState> = _uiState.asStateFlow()
    private val prefs = PreferenceManager.getDefaultSharedPreferences(application)

    init {
        // First check if the app version updated to invalidate any outdated cache.
        repository.checkAndInvalidateCache()
        
        // Load settings and cached price synchronously to ensure the selected currency
        // is fully populated in _uiState before starting any network calls.
        loadInitialData()

        // Trigger a fresh price fetch using the newly loaded currency preference.
        fetchPrice(fromInit = true)
    }

    /** Load initial data from Repository/SharedPreferences. */
    private fun loadInitialData() {
        val showSparkline = prefs.getBoolean(Prefs.SHOW_SPARKLINE, true)

        if (repository.isMockUiEnabled()) {
            val mockData = repository.getMockPriceData()
            val mockCurrency = repository.getMockCurrency()
            val selectedInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
            val interval = TimeInterval.fromValue(selectedInterval)

            _uiState.update { current ->
                PriceUiState(
                    price = mockData.currentPrice,
                    percentageChange = mockData.getPercentageForInterval(selectedInterval),
                    isLoading = current.isLoading,
                    selectedCurrency = mockCurrency,
                    changeIntervalLabelResId = interval.labelResId,
                    lastUpdated = 0L,
                    sparklinePrices = mockData.getSparklineForInterval(selectedInterval),
                    showSparkline = showSparkline,
                    isMockUi = true
                )
            }
            return
        }

        val cachedCurrency = repository.getSelectedCurrency()
        val cachedData = repository.getCachedPriceData()
        if (cachedData != null) {
            try {
                val lastUpdated = repository.getLastApiCallTimestamp()
                val selectedInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
                val percentage = cachedData.getPercentageForInterval(selectedInterval)

                val interval = TimeInterval.fromValue(selectedInterval)

                // update state immediately
                _uiState.update { current ->
                    current.copy(
                        price = cachedData.currentPrice,
                        percentageChange = percentage,
                        changeIntervalLabelResId = interval.labelResId,
                        selectedCurrency = cachedCurrency,
                        lastUpdated = lastUpdated,
                        errorMessage = if (lastUpdated > current.lastUpdated) null else current.errorMessage,
                        sparklinePrices = cachedData.getSparklineForInterval(selectedInterval),
                        showSparkline = showSparkline,
                        isMockUi = false
                    )
                }
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Failed to parse initial cache $e")
                _uiState.update { it.copy(selectedCurrency = cachedCurrency, showSparkline = showSparkline, isMockUi = false) }
            }
        } else {
            _uiState.update { it.copy(selectedCurrency = cachedCurrency, showSparkline = showSparkline, isMockUi = false) }
        }
    }

    /**
     * Syncs the in-memory UI state with the latest cached price data without
     * making network requests or redundantly redrawing home screen widgets.
     */
    fun syncFromCache() {
        loadInitialData()
    }

    fun refreshFromCache() {
        loadInitialData()
        redrawWidgets()
    }

    /**
     * Requests the system to pin the modern Glance widget to the home screen.
     */
    fun requestPinWidget() {
        viewModelScope.launch {
            Log.d(LOG_TAG, "Requesting to pin Glance widget")
            var currentState = uiState.value

            // update currentState to use default values (if needed)
            // so the widget previews look complete
            currentState = PriceUiState(
                isLoading = false,
                changeIntervalLabelResId = currentState.changeIntervalLabelResId,
                percentageChange = if (currentState.percentageChange == 0.0) AppConstants.PREVIEW_PLACEHOLDER_PERCENT_CHANGE else currentState.percentageChange,
                price = if (currentState.price == 0.0) AppConstants.PREVIEW_PLACEHOLDER_PRICE else currentState.price,
                errorMessage = null,
                selectedCurrency = currentState.selectedCurrency
            )

            try {
                GlanceAppWidgetManager(getApplication()).requestPinGlanceAppWidget(
                    receiver = PriceWidgetReceiver::class.java,
                    preview = PriceWidget(),
                    previewState = PriceWidgetState.Available(
                        price = currentState.price,
                        changePercentage = currentState.percentageChange,
                        intervalLabelResId = currentState.changeIntervalLabelResId,
                        currency = currentState.selectedCurrency
                    )
                )
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Failed to request pin widget: $e")
            }
        }
    }

    /**
     * Requests the system to pin the Minimal Glance widget to the home screen.
     */
    fun requestPinMinimalWidget() {
        requestPinWidget()
    }

    /**
     * Requests the system to pin the Chart Glance widget to the home screen.
     */
    fun requestPinChartWidget() {
        viewModelScope.launch {
            Log.d(LOG_TAG, "Requesting to pin Chart Glance widget")
            var currentState = uiState.value

            currentState = PriceUiState(
                isLoading = false,
                changeIntervalLabelResId = currentState.changeIntervalLabelResId,
                percentageChange = if (currentState.percentageChange == 0.0) AppConstants.PREVIEW_PLACEHOLDER_PERCENT_CHANGE else currentState.percentageChange,
                price = if (currentState.price == 0.0) AppConstants.PREVIEW_PLACEHOLDER_PRICE else currentState.price,
                errorMessage = null,
                selectedCurrency = currentState.selectedCurrency,
                sparklinePrices = if (currentState.sparklinePrices.isNotEmpty()) currentState.sparklinePrices else com.jcoronado.minimalbitcoinwidget.ui.components.PLACEHOLDER_SPARKLINE_PRICES
            )

            try {
                GlanceAppWidgetManager(getApplication()).requestPinGlanceAppWidget(
                    receiver = ChartPriceWidgetReceiver::class.java,
                    preview = ChartPriceWidget(),
                    previewSize = ChartPriceWidget.MEDIUM,
                    previewState = PriceWidgetState.Available(
                        price = currentState.price,
                        changePercentage = currentState.percentageChange,
                        intervalLabelResId = currentState.changeIntervalLabelResId,
                        currency = currentState.selectedCurrency,
                        sparklinePrices = currentState.sparklinePrices
                    )
                )
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Failed to request pin chart widget: $e")
            }
        }
    }

    /**
     * Requests the system to pin the Material 3 Expressive Shape Glance widget to the home screen.
     */
    fun requestPinShapeWidget() {
        viewModelScope.launch {
            Log.d(LOG_TAG, "Requesting to pin Shape Glance widget")
            var currentState = uiState.value

            currentState = PriceUiState(
                isLoading = false,
                changeIntervalLabelResId = currentState.changeIntervalLabelResId,
                percentageChange = if (currentState.percentageChange == 0.0) AppConstants.PREVIEW_PLACEHOLDER_PERCENT_CHANGE else currentState.percentageChange,
                price = if (currentState.price == 0.0) AppConstants.PREVIEW_PLACEHOLDER_PRICE else currentState.price,
                errorMessage = null,
                selectedCurrency = currentState.selectedCurrency
            )

            try {
                GlanceAppWidgetManager(getApplication()).requestPinGlanceAppWidget(
                    receiver = ShapePriceWidgetReceiver::class.java,
                    preview = ShapePriceWidget(),
                    previewSize = ShapePriceWidget.STANDARD,
                    previewState = PriceWidgetState.Available(
                        price = currentState.price,
                        changePercentage = currentState.percentageChange,
                        intervalLabelResId = currentState.changeIntervalLabelResId,
                        currency = currentState.selectedCurrency
                    )
                )
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Failed to request pin shape widget: $e")
            }
        }
    }

    /** Update the selected currency and persist it via Repository. */
    fun updateCurrency(newCurrency: String) {
        if (_uiState.value.selectedCurrency == newCurrency) return

        Log.i(LOG_TAG, "Updating currency to: $newCurrency")
        logApp("Currency changed to $newCurrency")

        _uiState.update { it.copy(selectedCurrency = newCurrency) }
        repository.updateSelectedCurrency(newCurrency)
        fetchPrice(force = true)
    }

    /** Fetch data via Repository. */
    fun fetchPrice(force: Boolean = false, fromInit: Boolean = false, isManual: Boolean = false) {
        if (isManual) {
            logApp("Manual refresh requested")
        } else if (fromInit) {
            logApp("Initial fetch requested")
        }

        if (repository.isMockUiEnabled()) {
            logApp("Mock UI enabled, bypassing fetch")
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                delay(750.milliseconds)
                loadInitialData()
                _uiState.update { it.copy(isLoading = false) }
                redrawWidgets()
            }
            return
        }

        if (!fromInit && _uiState.value.isLoading) {
            Log.d(LOG_TAG, "Already loading, skipping this fetch")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val fetchStart = TimeSource.Monotonic.markNow()
            val isCacheHit = !force && repository.isCacheFresh() && repository.getCachedPriceData() != null
            val currency = _uiState.value.selectedCurrency
            val resource = repository.fetchPrice(currency, force = force)

            val remainingDelay = 750.milliseconds - fetchStart.elapsedNow()
            if (remainingDelay.isPositive()) {
                delay(remainingDelay)
            }

            when (resource) {
                is Resource.Success -> {
                    val priceData = resource.data
                    val formattedPrice = FormatUtils.formatPrice(priceData.currentPrice, currency)
                    if (isCacheHit) {
                        logApp("Loaded from cache ($formattedPrice)")
                    } else {
                        logApp("Data fetched ($formattedPrice)")
                    }
                    val selectedInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
                    val percentage = priceData.getPercentageForInterval(selectedInterval)
                    val interval = TimeInterval.fromValue(selectedInterval)
                    val lastUpdated = repository.getLastApiCallTimestamp()

                    _uiState.update {
                        it.copy(
                            price = priceData.currentPrice,
                            percentageChange = percentage,
                            changeIntervalLabelResId = interval.labelResId,
                            isLoading = false,
                            errorMessage = null,
                            lastUpdated = lastUpdated,
                            sparklinePrices = priceData.getSparklineForInterval(selectedInterval)
                        )
                    }
                    redrawWidgets()
                }
                is Resource.Error -> {
                    logApp("Failed - ${resource.message}")
                    Log.e(LOG_TAG, "Network call failed: ${resource.message}")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = resource.getUserFacingMessage(getApplication())
                        )
                    }
                }
                is Resource.Loading -> {
                    _uiState.update { it.copy(isLoading = true) }
                }
            }
        }
    }

    /**
     * Triggers a manual update for all placed instances of both legacy and Glance widgets.
     */
    fun redrawWidgets() {
        refreshWidgetsFromCache(getApplication())
        updateWidgetPreview(getApplication())
    }

    companion object {
        const val LEGACY_WIDGET_WRAPPER_CLASS = "com.jcoronado.minimalbitcoinwidget.PriceWidget"
        private val migrationMutex = Mutex()
        private val styleUpdateMutex = Mutex()

        /**
         * One-time migration for users upgrading from v3.6/v3.7 who saved global widget styling
         * in SharedPreferences. Copies any legacy styling onto currently placed Glance widgets
         * once, then clears those legacy keys so all newly placed widgets start at [WidgetStyleConfig.APP_DEFAULT].
         */
        suspend fun migrateLegacyWidgetStyleIfNeeded(context: Context) {
            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            if (prefs.getBoolean(Prefs.MIGRATED_PER_WIDGET_STYLE_V1, false)) return

            migrationMutex.withLock {
                if (prefs.getBoolean(Prefs.MIGRATED_PER_WIDGET_STYLE_V1, false)) return

                val hasLegacyPrefs = prefs.contains(Prefs.SELECTED_WIDGET_FONT) ||
                    prefs.contains(Prefs.WIDGET_PRICE_SIZE) ||
                    prefs.contains(Prefs.WIDGET_COLOR_STYLE) ||
                    prefs.contains(Prefs.WIDGET_THEME) ||
                    prefs.contains(Prefs.WIDGET_TRANSPARENT_TEXT_COLOR)

                if (hasLegacyPrefs) {
                    val legacyStyle = WidgetStyleConfig.fromSharedPreferences(prefs)
                    if (legacyStyle != WidgetStyleConfig.APP_DEFAULT) {
                        val manager = GlanceAppWidgetManager(context)
                        val allIds = manager.getGlanceIds(PriceWidget::class.java) +
                            manager.getGlanceIds(ChartPriceWidget::class.java)
                        for (glanceId in allIds) {
                            updateAppWidgetState(context, PriceWidgetStateDefinition, glanceId) { currentState ->
                                if (currentState.styleConfig() == WidgetStyleConfig.APP_DEFAULT) {
                                    currentState.withStyle(legacyStyle)
                                } else {
                                    currentState
                                }
                            }
                        }
                    }
                }

                prefs.edit(commit = true) {
                    remove(Prefs.SELECTED_WIDGET_FONT)
                    remove(Prefs.WIDGET_PRICE_SIZE)
                    remove(Prefs.WIDGET_COLOR_STYLE)
                    remove(Prefs.WIDGET_THEME)
                    remove(Prefs.WIDGET_TRANSPARENT_TEXT_COLOR)
                    putBoolean(Prefs.MIGRATED_PER_WIDGET_STYLE_V1, true)
                }
            }
        }

        /**
         * Re-reads the cached price data and updates all widget instances (Glance and Legacy),
         * preserving each Glance widget's own per-instance styling.
         */
        suspend fun refreshWidgetsFromCacheSuspend(context: Context) {
            migrateLegacyWidgetStyleIfNeeded(context)

            val repository = PriceRepository(context)
            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            val selectedInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
            val interval = TimeInterval.fromValue(selectedInterval)

            if (repository.isMockUiEnabled()) {
                val mockData = repository.getMockPriceData()
                val mockCurrency = repository.getMockCurrency()

                updateGlanceWidgetsPriceData(
                    context = context,
                    price = mockData.currentPrice,
                    changePercentage = mockData.getPercentageForInterval(selectedInterval),
                    intervalLabelResId = interval.labelResId,
                    currency = mockCurrency,
                    sparklinePrices = mockData.getSparklineForInterval(selectedInterval)
                )
                updateLegacyWidgets(context, mockData, mockCurrency)
                return
            }

            val priceData = repository.getCachedPriceData() ?: return
            val currencyCode = repository.getSelectedCurrency()

            updateGlanceWidgetsPriceData(
                context = context,
                price = priceData.currentPrice,
                changePercentage = priceData.getPercentageForInterval(selectedInterval),
                intervalLabelResId = interval.labelResId,
                currency = currencyCode,
                sparklinePrices = priceData.getSparklineForInterval(selectedInterval)
            )
            updateLegacyWidgets(context, priceData)
        }

        /**
         * Fire-and-forget version of refreshWidgetsFromCache for standard UI callers.
         */
        fun refreshWidgetsFromCache(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                refreshWidgetsFromCacheSuspend(context)
            }
        }

        private var lastPreviewUpdateTime = 0L
        private const val PREVIEW_UPDATE_COOLDOWN_MS = 60 * 60 * 1000L // 1 hour cooldown to respect Android's ~2 calls/hour rate limit

        /**
         * Generates and publishes the Glance widget preview for the system widget picker
         * on Android 15+ (API 35+).
         * Strictly updates only when valid price data is present and throttled to 1 hour,
         * ensuring the OS rate limit (~2 calls/hour) is never exceeded.
         */
        fun updateWidgetPreview(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                val repository = PriceRepository(context)
                val hasValidData = repository.getCachedPriceData() != null || repository.isMockUiEnabled()
                if (!hasValidData) {
                    Log.d(LOG_TAG, "Skipping widget preview update (no valid data available yet)")
                    return
                }

                val now = System.currentTimeMillis()
                if ((now - lastPreviewUpdateTime) < PREVIEW_UPDATE_COOLDOWN_MS) {
                    val remainingSeconds = (PREVIEW_UPDATE_COOLDOWN_MS - (now - lastPreviewUpdateTime)) / 1000
                    Log.d(LOG_TAG, "Skipping widget preview update (throttled, cooldown active: ${remainingSeconds}s remaining)")
                    return
                }

                lastPreviewUpdateTime = now
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val manager = GlanceAppWidgetManager(context)
                        val pResult = manager.setWidgetPreviews(PriceWidgetReceiver::class)
                        val tResult = manager.setWidgetPreviews(ChartPriceWidgetReceiver::class)
                        val sResult = manager.setWidgetPreviews(ShapePriceWidgetReceiver::class)
                        Log.d(LOG_TAG, "setWidgetPreviews PriceWidget: $pResult, Chart: $tResult, Shape: $sResult")
                    } catch (e: Exception) {
                        Log.w(LOG_TAG, "Failed to update widget preview: $e")
                    }
                }
            }
        }

        /**
         * Updates price data across all Glance widget instances while preserving each widget's
         * individual styling.
         */
        suspend fun updateGlanceWidgetsPriceData(
            context: Context,
            price: Double,
            changePercentage: Double,
            intervalLabelResId: Int,
            currency: String,
            sparklinePrices: List<Double>
        ) {
            val manager = GlanceAppWidgetManager(context)

            val priceGlanceIds = manager.getGlanceIds(PriceWidget::class.java)
            priceGlanceIds.forEach { glanceId ->
                updateAppWidgetState(context, PriceWidgetStateDefinition, glanceId) { currentState ->
                    val style = currentState.styleConfig()
                    PriceWidgetState.Available(
                        price = price,
                        changePercentage = changePercentage,
                        intervalLabelResId = intervalLabelResId,
                        currency = currency,
                        fontKey = style.fontKey,
                        priceSizeKey = style.priceSizeKey,
                        colorStyleKey = style.colorStyleKey,
                        themeKey = style.themeKey,
                        transparentBackground = style.transparentBackground,
                        transparentTextColorKey = style.transparentTextColorKey,
                        sparklinePrices = sparklinePrices,
                        shapeKey = style.shapeKey
                    )
                }
            }
            PriceWidget().updateAll(context)

            val chartGlanceIds = manager.getGlanceIds(ChartPriceWidget::class.java)
            chartGlanceIds.forEach { glanceId ->
                updateAppWidgetState(context, PriceWidgetStateDefinition, glanceId) { currentState ->
                    val style = currentState.styleConfig()
                    PriceWidgetState.Available(
                        price = price,
                        changePercentage = changePercentage,
                        intervalLabelResId = intervalLabelResId,
                        currency = currency,
                        fontKey = style.fontKey,
                        priceSizeKey = style.priceSizeKey,
                        colorStyleKey = style.colorStyleKey,
                        themeKey = style.themeKey,
                        transparentBackground = style.transparentBackground,
                        transparentTextColorKey = style.transparentTextColorKey,
                        sparklinePrices = sparklinePrices,
                        shapeKey = style.shapeKey
                    )
                }
            }
            ChartPriceWidget().updateAll(context)

            val shapeGlanceIds = manager.getGlanceIds(ShapePriceWidget::class.java)
            shapeGlanceIds.forEach { glanceId ->
                updateAppWidgetState(context, PriceWidgetStateDefinition, glanceId) { currentState ->
                    val style = currentState.styleConfig()
                    PriceWidgetState.Available(
                        price = price,
                        changePercentage = changePercentage,
                        intervalLabelResId = intervalLabelResId,
                        currency = currency,
                        fontKey = style.fontKey,
                        priceSizeKey = style.priceSizeKey,
                        colorStyleKey = style.colorStyleKey,
                        themeKey = style.themeKey,
                        transparentBackground = style.transparentBackground,
                        transparentTextColorKey = style.transparentTextColorKey,
                        sparklinePrices = sparklinePrices,
                        shapeKey = style.shapeKey
                    )
                }
            }
            ShapePriceWidget().updateAll(context)
        }

        /**
         * Synchronously checks whether at least one Glance widget ([PriceWidget] or [ChartPriceWidget])
         * is currently placed on the home screen without touching DataStore.
         */
        fun hasPlacedGlanceWidgets(context: Context): Boolean {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val priceIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, PriceWidgetReceiver::class.java)
            )
            if (priceIds.isNotEmpty()) return true
            val chartIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, ChartPriceWidgetReceiver::class.java)
            )
            if (chartIds.isNotEmpty()) return true
            val shapeIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, ShapePriceWidgetReceiver::class.java)
            )
            return shapeIds.isNotEmpty()
        }

        /**
         * Synchronously checks whether at least one home screen widget (Glance or Legacy)
         * is currently placed.
         */
        fun hasAnyPlacedWidget(context: Context): Boolean {
            if (hasPlacedGlanceWidgets(context)) return true
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val legacyIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, LEGACY_WIDGET_WRAPPER_CLASS)
            )
            return legacyIds.isNotEmpty()
        }

        /**
         * Resolves whether an [appWidgetId] belongs to [PriceWidget] or [ChartPriceWidget].
         */
        fun resolveWidgetType(context: Context, appWidgetId: Int): PreviewWidgetType? {
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
            val providerClassName = AppWidgetManager.getInstance(context)
                .getAppWidgetInfo(appWidgetId)
                ?.provider
                ?.className ?: return null

            return when (providerClassName) {
                ChartPriceWidgetReceiver::class.java.name -> PreviewWidgetType.CHART
                PriceWidgetReceiver::class.java.name -> PreviewWidgetType.PRICE
                ShapePriceWidgetReceiver::class.java.name -> PreviewWidgetType.SHAPE
                else -> null
            }
        }

        /**
         * Reads the current snapshot (type, style, and placed size) for a single placed Glance widget instance.
         */
        suspend fun getWidgetInstanceInfo(context: Context, appWidgetId: Int): PlacedWidgetInfo? {
            migrateLegacyWidgetStyleIfNeeded(context)
            val widgetType = resolveWidgetType(context, appWidgetId) ?: return null
            val manager = GlanceAppWidgetManager(context)
            val glanceId = try {
                manager.getGlanceIdBy(appWidgetId)
            } catch (e: Exception) {
                Log.w(LOG_TAG, "Unable to resolve GlanceId for appWidgetId=$appWidgetId", e)
                return null
            }

            val state = try {
                getAppWidgetState(context, PriceWidgetStateDefinition, glanceId)
            } catch (e: Exception) {
                Log.w(LOG_TAG, "Unable to read widget state for appWidgetId=$appWidgetId", e)
                PriceWidgetState.Loading()
            }

            val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
            val placedSize = WidgetPreviewSizeUtils.extractPlacedSize(options)

            return PlacedWidgetInfo(
                appWidgetId = appWidgetId,
                widgetType = widgetType,
                style = state.styleConfig(),
                placedSize = placedSize
            )
        }

        /**
         * Lists all currently placed Glance widgets (both PriceWidget and ChartPriceWidget),
         * ordered stably by appWidgetId.
         */
        suspend fun getPlacedGlanceWidgets(context: Context): List<PlacedWidgetInfo> {
            migrateLegacyWidgetStyleIfNeeded(context)
            val manager = GlanceAppWidgetManager(context)
            val appWidgetManager = AppWidgetManager.getInstance(context)

            val results = mutableListOf<PlacedWidgetInfo>()

            val priceIds = manager.getGlanceIds(PriceWidget::class.java)
            for (glanceId in priceIds) {
                try {
                    val appWidgetId = manager.getAppWidgetId(glanceId)
                    val state = getAppWidgetState(context, PriceWidgetStateDefinition, glanceId)
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    results += PlacedWidgetInfo(
                        appWidgetId = appWidgetId,
                        widgetType = PreviewWidgetType.PRICE,
                        style = state.styleConfig(),
                        placedSize = WidgetPreviewSizeUtils.extractPlacedSize(options)
                    )
                } catch (e: Exception) {
                    Log.w(LOG_TAG, "Skipping unreadable PriceWidget glanceId=$glanceId", e)
                }
            }

            val chartIds = manager.getGlanceIds(ChartPriceWidget::class.java)
            for (glanceId in chartIds) {
                try {
                    val appWidgetId = manager.getAppWidgetId(glanceId)
                    val state = getAppWidgetState(context, PriceWidgetStateDefinition, glanceId)
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    results += PlacedWidgetInfo(
                        appWidgetId = appWidgetId,
                        widgetType = PreviewWidgetType.CHART,
                        style = state.styleConfig(),
                        placedSize = WidgetPreviewSizeUtils.extractPlacedSize(options)
                    )
                } catch (e: Exception) {
                    Log.w(LOG_TAG, "Skipping unreadable ChartPriceWidget glanceId=$glanceId", e)
                }
            }

            val shapeIds = manager.getGlanceIds(ShapePriceWidget::class.java)
            for (glanceId in shapeIds) {
                try {
                    val appWidgetId = manager.getAppWidgetId(glanceId)
                    val state = getAppWidgetState(context, PriceWidgetStateDefinition, glanceId)
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    results += PlacedWidgetInfo(
                        appWidgetId = appWidgetId,
                        widgetType = PreviewWidgetType.SHAPE,
                        style = state.styleConfig(),
                        placedSize = WidgetPreviewSizeUtils.extractPlacedSize(options)
                    )
                } catch (e: Exception) {
                    Log.w(LOG_TAG, "Skipping unreadable ShapePriceWidget glanceId=$glanceId", e)
                }
            }

            return results.sortedBy { it.appWidgetId }
        }

        /**
         * Persists styling for a single Glance widget instance and repaints only that widget.
         *
         * Composes and pushes [RemoteViews] in-process before returning so configuration
         * activities ([com.jcoronado.minimalbitcoinwidget.WidgetConfigActivity]) publish the
         * updated widget prior to `setResult(RESULT_OK)` + `finish()`, avoiding dropped updates
         * when OEM launchers/freezers (e.g. Samsung One UI) throttle background WorkManager jobs
         * immediately on activity exit.
         */
        suspend fun updateGlanceWidgetStyle(
            context: Context,
            appWidgetId: Int,
            style: WidgetStyleConfig
        ): Boolean = styleUpdateMutex.withLock {
            val widgetType = resolveWidgetType(context, appWidgetId) ?: return@withLock false
            val manager = GlanceAppWidgetManager(context)
            val glanceId = try {
                manager.getGlanceIdBy(appWidgetId)
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Unable to resolve GlanceId for appWidgetId=$appWidgetId", e)
                return@withLock false
            }

            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            val repository = PriceRepository(context)
            val selectedInterval = prefs.getInt(Prefs.SELECTED_CHANGE_PERCENTAGE, AppConstants.CHANGE_PERCENTAGE_DEFAULT)
            val interval = TimeInterval.fromValue(selectedInterval)

            var needsPriceFetch = false

            val updatedState = updateAppWidgetState(context, PriceWidgetStateDefinition, glanceId) { currentState ->
                when (currentState) {
                    is PriceWidgetState.Loading -> {
                        when {
                            repository.isMockUiEnabled() -> {
                                val mockData = repository.getMockPriceData()
                                PriceWidgetState.Available(
                                    price = mockData.currentPrice,
                                    changePercentage = mockData.getPercentageForInterval(selectedInterval),
                                    intervalLabelResId = interval.labelResId,
                                    currency = repository.getMockCurrency(),
                                    fontKey = style.fontKey,
                                    priceSizeKey = style.priceSizeKey,
                                    colorStyleKey = style.colorStyleKey,
                                    themeKey = style.themeKey,
                                    transparentBackground = style.transparentBackground,
                                    transparentTextColorKey = style.transparentTextColorKey,
                                    sparklinePrices = mockData.getSparklineForInterval(selectedInterval),
                                    shapeKey = style.shapeKey
                                )
                            }
                            else -> {
                                val cachedData = repository.getCachedPriceData()
                                if (cachedData != null) {
                                    PriceWidgetState.Available(
                                        price = cachedData.currentPrice,
                                        changePercentage = cachedData.getPercentageForInterval(selectedInterval),
                                        intervalLabelResId = interval.labelResId,
                                        currency = repository.getSelectedCurrency(),
                                        fontKey = style.fontKey,
                                        priceSizeKey = style.priceSizeKey,
                                        colorStyleKey = style.colorStyleKey,
                                        themeKey = style.themeKey,
                                        transparentBackground = style.transparentBackground,
                                        transparentTextColorKey = style.transparentTextColorKey,
                                        sparklinePrices = cachedData.getSparklineForInterval(selectedInterval),
                                        shapeKey = style.shapeKey
                                    )
                                } else {
                                    needsPriceFetch = true
                                    currentState.withStyle(style)
                                }
                            }
                        }
                    }
                    is PriceWidgetState.Available,
                    is PriceWidgetState.Error -> currentState.withStyle(style)
                }
            }

            val widget = when (widgetType) {
                PreviewWidgetType.PRICE -> PriceWidget()
                PreviewWidgetType.CHART -> ChartPriceWidget()
                PreviewWidgetType.SHAPE -> ShapePriceWidget()
            }

            // Compose and push RemoteViews synchronously before returning so WidgetConfigActivity
            // satisfies the APPWIDGET_CONFIGURE contract prior to finish(). Without this, OEMs
            // like Samsung One UI can throttle Glance's background SessionWorker as soon as the
            // activity closes (dropping the update), and Pixel briefly flashes the old style.
            // Tradeoff: updating the widget immediately before finish() can occasionally cause
            // Pixel Launcher to fall back from its widget-morph return animation to a plain close
            // transition, which is acceptable for reliable updates across launchers.
            try {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val remoteViews = withContext(Dispatchers.Main) {
                    widget.compose(
                        context = context,
                        id = glanceId,
                        options = options,
                        state = updatedState
                    )
                }
                appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    LOG_TAG,
                    "In-process Glance compose failed for appWidgetId=$appWidgetId; falling back to session update",
                    e
                )
            }

            // Still notify Glance's SessionWorker so any active session (within its 45s idle
            // window) refreshes its in-memory state instead of reverting on a subsequent resize.
            // This means a manual Save can trigger two identical updateAppWidget() calls, which
            // is harmless and keeps us on 100% public Glance APIs.
            widget.update(context, glanceId)

            if (needsPriceFetch) {
                PriceUpdateWorker.enqueue(context)
                WorkManager.getInstance(context)
                    .enqueue(OneTimeWorkRequestBuilder<PriceUpdateWorker>().build())
            }

            return@withLock true
        }

        /**
         * Updates all legacy widgets with the given price data.
         */
        fun updateLegacyWidgets(context: Context, priceData: PriceData, currencyOverride: String? = null) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, LEGACY_WIDGET_WRAPPER_CLASS)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)

            if (appWidgetIds.isEmpty()) return

            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            val currencyCode = currencyOverride ?: (prefs.getString(Prefs.SELECTED_CURRENCY, AppConstants.CURRENCY_DEFAULT)
                    ?: AppConstants.CURRENCY_DEFAULT)
            val currencyInfo = getCurrencyInfo(currencyCode)

            val views = RemoteViews(context.packageName, R.layout.legacy_price_widget)
            setWidgetViews(context, views, priceData, currencyInfo, loading = false)

            appWidgetIds.forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}

