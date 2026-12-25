/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.main.compose.AppRoute
import org.fcitx.fcitx5.android.ui.main.compose.PrefCategory
import org.fcitx.fcitx5.android.ui.main.compose.RawConfigHostType
import org.fcitx.fcitx5.android.utils.Const
import org.fcitx.fcitx5.android.ui.app.AppArrowPreference
import org.fcitx.fcitx5.android.ui.app.AppCard
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppSmallTitle
import org.fcitx.fcitx5.android.ui.app.AppText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AppRecording
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Merge
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MoreCircle
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Store
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

private data class HomeDestination(
    @StringRes val title: Int,
    val icon: VariableSymbol,
    val route: AppRoute,
)

@Composable
fun HomeScreen(
    onNavigate: (AppRoute) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSearch: () -> Unit,
) {
    val appName = stringResource(R.string.app_name)

    PageScaffold(
        title = appName,
        actions = {
            AppIconButton(onClick = onSearch, tooltip = stringResource(R.string.search)) {
                AppIcon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Search),
                    contentDescription = stringResource(R.string.search),
                    modifier = Modifier.size(24.dp),
                )
            }
            AppIconButton(onClick = { onOpenUrl(Const.faqUrl) }, tooltip = stringResource(R.string.help)) {
                AppIcon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Help),
                    contentDescription = stringResource(R.string.help),
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) {
        item {
            AppSmallTitle(text = "Fcitx")
        }
        item {
            HomeCard(homeFcitxItems, onNavigate)
        }
        item {
            AppSmallTitle(text = stringResource(R.string.physical_keyboard))
        }
        item {
            HomeCard(homePhysicalKeyboardItems, onNavigate)
        }
        item {
            AppSmallTitle(text = "Android")
        }
        item {
            HomeCard(homeAndroidItems, onNavigate)
        }
        // custom: 分支特有功能的独立分组（语音输入 / 模型市场 / WebDAV）
        item {
            AppSmallTitle(text = stringResource(R.string.home_group_custom))
        }
        item {
            HomeCard(homeCustomItems, onNavigate)
        }
    }
}

@Composable
private fun HomeCard(
    items: List<HomeDestination>,
    onNavigate: (AppRoute) -> Unit,
) {
    AppCard(
        modifier = Modifier.padding(horizontal = 12.dp),
    ) {
        items.forEach { dest ->
            AppArrowPreference(
                title = stringResource(dest.title),
                startAction = {
                    AppIcon(painter = rememberSymbolPainter(dest.icon), contentDescription = null, modifier = Modifier.size(24.dp))
                },
                onClick = { onNavigate(dest.route) },
            )
        }
    }
}

private val homeFcitxItems = listOf(
    HomeDestination(R.string.global_options, MiuixIcons.Symbol.Tune, AppRoute.RawConfigHost(
        RawConfigHostType.GlobalConfig)),
    HomeDestination(R.string.input_methods, MiuixIcons.Symbol.Translate, AppRoute.InputMethodList),
    HomeDestination(R.string.addons, MiuixIcons.Symbol.Merge, AppRoute.AddonList),
    HomeDestination(R.string.developer, MiuixIcons.Symbol.Info, AppRoute.Developer),
    HomeDestination(R.string.about, MiuixIcons.Symbol.MoreCircle, AppRoute.About),
    HomeDestination(R.string.data_management, MiuixIcons.Symbol.Backup, AppRoute.Data),
)

private val homePhysicalKeyboardItems = listOf(
    HomeDestination(R.string.hotkey, MiuixIcons.Symbol.Tune, AppRoute.RawConfigHost(RawConfigHostType.PhysicalHotkey)),
    HomeDestination(R.string.candidates_window, MiuixIcons.Symbol.ListView, AppRoute.Prefs(PrefCategory.Candidates)),
)

private val homeAndroidItems = listOf(
    HomeDestination(R.string.virtual_keyboard, MiuixIcons.Symbol.GridView, AppRoute.Prefs(PrefCategory.Keyboard)),
    HomeDestination(R.string.clipboard, MiuixIcons.Symbol.Copy, AppRoute.Prefs(PrefCategory.Clipboard)),
    HomeDestination(R.string.emoji_and_symbols, MiuixIcons.Symbol.Messages, AppRoute.Prefs(PrefCategory.Symbols)),
    HomeDestination(R.string.plugins, MiuixIcons.Symbol.Layers, AppRoute.PluginList),
    HomeDestination(R.string.advanced, MiuixIcons.Symbol.More, AppRoute.Prefs(PrefCategory.Advanced)),
)

/** custom: 分支特有功能（上游没有的能力集中在这里，避免混进上游分组） */
private val homeCustomItems = listOf(
    HomeDestination(R.string.voice_input, MiuixIcons.Symbol.AppRecording, AppRoute.VoiceInputSettings),
    HomeDestination(R.string.handwriting_input, MiuixIcons.Symbol.Edit, AppRoute.HandwritingSettings),
    // 模型市场父页（各分类入口）；各设置页仍直达自己的分类子页
    HomeDestination(
        R.string.voice_model_market,
        MiuixIcons.Symbol.Store,
        AppRoute.ModelMarketHome,
    ),
)