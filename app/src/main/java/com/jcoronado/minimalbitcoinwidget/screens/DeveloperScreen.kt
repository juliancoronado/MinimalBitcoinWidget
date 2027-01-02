package com.jcoronado.minimalbitcoinwidget.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcoronado.minimalbitcoinwidget.AppDatabase
import com.jcoronado.minimalbitcoinwidget.DebugLog
import com.jcoronado.minimalbitcoinwidget.R
import kotlinx.coroutines.launch
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import com.jcoronado.minimalbitcoinwidget.classes.AppConstants
import com.jcoronado.minimalbitcoinwidget.utils.ReviewEligibilitySnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import android.widget.Toast
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.activity.compose.PredictiveBackHandler
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.material3.ExposedDropdownMenuAnchorType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeveloperOptionsScreen(
    mockUiEnabled: Boolean,
    onMockUiToggle: (Boolean) -> Unit,
    persistedPrice: String,
    persistedPercentChange: String,
    persistedCurrency: String,
    onApplyChanges: (price: String, percentChange: String, currency: String) -> Unit,
    onNavigateToLogs: () -> Unit,
    reviewSnapshot: ReviewEligibilitySnapshot? = null,
    onNavigateToInAppReview: () -> Unit = {}
) {
    val view = LocalView.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val mockUiAppliedMessage = stringResource(R.string.debug_mock_ui_applied)

    var priceInput by remember(persistedPrice) { mutableStateOf(persistedPrice) }
    var percentChangeInput by remember(persistedPercentChange) { mutableStateOf(persistedPercentChange) }
    var currencyInput by remember(persistedCurrency) { mutableStateOf(persistedCurrency) }

    val currencyCodes = stringArrayResource(R.array.currency_codes)
    var isCurrencyMenuExpanded by remember { mutableStateOf(false) }
    var isBackHandlerEnabled by remember { mutableStateOf(false) }
    var isBackGestureInProgress by remember { mutableStateOf(false) }

    LaunchedEffect(isCurrencyMenuExpanded) {
        if (isCurrencyMenuExpanded) {
            isBackHandlerEnabled = true
        } else if (!isBackGestureInProgress) {
            isBackHandlerEnabled = false
        }
    }

    PredictiveBackHandler(enabled = isBackHandlerEnabled) { progressFlow ->
        isBackGestureInProgress = true
        isCurrencyMenuExpanded = false
        try {
            progressFlow.collect { }
        } catch (e: CancellationException) {
            throw e
        } finally {
            isBackGestureInProgress = false
            isBackHandlerEnabled = false
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.developer_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }, colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ), scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
                .fillMaxSize()
        ) {
            val itemCount = if (mockUiEnabled) 4 else 3
            val colors =
                ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface)

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 100.dp
                )
            ) {
                item {
                    SegmentedListItem(
                        colors = colors,
                        shapes = ListItemDefaults.segmentedShapes(
                            index = 0, count = itemCount
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        leadingContent = {
                            Icon(
                                painterResource(R.drawable.rounded_notes_24), "Widget logs"
                            )
                        },
                        content = {
                            Text(stringResource(R.string.widget_logs), fontWeight = FontWeight.Medium)
                        },
                        supportingContent = {
                            Text(stringResource(R.string.widget_logs_description))
                        },
                        trailingContent = {
                            Icon(
                                painterResource(R.drawable.rounded_chevron_forward_24), "Open widget logs"
                            )
                        },
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onNavigateToLogs()
                        },
                    )
                }
                item {
                    val reviewSubtitle = when {
                        reviewSnapshot == null -> "Inspect status, trigger, or reset"
                        reviewSnapshot.isEligible -> "Eligible"
                        else -> "Ineligible (${reviewSnapshot.reason?.name ?: "UNKNOWN"})"
                    }
                    SegmentedListItem(
                        colors = colors,
                        shapes = ListItemDefaults.segmentedShapes(
                            index = 1, count = itemCount
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        leadingContent = {
                            Icon(
                                painterResource(R.drawable.rounded_star_24), "In-App Review"
                            )
                        },
                        content = {
                            Text("In-App Review", fontWeight = FontWeight.Medium)
                        },
                        supportingContent = {
                            Text(reviewSubtitle)
                        },
                        trailingContent = {
                            Icon(
                                painterResource(R.drawable.rounded_chevron_forward_24), "Open In-App Review"
                            )
                        },
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onNavigateToInAppReview()
                        },
                    )
                }
                item {
                    SegmentedListItem(
                        colors = colors,
                        shapes = ListItemDefaults.segmentedShapes(
                            index = 2, count = itemCount
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        leadingContent = {
                            Icon(
                                painterResource(R.drawable.rounded_bug_report_24), "Mock UI"
                            )
                        },
                        content = {
                            Text(stringResource(R.string.debug_mock_ui_title), fontWeight = FontWeight.Medium)
                        },
                        supportingContent = {
                            Text(stringResource(R.string.debug_mock_ui_desc))
                        },
                        trailingContent = {
                            Switch(
                                checked = mockUiEnabled, onCheckedChange = null
                            )
                        },
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onMockUiToggle(!mockUiEnabled)
                        },
                    )
                }
                if (mockUiEnabled) {
                    item {
                        CompositionLocalProvider(LocalRippleConfiguration provides null) {
                            SegmentedListItem(
                                colors = colors,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = 3, count = itemCount
                                ),
                                content = {},
                                supportingContent = {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = priceInput,
                                            onValueChange = { priceInput = it },
                                            label = { Text(stringResource(R.string.debug_price_label)) },
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Decimal,
                                                imeAction = ImeAction.Next
                                            ),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = percentChangeInput,
                                            onValueChange = { percentChangeInput = it },
                                            label = { Text(stringResource(R.string.debug_change_label)) },
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Decimal,
                                                imeAction = ImeAction.Next
                                            ),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        ExposedDropdownMenuBox(
                                            expanded = isCurrencyMenuExpanded,
                                            onExpandedChange = { isCurrencyMenuExpanded = it }
                                        ) {
                                            OutlinedTextField(
                                                value = currencyInput.uppercase(),
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text(stringResource(R.string.debug_currency_label)) },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCurrencyMenuExpanded) },
                                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                                            )
                                            ExposedDropdownMenu(
                                                expanded = isCurrencyMenuExpanded,
                                                onDismissRequest = { isCurrencyMenuExpanded = false }
                                            ) {
                                                currencyCodes.forEach { currencyCode ->
                                                    DropdownMenuItem(
                                                        text = { Text(currencyCode.uppercase()) },
                                                        onClick = {
                                                            currencyInput = currencyCode.uppercase()
                                                            isCurrencyMenuExpanded = false
                                                        },
                                                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Button(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                keyboardController?.hide()
                                                onApplyChanges(priceInput, percentChangeInput, currencyInput)
                                                Toast.makeText(context, mockUiAppliedMessage, Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(stringResource(R.string.debug_apply_btn))
                                        }
                                    }
                                },
                                onClick = {},
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InAppReviewDebugScreen(
    reviewSnapshot: ReviewEligibilitySnapshot,
    onTriggerInAppReview: () -> Unit,
    onResetInAppReviewState: () -> Unit,
    onBack: () -> Unit
) {
    val view = LocalView.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val colors =
        ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface)

    val lastPromptLabel = remember(reviewSnapshot.lastPromptTimestamp) {
        if (reviewSnapshot.lastPromptTimestamp > 0L) {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(Date(reviewSnapshot.lastPromptTimestamp))
        } else {
            "Never"
        }
    }
    val statusText = if (reviewSnapshot.isEligible) {
        "Eligible"
    } else {
        "Ineligible (${reviewSnapshot.reason?.name ?: "UNKNOWN"})"
    }

    val statusRows = listOf(
        "App launches" to "${reviewSnapshot.appLaunchCount} / ${AppConstants.REVIEW_MIN_APP_LAUNCHES}",
        "Days since install" to "${reviewSnapshot.daysSinceInstall} / ${AppConstants.REVIEW_MIN_DAYS_SINCE_INSTALL}",
        "Placed widget" to if (reviewSnapshot.hasPlacedWidget) "Yes" else "No",
        "Prompts attempted" to "${reviewSnapshot.promptCount} / ${AppConstants.REVIEW_MAX_LIFETIME_PROMPTS}",
        "Last prompt" to lastPromptLabel,
        "Manual rate clicked" to if (reviewSnapshot.manuallyRated) "Yes" else "No"
    )

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "In-App Review",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onBack()
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_arrow_back_24),
                            contentDescription = stringResource(R.string.back_icon_description)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 24.dp
            )
        ) {
            item {
                SectionHeader("Status", top = true)
            }
            item {
                CompositionLocalProvider(LocalRippleConfiguration provides null) {
                    SegmentedListItem(
                        colors = colors,
                        shapes = ListItemDefaults.segmentedShapes(
                            index = 0,
                            count = statusRows.size + 1
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.rounded_star_24),
                                contentDescription = "Eligibility",
                                tint = if (reviewSnapshot.isEligible) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        },
                        content = {
                            Text("Eligibility", fontWeight = FontWeight.Medium)
                        },
                        supportingContent = {
                            Text(
                                text = statusText,
                                color = if (reviewSnapshot.isEligible) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.Medium
                            )
                        },
                        onClick = {},
                    )
                }
            }
            itemsIndexed(statusRows) { idx, (label, value) ->
                CompositionLocalProvider(LocalRippleConfiguration provides null) {
                    SegmentedListItem(
                        colors = colors,
                        shapes = ListItemDefaults.segmentedShapes(
                            index = idx + 1,
                            count = statusRows.size + 1
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        content = {
                            Text(label, fontWeight = FontWeight.Medium)
                        },
                        trailingContent = {
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = {},
                    )
                }
            }
            item {
                SectionHeader("Actions")
            }
            item {
                CompositionLocalProvider(LocalRippleConfiguration provides null) {
                    SegmentedListItem(
                        colors = colors,
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                        content = {},
                        supportingContent = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            onTriggerInAppReview()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Trigger Review")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            onResetInAppReviewState()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Reset State")
                                    }
                                }
                                Text(
                                    text = "Play review sheet only renders on Google Play / Internal Test Track installs.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {},
                    )
                }
            }
        }
    }
}

// TODO - move to a separate file
enum class LogFilter { ALL, WIDGET, APP }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WidgetLogsScreen(onBack: () -> Unit) {
    LogsScreen(onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LogsScreen(onBack: () -> Unit) {
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // get the db
    val db = remember { AppDatabase.getInstance(context) }

    // observe the logs
    val logs by db.debugDao().getAllLogs().collectAsState(initial = emptyList())
    var selectedFilter by remember { mutableStateOf(LogFilter.ALL) }

    val filteredLogs = remember(logs, selectedFilter) {
        when (selectedFilter) {
            LogFilter.ALL -> logs
            LogFilter.WIDGET -> logs.filter { it.type == DebugLog.TYPE_WIDGET }
            LogFilter.APP -> logs.filter { it.type == DebugLog.TYPE_APP }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.widget_logs),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }, navigationIcon = {
                    IconButton(onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onBack()
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_arrow_back_24),
                            contentDescription = stringResource(R.string.back_icon_description)
                        )
                    }
                }, colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ), actions = {
                    TextButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            scope.launch { db.debugDao().clearAll() }
                        },
                        enabled = logs.isNotEmpty()
                    ) {
                        Text(stringResource(R.string.clear))
                    }
                }, scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == LogFilter.ALL,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        selectedFilter = LogFilter.ALL
                    },
                    label = { Text(stringResource(R.string.logs_filter_all)) },
                    leadingIcon = if (selectedFilter == LogFilter.ALL) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.rounded_check_24),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else null
                )
                FilterChip(
                    selected = selectedFilter == LogFilter.WIDGET,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        selectedFilter = LogFilter.WIDGET
                    },
                    label = { Text(stringResource(R.string.logs_filter_widget)) },
                    leadingIcon = if (selectedFilter == LogFilter.WIDGET) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.rounded_check_24),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else null
                )
                FilterChip(
                    selected = selectedFilter == LogFilter.APP,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        selectedFilter = LogFilter.APP
                    },
                    label = { Text(stringResource(R.string.logs_filter_app)) },
                    leadingIcon = if (selectedFilter == LogFilter.APP) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.rounded_check_24),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else null
                )
            }

            if (filteredLogs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.logs_empty))
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    itemsIndexed(filteredLogs) { index, log ->
                        if (index != filteredLogs.size - 1) {
                            LogItem(index, log, filteredLogs.size)
                        } else {
                            LogItem(index, log, filteredLogs.size)
                            Spacer(
                                Modifier.height(
                                    WindowInsets.systemBars.asPaddingValues()
                                        .calculateBottomPadding() + 0.dp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LogItem(
    index: Int,
    log: DebugLog,
    length: Int,
) {
    val colors =
        ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface)
    val isApp = log.type == DebugLog.TYPE_APP
    val displayMessage = log.message
        .removePrefix("App: ")
        .removePrefix("PriceWorker: ")

    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        SegmentedListItem(
            colors = colors,
            shapes = ListItemDefaults.segmentedShapes(
                index = index, count = length
            ),
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = {
                Icon(
                    painter = painterResource(
                        if (isApp) R.drawable.rounded_smartphone_24 else R.drawable.rounded_widgets_24
                    ),
                    contentDescription = if (isApp) stringResource(R.string.logs_filter_app) else stringResource(R.string.logs_filter_widget),
                    tint = if (isApp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                )
            },
            content = {
                Text(
                    text = displayMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            },
            supportingContent = {
                Text(
                    text = log.timestamp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            onClick = {},
        )
    }
}
