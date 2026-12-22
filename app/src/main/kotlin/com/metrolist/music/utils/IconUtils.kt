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
    ORIGINAL("MainActivityAlias", R.string.launcher_icon_white, R.mipmap.ic_launcher),
    PULSE_BLACK("MainActivityIconPulseBlack", R.string.launcher_icon_black, R.mipmap.ic_launcher_pulse_black),
    ORANGE("MainActivityIconOrange", R.string.launcher_icon_orange, R.mipmap.ic_launcher_orange),
    CORAL("MainActivityIconCoral", R.string.launcher_icon_coral, R.mipmap.ic_launcher_coral),
    LILAC("MainActivityIconLilac", R.string.launcher_icon_lilac, R.mipmap.ic_launcher_lilac),
    BLUE("MainActivityIconBlue", R.string.launcher_icon_blue, R.mipmap.ic_launcher_blue),
    GRAPHITE("MainActivityIconGraphite", R.string.launcher_icon_black, R.mipmap.ic_launcher_graphite, true),
    WHITE("MainActivityIconWhite", R.string.launcher_icon_white, R.mipmap.ic_launcher_white, true),
    ;

    companion object {
        // Keep installed launcher shortcuts working after retiring their color variants.
        val legacy = mapOf(
            "SILVER" to ("MainActivityIconSilver" to ORIGINAL),
            "SAGE" to ("MainActivityIconSage" to ORIGINAL),
            "FUCHSIA" to ("MainActivityIconFuchsia" to CORAL),
            "PULSE_WHITE" to ("MainActivityIconPulseWhite" to ORIGINAL),
            "PULSE_SILVER" to ("MainActivityIconPulseSilver" to ORIGINAL),
            "PULSE_GRAPHITE" to ("MainActivityIconPulseGraphite" to PULSE_BLACK),
            "PULSE_ORANGE" to ("MainActivityIconPulseOrange" to ORANGE),
            "PULSE_PEACH" to ("MainActivityIconPulsePeach" to CORAL),
            "PULSE_PURPLE" to ("MainActivityIconPulsePurple" to LILAC),
            "PULSE_BLUE" to ("MainActivityIconPulseBlue" to BLUE),
            "PULSE_SAGE" to ("MainActivityIconPulseSage" to ORIGINAL),
        )

        fun fromSavedName(name: String): LauncherIcon? =
            legacy[name]?.second ?: entries.firstOrNull { it.name == name }
    }
}

object IconUtils {
    private const val legacyStaticAlias = "MainActivityStatic"
    private val byAlias = LauncherIcon.entries.associateBy { it.alias } +
        LauncherIcon.legacy.values.toMap() + (legacyStaticAlias to LauncherIcon.ORIGINAL)
    private val aliases = byAlias.keys

    internal fun currentIcon(context: Context): LauncherIcon =
        byAlias.entries.firstOrNull { (alias, icon) ->
            icon != LauncherIcon.ORIGINAL && isAliasEnabled(context, alias)
        }?.value ?: LauncherIcon.ORIGINAL

    internal fun isActive(context: Context, icon: LauncherIcon): Boolean =
        byAlias.any { (alias, variant) -> variant == icon && isAliasEnabled(context, alias) }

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
