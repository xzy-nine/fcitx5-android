/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose

import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

/**
 * Compose navigation routes for the main window.
 *
 * Routes with parameters are intentionally kept out of [LegacyTarget] (and therefore the
 * serializable compose back stack): parameterized settings destinations are only reachable
 * from inside the legacy fragment stack, which lives in its own NavController.
 */
@Serializable
sealed interface AppRoute : NavKey {

    @Serializable
    data object Index : AppRoute

    @Serializable
    data object About : AppRoute

    @Serializable
    data object Licenses : AppRoute

    @Serializable
    data object Developer : AppRoute

    @Serializable
    data object WebDavSync : AppRoute

    /** 数据管理页：承载本地备份/恢复、浏览应用数据目录与 WebDAV 子页入口。 */
    @Serializable
    data object Data : AppRoute

    /** 剪贴板广播页：从剪贴板设置页进入的详情页。 */
    @Serializable
    data object Broadcast : AppRoute

    @Serializable
    data class Prefs(val category: PrefCategory, val highlightKey: String? = null) : AppRoute

    /** custom: 高级触感配置子页（由按键设置页的入口行进入，独立入返回栈）。 */
    @Serializable
    data object HapticAdvanced : AppRoute

    @Serializable
    data class RawConfigHost(
        val kind: RawConfigHostType,
        val name: String? = null,
        val uniqueName: String? = null,
    ) : AppRoute

    @Serializable
    data object InputMethodList : AppRoute

    @Serializable
    data class InputMethodConfig(val name: String, val uniqueName: String) : AppRoute

    @Serializable
    data object AddonList : AppRoute

    @Serializable
    data class AddonConfig(val name: String, val uniqueName: String) : AppRoute

    @Serializable
    data object PluginList : AppRoute

    @Serializable
    data object QuickPhraseList : AppRoute

    @Serializable
    data class QuickPhraseEdit(val fileName: String) : AppRoute

    @Serializable
    data object TableInputMethods : AppRoute

    @Serializable
    data object PinyinCustomPhrase : AppRoute

    @Serializable
    data class PinyinDictionary(val uri: String? = null) : AppRoute

    @Serializable
    data class Punctuation(val title: String, val lang: String?) : AppRoute

    @Serializable
    data object Theme : AppRoute

    /** custom: 语音输入设置页（内置离线/在线引擎的平台与模型配置） */
    @Serializable
    data object VoiceInputSettings : AppRoute

    /** custom: 模型市场（**公共组件**，按 category 分流：语音 `asr` / 数字墨水 `digitalink`） */
    @Serializable
    data class ModelMarket(val category: String) : AppRoute

    /** custom: 模型市场**父页**（各分类入口；语音与手写的「模型」入口仍直达各自子页） */
    @Serializable
    data object ModelMarketHome : AppRoute

    /** custom: 在线 ASR 平台的声明式配置表单（按平台 id） */
    @Serializable
    data class VoiceProviderConfig(val providerId: String) : AppRoute

    /** custom: 手写输入设置页（独立输入方案） */
    @Serializable
    data object HandwritingSettings : AppRoute

    /** custom: 触控笔手势动作演示 + 试用页（设置页内直接演示） */
    @Serializable
    data object HandwritingGestureDemo : AppRoute

    /** custom: 整段语音预处理测试页（仅 debug 构建注册路由） */
    @Serializable
    data object VoicePreprocessDebug : AppRoute
}

@Serializable
enum class RawConfigHostType {
    GlobalConfig,
    InputMethodConfig,
    AddonConfig,
    PhysicalHotkey;
}

@Serializable
enum class PrefCategory {
    Advanced,
    Keyboard,
    Candidates,
    Clipboard,
    Symbols;

    fun provider() = org.fcitx.fcitx5.android.data.prefs.AppPrefs.getInstance().let {
        when (this) {
            Advanced -> it.advanced
            Keyboard -> it.keyboard
            Candidates -> it.candidates
            Clipboard -> it.clipboard
            Symbols -> it.symbols
        }
    }
}
