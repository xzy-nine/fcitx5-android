/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.settings.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.bar.ToolbarLayout
import org.fcitx.fcitx5.android.input.bar.ToolbarMovableButton
import org.fcitx.fcitx5.android.input.bar.rememberToolbarVisuals
import org.fcitx.fcitx5.android.input.keyboard.ComposeKey
import org.fcitx.fcitx5.android.input.keyboard.ComposeKeyboardRows
import org.fcitx.fcitx5.android.input.keyboard.KeyInsets
import org.fcitx.fcitx5.android.input.keyboard.TextKeyboardLayout
import org.fcitx.fcitx5.android.input.keyboard.buildKeyboardVisuals
import org.fcitx.fcitx5.android.input.keyboard.gapRatioFromBlankPercent
import org.fcitx.fcitx5.android.input.keyboard.preferenceState

/** 把主题背景 Drawable 转为 Compose 可绘制的位图。 */
internal fun Drawable.toPreviewImageBitmap(): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null) return bitmap.asImageBitmap()
    val width = intrinsicWidth.coerceAtLeast(1)
    val height = intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    bounds = Rect(0, 0, width, height)
    draw(canvas)
    return bitmap.asImageBitmap()
}

/**
 * 设置页主题预览：按主题渲染 IME 的工具栏与文本键盘。
 *
 * 工具栏用 [rememberToolbarVisuals] 与 [ToolbarMovableButton] 渲染默认停靠按钮，键盘由
 * [TextKeyboardLayout] 经 [ComposeKeyboardRows] / [ComposeKey] 绘制；分体开关、缝隙比例与键盘
 * 视觉参数都来自键盘偏好，与 IME 键盘窗口一致。预览不提供动作与弹层回调；空格文案、回车动作
 * 图标、标点映射等运行时状态不在静态预览中呈现。[background] 用于自定义主题编辑页实时展示裁剪后的背景。
 */
@Composable
fun ThemePreviewContent(
    theme: Theme,
    background: Drawable? = null,
    modifier: Modifier = Modifier,
) {
    val prefs = remember { ThemeManager.prefs }
    val keyboardPrefs = remember { AppPrefs.getInstance().keyboard }
    val visuals = remember(
        theme,
        prefs.keyBorder.getValue(),
        prefs.keyBorderStroke.getValue(),
        prefs.keyRippleEffect.getValue(),
        prefs.keyRadius.getValue(),
        prefs.keyHorizontalMargin.getValue(),
        prefs.keyVerticalMargin.getValue(),
    ) {
        buildKeyboardVisuals(
            theme = theme,
            landscape = false,
            bordered = prefs.keyBorder.getValue(),
            borderStroke = prefs.keyBorderStroke.getValue(),
            rippled = prefs.keyRippleEffect.getValue(),
            keyRadius = prefs.keyRadius.getValue(),
            keyHorizontalMargin = prefs.keyHorizontalMargin.getValue(),
            keyHorizontalMarginLandscape = prefs.keyHorizontalMarginLandscape.getValue(),
            keyVerticalMargin = prefs.keyVerticalMargin.getValue(),
            keyVerticalMarginLandscape = prefs.keyVerticalMarginLandscape.getValue(),
        )
    }
    val split = keyboardPrefs.splitKeyboard.preferenceState()
    val blankRatio = keyboardPrefs.splitKeyboardBlankRatio.preferenceState()
    val gapRatio = gapRatioFromBlankPercent(blankRatio)
    val toolbarVisuals = rememberToolbarVisuals()
    val drawable = remember(theme, background, visuals.bordered) {
        background ?: theme.backgroundDrawable(visuals.bordered)
    }
    val image = remember(drawable) { drawable.toPreviewImageBitmap() }
    Box(modifier) {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolbarLayout.DEFAULT.docked.forEach { button ->
                ToolbarMovableButton(
                    button = button,
                    contentColor = toolbarVisuals.iconColor,
                    splitKeyboardEnabled = split,
                    onClick = {},
                )
            }
        }
        ComposeKeyboardRows(
            rows = TextKeyboardLayout,
            modifier = Modifier.fillMaxSize(),
            split = split,
            gapRatio = gapRatio,
            visuals = visuals,
        ) { keyId, def, insets: KeyInsets, keyModifier ->
            ComposeKey(
                def = def,
                keyId = keyId,
                modifier = keyModifier,
                visuals = visuals,
                insets = insets,
            )
        }
    }
}
