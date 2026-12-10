package com.jcoronado.minimalbitcoinwidget.widgets.glance

import androidx.compose.ui.unit.DpSize
import com.jcoronado.minimalbitcoinwidget.classes.WidgetStyleConfig
import com.jcoronado.minimalbitcoinwidget.screens.PreviewWidgetType

/**
 * Snapshot of a placed Glance widget instance used by the Customize Hub and WidgetConfigActivity.
 */
data class PlacedWidgetInfo(
    val appWidgetId: Int,
    val widgetType: PreviewWidgetType,
    val style: WidgetStyleConfig,
    val placedSize: DpSize?
)
