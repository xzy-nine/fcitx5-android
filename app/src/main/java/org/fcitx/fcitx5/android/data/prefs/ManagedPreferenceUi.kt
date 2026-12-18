/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.prefs

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import org.fcitx.fcitx5.android.utils.InputMethodUtil

/**
 * 偏好项的渲染描述：标题、默认值、取值范围与启用条件。
 *
 * 描述符不持有 android Preference 实例，渲染由 [org.fcitx.fcitx5.android.ui.main.compose.settings.ManagedPrefsScreen]
 * 按类型分发完成；取值与写值经 [ManagedPreferenceProvider.managedPreferences]。
 */
abstract class ManagedPreferenceUi<T : Any>(
    val key: String,
    private val enableUiOn: (() -> Boolean)? = null
) {

    fun isEnabled() = enableUiOn?.invoke() ?: true

    class Switch(
        @StringRes
        val title: Int,
        key: String,
        val defaultValue: Boolean,
        @StringRes
        val summary: Int? = null,
        enableUiOn: (() -> Boolean)? = null
    ) : ManagedPreferenceUi<Boolean>(key, enableUiOn)

    class StringList<T : Any>(
        @StringRes
        val title: Int,
        key: String,
        val defaultValue: T,
        val codec: ManagedPreference.StringLikeCodec<T>,
        val entryValues: List<T>,
        @StringRes
        val entryLabels: List<Int>,
        enableUiOn: (() -> Boolean)? = null
    ) : ManagedPreferenceUi<T>(key, enableUiOn)

    /**
     * 语音输入法选择：取值是输入法的 id，空串表示跟随系统默认。
     *
     * @param options 可选项，按 id 与显示名的顺序列出；渲染时在末尾追加「跟随系统默认」
     */
    class VoiceInputList(
        @StringRes
        val title: Int,
        key: String,
        val defaultValue: String,
        enableUiOn: (() -> Boolean)? = null
    ) : ManagedPreferenceUi<String>(key, enableUiOn) {

        /** 当前可用的语音输入法，按 id 与显示名列出。 */
        fun options(context: android.content.Context): List<Pair<String, String>> =
            InputMethodUtil.listVoiceInputMethods().map {
                it.first.id to it.first.loadLabel(context.packageManager).toString()
            }
    }

    class EditTextInt(
        @StringRes
        val title: Int,
        key: String,
        val defaultValue: Int,
        val min: Int,
        val max: Int,
        val unit: String = "",
        enableUiOn: (() -> Boolean)? = null
    ) : ManagedPreferenceUi<Int>(key, enableUiOn)

    open class SeekBarInt(
        @StringRes
        val title: Int,
        key: String,
        val defaultValue: Int,
        val min: Int,
        val max: Int,
        val unit: String = "",
        val step: Int = 1,
        @StringRes
        val defaultLabel: Int? = null,
        enableUiOn: (() -> Boolean)? = null
    ) : ManagedPreferenceUi<Int>(key, enableUiOn)

    /**
     * 进入独立设置子页的入口行。
     *
     * 自身不绑定偏好值；[key] 为页面标识，[icon] 为该页入口使用的矢量图标（`0` 表示用通用图标）。
     * 点击行为由宿主页面决定。
     */
    class Navigation(
        @StringRes
        val title: Int,
        key: String,
        @StringRes
        val summary: Int? = null,
        @DrawableRes
        val icon: Int = 0,
        enableUiOn: (() -> Boolean)? = null
    ) : ManagedPreferenceUi<String>(key, enableUiOn)
    class TwinSeekBarInt(
        @StringRes
        title: Int,
        @StringRes
        val label: Int,
        key: String,
        defaultValue: Int,
        @StringRes
        val secondaryLabel: Int,
        val secondaryKey: String,
        val secondaryDefaultValue: Int,
        min: Int,
        max: Int,
        unit: String = "",
        step: Int = 1,
        @StringRes
        defaultLabel: Int? = null,
        enableUiOn: (() -> Boolean)? = null
    ) : SeekBarInt(title, key, defaultValue, min, max, unit, step, defaultLabel, enableUiOn)
}

/** 偏好项的显示标题；没有标题资源的UI返回空串。 */
fun ManagedPreferenceUi<*>.titleString(context: android.content.Context): String = when (val ui = this) {
    is ManagedPreferenceUi.Switch -> context.getString(ui.title)
    is ManagedPreferenceUi.StringList<*> -> context.getString(ui.title)
    is ManagedPreferenceUi.EditTextInt -> context.getString(ui.title)
    is EditTextFloatUi -> context.getString(ui.title)
    is ManagedPreferenceUi.SeekBarInt -> context.getString(ui.title)
    is ManagedPreferenceUi.TwinSeekBarInt -> context.getString(ui.title)
    is ManagedPreferenceUi.Navigation -> context.getString(ui.title)
    else -> ""
}