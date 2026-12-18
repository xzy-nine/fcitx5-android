/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose

import org.fcitx.fcitx5.android.ui.main.settings.SettingsRoute

/**
 * 把外部入口标识映射到 Compose 路由。
 *
 * 带参数的入口（输入法配置、附加组件配置、标点、词典、快捷短语编辑）直接携带参数进入对应页面。
 */
fun SettingsRoute.toAppRoute(): AppRoute = when (this) {
    SettingsRoute.Index -> AppRoute.Index
    SettingsRoute.GlobalConfig -> AppRoute.RawConfigHost(RawConfigHostType.GlobalConfig)
    SettingsRoute.InputMethodList -> AppRoute.InputMethodList
    is SettingsRoute.InputMethodConfig -> AppRoute.InputMethodConfig(name, uniqueName)
    SettingsRoute.AddonList -> AppRoute.AddonList
    is SettingsRoute.AddonConfig -> AppRoute.AddonConfig(name, uniqueName)
    SettingsRoute.Theme -> AppRoute.Theme
    SettingsRoute.VirtualKeyboard -> AppRoute.Prefs(PrefCategory.Keyboard)
    SettingsRoute.CandidatesWindow -> AppRoute.Prefs(PrefCategory.Candidates)
    SettingsRoute.Clipboard -> AppRoute.Prefs(PrefCategory.Clipboard)
    SettingsRoute.Broadcast -> AppRoute.Broadcast
    SettingsRoute.Symbol -> AppRoute.Prefs(PrefCategory.Symbols)
    SettingsRoute.Plugin -> AppRoute.PluginList
    SettingsRoute.Advanced -> AppRoute.Prefs(PrefCategory.Advanced)
    SettingsRoute.Data -> AppRoute.Data
    SettingsRoute.DataWebDav -> AppRoute.WebDavSync
    SettingsRoute.Developer -> AppRoute.Developer
    SettingsRoute.License -> AppRoute.Licenses
    SettingsRoute.About -> AppRoute.About
    is SettingsRoute.PinyinDict -> AppRoute.PinyinDictionary(uri)
    is SettingsRoute.Punctuation -> AppRoute.Punctuation(title, lang)
    SettingsRoute.QuickPhraseList -> AppRoute.QuickPhraseList
    is SettingsRoute.QuickPhraseEdit -> AppRoute.QuickPhraseEdit(fileName)
    SettingsRoute.TableInputMethods -> AppRoute.TableInputMethods
    SettingsRoute.PinyinCustomPhrase -> AppRoute.PinyinCustomPhrase
}
