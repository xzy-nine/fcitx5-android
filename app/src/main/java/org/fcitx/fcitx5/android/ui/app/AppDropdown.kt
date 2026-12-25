/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.menu.OverlayDropdownMenu
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.OverlaySpinnerPreference

/**
 * App 系列下拉选择偏好，委托 Miuix `OverlayDropdownPreference`。
 *
 * 需由 `Scaffold` 提供 `popupHost`；`renderInRootScaffold` 默认 true。
 * 选项来自 `List<String>`（字符串列表）或 `List<AppDropdownItem>`（带图标/摘要）。
 * [glass] 为 true 时走毛玻璃形态，委托 `GlassDropdownPreference`，由 [backdrop] 采样页面内容；
 * 此时 [maxHeight] 与 [startAction] 仅作用于默认形态。
 */
@Composable
fun AppDropdownPreference(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    showValue: Boolean = true,
    renderInRootScaffold: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues? = null,
    maxHeight: Dp? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    glass: Boolean = false,
    backdrop: Backdrop? = null,
) {
    if (glass) {
        GlassDropdownPreference(
            onSelectedIndexChange = onSelectedIndexChange,
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            backdrop = backdrop,
            modifier = modifier,
            enabled = enabled,
            showValue = showValue,
            renderInRootScaffold = renderInRootScaffold,
            summary = summary,
            insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
            onExpandedChange = onExpandedChange,
        )
    } else {
        OverlayDropdownPreference(
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            modifier = modifier,
            summary = summary,
            enabled = enabled,
            showValue = showValue,
            renderInRootScaffold = renderInRootScaffold,
            startAction = startAction,
            bottomAction = bottomAction,
            insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
            maxHeight = maxHeight,
            onExpandedChange = onExpandedChange,
            onSelectedIndexChange = onSelectedIndexChange,
        )
    }
}

/** App 系列下拉选择偏好（选项带图标/摘要，委托 Miuix `OverlaySpinnerPreference`）。 */
@Composable
fun AppSpinnerPreference(
    items: List<AppDropdownItem>,
    selectedIndex: Int,
    title: String,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    showValue: Boolean = true,
    renderInRootScaffold: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues? = null,
    maxHeight: Dp? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    OverlaySpinnerPreference(
        items = items.map { it.toDropdownItem() },
        selectedIndex = selectedIndex,
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        showValue = showValue,
        renderInRootScaffold = renderInRootScaffold,
        startAction = startAction,
        bottomAction = bottomAction,
        insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
        maxHeight = maxHeight,
        onExpandedChange = onExpandedChange,
        onSelectedIndexChange = onSelectedIndexChange,
    )
}

/** App 系列下拉动作菜单，委托 Miuix `OverlayDropdownMenu`（分组由 `List<List<AppDropdownItem>>` 表达）。 */
@Composable
fun AppDropdownMenu(
    entries: List<List<AppDropdownItem>>,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    renderInRootScaffold: Boolean = true,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    OverlayDropdownMenu(
        entries = entries.toDropdownEntries(),
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        renderInRootScaffold = renderInRootScaffold,
        onExpandedChange = onExpandedChange,
    )
}

/** App 系列带图标触发按钮的下拉菜单，委托 Miuix `OverlayIconDropdownMenu`。 */
@Composable
fun AppIconDropdownMenu(
    entries: List<AppDropdownItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    renderInRootScaffold: Boolean = true,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    OverlayIconDropdownMenu(
        entry = entries.toDropdownEntry(),
        modifier = modifier,
        enabled = enabled,
        renderInRootScaffold = renderInRootScaffold,
        onExpandedChange = onExpandedChange,
        content = content,
    )
}
