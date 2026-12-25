/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.settings.theme

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeColors
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.ui.app.AppArrowPreference
import org.fcitx.fcitx5.android.ui.app.AppBasicComponent
import org.fcitx.fcitx5.android.ui.app.AppCard
import org.fcitx.fcitx5.android.ui.app.AppColorPalette
import org.fcitx.fcitx5.android.ui.app.AppColorPicker
import org.fcitx.fcitx5.android.ui.app.AppConfirmButtons
import org.fcitx.fcitx5.android.ui.app.AppDialog
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppScaffold
import org.fcitx.fcitx5.android.ui.app.AppSliderPreference
import org.fcitx.fcitx5.android.ui.app.AppSmallTitle
import org.fcitx.fcitx5.android.ui.app.AppSwitchPreference
import org.fcitx.fcitx5.android.ui.app.AppText
import org.fcitx.fcitx5.android.ui.app.AppTopAppBar
import org.fcitx.fcitx5.android.utils.DarkenColorFilter
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 主题颜色字段的中文/英文标签。 */
private val colorFieldLabels = listOf(
    "背景色" to "backgroundColor",
    "工具栏色" to "barColor",
    "键盘底色" to "keyboardColor",
    "普通键背景" to "keyBackgroundColor",
    "普通键文字" to "keyTextColor",
    "候选文字" to "candidateTextColor",
    "候选标签" to "candidateLabelColor",
    "候选注释" to "candidateCommentColor",
    "功能键背景" to "altKeyBackgroundColor",
    "功能键文字" to "altKeyTextColor",
    "强调键背景" to "accentKeyBackgroundColor",
    "强调键文字" to "accentKeyTextColor",
    "按键高亮" to "keyPressHighlightColor",
    "按键阴影" to "keyShadowColor",
    "弹层背景" to "popupBackgroundColor",
    "弹层文字" to "popupTextColor",
    "空格键" to "spaceBarColor",
    "分隔线" to "dividerColor",
    "剪贴板条目" to "clipboardEntryColor",
    "通用激活背景" to "genericActiveBackgroundColor",
    "通用激活前景" to "genericActiveForegroundColor",
)

/**
 * 自定义主题编辑页的 Compose 内容。
 *
 * 由 [CustomThemeActivity] 承载：Activity 负责背景裁剪、结果回传与保存后的主题落盘，
 * 本组合负责预览、深色键/亮度调节、删除确认与 21 个主题颜色的取色编辑。
 */
@Composable
fun CustomThemeEditorContent(
    theme: Theme.Custom,
    previewDrawable: Drawable?,
    previewBitmap: Bitmap?,
    newCreated: Boolean,
    saving: Boolean,
    onThemeChange: (Theme.Custom) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onDarkKeysChange: (Boolean) -> Unit,
    onRecrop: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val hasBackground = theme.backgroundImage != null
    var brightness by remember { mutableIntStateOf(theme.backgroundImage?.brightness ?: 70) }
    var darkKeys by remember { mutableStateOf(theme.isDark) }
    var pendingDelete by remember { mutableStateOf(false) }
    var editingColorIndex by remember { mutableStateOf<Int?>(null) }
    var editColor by remember { mutableStateOf(Color.Unspecified) }
    var colors by remember(theme.colors) { mutableStateOf(theme.colors) }
    val scrollState = rememberScrollState()

    fun applyColors(updated: ThemeColors) {
        colors = updated
        onThemeChange(theme.copy(colors = updated))
    }

    AppScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AppTopAppBar(
                title = stringResource(if (newCreated) R.string.new_theme else R.string.edit_theme),
                navigationIcon = {
                    AppIconButton(onClick = onCancel, tooltip = stringResource(R.string.cancel)) {
                        AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Back), contentDescription = null)
                    }
                },
                actions = {
                    if (!newCreated) {
                        AppIconButton(onClick = { pendingDelete = true }, tooltip = stringResource(R.string.delete_theme)) {
                            AppIcon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Delete),
                                contentDescription = null,
                                tint = Color(0xFFEF5350),
                            )
                        }
                    }
                    AppIconButton(onClick = onSave, enabled = !saving, tooltip = stringResource(R.string.save)) {
                        AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Ok), contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (saving) {
                org.fcitx.fcitx5.android.ui.app.AppLinearProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
            }
            // 预览
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    ThemePreviewContent(theme = theme, background = previewDrawable)
                }
            }
            if (hasBackground) {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    AppArrowPreference(
                        title = stringResource(R.string.recrop_image),
                        summary = if (newCreated) null else stringResource(R.string.recrop_image),
                        onClick = onRecrop,
                    )
                    AppSwitchPreference(
                        title = stringResource(R.string.dark_keys),
                        checked = darkKeys,
                        onCheckedChange = { checked ->
                            darkKeys = checked
                            onDarkKeysChange(checked)
                        },
                    )
                    AppSliderPreference(
                        title = stringResource(R.string.brightness),
                        value = brightness.toFloat(),
                        onValueChange = { value ->
                            brightness = value.toInt()
                            onBrightnessChange(brightness)
                        },
                        valueText = "$brightness%",
                        valueRange = 0f..100f,
                        steps = 99,
                    )
                }
            }
            AppSmallTitle(text = "主题颜色")
            AppCard(modifier = Modifier.fillMaxWidth()) {
                colors.editableFields.forEach { (index, _) ->
                    val argb = colors.editableFields[index].third(colors)
                    val label = colorFieldLabels.getOrElse(index) { index.toString() to "" }.first
                    AppBasicComponent(
                        title = label,
                        summary = "#%08X".format(argb),
                        onClick = {
                            editingColorIndex = index
                            editColor = Color(argb)
                        },
                        startAction = {
                            Box(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb)),
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // 颜色编辑弹层：色板 + 精确取色器
    editingColorIndex?.let { index ->
        AppDialog(
            show = true,
            title = colorFieldLabels.getOrElse(index) { index.toString() to "" }.first,
            onDismissRequest = { editingColorIndex = null },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AppColorPalette(
                    color = editColor,
                    onColorChanged = { editColor = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                AppColorPicker(
                    color = editColor,
                    onColorChanged = { editColor = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                AppConfirmButtons(
                    onCancel = { editingColorIndex = null },
                    onConfirm = {
                        val argb = editColor.toArgbInt()
                        applyColors(colors.withColor(index, argb))
                        editingColorIndex = null
                    },
                )
            }
        }
    }

    AppDialog(
        show = pendingDelete,
        title = stringResource(R.string.delete_theme),
        summary = stringResource(R.string.delete_theme_msg, theme.name),
        onDismissRequest = { pendingDelete = false },
    ) {
        AppConfirmButtons(
            onCancel = { pendingDelete = false },
            onConfirm = {
                pendingDelete = false
                onDelete()
            },
        )
    }
}

/** Compose `Color` 转 ARGB `Int`。 */
private fun Color.toArgbInt(): Int = android.graphics.Color.argb(
    (alpha * 255f + 0.5f).toInt(),
    (red * 255f + 0.5f).toInt(),
    (green * 255f + 0.5f).toInt(),
    (blue * 255f + 0.5f).toInt(),
)