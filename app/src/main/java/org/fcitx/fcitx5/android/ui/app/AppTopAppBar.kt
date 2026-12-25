/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * App 系列顶栏。
 *
 * 默认形态委托 Miuix `TopAppBar`；[glass] 为 true 时走毛玻璃形态，委托 `GlassTopAppBar`，
 * 由 [backdrop] 采样页面内容、[isContentScrolled] 驱动滚动态，此时忽略 [color] 与 [titleColor]。
 */
@Composable
fun AppTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.surface,
    titleColor: Color = MiuixTheme.colorScheme.onSurface,
    scrollBehavior: ScrollBehavior? = null,
    glass: Boolean = false,
    backdrop: Backdrop? = null,
    isContentScrolled: Boolean = false,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (glass) {
        GlassTopAppBar(
            title = title,
            isContentScrolled = isContentScrolled,
            modifier = modifier,
            backdrop = backdrop,
            scrollBehavior = scrollBehavior,
            navigationIcon = navigationIcon,
            actions = actions,
        )
    } else {
        TopAppBar(
            title = title,
            modifier = modifier,
            color = color,
            titleColor = titleColor,
            scrollBehavior = scrollBehavior,
            navigationIcon = navigationIcon,
            actions = actions,
        )
    }
}

/** App 系列横向分隔线，委托 Miuix `HorizontalDivider`。 */
@Composable
fun AppHorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: androidx.compose.ui.unit.Dp = top.yukonga.miuix.kmp.basic.DividerDefaults.Thickness,
    color: Color = top.yukonga.miuix.kmp.basic.DividerDefaults.DividerColor,
) {
    top.yukonga.miuix.kmp.basic.HorizontalDivider(modifier = modifier, thickness = thickness, color = color)
}
