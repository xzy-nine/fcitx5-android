/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 *
 * custom: 在线识别平台的配置表单（集中接口渲染）。
 *
 * 平台通过 [OnlineAsrProvider.settings] 声明自己的字段（含读写闭包），本页只负责渲染：
 *  - 普通/密钥字段 → `TextField`（密钥带显隐切换）
 *  - 带 [OnlineSetting.options] 的字段 → 单选列表
 * 因此新增平台不需要动这个页面。
 */
package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.voice.online.OnlineAsrRegistry
import org.fcitx.fcitx5.android.data.voice.online.OnlineSetting
import org.fcitx.fcitx5.android.ui.main.compose.settings.SettingsCard
import org.fcitx.fcitx5.android.ui.app.AppBasicComponent
import org.fcitx.fcitx5.android.ui.app.AppHintText
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppRadioButtonPreference
import org.fcitx.fcitx5.android.ui.app.AppSmallTitle
import org.fcitx.fcitx5.android.ui.app.AppTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun VoiceProviderConfigScreen(
    providerId: String,
    onBack: (() -> Unit)?,
) {
    val (context, _) = rememberPageScope()
    val provider = OnlineAsrRegistry.byId(providerId)
    val title = provider?.let { stringResource(it.nameRes) }
        ?: stringResource(R.string.voice_online_provider)

    PageScaffold(title = title, onBack = onBack, contentBottomPadding = 24.dp) {
        if (provider == null) {
            item {
                SettingsCard {
                    AppBasicComponent(title = stringResource(R.string.voice_online_provider_none))
                }
            }
            return@PageScaffold
        }

        item { AppSmallTitle(text = stringResource(R.string.voice_provider_settings)) }
        item {
            SettingsCard {
                provider.settings().forEach { setting ->
                    SettingField(setting)
                }
            }
        }
        if (provider.isConfigured(context)) {
            item {
                AppBasicComponent(
                    title = stringResource(R.string.voice_provider_settings),
                    summary = stringResource(R.string.voice_provider_configured),
                    endActions = {
                        AppIcon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Ok),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    },
                )
            }
        }
        item {
            AppHintText(
                text = stringResource(R.string.voice_provider_hint_console),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun SettingField(setting: OnlineSetting) {
    if (setting.options.isEmpty()) {
        var value by remember(setting.key) { mutableStateOf(setting.read()) }
        var visible by remember(setting.key) { mutableStateOf(!setting.secret) }
        AppTextField(
            value = value,
            onValueChange = {
                value = it
                setting.write(it)
            },
            label = stringResource(setting.label),
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None
            else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (setting.secret) KeyboardType.Password else KeyboardType.Text
            ),
            trailingIcon = if (setting.secret) {
                {
                    AppIconButton(onClick = { visible = !visible }) {
                        AppIcon(
                            painter = rememberSymbolPainter(if (visible) MiuixIcons.Symbol.Hide else MiuixIcons.Symbol.Show),
                            contentDescription = null,
                        )
                    }
                }
            } else null,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        )
    } else {
        var current by remember(setting.key) { mutableStateOf(setting.read()) }
        AppBasicComponent(title = stringResource(setting.label))
        setting.options.forEach { option ->
            AppRadioButtonPreference(
                title = option,
                selected = option == current,
                onClick = {
                    current = option
                    setting.write(option)
                },
            )
        }
    }
}