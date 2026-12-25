/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme

import android.content.res.Configuration
import android.os.Build
import androidx.annotation.Keep
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceProvider
import org.fcitx.fcitx5.android.data.theme.ThemeManager.activeTheme
import org.fcitx.fcitx5.android.utils.WeakHashSet
import org.fcitx.fcitx5.android.utils.appContext
import org.fcitx.fcitx5.android.utils.isDarkMode

object ThemeManager {

    fun interface OnThemeChangeListener {
        fun onThemeChange(theme: Theme)
    }

    /**
     * 主题与主题外观偏好的只读快照，供 Compose 状态读取与列表相等判定。
     *
     * [revision] 每次变更递增；[colors]、[isDark]、[keyBorder] 等字段是同一时刻的取值。
     */
    data class ThemeAppearance(
        val revision: Long,
        val theme: Theme,
        val keyBorder: Boolean,
        val keyBorderStroke: Boolean,
        val keyRippleEffect: Boolean,
        val keyRadius: Int,
        val keyHorizontalMargin: Int,
        val keyHorizontalMarginLandscape: Int,
        val keyVerticalMargin: Int,
        val keyVerticalMarginLandscape: Int,
        val punctuationPosition: ThemePrefs.PunctuationPosition,
        val navbarBackground: ThemePrefs.NavbarBackground,
        val textEditingButtonRadius: Int,
        val clipboardEntryRadius: Int,
    ) {
        val isDark: Boolean get() = theme.isDark
        val colors: ThemeColors get() = theme.colors
        val keyboardColor: Int get() = theme.colors.keyboardColor
    }

    val BuiltinThemes = listOf(
        ThemePreset.MaterialLight,
        ThemePreset.MaterialDark,
        ThemePreset.PixelLight,
        ThemePreset.PixelDark,
        ThemePreset.NordLight,
        ThemePreset.NordDark,
        ThemePreset.DeepBlue,
        ThemePreset.Monokai,
        ThemePreset.AMOLEDBlack,
    )

    val DefaultTheme = ThemePreset.PixelDark

    private var monetThemes = listOf(ThemeMonet.getLight(), ThemeMonet.getDark())

    private val customThemes: MutableList<Theme.Custom> = ThemeFilesManager.listThemes()

    fun getTheme(name: String) =
        customThemes.find { it.name == name } ?: BuiltinThemes.find { it.name == name }

    fun getAllThemes() = customThemes + monetThemes + BuiltinThemes

    fun refreshThemes() {
        customThemes.clear()
        customThemes.addAll(ThemeFilesManager.listThemes())
        activeTheme = evaluateActiveTheme()
    }

    /**
     * [backing property](https://kotlinlang.org/docs/properties.html#backing-properties)
     * of [activeTheme]; holds the [Theme] object currently in use
     */
    private lateinit var _activeTheme: Theme

    var activeTheme: Theme
        get() = _activeTheme
        private set(value) {
            if (_activeTheme == value) return
            _activeTheme = value
            fireChange()
        }

    /** 主题外观快照；主题、主题偏好或任意外观偏好变化时更新，Compose 读取该状态即自动重组。 */
    var appearance by mutableStateOf(
        ThemeAppearance(
            revision = 0,
            theme = ThemePreset.PixelDark,
            keyBorder = true,
            keyBorderStroke = true,
            keyRippleEffect = true,
            keyRadius = 10,
            keyHorizontalMargin = 3,
            keyHorizontalMarginLandscape = 3,
            keyVerticalMargin = 7,
            keyVerticalMarginLandscape = 4,
            punctuationPosition = ThemePrefs.PunctuationPosition.TopRight,
            navbarBackground = ThemePrefs.NavbarBackground.Full,
            textEditingButtonRadius = 8,
            clipboardEntryRadius = 12,
        )
    )
        private set

    private var isDarkMode = false

    private val onChangeListeners = WeakHashSet<OnThemeChangeListener>()

    fun addOnChangedListener(listener: OnThemeChangeListener) {
        onChangeListeners.add(listener)
    }

    fun removeOnChangedListener(listener: OnThemeChangeListener) {
        onChangeListeners.remove(listener)
    }

    private fun fireChange() {
        refreshAppearance()
        onChangeListeners.forEach { it.onThemeChange(_activeTheme) }
    }

    private fun refreshAppearance() {
        val visualPrefs = prefs
        val snapshot = ThemeAppearance(
            revision = appearance.revision + 1,
            theme = _activeTheme,
            keyBorder = visualPrefs.keyBorder.getValue(),
            keyBorderStroke = visualPrefs.keyBorderStroke.getValue(),
            keyRippleEffect = visualPrefs.keyRippleEffect.getValue(),
            keyRadius = visualPrefs.keyRadius.getValue(),
            keyHorizontalMargin = visualPrefs.keyHorizontalMargin.getValue(),
            keyHorizontalMarginLandscape = visualPrefs.keyHorizontalMarginLandscape.getValue(),
            keyVerticalMargin = visualPrefs.keyVerticalMargin.getValue(),
            keyVerticalMarginLandscape = visualPrefs.keyVerticalMarginLandscape.getValue(),
            punctuationPosition = visualPrefs.punctuationPosition.getValue(),
            navbarBackground = visualPrefs.navbarBackground.getValue(),
            textEditingButtonRadius = visualPrefs.textEditingButtonRadius.getValue(),
            clipboardEntryRadius = visualPrefs.clipboardEntryRadius.getValue(),
        )
        appearance = snapshot
    }

    val prefs = AppPrefs.getInstance().registerProvider(::ThemePrefs)

    fun saveTheme(theme: Theme.Custom) {
        ThemeFilesManager.saveThemeFiles(theme)
        customThemes.indexOfFirst { it.name == theme.name }.also {
            if (it >= 0) customThemes[it] = theme else customThemes.add(0, theme)
        }
        if (activeTheme.name == theme.name) {
            activeTheme = theme
        }
    }

    fun deleteTheme(name: String) {
        customThemes.find { it.name == name }?.also {
            ThemeFilesManager.deleteThemeFiles(it)
            customThemes.remove(it)
        }
        if (activeTheme.name == name) {
            activeTheme = evaluateActiveTheme()
        }
    }

    fun setNormalModeTheme(theme: Theme) {
        // `normalModeTheme.setValue(theme)` would trigger `onThemePrefsChange` listener,
        // which calls `fireChange()`.
        // `activateTheme`'s setter would also trigger `fireChange()` when theme actually changes.
        // write to backing property directly to avoid unnecessary `fireChange()`
        _activeTheme = theme
        prefs.normalModeTheme.setValue(theme)
        refreshAppearance()
    }

    private fun evaluateActiveTheme(): Theme {
        return if (prefs.followSystemDayNightTheme.getValue()) {
            if (isDarkMode) prefs.darkModeTheme else prefs.lightModeTheme
        } else {
            prefs.normalModeTheme
        }.getValue()
    }

    @Keep
    private val onThemePrefsChange = ManagedPreferenceProvider.OnChangeListener { key ->
        if (prefs.dayNightModePrefNames.contains(key)) {
            val previous = _activeTheme
            activeTheme = evaluateActiveTheme()
            if (_activeTheme == previous) refreshAppearance()
        } else {
            fireChange()
        }
    }

    fun init(configuration: Configuration) {
        isDarkMode = configuration.isDarkMode()
        // fire all `OnThemeChangedListener`s on theme preferences change
        prefs.registerOnChangeListener(onThemePrefsChange)
        _activeTheme = evaluateActiveTheme()
        refreshAppearance()
    }

    fun onSystemPlatteChange(newConfig: Configuration) {
        isDarkMode = newConfig.isDarkMode()
        monetThemes = listOf(ThemeMonet.getLight(), ThemeMonet.getDark())
        // `ManagedThemePreference` finds a theme with same name in `getAllThemes()`
        // thus `evaluateActiveTheme()` should be called after updating `monetThemes`
        activeTheme = evaluateActiveTheme()
        refreshAppearance()
    }

    @RequiresApi(Build.VERSION_CODES.N)
    fun syncToDeviceEncryptedStorage() {
        val ctx = appContext.createDeviceProtectedStorageContext()
        val sp = PreferenceManager.getDefaultSharedPreferences(ctx)
        sp.edit {
            prefs.managedPreferences.forEach {
                it.value.putValueTo(this@edit)
            }
        }
    }

}