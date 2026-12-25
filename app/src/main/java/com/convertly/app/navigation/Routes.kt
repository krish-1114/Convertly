package com.convertly.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.convertly.app.R

/** Top-level destinations. Only these show the bottom bar. */
enum class TopRoute(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int
) {
    Home("home", R.string.nav_home, R.drawable.ic_home, R.drawable.ic_home_filled),
    Tools("tools", R.string.nav_tools, R.drawable.ic_tools, R.drawable.ic_tools_filled),
    History("history", R.string.nav_history, R.drawable.ic_history, R.drawable.ic_history_filled),
    Settings("settings", R.string.nav_settings, R.drawable.ic_settings, R.drawable.ic_settings_filled)
}
