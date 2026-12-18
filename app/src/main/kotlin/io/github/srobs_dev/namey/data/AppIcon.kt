package io.github.srobs_dev.namey.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.srobs_dev.namey.R

/**
 * The icons the user can pick for the home screen. Each one is an activity-alias in the manifest,
 * and exactly one of them is turned on. The icon is chosen by hand and never follows the theme.
 */
enum class AppIcon(
    private val alias: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val background: Int,
    @param:DrawableRes val foreground: Int,
) {
    BLUE("MainActivity", R.string.theme_blue, R.drawable.ic_launcher_blue_background, R.drawable.ic_launcher_foreground),
    NEON("IconNeon", R.string.theme_neon, R.drawable.ic_launcher_neon_background, R.drawable.ic_launcher_neon_foreground),
    BITCOIN("IconBitcoin", R.string.theme_bitcoin, R.drawable.ic_launcher_bitcoin_background, R.drawable.ic_launcher_bitcoin_foreground),
    PASTEL("IconPastel", R.string.theme_pastel, R.drawable.ic_launcher_pastel_background, R.drawable.ic_launcher_pastel_foreground),
    FOREST("IconForest", R.string.theme_forest, R.drawable.ic_launcher_forest_background, R.drawable.ic_launcher_forest_foreground),
    MOUNTAINS("IconMountains", R.string.theme_mountains, R.drawable.ic_launcher_mountains_background, R.drawable.ic_launcher_mountains_foreground),
    ;

    private fun component(context: Context) =
        ComponentName(context.packageName, "io.github.srobs_dev.namey.$alias")

    companion object {
        /** The icon that is on now; Android remembers it, so the app keeps no copy that could disagree. */
        fun current(context: Context): AppIcon {
            val packages = context.packageManager
            return entries.firstOrNull {
                packages.getComponentEnabledSetting(it.component(context)) ==
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } ?: BLUE
        }

        /** Turns the new icon on before the old one off, so the app is never without one. */
        fun choose(context: Context, icon: AppIcon) {
            val packages = context.packageManager
            packages.setComponentEnabledSetting(
                icon.component(context),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            entries.filter { it != icon }.forEach {
                packages.setComponentEnabledSetting(
                    it.component(context),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
