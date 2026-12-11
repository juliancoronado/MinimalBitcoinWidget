package com.jcoronado.minimalbitcoinwidget.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.RoundedCorner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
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
import androidx.compose.ui.platform.LocalDensity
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
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlin.math.roundToInt
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.NavItem
import com.jcoronado.minimalbitcoinwidget.classes.Screen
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
    val appContext = LocalContext.current.applicationContext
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

    val predictiveBackController = remember { PredictiveBackController() }

    var previousBackStackSize by remember { mutableIntStateOf(backStack.size) }
    LaunchedEffect(backStack.size, currentRoute) {
        predictiveBackController.currentTopRoute = currentRoute as? Screen
        if (backStack.size > previousBackStackSize) {
            predictiveBackController.reset()
        }
        previousBackStackSize = backStack.size
    }

    val showNavBar by remember(currentRoute) {
        derivedStateOf {
            val isTopLevel = currentRoute == Screen.Dashboard ||
                currentRoute == Screen.Settings ||
                currentRoute == Screen.DeveloperOptions
            isTopLevel && !predictiveBackController.isFrontCardDissolving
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

    val navEventDispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher

    // Collect directly from the dispatcher StateFlow so ultra-fast 1-frame edge flicks
    // aren't missed between Compose recomposition frames.
    LaunchedEffect(navEventDispatcher) {
        navEventDispatcher?.transitionState?.collect { transitionState ->
            when (transitionState) {
                is NavigationEventTransitionState.InProgress -> {
                    val topRoute = backStack.lastOrNull() as? Screen
                    val underRoute = backStack.getOrNull(backStack.lastIndex - 1) as? Screen
                    if (topRoute != null && topRoute.isDrillDownScreen() && underRoute != null) {
                        predictiveBackController.onDragUpdate(
                            progress = transitionState.latestEvent.progress,
                            edge = transitionState.latestEvent.swipeEdge,
                            exiting = topRoute,
                            entering = underRoute
                        )
                    }
                }
                is NavigationEventTransitionState.Idle -> {
                    predictiveBackController.onNavEventIdle()
                }
            }
        }
    }

    val predictiveBackContentTransform = remember {
        // Keep both layers mounted across the release dissolve while PredictiveBackScreenContainer
        // drives the exact two-phase pull + immediate-on-release transforms for both screens.
        ContentTransform(
            targetContentEnter = fadeIn(
                animationSpec = tween(durationMillis = 360, easing = LinearEasing),
                initialAlpha = 0.999f
            ),
            initialContentExit = fadeOut(
                animationSpec = tween(durationMillis = 360, easing = LinearEasing),
                targetAlpha = 0.999f
            ),
            targetContentZIndex = -1f
        )
    }

    val drillDownTransitionMetadata = remember(predictiveBackController, predictiveBackContentTransform) {
        val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
        val drillDownSlideSpec = tween<androidx.compose.ui.unit.IntOffset>(
            durationMillis = 220,
            easing = emphasizedDecelerate
        )
        val drillDownFadeSpec = tween<Float>(
            durationMillis = 180,
            easing = emphasizedDecelerate
        )
        NavDisplay.transitionSpec {
            ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = drillDownSlideSpec,
                    initialOffsetX = { (it * 0.15f).roundToInt() }
                ) + fadeIn(drillDownFadeSpec),
                initialContentExit = slideOutHorizontally(
                    animationSpec = drillDownSlideSpec,
                    targetOffsetX = { -(it * 0.15f).roundToInt() }
                ) + fadeOut(drillDownFadeSpec),
                targetContentZIndex = 1f
            )
        } + NavDisplay.popTransitionSpec {
            if (predictiveBackController.isCommitted) {
                predictiveBackContentTransform
            } else {
                (slideInHorizontally(
                    animationSpec = drillDownSlideSpec,
                    initialOffsetX = { -(it * 0.15f).roundToInt() }
                ) + fadeIn(drillDownFadeSpec)) togetherWith
                    (slideOutHorizontally(
                        animationSpec = drillDownSlideSpec,
                        targetOffsetX = { (it * 0.15f).roundToInt() }
                    ) + fadeOut(drillDownFadeSpec))
            }
        } + NavDisplay.predictivePopTransitionSpec {
            predictiveBackContentTransform
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                onBack = {
                    if (backStack.size > 1) {
                        val topRoute = backStack.lastOrNull() as? Screen
                        val underRoute = backStack.getOrNull(backStack.lastIndex - 1) as? Screen
                        if (topRoute != null && topRoute.isDrillDownScreen() && underRoute != null) {
                            predictiveBackController.onCommit(
                                exiting = topRoute,
                                entering = underRoute
                            )
                        }
                        backStack.removeLastOrNull()
                    }
                },
                transitionSpec = {
                    fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.defaultEffectsSpec())
                },
                popTransitionSpec = {
                    fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.defaultEffectsSpec())
                },
                predictivePopTransitionSpec = {
                    fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.defaultEffectsSpec())
                },
                entryProvider = entryProvider {
                    entry<Screen.Dashboard> {
                        PredictiveBackScreenContainer(
                            route = Screen.Dashboard,
                            controller = predictiveBackController
                        ) {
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
                                onAddChartWidgetClick = { priceViewModel.requestPinChartWidget() }
                            )
                        }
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
                            onRateAppClick = { openPlayStore(context) },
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
                        PredictiveBackScreenContainer(
                            route = Screen.CustomizeWidgetsHub,
                            controller = predictiveBackController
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
                                CustomizeWidgetsHubScreen(
                                    placedWidgets = cachedPlacedWidgets,
                                    price = uiState.price,
                                    percentageChange = uiState.percentageChange,
                                    currency = uiState.selectedCurrency,
                                    intervalLabelResId = uiState.changeIntervalLabelResId,
                                    sparklinePrices = uiState.sparklinePrices,
                                    onWidgetClick = { appWidgetId ->
                                        backStack.add(Screen.CustomizeWidget(appWidgetId = appWidgetId))
                                    },
                                    onBack = {
                                        backStack.removeLastOrNull()
                                    }
                                )
                            }
                        }
                    }
                    entry<Screen.CustomizeWidget>(
                        metadata = drillDownTransitionMetadata
                    ) { route ->
                        PredictiveBackScreenContainer(
                            route = route,
                            controller = predictiveBackController
                        ) {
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
                                CustomizeWidgetScreen(
                                    widgetType = info.widgetType,
                                    placedSize = info.placedSize,
                                    currentFont = info.style.font,
                                    currentPriceSize = info.style.priceSize,
                                    currentColorStyle = info.style.colorStyle,
                                    currentTheme = info.style.theme,
                                    currentTransparentTextColor = info.style.transparentTextColor,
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
                                            withContext(Dispatchers.IO) {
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
                                        }
                                    },
                                    onBack = {
                                        backStack.removeLastOrNull()
                                    }
                                )
                            }
                        }
                    }
                    entry<Screen.DeveloperOptions> {
                        PredictiveBackScreenContainer(
                            route = Screen.DeveloperOptions,
                            controller = predictiveBackController
                        ) {
                            val mockUiEnabled by settingsViewModel.debugMockUiEnabled.collectAsStateWithLifecycle()
                            val mockPrice by settingsViewModel.debugMockPrice.collectAsStateWithLifecycle()
                            val mockPercent by settingsViewModel.debugMockPercentChange.collectAsStateWithLifecycle()
                            val mockCurrency by settingsViewModel.debugMockCurrency.collectAsStateWithLifecycle()

                            DeveloperOptionsScreen(
                                mockUiEnabled = mockUiEnabled,
                                onMockUiToggle = { enabled ->
                                    settingsViewModel.setDebugMockUiEnabled(enabled)
                                    priceViewModel.refreshFromCache()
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
                                onNavigateToLogs = { backStack.add(Screen.WidgetLogs) }
                            )
                        }
                    }
                    entry<Screen.WidgetLogs>(
                        metadata = drillDownTransitionMetadata
                    ) {
                        PredictiveBackScreenContainer(
                            route = Screen.WidgetLogs,
                            controller = predictiveBackController
                        ) {
                            WidgetLogsScreen(
                                onBack = { backStack.removeLastOrNull() }
                            )
                        }
                    }
                },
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

private fun Screen?.isDrillDownScreen(): Boolean =
    this is Screen.CustomizeWidgetsHub ||
        this is Screen.CustomizeWidget ||
        this is Screen.WidgetLogs

private class PredictiveBackController {
    var active by mutableStateOf(false)
    var isDragging by mutableStateOf(false)
    var isCommitted by mutableStateOf(false)
    var isFrontCardDissolving by mutableStateOf(false)
    var dragProgress by mutableFloatStateOf(0f)
    var swipeEdge by mutableIntStateOf(NavigationEvent.EDGE_NONE)
    var gestureId by mutableIntStateOf(0)
    var exitingRoute by mutableStateOf<Screen?>(null)
    var enteringRoute by mutableStateOf<Screen?>(null)
    var currentTopRoute by mutableStateOf<Screen?>(Screen.Dashboard)
    private var awaitingIdleAfterCommit = false

    fun onDragUpdate(progress: Float, edge: Int, exiting: Screen, entering: Screen) {
        if (awaitingIdleAfterCommit) return
        if (!active || isCommitted || exitingRoute != exiting || enteringRoute != entering) {
            gestureId++
        }
        active = true
        isDragging = true
        isCommitted = false
        isFrontCardDissolving = false
        exitingRoute = exiting
        enteringRoute = entering
        dragProgress = progress.coerceIn(0f, 1f)
        swipeEdge = edge
    }

    fun onNavEventIdle() {
        awaitingIdleAfterCommit = false
        if (isDragging) {
            isDragging = false
        }
    }

    fun onCommit(exiting: Screen, entering: Screen) {
        if (!active || exitingRoute != exiting || enteringRoute != entering) {
            // Ultra-fast 1-frame edge flick where StateFlow conflated InProgress before onBack fired:
            // seed a crisp initial peek so the system-like dissolve + snap-forward still runs cleanly.
            gestureId++
            active = true
            exitingRoute = exiting
            enteringRoute = entering
            dragProgress = 0.25f
            if (swipeEdge == NavigationEvent.EDGE_NONE) {
                swipeEdge = NavigationEvent.EDGE_LEFT
            }
        }
        val wasDragging = isDragging
        isDragging = false
        isCommitted = true
        isFrontCardDissolving = true
        currentTopRoute = entering
        awaitingIdleAfterCommit = wasDragging
    }

    fun onFrontCardDissolved() {
        isFrontCardDissolving = false
    }

    fun reset() {
        active = false
        isDragging = false
        isCommitted = false
        isFrontCardDissolving = false
        awaitingIdleAfterCommit = false
        dragProgress = 0f
        exitingRoute = null
        enteringRoute = null
    }
}

@Composable
private fun PredictiveBackScreenContainer(
    route: Screen,
    controller: PredictiveBackController,
    content: @Composable () -> Unit
) {
    val currentRoute = controller.currentTopRoute
    val view = LocalView.current
    val density = LocalDensity.current
    val deviceCornerRadiusDp = remember(view, density) {
        val radiusPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
        } else {
            0
        }
        if (radiusPx > 0) with(density) { radiusPx.toDp() } else 48.dp
    }

    val active = controller.active
    val isDragging = controller.isDragging
    val isCommitted = controller.isCommitted
    val dragProgress = controller.dragProgress
    val swipeEdge = controller.swipeEdge
    val gestureId = controller.gestureId

    // Explicitly match roles against backStack routes (never infer from transition states, which
    // are inverted if the user swipes back mid-flight during a forward transition).
    val isExitingRole = active && route == controller.exitingRoute
    val isEnteringRole = active && route == controller.enteringRoute

    // Normalize swipe progress so a typical ~50% screen-width pull reaches full peek proportions,
    // matching Android's CrossActivityBackAnimation deceleration curve.
    val normalizedPull = (dragProgress / 0.55f).coerceIn(0f, 1f)
    val easedPull = LinearOutSlowInEasing.transform(normalizedPull)

    val isLeftEdge = swipeEdge == NavigationEvent.EDGE_LEFT
    val isRightEdge = swipeEdge == NavigationEvent.EDGE_RIGHT
    val exitPivotX = when {
        isLeftEdge -> 0.87f
        isRightEdge -> 0.13f
        else -> 0.5f
    }
    val maxEnterOffset = when {
        isLeftEdge -> -0.10f
        isRightEdge -> 0.10f
        else -> 0f
    }
    val releaseExitOffset = when {
        isLeftEdge -> 0.10f
        isRightEdge -> -0.10f
        else -> 0f
    }

    // Release animations (0f -> 1f) triggered immediately on finger lift regardless of pull distance.
    val exitCommitAnim = remember { Animatable(0f) }
    val enterCommitAnim = remember { Animatable(0f) }
    val cancelAnim = remember { Animatable(0f) }
    var isCancelling by remember { mutableStateOf(false) }

    // Once an exiting card finishes dissolving, keep it invisible until NavDisplay unmounts it
    // (and never hide the currently active top route in backStack).
    var hasDissolved by remember { mutableStateOf(false) }
    if (route == currentRoute && hasDissolved) {
        hasDissolved = false
    }

    LaunchedEffect(
        gestureId,
        active,
        isDragging,
        isCommitted,
        isExitingRole,
        isEnteringRole
    ) {
        if (!active) {
            isCancelling = false
            exitCommitAnim.snapTo(0f)
            enterCommitAnim.snapTo(0f)
            cancelAnim.snapTo(0f)
            return@LaunchedEffect
        }
        if (isDragging) {
            isCancelling = false
            exitCommitAnim.snapTo(0f)
            enterCommitAnim.snapTo(0f)
            cancelAnim.snapTo(0f)
        } else if (isCommitted) {
            isCancelling = false
            // Material 3 Emphasized Decelerate: high initial velocity on release (~70% travel in the
            // first ~75ms) followed by a smooth settle, matching Pixel's CrossActivityBackAnimation.
            val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
            if (isExitingRole) {
                try {
                    exitCommitAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 125, easing = emphasizedDecelerate)
                    )
                    hasDissolved = true
                } finally {
                    controller.onFrontCardDissolved()
                }
            } else if (isEnteringRole) {
                enterCommitAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = emphasizedDecelerate)
                )
                controller.reset()
            }
        } else if (isExitingRole) {
            // Brief grace period (2 frames) in case onBack commit fires right after Idle;
            // if still uncommitted, this gesture was cancelled—smoothly spring back and reset.
            delay(32)
            if (!controller.isCommitted && !controller.isDragging && controller.active) {
                isCancelling = true
                cancelAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
                isCancelling = false
                controller.reset()
            }
        }
    }

    val activePull = if (isCancelling) {
        lerp(easedPull, 0f, cancelAnim.value)
    } else {
        easedPull
    }
    val activeCornerFraction = if (isCancelling) {
        lerp((dragProgress / 0.08f).coerceIn(0f, 1f), 0f, cancelAnim.value)
    } else {
        (dragProgress / 0.08f).coerceIn(0f, 1f)
    }

    // Front (exiting) card visual properties
    val peekFrontScale = lerp(1f, 0.87f, activePull)
    val frontScale = if (isExitingRole) {
        lerp(peekFrontScale, peekFrontScale - 0.02f, exitCommitAnim.value)
    } else {
        1f
    }
    val frontOffsetFraction = if (isExitingRole) {
        lerp(0f, releaseExitOffset, exitCommitAnim.value)
    } else {
        0f
    }
    val frontAlpha = when {
        hasDissolved && route != currentRoute -> 0f
        isExitingRole -> lerp(1f, 0f, exitCommitAnim.value)
        else -> 1f
    }
    val cornerRadius = if (isExitingRole) {
        deviceCornerRadiusDp * activeCornerFraction
    } else {
        0.dp
    }

    // Under (entering) screen visual properties: shrinks during pull, then immediately grows to 1.0 on release
    val peekUnderScale = lerp(1f, 0.88f, activePull)
    val peekUnderOffset = lerp(maxEnterOffset, maxEnterOffset * 0.55f, activePull)
    val peekScrimAlpha = lerp(0.24f, 0.18f, activePull)

    val underScale = if (isEnteringRole) {
        lerp(peekUnderScale, 1f, enterCommitAnim.value)
    } else {
        1f
    }
    val underOffsetFraction = if (isEnteringRole) {
        lerp(peekUnderOffset, 0f, enterCommitAnim.value)
    } else {
        0f
    }
    val scrimAlpha = if (isEnteringRole) {
        lerp(peekScrimAlpha, 0f, enterCommitAnim.value)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (hasDissolved && route != currentRoute) {
                    alpha = 0f
                } else if (isExitingRole) {
                    scaleX = frontScale
                    scaleY = frontScale
                    transformOrigin = TransformOrigin(exitPivotX, 0.5f)
                    translationX = size.width * frontOffsetFraction
                    alpha = frontAlpha
                }
            }
            .then(
                if (cornerRadius > 0.dp) {
                    Modifier.clip(RoundedCornerShape(cornerRadius))
                } else {
                    Modifier
                }
            )
            .then(
                if (isEnteringRole) {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isEnteringRole) {
                        scaleX = underScale
                        scaleY = underScale
                        translationX = size.width * underOffsetFraction
                    }
                }
        ) {
            content()
        }
        if (scrimAlpha > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        }
    }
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
