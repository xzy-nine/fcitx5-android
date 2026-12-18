/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2025-2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.settings

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * 应用外部与 IME 内部跳设置页时使用的入口标识。
 *
 * 每个取值映射到一个 Compose 路由（见 [toAppRoute]）；页面本身不再由 Fragment 承载。
 */
@Parcelize
sealed class SettingsRoute : Parcelable {

    @Parcelize
    data object Index : SettingsRoute()

    @Parcelize
    data object GlobalConfig : SettingsRoute()

    @Parcelize
    data object InputMethodList : SettingsRoute()

    @Parcelize
    data class InputMethodConfig(val name: String, val uniqueName: String) : SettingsRoute()

    @Parcelize
    data object AddonList : SettingsRoute()

    @Parcelize
    data class AddonConfig(val name: String, val uniqueName: String) : SettingsRoute()

    @Parcelize
    data object Theme : SettingsRoute()

    @Parcelize
    data object VirtualKeyboard : SettingsRoute()

    @Parcelize
    data object CandidatesWindow : SettingsRoute()

    @Parcelize
    data object Clipboard : SettingsRoute()

    @Parcelize
    data object Broadcast : SettingsRoute()

    @Parcelize
    data object Symbol : SettingsRoute()

    @Parcelize
    data object Plugin : SettingsRoute()

    @Parcelize
    data object Advanced : SettingsRoute()

    @Parcelize
    data object Data : SettingsRoute()

    /** 数据页内的 WebDAV 云同步详情入口。 */
    @Parcelize
    data object DataWebDav : SettingsRoute()

    @Parcelize
    data object Developer : SettingsRoute()

    @Parcelize
    data object License : SettingsRoute()

    @Parcelize
    data object About : SettingsRoute()

    @Parcelize
    data class PinyinDict(val uri: String? = null) : SettingsRoute()

    @Parcelize
    data class Punctuation(val title: String, val lang: String? = null) : SettingsRoute()

    @Parcelize
    data object QuickPhraseList : SettingsRoute()

    @Parcelize
    data class QuickPhraseEdit(val fileName: String) : SettingsRoute()

    @Parcelize
    data object TableInputMethods : SettingsRoute()

    @Parcelize
    data object PinyinCustomPhrase : SettingsRoute()
}
