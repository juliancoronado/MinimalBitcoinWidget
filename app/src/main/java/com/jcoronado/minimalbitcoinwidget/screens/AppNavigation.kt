package com.jcoronado.minimalbitcoinwidget.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.net.toUri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.classes.NavItem
import com.jcoronado.minimalbitcoinwidget.classes.Screen
import com.jcoronado.minimalbitcoinwidget.utils.InAppReviewManager
import com.jcoronado.minimalbitcoinwidget.viewmodels.PriceViewModel
import com.jcoronado.minimalbitcoinwidget.viewmodels.SettingsViewModel
import com.jcoronado.minimalbitcoinwidget.widgets.glance.PlacedWidgetInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class
)
@Composable
fun AppNavigation() {
    val view = LocalView.current
    val localContext = LocalContext.current
    val appContext = localContext.applicationContext
    val activity = remember(localContext) { localContext.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    val systemBarsInsets = WindowInsets.systemBars.asPaddingValues()
    val cutoutInsets = WindowInsets.displayCutout.asPaddingValues()

    val motionScheme = MaterialTheme.motionScheme
    val backStack = rememberNavBackStack(Screen.Dashboard)
    val priceViewModel: PriceViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()
    val uiState by priceViewModel.uiState.collectAsStateWithLifecycle()
    val developerModeEnabled by settingsViewModel.developerModeEnabled.collectAsStateWithLifecycle()

    var hasPlacedGlanceWidgets by remember {
        mutableStateOf(PriceViewModel.hasPlacedGlanceWidgets(appContext))
    }
    var cachedPlacedWidgets by remember { mutableStateOf<List<PlacedWidgetInfo>>(emptyList()) }
    var placedWidgetsRefreshTrigger by remember { mutableIntStateOf(0) }
    var isAddWidgetSheetOpen by remember { mutableStateOf(false) }

    LifecycleResumeEffect(priceViewModel) {
        priceViewModel.syncFromCache()
        hasPlacedGlanceWidgets = PriceViewModel.hasPlacedGlanceWidgets(appContext)
        placedWidgetsRefreshTrigger++
        onPauseOrDispose { }
    }

    LaunchedEffect(backStack.size) {
        hasPlacedGlanceWidgets = PriceViewModel.hasPlacedGlanceWidgets(appContext)
    }

    val currentRoute by remember(backStack.size) {
        derivedStateOf { backStack.lastOrNull() }
    }

    val hasValidPriceData = !uiState.isLoading && uiState.errorMessage == null && uiState.price > 0.0

    LaunchedEffect(
        currentRoute,
        hasValidPriceData,
        uiState.isMockUi,
        isAddWidgetSheetOpen,
        placedWidgetsRefreshTrigger
    ) {
        if (
            currentRoute == Screen.Dashboard &&
            hasValidPriceData &&
            !uiState.isMockUi &&
            !isAddWidgetSheetOpen
        ) {
            delay(AppConstants.REVIEW_DASHBOARD_SETTLE_DELAY_MS)
            activity?.let { hostActivity ->
                InAppReviewManager.maybeRequestReview(
                    activity = hostActivity,
                    hasValidPriceData = true,
                    trigger = "dashboard"
                )
            }
        }
    }

    val predictiveBackState = rememberPredictiveBackNavigationState(backStack)
    val drillDownTransitionMetadata = rememberDrillDownTransitionMetadata(predictiveBackState)

    val showNavBar by remember(currentRoute) {
        derivedStateOf {
            val isTopLevel = currentRoute == Screen.Dashboard ||
                currentRoute == Screen.Settings ||
                currentRoute == Screen.DeveloperOptions
            isTopLevel && !predictiveBackState.isFrontCardDissolving
        }
    }

    var navBarSelectedItem by remember { mutableStateOf(currentRoute) }

    LaunchedEffect(currentRoute) {
        if (showNavBar) {
            navBarSelectedItem = currentRoute
        }
    }

    val navigationScreenList = remember(developerModeEnabled) {
        listOfNotNull(
            NavItem(
                route = Screen.Dashboard,
                icon = R.drawable.rounded_dashboard_24,
                label = R.string.dashboard
            ), NavItem(
                route = Screen.Settings,
                icon = R.drawable.rounded_settings_24,
                label = R.string.settings
            ), if (developerModeEnabled) NavItem(
                route = Screen.DeveloperOptions,
                icon = R.drawable.rounded_code_24,
                label = R.string.developer_title
            ) else null
        )
    }

    val layoutDirection = LocalLayoutDirection.current
    val tabFadeSpec = motionScheme.defaultEffectsSpec<Float>()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                onBack = predictiveBackState::onBack,
                transitionSpec = {
                    topLevelTabTransition(tabFadeSpec, layoutDirection)
                },
                popTransitionSpec = {
                    topLevelTabTransition(tabFadeSpec, layoutDirection)
                },
                predictivePopTransitionSpec = {
                    topLevelTabTransition(tabFadeSpec, layoutDirection)
                },
                entryProvider = predictiveBackState.wrapEntryProvider(entryProvider {
                    entry<Screen.Dashboard> {
                        MainScreen(
                            uiState = uiState,
                            hasPlacedGlanceWidgets = hasPlacedGlanceWidgets,
                            onRefresh = { priceViewModel.fetchPrice(isManual = true) },
                            onCustomizeWidgetClick = {
                                coroutineScope.launch {
                                    val placedWidgets = withContext(Dispatchers.IO) {
                                        PriceViewModel.getPlacedGlanceWidgets(appContext)
                                    }
                                    cachedPlacedWidgets = placedWidgets
                                    hasPlacedGlanceWidgets = placedWidgets.isNotEmpty()
                                    when (placedWidgets.size) {
                                        0 -> Unit
                                        1 -> backStack.add(
                                            Screen.CustomizeWidget(appWidgetId = placedWidgets.first().appWidgetId)
                                        )
                                        else -> backStack.add(Screen.CustomizeWidgetsHub)
                                    }
                                }
                            },
                            onAddMinimalWidgetClick = { priceViewModel.requestPinMinimalWidget() },
                            onAddChartWidgetClick = { priceViewModel.requestPinChartWidget() },
                            onAddShapeWidgetClick = { priceViewModel.requestPinShapeWidget() },
                            onAddWidgetSheetVisibilityChange = { isOpen -> isAddWidgetSheetOpen = isOpen }
                        )
                    }
                    entry<Screen.Settings> {
                        val context = LocalContext.current
                        val currentTheme by settingsViewModel.theme.collectAsStateWithLifecycle()
                        val dynamicColors by settingsViewModel.dynamicColors.collectAsStateWithLifecycle()
                        val refreshInterval by settingsViewModel.refreshInterval.collectAsStateWithLifecycle()
                        val changePercentage by settingsViewModel.changePercentageInterval.collectAsStateWithLifecycle()
                        val showSparkline by settingsViewModel.showSparkline.collectAsStateWithLifecycle()

                        SettingsScreen(
                            selectedCurrency = uiState.selectedCurrency,
                            onCurrencySelected = { newCurrency ->
                                priceViewModel.updateCurrency(
                                    newCurrency
                                )
                            },
                            currentTheme = currentTheme,
                            onThemeSelected = { newTheme -> settingsViewModel.setTheme(newTheme) },
                            onRateAppClick = {
                                InAppReviewManager.markManualRateClicked(appContext)
                                openPlayStore(context)
                            },
                            dynamicColors = dynamicColors,
                            onDynamicColorsSelected = { newDynamicColors ->
                                settingsViewModel.updateDynamicColorsFlag(
                                    newDynamicColors
                                )
                            },
                            refreshInterval = refreshInterval,
                            onRefreshIntervalSelected = { newInterval ->
                                settingsViewModel.setRefreshInterval(newInterval)
                            },
                            changePercentage = changePercentage,
                            onChangePercentageSelected = { newChangePercentage ->
                                settingsViewModel.setChangePercentageInterval(newChangePercentage)
                                priceViewModel.refreshFromCache()
                            },
                            showSparkline = showSparkline,
                            onShowSparklineSelected = { enabled ->
                                settingsViewModel.setShowSparkline(enabled)
                                priceViewModel.refreshFromCache()
                            },
                            developerModeEnabled = developerModeEnabled,
                            onDebugModeToggle = { enabled ->
                                settingsViewModel.setDeveloperModeEnabled(enabled)
                            })
                    }
                    entry<Screen.CustomizeWidgetsHub>(
                        metadata = drillDownTransitionMetadata
                    ) {
                        var isLoaded by remember { mutableStateOf(cachedPlacedWidgets.isNotEmpty()) }

                        LaunchedEffect(placedWidgetsRefreshTrigger, currentRoute) {
                            if (currentRoute == Screen.CustomizeWidgetsHub) {
                                val loaded = withContext(Dispatchers.IO) {
                                    PriceViewModel.getPlacedGlanceWidgets(appContext)
                                }
                                cachedPlacedWidgets = loaded
                                hasPlacedGlanceWidgets = loaded.isNotEmpty()
                                if (loaded.isEmpty()) {
                                    backStack.removeLastOrNull()
                                    return@LaunchedEffect
                                }
                                isLoaded = true
                            }
                        }

                        if (!isLoaded && cachedPlacedWidgets.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator()
                            }
                        } else {
                            val globalInterval by settingsViewModel.changePercentageInterval.collectAsStateWithLifecycle()
                            CustomizeWidgetsHubScreen(
                                placedWidgets = cachedPlacedWidgets,
                                price = uiState.price,
                                percentageChange = uiState.percentageChange,
                                currency = uiState.selectedCurrency,
                                intervalLabelResId = uiState.changeIntervalLabelResId,
                                sparklinePrices = uiState.sparklinePrices,
                                globalInterval = globalInterval,
                                priceData = uiState.priceData,
                                onWidgetClick = { appWidgetId ->
                                    backStack.add(Screen.CustomizeWidget(appWidgetId = appWidgetId))
                                },
                                onBack = {
                                    backStack.removeLastOrNull()
                                }
                            )
                        }
                    }
                    entry<Screen.CustomizeWidget>(
                        metadata = drillDownTransitionMetadata
                    ) { route ->
                        val targetAppWidgetId = route.appWidgetId
                        val initialWidgetInfo = remember(targetAppWidgetId) {
                            cachedPlacedWidgets.firstOrNull { it.appWidgetId == targetAppWidgetId }
                        }
                        var widgetInfo by remember(targetAppWidgetId) { mutableStateOf(initialWidgetInfo) }
                        var isLoaded by remember(targetAppWidgetId) { mutableStateOf(initialWidgetInfo != null) }
                        var isSaving by remember(targetAppWidgetId) { mutableStateOf(false) }

                        LaunchedEffect(targetAppWidgetId) {
                            if (widgetInfo != null) return@LaunchedEffect
                            val loaded = withContext(Dispatchers.IO) {
                                PriceViewModel.getWidgetInstanceInfo(appContext, targetAppWidgetId)
                            }
                            if (loaded == null) {
                                backStack.removeLastOrNull()
                                return@LaunchedEffect
                            }
                            widgetInfo = loaded
                            isLoaded = true
                        }

                        val info = widgetInfo
                        if (!isLoaded || info == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator()
                            }
                        } else {
                            val globalInterval by settingsViewModel.changePercentageInterval.collectAsStateWithLifecycle()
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
                                globalInterval = globalInterval,
                                priceData = uiState.priceData,
                                price = uiState.price,
                                percentageChange = uiState.percentageChange,
                                currency = uiState.selectedCurrency,
                                intervalLabelResId = uiState.changeIntervalLabelResId,
                                sparklinePrices = uiState.sparklinePrices,
                                saveEnabled = !isSaving,
                                onSave = { selectedStyle ->
                                    if (isSaving) return@CustomizeWidgetScreen
                                    isSaving = true
                                    coroutineScope.launch {
                                        val saved = withContext(Dispatchers.IO) {
                                            PriceViewModel.updateGlanceWidgetStyle(
                                                context = appContext,
                                                appWidgetId = targetAppWidgetId,
                                                style = selectedStyle
                                            )
                                        }
                                        cachedPlacedWidgets = cachedPlacedWidgets.map { item ->
                                            if (item.appWidgetId == targetAppWidgetId) {
                                                item.copy(style = selectedStyle)
                                            } else {
                                                item
                                            }
                                        }
                                        backStack.removeLastOrNull()
                                        if (
                                            saved &&
                                            !uiState.isMockUi &&
                                            uiState.errorMessage == null &&
                                            uiState.price > 0.0
                                        ) {
                                            activity?.let { hostActivity ->
                                                delay(AppConstants.REVIEW_POST_SAVE_DELAY_MS)
                                                InAppReviewManager.maybeRequestReview(
                                                    activity = hostActivity,
                                                    hasValidPriceData = true,
                                                    trigger = "customize_save"
                                                )
                                            }
                                        }
                                    }
                                },
                                onBack = {
                                    backStack.removeLastOrNull()
                                }
                            )
                        }
                    }
                    entry<Screen.DeveloperOptions> {
                        val mockUiEnabled by settingsViewModel.debugMockUiEnabled.collectAsStateWithLifecycle()
                        val mockPrice by settingsViewModel.debugMockPrice.collectAsStateWithLifecycle()
                        val mockPercent by settingsViewModel.debugMockPercentChange.collectAsStateWithLifecycle()
                        val mockCurrency by settingsViewModel.debugMockCurrency.collectAsStateWithLifecycle()

                        var reviewSnapshot by remember {
                            mutableStateOf(InAppReviewManager.getSnapshot(appContext, hasValidPriceData))
                        }

                        LaunchedEffect(currentRoute, placedWidgetsRefreshTrigger, mockUiEnabled, hasValidPriceData) {
                            if (currentRoute == Screen.DeveloperOptions) {
                                reviewSnapshot = InAppReviewManager.getSnapshot(appContext, hasValidPriceData)
                            }
                        }

                        DeveloperOptionsScreen(
                            mockUiEnabled = mockUiEnabled,
                            onMockUiToggle = { enabled ->
                                settingsViewModel.setDebugMockUiEnabled(enabled)
                                priceViewModel.refreshFromCache()
                                reviewSnapshot = InAppReviewManager.getSnapshot(appContext, hasValidPriceData)
                            },
                            persistedPrice = mockPrice,
                            persistedPercentChange = mockPercent,
                            persistedCurrency = mockCurrency,
                            onApplyChanges = { price, percentChange, currency ->
                                settingsViewModel.setDebugMockPrice(price)
                                settingsViewModel.setDebugMockPercentChange(percentChange)
                                settingsViewModel.setDebugMockCurrency(currency)
                                priceViewModel.refreshFromCache()
                            },
                            onNavigateToLogs = { backStack.add(Screen.WidgetLogs) },
                            reviewSnapshot = reviewSnapshot,
                            onNavigateToInAppReview = { backStack.add(Screen.InAppReviewDebug) }
                        )
                    }
                    entry<Screen.InAppReviewDebug>(
                        metadata = drillDownTransitionMetadata
                    ) {
                        var reviewSnapshot by remember {
                            mutableStateOf(InAppReviewManager.getSnapshot(appContext, hasValidPriceData))
                        }

                        LaunchedEffect(placedWidgetsRefreshTrigger, hasValidPriceData) {
                            reviewSnapshot = InAppReviewManager.getSnapshot(appContext, hasValidPriceData)
                        }

                        InAppReviewDebugScreen(
                            reviewSnapshot = reviewSnapshot,
                            onTriggerInAppReview = {
                                val hostActivity = activity ?: return@InAppReviewDebugScreen
                                coroutineScope.launch {
                                    val result = InAppReviewManager.launchForcedReview(hostActivity)
                                    val toastText = if (result.isSuccess) {
                                        "In-App Review flow completed"
                                    } else {
                                        "In-App Review failed: ${result.exceptionOrNull()?.message ?: "Unknown error"}"
                                    }
                                    Toast.makeText(localContext, toastText, Toast.LENGTH_SHORT).show()
                                    reviewSnapshot = InAppReviewManager.getSnapshot(appContext, hasValidPriceData)
                                }
                            },
                            onResetInAppReviewState = {
                                InAppReviewManager.resetState(appContext)
                                reviewSnapshot = InAppReviewManager.getSnapshot(appContext, hasValidPriceData)
                                Toast.makeText(localContext, "In-App Review state reset", Toast.LENGTH_SHORT).show()
                            },
                            onBack = { backStack.removeLastOrNull() }
                        )
                    }
                    entry<Screen.WidgetLogs>(
                        metadata = drillDownTransitionMetadata
                    ) {
                        WidgetLogsScreen(
                            onBack = { backStack.removeLastOrNull() }
                        )
                    }
                }),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = cutoutInsets.calculateStartPadding(LocalLayoutDirection.current),
                        end = cutoutInsets.calculateEndPadding(LocalLayoutDirection.current)
                    ), Alignment.BottomCenter
            ) {
                AnimatedVisibility(
                    visible = showNavBar,
                    enter = fadeIn(motionScheme.defaultSpatialSpec()) + slideInVertically(
                        motionScheme.defaultSpatialSpec()
                    ) { it },
                    exit = fadeOut(motionScheme.defaultSpatialSpec()) + slideOutVertically(
                        motionScheme.defaultSpatialSpec()
                    ) { it },
                ) {
                    HorizontalFloatingToolbar(
                        expanded = true, colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(
                            toolbarContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            toolbarContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ), modifier = Modifier
                            .padding(
                                top = ScreenOffset,
                                bottom = systemBarsInsets.calculateBottomPadding() + ScreenOffset
                            )
                            .zIndex(1f)
                    ) {
                        navigationScreenList.fastForEach { item ->
                            val selected = item.route == navBarSelectedItem
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                    TooltipAnchorPosition.Above
                                ),
                                tooltip = { PlainTooltip { Text(stringResource(item.label)) } },
                                state = rememberTooltipState(),
                            ) {
                                ToggleButton(
                                    checked = selected, onCheckedChange = { checked ->
                                        if (checked && !selected) {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            // Keep only Dashboard in the stack before adding the new route
                                            while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                            if (item.route != Screen.Dashboard) {
                                                backStack.add(item.route)
                                            }
                                        }
                                    }, colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                    ), shapes = ToggleButtonShapes(
                                        CircleShape, CircleShape, CircleShape
                                    ), modifier = Modifier.height(56.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painterResource(item.icon), stringResource(item.label)
                                        )
                                        AnimatedVisibility(
                                            visible = selected,
                                            enter = expandHorizontally(motionScheme.defaultSpatialSpec()),
                                            exit = shrinkHorizontally(motionScheme.defaultSpatialSpec())
                                        ) {
                                            Text(
                                                text = stringResource(item.label),
                                                fontSize = 16.sp,
                                                lineHeight = 24.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Clip,
                                                modifier = Modifier.padding(start = ButtonDefaults.IconSpacing)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }


        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun openPlayStore(context: Context) {
    val packageName = context.packageName
    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        "market://details?id=$packageName&showAllReviews=true".toUri()
    ).apply {
        setPackage("com.android.vending")
        addFlags(
            Intent.FLAG_ACTIVITY_NO_HISTORY or
            Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
            Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
    }
    try {
        context.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            "https://play.google.com/store/apps/details?id=$packageName&showAllReviews=true".toUri()
        )
        try {
            context.startActivity(webIntent)
        } catch (_: ActivityNotFoundException) {
            // Fail gracefully
        }
    }
}
