/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TabRowColors
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassTabRow

/** App 系列纵向分隔线，委托 Miuix `VerticalDivider`。 */
@Composable
fun AppVerticalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = top.yukonga.miuix.kmp.basic.DividerDefaults.Thickness,
    color: Color = top.yukonga.miuix.kmp.basic.DividerDefaults.DividerColor,
) {
    VerticalDivider(modifier = modifier, thickness = thickness, color = color)
}

/**
 * App 系列标签栏。
 *
 * 默认形态委托 Miuix `TabRow`；[glass] 为 true 时走毛玻璃形态，委托 `GlassTabRow`，
 * 由 [backdrop] 采样页面内容；此时 [colors] 仅作用于默认形态。
 */
@Composable
fun AppTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    colors: TabRowColors = TabRowDefaults.tabRowColors(),
    glass: Boolean = false,
    backdrop: Backdrop? = null,
) {
    if (glass) {
        GlassTabRow(
            tabs = tabs,
            selectedIndex = selectedTabIndex,
            onSelect = onTabSelected,
            backdrop = backdrop,
            modifier = modifier,
        )
    } else {
        TabRow(
            tabs = tabs,
            selectedTabIndex = selectedTabIndex,
            onTabSelected = onTabSelected,
            modifier = modifier,
            colors = colors,
        )
    }
}
