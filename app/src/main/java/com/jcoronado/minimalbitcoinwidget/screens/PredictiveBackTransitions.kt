package com.jcoronado.minimalbitcoinwidget.screens

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.jcoronado.minimalbitcoinwidget.classes.Screen
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
private const val TOP_LEVEL_TAB_INDEX_KEY = "com.jcoronado.minimalbitcoinwidget.topLevelTabIndex"

private fun Screen.topLevelTabIndex(): Int? = when (this) {
    Screen.Dashboard -> 0
    Screen.Settings -> 1
    Screen.DeveloperOptions -> 2
    else -> null
}

private fun Screen?.isDrillDownScreen(): Boolean =
    this is Screen.CustomizeWidgetsHub ||
        this is Screen.CustomizeWidget ||
        this is Screen.WidgetLogs ||
        this is Screen.InAppReviewDebug

internal class PredictiveBackNavigationState(
    private val backStack: NavBackStack<NavKey>
) {
    var active by mutableStateOf(false)
        private set
    var isDragging by mutableStateOf(false)
        private set
    var isCommitted by mutableStateOf(false)
        private set
    var isFrontCardDissolving by mutableStateOf(false)
        private set
    var dragProgress by mutableFloatStateOf(0f)
        private set
    var swipeEdge by mutableIntStateOf(NavigationEvent.EDGE_NONE)
        private set
    var gestureId by mutableIntStateOf(0)
        private set
    var exitingRoute by mutableStateOf<Screen?>(null)
        private set
    var enteringRoute by mutableStateOf<Screen?>(null)
        private set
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
        if (isDragging) isDragging = false
    }

    fun onBack() {
        if (backStack.size <= 1) return
        val topRoute = backStack.lastOrNull() as? Screen
        val underRoute = backStack.getOrNull(backStack.lastIndex - 1) as? Screen
        if (topRoute != null && topRoute.isDrillDownScreen() && underRoute != null) {
            if (!active || exitingRoute != topRoute || enteringRoute != underRoute) {
                // Ultra-fast 1-frame edge flick where StateFlow conflated InProgress before onBack fired
                gestureId++
                active = true
                exitingRoute = topRoute
                enteringRoute = underRoute
                dragProgress = 0.25f
                if (swipeEdge == NavigationEvent.EDGE_NONE) {
                    swipeEdge = NavigationEvent.EDGE_LEFT
                }
            }
            val wasDragging = isDragging
            isDragging = false
            isCommitted = true
            isFrontCardDissolving = true
            currentTopRoute = underRoute
            awaitingIdleAfterCommit = wasDragging
        }
        backStack.removeLastOrNull()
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
internal fun rememberPredictiveBackNavigationState(
    backStack: NavBackStack<NavKey>
): PredictiveBackNavigationState {
    val state = remember(backStack) { PredictiveBackNavigationState(backStack) }

    var previousBackStackSize by remember { mutableIntStateOf(backStack.size) }
    val currentRoute = backStack.lastOrNull() as? Screen
    LaunchedEffect(backStack.size, currentRoute) {
        state.currentTopRoute = currentRoute
        if (backStack.size > previousBackStackSize) {
            state.reset()
        }
        previousBackStackSize = backStack.size
    }

    // Collect directly from the dispatcher StateFlow so ultra-fast edge flicks aren't conflated
    val navEventDispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(navEventDispatcher, state) {
        navEventDispatcher?.transitionState?.collect { transitionState ->
            when (transitionState) {
                is NavigationEventTransitionState.InProgress -> {
                    val topRoute = backStack.lastOrNull() as? Screen
                    val underRoute = backStack.getOrNull(backStack.lastIndex - 1) as? Screen
                    if (topRoute != null && topRoute.isDrillDownScreen() && underRoute != null) {
                        state.onDragUpdate(
                            progress = transitionState.latestEvent.progress,
                            edge = transitionState.latestEvent.swipeEdge,
                            exiting = topRoute,
                            entering = underRoute
                        )
                    }
                }
                is NavigationEventTransitionState.Idle -> state.onNavEventIdle()
            }
        }
    }

    return state
}

@Composable
internal fun rememberDrillDownTransitionMetadata(
    predictiveBackState: PredictiveBackNavigationState
): Map<String, Any> = remember(predictiveBackState) {
    val slideSpec = tween<IntOffset>(durationMillis = 220, easing = EmphasizedDecelerateEasing)
    val fadeSpec = tween<Float>(durationMillis = 180, easing = EmphasizedDecelerateEasing)
    // Keep both layers mounted during the release dissolve while the entry decorator drives transforms
    val predictiveBackTransform = ContentTransform(
        targetContentEnter = fadeIn(tween(360, easing = LinearEasing), initialAlpha = 0.999f),
        initialContentExit = fadeOut(tween(360, easing = LinearEasing), targetAlpha = 0.999f),
        targetContentZIndex = -1f
    )

    NavDisplay.transitionSpec {
        ContentTransform(
            targetContentEnter = slideInHorizontally(slideSpec) { (it * 0.15f).roundToInt() } + fadeIn(fadeSpec),
            initialContentExit = slideOutHorizontally(slideSpec) { -(it * 0.15f).roundToInt() } + fadeOut(fadeSpec),
            targetContentZIndex = 1f
        )
    } + NavDisplay.popTransitionSpec {
        if (predictiveBackState.isCommitted) {
            predictiveBackTransform
        } else {
            (slideInHorizontally(slideSpec) { -(it * 0.15f).roundToInt() } + fadeIn(fadeSpec)) togetherWith
                (slideOutHorizontally(slideSpec) { (it * 0.15f).roundToInt() } + fadeOut(fadeSpec))
        }
    } + NavDisplay.predictivePopTransitionSpec {
        predictiveBackTransform
    }
}

internal fun AnimatedContentTransitionScope<Scene<NavKey>>.topLevelTabTransition(
    fadeSpec: FiniteAnimationSpec<Float>,
    layoutDirection: LayoutDirection
): ContentTransform {
    val initialIndex = initialState.metadata[TOP_LEVEL_TAB_INDEX_KEY] as? Int
    val targetIndex = targetState.metadata[TOP_LEVEL_TAB_INDEX_KEY] as? Int
    if (initialIndex == null || targetIndex == null || initialIndex == targetIndex) {
        return fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)
    }

    val spatialDirection = if (targetIndex > initialIndex) 1 else -1
    val signedDirection = if (layoutDirection == LayoutDirection.Rtl) -spatialDirection else spatialDirection
    val slideSpec = tween<IntOffset>(durationMillis = 250, easing = EmphasizedDecelerateEasing)

    return (
        slideInHorizontally(slideSpec) { (it * 0.08f * signedDirection).roundToInt() } +
            fadeIn(fadeSpec)
        ) togetherWith (
        slideOutHorizontally(slideSpec) { -(it * 0.08f * signedDirection).roundToInt() } +
            fadeOut(fadeSpec)
        )
}

internal fun PredictiveBackNavigationState.wrapEntryProvider(
    provider: (NavKey) -> NavEntry<NavKey>
): (NavKey) -> NavEntry<NavKey> = { key ->
    val entry = provider(key)
    val route = key as? Screen
    if (route == null) {
        entry
    } else {
        val tabIndex = route.topLevelTabIndex()
        val metadata = if (tabIndex != null) {
            entry.metadata + (TOP_LEVEL_TAB_INDEX_KEY to tabIndex)
        } else {
            entry.metadata
        }
        NavEntry(
            key = key,
            contentKey = entry.contentKey,
            metadata = metadata
        ) {
            PredictiveBackScreenContainer(
                route = route,
                state = this
            ) {
                entry.Content()
            }
        }
    }
}

@Composable
private fun PredictiveBackScreenContainer(
    route: Screen,
    state: PredictiveBackNavigationState,
    content: @Composable () -> Unit
) {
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

    val isCurrentTop = route == state.currentTopRoute
    val isExitingRole = state.active && route == state.exitingRoute
    val isEnteringRole = state.active && route == state.enteringRoute

    val phaseAnim = remember { Animatable(0f) }
    var isCancelling by remember { mutableStateOf(false) }
    var hasDissolved by remember { mutableStateOf(false) }
    if (isCurrentTop && hasDissolved) {
        hasDissolved = false
    }

    LaunchedEffect(
        state.gestureId,
        state.active,
        state.isDragging,
        state.isCommitted,
        isExitingRole,
        isEnteringRole
    ) {
        if (!state.active || state.isDragging) {
            isCancelling = false
            phaseAnim.snapTo(0f)
        } else if (state.isCommitted) {
            isCancelling = false
            phaseAnim.snapTo(0f)
            if (isExitingRole) {
                try {
                    phaseAnim.animateTo(1f, tween(125, easing = EmphasizedDecelerateEasing))
                    hasDissolved = true
                } finally {
                    state.onFrontCardDissolved()
                }
            } else if (isEnteringRole) {
                phaseAnim.animateTo(1f, tween(300, easing = EmphasizedDecelerateEasing))
                state.reset()
            }
        } else if (isExitingRole) {
            // 2-frame grace period in case onBack commit arrives right after Idle
            delay(32)
            if (!state.isCommitted && !state.isDragging && state.active) {
                isCancelling = true
                phaseAnim.snapTo(0f)
                phaseAnim.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
                isCancelling = false
                state.reset()
            }
        }
    }

    val edgeSign = when (state.swipeEdge) {
        NavigationEvent.EDGE_LEFT -> 1f
        NavigationEvent.EDGE_RIGHT -> -1f
        else -> 0f
    }
    val rawPull = LinearOutSlowInEasing.transform((state.dragProgress / 0.55f).coerceIn(0f, 1f))
    val activePull = if (isCancelling) lerp(rawPull, 0f, phaseAnim.value) else rawPull
    val cornerFraction = (state.dragProgress / 0.08f).coerceIn(0f, 1f).let {
        if (isCancelling) lerp(it, 0f, phaseAnim.value) else it
    }
    val commitProgress = if (state.isCommitted) phaseAnim.value else 0f

    val hideDissolved = hasDissolved && !isCurrentTop
    val peekFrontScale = lerp(1f, 0.87f, activePull)
    val cornerRadius = if (isExitingRole) deviceCornerRadiusDp * cornerFraction else 0.dp
    val scrimAlpha = if (isEnteringRole) lerp(lerp(0.24f, 0.18f, activePull), 0f, commitProgress) else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (hideDissolved) {
                    alpha = 0f
                } else if (isExitingRole) {
                    val scale = lerp(peekFrontScale, peekFrontScale - 0.02f, commitProgress)
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f + 0.37f * edgeSign, 0.5f)
                    translationX = size.width * lerp(0f, 0.10f * edgeSign, commitProgress)
                    alpha = lerp(1f, 0f, commitProgress)
                }
            }
            .then(if (cornerRadius > 0.dp) Modifier.clip(RoundedCornerShape(cornerRadius)) else Modifier)
            .then(if (isEnteringRole) Modifier.background(MaterialTheme.colorScheme.surfaceContainer) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isEnteringRole) {
                        val scale = lerp(lerp(1f, 0.88f, activePull), 1f, commitProgress)
                        val maxOffset = -0.10f * edgeSign
                        val offset = lerp(lerp(maxOffset, maxOffset * 0.55f, activePull), 0f, commitProgress)
                        scaleX = scale
                        scaleY = scale
                        translationX = size.width * offset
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
