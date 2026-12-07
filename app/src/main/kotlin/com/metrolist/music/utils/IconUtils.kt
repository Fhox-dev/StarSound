/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import com.metrolist.music.R

internal enum class LauncherIcon(
    val alias: String,
    @StringRes val label: Int,
    val resource: Int,
    val isOriginalStar: Boolean = false,
) {
    ORIGINAL("MainActivityAlias", R.string.launcher_icon_black, R.mipmap.ic_launcher),
    WHITE("MainActivityIconWhite", R.string.launcher_icon_white, R.mipmap.ic_launcher_white),
    SILVER("MainActivityIconSilver", R.string.launcher_icon_silver, R.mipmap.ic_launcher_silver),
    GRAPHITE("MainActivityIconGraphite", R.string.launcher_icon_graphite, R.mipmap.ic_launcher_graphite),
    ORANGE("MainActivityIconOrange", R.string.launcher_icon_orange, R.mipmap.ic_launcher_orange),
    CORAL("MainActivityIconCoral", R.string.launcher_icon_coral, R.mipmap.ic_launcher_coral),
    LILAC("MainActivityIconLilac", R.string.launcher_icon_lilac, R.mipmap.ic_launcher_lilac),
    BLUE("MainActivityIconBlue", R.string.launcher_icon_blue, R.mipmap.ic_launcher_blue),
    SAGE("MainActivityIconSage", R.string.launcher_icon_sage, R.mipmap.ic_launcher_sage),
    PULSE_BLACK("MainActivityIconPulseBlack", R.string.launcher_icon_black, R.mipmap.ic_launcher_pulse_black, true),
    PULSE_WHITE("MainActivityIconPulseWhite", R.string.launcher_icon_white, R.mipmap.ic_launcher_pulse_white, true),
    PULSE_SILVER("MainActivityIconPulseSilver", R.string.launcher_icon_silver, R.mipmap.ic_launcher_pulse_silver, true),
    PULSE_GRAPHITE("MainActivityIconPulseGraphite", R.string.launcher_icon_graphite, R.mipmap.ic_launcher_pulse_graphite, true),
    PULSE_ORANGE("MainActivityIconPulseOrange", R.string.launcher_icon_orange, R.mipmap.ic_launcher_pulse_orange, true),
    PULSE_PEACH("MainActivityIconPulsePeach", R.string.launcher_icon_coral, R.mipmap.ic_launcher_pulse_peach, true),
    PULSE_PURPLE("MainActivityIconPulsePurple", R.string.launcher_icon_lilac, R.mipmap.ic_launcher_pulse_purple, true),
    PULSE_BLUE("MainActivityIconPulseBlue", R.string.launcher_icon_blue, R.mipmap.ic_launcher_pulse_blue, true),
    PULSE_SAGE("MainActivityIconPulseSage", R.string.launcher_icon_sage, R.mipmap.ic_launcher_pulse_sage, true),
    ;

    companion object {
        fun fromSavedName(name: String): LauncherIcon? =
            if (name == "FUCHSIA") CORAL else entries.firstOrNull { it.name == name }
    }
}

object IconUtils {
    private const val legacyStaticAlias = "MainActivityStatic"
    private const val legacyFuchsiaAlias = "MainActivityIconFuchsia"
    private val aliases = LauncherIcon.entries.map { it.alias } + listOf(legacyStaticAlias, legacyFuchsiaAlias)

    internal fun currentIcon(context: Context): LauncherIcon =
        LauncherIcon.entries.firstOrNull { icon ->
            icon != LauncherIcon.ORIGINAL && isActive(context, icon)
        } ?: LauncherIcon.ORIGINAL

    internal fun isActive(context: Context, icon: LauncherIcon): Boolean =
        isAliasEnabled(context, icon.alias) ||
            (icon == LauncherIcon.CORAL && isAliasEnabled(context, legacyFuchsiaAlias))

    internal fun isOnlyActive(context: Context, icon: LauncherIcon): Boolean = aliases.all { alias ->
        isAliasEnabled(context, alias) == (alias == icon.alias)
    }

    fun setIcon(context: Context, enabled: Boolean) {
        activate(context, if (enabled) LauncherIcon.ORIGINAL.alias else legacyStaticAlias)
    }

    internal fun setIcon(context: Context, icon: LauncherIcon) {
        activate(context, icon.alias)
    }

    @Synchronized
    private fun activate(context: Context, chosenAlias: String) {
        val packageManager = context.packageManager
        val changes = (listOf(chosenAlias) + aliases.filterNot { it == chosenAlias }).mapNotNull { alias ->
            val component = component(context, alias)
            val state = packageManager.getComponentEnabledSetting(component)
            val isEnabled = isAliasEnabled(alias, state)
            val shouldEnable = alias == chosenAlias
            if (isEnabled == shouldEnable) return@mapNotNull null

            val newState = if (shouldEnable) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            component to newState
        }
        if (changes.isEmpty()) return

        val flags = PackageManager.DONT_KILL_APP
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.setComponentEnabledSettings(changes.map { (component, state) ->
                PackageManager.ComponentEnabledSetting(component, state, flags)
            })
        } else {
            // Keep a launcher entry enabled even if a later update fails.
            changes.forEach { (component, state) ->
                packageManager.setComponentEnabledSetting(component, state, flags)
            }
        }
    }

    private fun isAliasEnabled(context: Context, alias: String): Boolean =
        isAliasEnabled(alias, context.packageManager.getComponentEnabledSetting(component(context, alias)))

    private fun isAliasEnabled(alias: String, state: Int): Boolean =
        state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && alias == LauncherIcon.ORIGINAL.alias)

    private fun component(context: Context, alias: String) =
        ComponentName(context, "com.metrolist.music.$alias")
}
