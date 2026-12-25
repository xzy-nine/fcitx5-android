/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.BuildConfig
import org.fcitx.fcitx5.android.data.voice.VoicePermissionHelper
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.voice.VoiceModelStore
import org.fcitx.fcitx5.android.data.voice.VoicePermissionState
import org.fcitx.fcitx5.android.data.voice.online.OnlineAsrRegistry
import org.fcitx.fcitx5.android.ui.main.compose.settings.SettingsCard
import org.fcitx.fcitx5.android.utils.InputMethodUtil
import org.fcitx.fcitx5.android.ui.app.AppArrowPreference
import org.fcitx.fcitx5.android.ui.app.AppBasicComponent
import org.fcitx.fcitx5.android.ui.app.AppCard
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppRadioButtonPreference
import org.fcitx.fcitx5.android.ui.app.AppSmallTitle
import org.fcitx.fcitx5.android.ui.app.AppSwitchPreference
import org.fcitx.fcitx5.android.ui.app.AppText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * custom: 应用设置内的「语音输入」页面。
 *
 * 页面结构与其它设置页（WebDavSyncScreen / BroadcastScreen / StaticScreens）保持一致：
 * `PageScaffold` + `SmallTitle` 分节 + `Card(surfaceContainerHighest)` 分组，
 * 行一律使用 miuix 官方 preference 组件（`SwitchPreference` / `ArrowPreference` /
 * `RadioButtonPreference` / `BasicComponent`），不手写 `Row` + `Text` + `Switch` 行，
 * 颜色也全部交给组件处理（选中态、禁用态由组件按 `MiuixTheme` 主题色渲染）。
 *
 * 选项按本项目的内置引擎能力裁剪：本地/在线引擎选择、本地模型入口、简体输出、
 * 录音静音、自动模式、在线插件与其网络授权、回落的外部语音输入法、录音权限。
 */
@Composable
fun VoiceInputSettingsScreen(
    onBack: (() -> Unit)?,
    onOpenModels: () -> Unit,
    onOpenPreprocessDebug: () -> Unit,
    onOpenProviderConfig: (String) -> Unit,
) {
    val (context, _) = rememberPageScope()
    val prefs = AppPrefs.getInstance().voice
    val kbdPrefs = AppPrefs.getInstance().keyboard

    // ManagedPreference 不是 Compose State：用版本号驱动重组（与 ManagedPrefsScreen 同一做法）。
    // 本页同时读 voice 与 keyboard 两个分类（preferredVoiceInput 属于 keyboard），
    // 监听器须在两个 provider 上都注册——provider 的 fireChange 只通知注册在它自己身上的监听器。
    val version = rememberPreferenceVersion(prefs, kbdPrefs)

    val enabled = remember(version) { prefs.voiceInputEnabled.getValue() }
    val useLocal = remember(version) { prefs.voiceUseLocal.getValue() }
    val simpleChinese = remember(version) { prefs.voiceSimpleChinese.getValue() }
    val muteDuringRecording = remember(version) { prefs.voiceMuteDuringRecording.getValue() }
    val modelId = remember(version) { prefs.voiceAsrModelId.getValue() }
    val permissionGranted by VoicePermissionState.granted.collectAsState()

    /** 内置在线识别平台（火山 / MiMo）；选中项 = 偏好，空则回落到第一个已配置的平台。 */
    val providers = OnlineAsrRegistry.providers
    val selectedProviderId = remember(version) {
        val saved = prefs.voiceOnlineProviderId.getValue()
        if (saved.isNotBlank()) saved
        else OnlineAsrRegistry.configured(context).firstOrNull()?.id ?: providers.firstOrNull()?.id.orEmpty()
    }
    val localReady = VoiceModelStore.isReady(context, modelId)
    // 外部语音输入法列表随系统设置变化，不做 remember，与上游 VoiceInputList 同口径
    val voiceImes = InputMethodUtil.listVoiceInputMethods()
    val preferredVoiceIme = kbdPrefs.preferredVoiceInput.getValue()
    // 未显式选择（空）时与 InputMethodUtil.findVoiceSubtype("") 一致，回落到第一个可用项
    val effectiveVoiceIme =
        preferredVoiceIme.ifBlank { voiceImes.firstOrNull()?.first?.id.orEmpty() }

    LaunchedEffect(Unit) {
        VoicePermissionState.refresh(context)
    }

    PageScaffold(
        title = stringResource(R.string.voice_input),
        onBack = onBack,
        contentBottomPadding = 24.dp,
    ) {
        item { AppSmallTitle(text = stringResource(R.string.voice_engine)) }
        item {
            SettingsCard {
                AppSwitchPreference(
                    title = stringResource(R.string.voice_input_enabled),
                    summary = stringResource(R.string.voice_input_enabled_summary),
                    checked = enabled,
                    onCheckedChange = { prefs.voiceInputEnabled.setValue(it) },
                )
                AppSwitchPreference(
                    title = stringResource(R.string.voice_use_local),
                    summary = stringResource(R.string.voice_use_local_summary),
                    checked = useLocal,
                    enabled = enabled,
                    onCheckedChange = { prefs.voiceUseLocal.setValue(it) },
                )
            }
        }

        if (!useLocal) {
            item { AppSmallTitle(text = stringResource(R.string.voice_online_provider)) }
            item {
                SettingsCard {
                    if (providers.isEmpty()) {
                        AppBasicComponent(title = stringResource(R.string.voice_online_provider_none))
                    } else {
                        providers.forEach { provider ->
                            val configured = provider.isConfigured(context)
                            val name = stringResource(provider.nameRes)
                            AppRadioButtonPreference(
                                title = name,
                                summary = if (configured) null
                                else stringResource(R.string.voice_provider_not_configured),
                                selected = provider.id == selectedProviderId,
                                // 平台配置与「当前是否启用语音输入」无关，行始终可点（选中项写入偏好）
                                onClick = { prefs.voiceOnlineProviderId.setValue(provider.id) },
                                endActions = {
                                    AppIconButton(
                                        onClick = {
                                            onOpenProviderConfig(provider.id)
                                        },
                                    ) {
                                        AppIcon(
                                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Tune),
                                            contentDescription = stringResource(R.string.voice_provider_settings),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        item { AppSmallTitle(text = stringResource(R.string.voice_models)) }
        item {
            SettingsCard {
                AppArrowPreference(
                    title = stringResource(R.string.voice_model_market),
                    summary = "$modelId · " + stringResource(
                        if (localReady) R.string.voice_model_state_ready
                        else R.string.voice_model_state_missing
                    ),
                    onClick = onOpenModels,
                )
            }
        }

        item { AppSmallTitle(text = stringResource(R.string.group_voice)) }
        item {
            SettingsCard {
                AppSwitchPreference(
                    title = stringResource(R.string.voice_simple_chinese),
                    checked = simpleChinese,
                    enabled = enabled,
                    onCheckedChange = { prefs.voiceSimpleChinese.setValue(it) },
                )
                AppSwitchPreference(
                    title = stringResource(R.string.voice_mute_during_recording),
                    checked = muteDuringRecording,
                    enabled = enabled,
                    onCheckedChange = { prefs.voiceMuteDuringRecording.setValue(it) },
                )
            }
        }

        item { AppSmallTitle(text = stringResource(R.string.voice_record_permission)) }
        item {
            SettingsCard {
                if (permissionGranted) {
                    AppBasicComponent(
                        title = stringResource(R.string.voice_record_permission),
                        summary = stringResource(R.string.voice_permission_granted),
                    )
                } else {
                    AppArrowPreference(
                        title = stringResource(R.string.voice_grant_permission),
                        summary = stringResource(R.string.voice_record_permission_missing),
                        onClick = { VoicePermissionHelper.requestRecordAudioPermission(context) },
                    )
                }
            }
        }

        item { AppSmallTitle(text = stringResource(R.string.voice_external_ime)) }
        item {
            SettingsCard {
                AppText(
                    text = stringResource(R.string.voice_external_ime_summary),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
                if (voiceImes.isEmpty()) {
                    AppBasicComponent(title = stringResource(R.string._not_available_))
                } else {
                    voiceImes.forEach { (info, _) ->
                        AppRadioButtonPreference(
                            title = info.loadLabel(context.packageManager).toString(),
                            selected = info.id == effectiveVoiceIme,
                            onClick = {
                                // 写入 keyboard 分类的偏好；本页监听器已同时注册在 kbdPrefs 上，
                                // 写入后 version 递增触发重组，无需手动 fireChange
                                kbdPrefs.preferredVoiceInput.setValue(info.id)
                            },
                        )
                    }
                }
            }
        }

        // 仅调试构建：整段语音预处理（VAD + 静音切除）的对比试听入口
        if (BuildConfig.DEBUG) {
            item { AppSmallTitle(text = stringResource(R.string.voice_preprocess_debug)) }
            item {
                SettingsCard {
                    AppArrowPreference(
                        title = stringResource(R.string.voice_preprocess_debug),
                        summary = stringResource(R.string.voice_preprocess_debug_summary),
                        onClick = onOpenPreprocessDebug,
                    )
                }
            }
        }
    }
}