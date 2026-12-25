/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton

/**
 * App 系列图标按钮，委托 Miuix `IconButton`。
 *
 * [glass] 为 true 时走毛玻璃形态，委托 `GlassIconButton`：直径取 [minWidth]，由 [backdrop] 采样页面内容；
 * [backgroundColor]、[cornerRadius]、[minHeight] 仅作用于默认形态。
 * [tooltip] 非空时外包 [AppTooltip]，为仅图标动作提供长按/悬停提示。
 */
@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    holdDownState: Boolean = false,
    backgroundColor: Color = Color.Unspecified,
    cornerRadius: Dp = IconButtonDefaults.CornerRadius,
    minHeight: Dp = IconButtonDefaults.MinHeight,
    minWidth: Dp = IconButtonDefaults.MinWidth,
    glass: Boolean = false,
    backdrop: Backdrop? = null,
    tooltip: String? = null,
    content: @Composable () -> Unit,
) {
    val button: @Composable () -> Unit = {
        if (glass) {
            GlassIconButton(
                onClick = onClick,
                modifier = modifier,
                backdrop = backdrop,
                size = minWidth,
                content = content,
            )
        } else {
            IconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                holdDownState = holdDownState,
                backgroundColor = backgroundColor,
                cornerRadius = cornerRadius,
                minHeight = minHeight,
                minWidth = minWidth,
                content = content,
            )
        }
    }
    if (tooltip != null) {
        AppTooltip(text = tooltip) { button() }
    } else {
        button()
    }
}

/** App 系列文字按钮，委托 Miuix `TextButton`。 */
@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: TextButtonColors = ButtonDefaults.textButtonColors(),
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
) {
    TextButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
    )
}

/** App 系列普通按钮，委托 Miuix `Button`。 */
@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    colors: top.yukonga.miuix.kmp.basic.ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    top.yukonga.miuix.kmp.basic.Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        colors = colors,
        content = content,
    )
}
