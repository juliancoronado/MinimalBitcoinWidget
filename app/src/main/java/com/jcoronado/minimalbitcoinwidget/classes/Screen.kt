package com.jcoronado.minimalbitcoinwidget.classes

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed class Screen : NavKey {
    @Serializable
    object Dashboard : Screen()

    @Serializable
    object Settings : Screen()

    @Serializable
    object DeveloperOptions : Screen()

    @Serializable
    object WidgetLogs : Screen()

    @Serializable
    object InAppReviewDebug : Screen()

    @Serializable
    object CustomizeWidgetsHub : Screen()

    @Serializable
    data class CustomizeWidget(val appWidgetId: Int) : Screen()
}

data class NavItem(
    val route: Screen,
    @param:DrawableRes val icon: Int,
    @param:StringRes val label: Int
)
