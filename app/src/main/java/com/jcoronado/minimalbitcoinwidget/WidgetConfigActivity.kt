package com.jcoronado.minimalbitcoinwidget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.preference.PreferenceManager
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.Prefs
import com.jcoronado.minimalbitcoinwidget.classes.PriceData
import com.jcoronado.minimalbitcoinwidget.data.PriceRepository
import com.jcoronado.minimalbitcoinwidget.screens.CustomizeWidgetScreen
import com.jcoronado.minimalbitcoinwidget.ui.theme.AppTheme
import com.jcoronado.minimalbitcoinwidget.utils.TimeInterval
import com.jcoronado.minimalbitcoinwidget.viewmodels.AppTheme as AppThemePreference
import com.jcoronado.minimalbitcoinwidget.viewmodels.PriceViewModel
import com.jcoronado.minimalbitcoinwidget.viewmodels.SettingsViewModel
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PlacedWidgetInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android AppWidget configuration activity launched via launcher Reconfigure (API 28+)
 * or initial placement (API 30). Reuses [CustomizeWidgetScreen] locked to the target widget instance.
 */
class WidgetConfigActivity : ComponentActivity() {

    private data class ConfigPreviewData(
        val price: Double,
        val percentageChange: Double,
        val currency: String,
        val intervalLabelResId: Int,
        val sparklinePrices: List<Double>,
        val globalInterval: Int,
        val priceData: PriceData?
    )

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Default to CANCELED per the Android AppWidget configuration contract
        setResult(RESULT_CANCELED)

        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel()
            val themePreference by settingsViewModel.theme.collectAsStateWithLifecycle()
            val useDynamicColors by settingsViewModel.dynamicColors.collectAsStateWithLifecycle()

            val useDarkTheme = when (themePreference) {
                AppThemePreference.LIGHT -> false
                AppThemePreference.DARK -> true
                AppThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            var widgetInfo by remember { mutableStateOf<PlacedWidgetInfo?>(null) }
            var previewData by remember { mutableStateOf<ConfigPreviewData?>(null) }
            var isLoaded by remember { mutableStateOf(false) }
            var isSaving by remember { mutableStateOf(false) }

            LaunchedEffect(appWidgetId) {
                val (loadedInfo, loadedData) = withContext(Dispatchers.IO) {
                    val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
                    val info = PriceViewModel.getWidgetInstanceInfo(applicationContext, appWidgetId)
                    val data = loadPreviewData(prefs)
                    Pair(info, data)
                }

                if (loadedInfo == null) {
                    finish()
                    return@LaunchedEffect
                }

                widgetInfo = loadedInfo
                previewData = loadedData
                isLoaded = true
            }

            AppTheme(darkTheme = useDarkTheme, dynamicColors = useDynamicColors) {
                val info = widgetInfo
                val data = previewData
                if (!isLoaded || info == null || data == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator()
                    }
                } else {
                    CustomizeWidgetScreen(
                        widgetType = info.widgetType,
                        placedSize = info.placedSize,
                        currentFont = info.style.font,
                        currentPriceSize = info.style.priceSize,
                        currentColorStyle = info.style.colorStyle,
                        currentTheme = info.style.theme,
                        currentTransparentBackground = info.style.transparentBackground,
                        currentTransparentTextColor = info.style.transparentTextColor,
                        currentShape = info.style.shape,
                        currentTimeframe = info.style.timeframe,
                        globalInterval = data.globalInterval,
                        priceData = data.priceData,
                        price = data.price,
                        percentageChange = data.percentageChange,
                        currency = data.currency,
                        intervalLabelResId = data.intervalLabelResId,
                        sparklinePrices = data.sparklinePrices,
                        saveEnabled = !isSaving,
                        onSave = { selectedStyle ->
                            if (isSaving) return@CustomizeWidgetScreen
                            isSaving = true
                            lifecycleScope.launch {
                                withContext(Dispatchers.IO) {
                                    PriceViewModel.updateGlanceWidgetStyle(
                                        context = applicationContext,
                                        appWidgetId = appWidgetId,
                                        style = selectedStyle
                                    )
                                }
                                val resultValue = Intent().putExtra(
                                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                                    appWidgetId
                                )
                                setResult(RESULT_OK, resultValue)
                                finish()
                            }
                        },
                        onBack = {
                            setResult(RESULT_CANCELED)
                            finish()
                        }
                    )
                }
            }
        }
    }

    private fun loadPreviewData(prefs: android.content.SharedPreferences): ConfigPreviewData {
        val repository = PriceRepository(applicationContext)
        val selectedInterval = prefs.getInt(
            Prefs.SELECTED_CHANGE_PERCENTAGE,
            AppConstants.CHANGE_PERCENTAGE_DEFAULT
        )
        val interval = TimeInterval.fromValue(selectedInterval)

        if (repository.isMockUiEnabled()) {
            val mockData = repository.getMockPriceData()
            return ConfigPreviewData(
                price = mockData.currentPrice,
                percentageChange = mockData.getPercentageForInterval(selectedInterval),
                currency = repository.getMockCurrency(),
                intervalLabelResId = interval.labelResId,
                sparklinePrices = mockData.getSparklineForInterval(selectedInterval),
                globalInterval = selectedInterval,
                priceData = mockData
            )
        }

        val cachedData = repository.getCachedPriceData()
        val currency = repository.getSelectedCurrency()
        return if (cachedData != null) {
            ConfigPreviewData(
                price = cachedData.currentPrice,
                percentageChange = cachedData.getPercentageForInterval(selectedInterval),
                currency = currency,
                intervalLabelResId = interval.labelResId,
                sparklinePrices = cachedData.getSparklineForInterval(selectedInterval),
                globalInterval = selectedInterval,
                priceData = cachedData
            )
        } else {
            ConfigPreviewData(
                price = 0.0,
                percentageChange = 0.0,
                currency = currency,
                intervalLabelResId = interval.labelResId,
                sparklinePrices = emptyList(),
                globalInterval = selectedInterval,
                priceData = null
            )
        }
    }
}
