package com.jcoronado.minimalbitcoinwidget.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jcoronado.minimalbitcoinwidget.R
import com.jcoronado.minimalbitcoinwidget.classes.PriceUiState
import com.jcoronado.minimalbitcoinwidget.ui.components.AnimatedPriceText
import com.jcoronado.minimalbitcoinwidget.ui.components.SparklineGraph
import com.jcoronado.minimalbitcoinwidget.ui.theme.AppTheme
import com.jcoronado.minimalbitcoinwidget.ui.theme.googleSansCodeFontFamily
import com.jcoronado.minimalbitcoinwidget.utils.FormatUtils
import java.text.SimpleDateFormat

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScreen(
    uiState: PriceUiState,
    hasPlacedGlanceWidgets: Boolean = true,
    onRefresh: () -> Unit,
    onCustomizeWidgetClick: () -> Unit,
    onAddMinimalWidgetClick: () -> Unit,
    onAddChartWidgetClick: () -> Unit,
    onAddShapeWidgetClick: () -> Unit = {},
    onAddWidgetSheetVisibilityChange: (Boolean) -> Unit = {},
) {
    var showAddWidgetSheet by remember { mutableStateOf(false) }

    LaunchedEffect(showAddWidgetSheet) {
        onAddWidgetSheetVisibilityChange(showAddWidgetSheet)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }, colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { innerPadding ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
                .verticalScroll(
                    state = scrollState,
                    enabled = scrollState.maxValue > 0
                )
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            PriceCard(uiState, onRefresh = onRefresh)
            // TODO - widget section - put this into a separate component later
            Text(
                text = stringResource(R.string.widget_header),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
            CustomizeWidgetShortcut(
                enabled = hasPlacedGlanceWidgets,
                onClick = onCustomizeWidgetClick
            )
            AddWidgetShortcut(onClick = { showAddWidgetSheet = true })

            // Prevents widget action tiles from being covered by the floating nav bar
            Spacer(
                modifier = Modifier.height(
                    WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 100.dp
                )
            )
        }

        if (showAddWidgetSheet) {
            AddWidgetBottomSheet(
                onDismissRequest = { showAddWidgetSheet = false },
                onPinMinimal = onAddMinimalWidgetClick,
                onPinChart = onAddChartWidgetClick,
                onPinShape = onAddShapeWidgetClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomizeWidgetShortcut(
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val view = LocalView.current
    SegmentedListItem(
        enabled = enabled,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
        verticalAlignment = Alignment.CenterVertically,
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onClick()
        },
        leadingContent = {
            Icon(
                painterResource(R.drawable.rounded_tune_24),
                stringResource(R.string.customize_widget_icon_description)
            )
        },
        content = {
            Text(
                text = stringResource(R.string.customize_shortcut_title),
                fontWeight = FontWeight.Medium
            )
        },
        supportingContent = {
            Text(
                text = stringResource(
                    if (enabled) {
                        R.string.customize_widget_shortcut_description
                    } else {
                        R.string.customize_widget_add_first_hint
                    }
                ),
            )
        },
        trailingContent = {
            Icon(
                painterResource(R.drawable.rounded_chevron_forward_24),
                stringResource(R.string.open_arrow_icon_description)
            )
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddWidgetShortcut(onClick: () -> Unit) {
    val view = LocalView.current
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
        verticalAlignment = Alignment.CenterVertically,
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onClick()
        },
        leadingContent = {
            Icon(
                painterResource(R.drawable.rounded_widgets_24),
                stringResource(R.string.widgets_icon_description)
            )
        },
        content = {
            Text(
                text = stringResource(R.string.add_widget_shortcut_title),
                fontWeight = FontWeight.Medium
            )
        },
        supportingContent = {
            Text(
                text = stringResource(R.string.add_widget_shortcut_description),
            )
        },
        trailingContent = {
            Icon(
                painterResource(R.drawable.rounded_add_24),
                stringResource(R.string.add_icon_description)
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddWidgetBottomSheet(
    onDismissRequest: () -> Unit,
    onPinMinimal: () -> Unit,
    onPinChart: () -> Unit,
    onPinShape: () -> Unit = {},
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val view = LocalView.current

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 3),
                verticalAlignment = Alignment.CenterVertically,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onDismissRequest()
                    onPinMinimal()
                },
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.rounded_attach_money_24),
                        contentDescription = stringResource(R.string.update_currency_icon_description)
                    )
                },
                content = {
                    Text(
                        text = stringResource(R.string.widget_preview_price),
                        fontWeight = FontWeight.Medium
                    )
                },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.add_widget_minimal_desc),
                    )
                }
            )
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = 1, count = 3),
                verticalAlignment = Alignment.CenterVertically,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onDismissRequest()
                    onPinShape()
                },
                leadingContent = {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .border(
                                    width = 1.8.dp,
                                    color = androidx.compose.material3.LocalContentColor.current,
                                    shape = com.jcoronado.minimalbitcoinwidget.widgets.glance.ShapeGeometryUtils.toComposeShape(
                                        com.jcoronado.minimalbitcoinwidget.classes.WidgetShape.DIAGONAL_PILL
                                    )
                                )
                        )
                    }
                },
                content = {
                    Text(
                        text = stringResource(R.string.widget_preview_shape),
                        fontWeight = FontWeight.Medium
                    )
                },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.shape_widget_picker_description),
                    )
                }
            )
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = 2, count = 3),
                verticalAlignment = Alignment.CenterVertically,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onDismissRequest()
                    onPinChart()
                },
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.rounded_show_chart_24),
                        contentDescription = stringResource(R.string.chart_data_icon_description)
                    )
                },
                content = {
                    Text(
                        text = stringResource(R.string.widget_preview_chart),
                        fontWeight = FontWeight.Medium
                    )
                },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.add_widget_chart_desc),
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PriceCard(uiState: PriceUiState, onRefresh: () -> Unit) {
    val view = LocalView.current
    val colors =
        ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface)

    var scrubbedPrice by remember { mutableStateOf<Double?>(null) }
    var scrubbedTimestamp by remember { mutableStateOf<Long?>(null) }
    var animationTrigger by remember { mutableStateOf(0) }

    val displayPrice = scrubbedPrice ?: uiState.price
    val isScrubbing = scrubbedPrice != null

    val defaultFormattedTime = SimpleDateFormat(
        "hh:mm:ss a", LocalLocale.current.platformLocale
    ).format(uiState.lastUpdated)

    val scrubbedFormattedTime = scrubbedTimestamp?.let { ts ->
        SimpleDateFormat("MMM d, hh:mm a", LocalLocale.current.platformLocale).format(ts)
    }

    val is30dInterval = uiState.changeIntervalLabelResId == R.string.interval_30d
    val isChartUnavailable = uiState.sparklinePrices.isEmpty()
    val showChartOverlay = isChartUnavailable && !uiState.isLoading

    val cardHeight = if (uiState.showSparkline) 260.dp else 200.dp
    val rowVerticalPadding = if (uiState.showSparkline) 4.dp else 12.dp
    var lastErrorMessage by remember { mutableStateOf(uiState.errorMessage) }
    if (uiState.errorMessage != null) {
        lastErrorMessage = uiState.errorMessage
    }

    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        SegmentedListItem(
            onClick = {
                if (uiState.showSparkline && !isChartUnavailable) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    animationTrigger++
                }
            }, colors = colors, shapes = ListItemDefaults.segmentedShapes(
                index = 0, count = 2
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val priceData =
                            FormatUtils.formatPriceSeparated(displayPrice, uiState.selectedCurrency)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = rowVerticalPadding)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.rounded_currency_bitcoin_24),
                                contentDescription = stringResource(R.string.bitcoin_icon_description),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "/",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = googleSansCodeFontFamily),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(
                                text = uiState.selectedCurrency.uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = googleSansCodeFontFamily),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "・",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = googleSansCodeFontFamily),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = stringResource(uiState.changeIntervalLabelResId),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = googleSansCodeFontFamily),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val priceStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = googleSansCodeFontFamily
                            )
                            val symbolStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = googleSansCodeFontFamily,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            if (priceData.symbolAtStart) {
                                // SYMBOL LEFT (e.g. $ 95,000)
                                Text(
                                    text = priceData.symbol,
                                    style = symbolStyle,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                                AnimatedPriceText(
                                    priceText = priceData.price,
                                    rawPrice = displayPrice,
                                    style = priceStyle,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    animate = !isScrubbing
                                )
                            } else {
                                // SYMBOL RIGHT (e.g. 95.000 €)
                                AnimatedPriceText(
                                    priceText = priceData.price,
                                    rawPrice = displayPrice,
                                    style = priceStyle,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    animate = !isScrubbing
                                )
                                Text(
                                    text = priceData.symbol,
                                    style = symbolStyle,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = rowVerticalPadding)
                        ) {
                            if (!isScrubbing) {
                                if (uiState.percentageChange > 0) Icon(
                                    painter = painterResource(id = R.drawable.rounded_trending_up_24),
                                    contentDescription = stringResource(R.string.trending_up_icon_description),
                                    tint = MaterialTheme.colorScheme.primary
                                ) else if (uiState.percentageChange < 0) Icon(
                                    painter = painterResource(id = R.drawable.rounded_trending_down_24),
                                    contentDescription = stringResource(R.string.trending_down_icon_description),
                                    tint = MaterialTheme.colorScheme.error
                                ) else Icon(
                                    painter = painterResource(id = R.drawable.rounded_trending_flat_24),
                                    contentDescription = stringResource(R.string.trending_flat_icon_description),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = FormatUtils.formatChange(uiState.percentageChange),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = googleSansCodeFontFamily),
                                    color = MaterialTheme.colorScheme.secondary,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Text(
                                    text = scrubbedFormattedTime ?: "",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = googleSansCodeFontFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (uiState.showSparkline) {
                            Spacer(modifier = Modifier.height(16.dp))
                            SparklineGraph(
                                prices = uiState.sparklinePrices,
                                isPositive = uiState.percentageChange >= 0,
                                isUnavailable = isChartUnavailable,
                                showOverlay = showChartOverlay,
                                animationKey = animationTrigger,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(90.dp)
                                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 0.dp),
                                lastUpdatedTimestamp = uiState.lastUpdated,
                                stepDurationMillis = if (is30dInterval) 4 * 3600_000L else 3600_000L,
                                onScrub = { price, timestamp ->
                                    scrubbedPrice = price
                                    scrubbedTimestamp = timestamp
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !uiState.isLoading && uiState.errorMessage != null,
                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                ) {
                    Text(
                        text = uiState.errorMessage ?: lastErrorMessage.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
                    )
                }
            }
        }
    }
    SegmentedListItem(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onRefresh()
        },
        colors = colors,
        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
        verticalAlignment = Alignment.CenterVertically,
        content = {
            Text(stringResource(R.string.last_updated, defaultFormattedTime))
        },
        trailingContent = {
            AnimatedVisibility(
                visible = uiState.isLoading,
                enter = fadeIn(),
                exit = fadeOut(animationSpec = tween(durationMillis = 100))
            ) {
                LoadingIndicator(
                    modifier = Modifier.size(24.dp),
                    polygons = LoadingIndicatorDefaults.IndeterminateIndicatorPolygons.shuffled()
                )
            }
        }
    )
}

@Preview(showSystemUi = true)
@Composable
fun MainScreenPreview() {
    AppTheme(darkTheme = false, dynamicColors = true) {
        MainScreen(
            uiState = PriceUiState(
                price = 52849.10, percentageChange = 2.03, isLoading = false
            ),
            onRefresh = { },
            onCustomizeWidgetClick = { },
            onAddMinimalWidgetClick = { },
            onAddChartWidgetClick = { }
        )
    }
}

