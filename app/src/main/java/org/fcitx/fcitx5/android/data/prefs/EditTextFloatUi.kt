/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.prefs

import androidx.annotation.StringRes

/**
 * 浮点数偏好描述：标题、默认值、取值区间与行首图标。
 *
 * 渲染成一个「摘要显示当前值、点击弹输入框」或滑块的设置行；取值按 [min] / [max] 校验。
 */
class EditTextFloatUi(
    @StringRes
    val title: Int,
    key: String,
    val defaultValue: Float,
    val min: Float,
    val max: Float,
    val unit: String = "",
    val step: Float = 0.1f,
    val decimals: Int = 1,
    icon: PrefIcon,
    enableUiOn: (() -> Boolean)? = null
) : ManagedPreferenceUi<Float>(key, icon, enableUiOn)
