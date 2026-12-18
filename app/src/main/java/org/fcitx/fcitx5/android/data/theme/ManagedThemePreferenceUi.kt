/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme

import androidx.annotation.StringRes
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceUi
import org.fcitx.fcitx5.android.data.prefs.PrefIcon

/** 主题选择项：取值为 [Theme]，渲染成带主题预览的选择行。 */
class ManagedThemePreferenceUi(
    @StringRes
    val title: Int,
    key: String,
    val defaultValue: Theme,
    @StringRes
    val summary: Int? = null,
    icon: PrefIcon,
    enableUiOn: (() -> Boolean)? = null
) : ManagedPreferenceUi<Theme>(key, icon, enableUiOn)
