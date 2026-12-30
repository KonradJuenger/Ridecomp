package com.ridecomp.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ridecomp.app.R
import com.ridecomp.ui.R as UiR

/**
 * The bottom-navigation destinations (13-UI-SCREENS §2–3, redesigned T16.5): `HOME` ("Ride") is the center
 * FAB, not a regular tab — [RideCompBottomBar][com.ridecomp.app.RideCompBottomBar] draws it apart from the
 * other four. Sensors is reached from Home and the pre-ride flow, so it is no longer a bottom-bar tab.
 */
enum class TopLevelDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
    @param:DrawableRes val selectedIconRes: Int = iconRes,
) {
    HOME(route = "home", labelRes = R.string.nav_home, iconRes = UiR.drawable.ic_nav_gauge),
    HISTORY(
        route = "history",
        labelRes = R.string.nav_history,
        iconRes = UiR.drawable.ic_nav_history,
        selectedIconRes = UiR.drawable.ic_nav_history_filled,
    ),
    TRAINING(
        route = "training",
        labelRes = R.string.nav_training,
        iconRes = UiR.drawable.ic_nav_training,
        selectedIconRes = UiR.drawable.ic_nav_training_filled,
    ),
    ROUTES(
        route = "routes",
        labelRes = R.string.nav_routes,
        iconRes = UiR.drawable.ic_nav_routes,
        selectedIconRes = UiR.drawable.ic_nav_routes_filled,
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        iconRes = UiR.drawable.ic_nav_settings,
        selectedIconRes = UiR.drawable.ic_nav_settings_filled,
    ),
    ;

    companion object {
        val START: TopLevelDestination = HOME

        /** The four regular tabs, in display order (HOME is the center FAB, drawn separately). */
        val TABS: List<TopLevelDestination> = listOf(HISTORY, TRAINING, ROUTES, SETTINGS)

        fun fromRoute(route: String?): TopLevelDestination? = entries.firstOrNull { it.route == route }
    }
}
