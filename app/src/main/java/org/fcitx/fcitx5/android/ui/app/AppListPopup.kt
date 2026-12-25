/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils

/**
 * App 系列锚点式列表弹层，委托 Miuix `OverlayListPopup` + `ListPopupColumn`。
 *
 * 需由 `Scaffold` 提供 `popupHost`；[renderInRootScaffold] 为 true 时由根 Scaffold 渲染。
 * 每行用 [AppPopupRow] 或 [AppDropdownItem] 渲染。
 */
@Composable
fun AppListPopup(
    show: Boolean,
    positionProvider: PopupPositionProvider,
    onDismissRequest: () -> Unit,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.TopStart,
    enableWindowDim: Boolean = true,
    renderInRootScaffold: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    OverlayListPopup(
        show = show,
        popupPositionProvider = positionProvider,
        alignment = alignment,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        renderInRootScaffold = renderInRootScaffold,
    ) {
        ListPopupColumn { content() }
    }
}

/**
 * App 系列列表弹层中的一行。
 *
 * 使用 Miuix `DropdownItem` + `DropdownImpl(item, ...)` 渲染；支持图标、摘要、选中态与禁用态。
 * [onClick] 由调用方决定是否在点击后关闭弹层。
 */
@Composable
fun AppPopupRow(
    item: AppDropdownItem,
    optionSize: Int,
    index: Int,
    onClick: () -> Unit = {},
) {
    val miuixItem = DropdownItem(
        text = item.text,
        enabled = item.enabled,
        selected = item.selected,
        icon = item.icon,
        summary = item.summary,
    )
    DropdownImpl(
        item = miuixItem,
        optionSize = optionSize,
        isSelected = item.selected,
        index = index,
        enabled = item.enabled,
        onSelectedIndexChange = { onClick() },
    )
}

/**
 * App 系列列表弹层中的一行（纯文字便捷重载）。
 */
@Composable
fun AppPopupRow(
    text: String,
    optionSize: Int,
    index: Int,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    AppPopupRow(
        item = AppDropdownItem(
            text = text,
            enabled = enabled,
            selected = selected,
        ),
        optionSize = optionSize,
        index = index,
        onClick = onClick,
    )
}

/**
 * App 系列自绘弹层。
 *
 * 外壳走 Miuix `MiuixPopupUtils.PopupLayout`；[renderInRootScaffold] 决定渲进根 Scaffold 还是当前 Scaffold。
 */
@Composable
fun AppPopupPanel(
    visible: MutableState<Boolean>,
    onDismissRequest: () -> Unit,
    enterTransition: EnterTransition? = null,
    exitTransition: ExitTransition? = null,
    enableWindowDim: Boolean = true,
    enableBackHandler: Boolean = true,
    renderInRootScaffold: Boolean = true,
    content: @Composable () -> Unit,
) {
    MiuixPopupUtils.PopupLayout(
        visible = visible,
        enterTransition = enterTransition,
        exitTransition = exitTransition,
        enableWindowDim = enableWindowDim,
        enableBackHandler = enableBackHandler,
        renderInRootScaffold = renderInRootScaffold,
    ) {
        content()
    }
}

/** App 系列列表弹层选项模型：文字、启用、选中、图标、摘要与点击回调。 */
data class AppDropdownItem(
    val text: String,
    val enabled: Boolean = true,
    val selected: Boolean = false,
    val icon: (@Composable (Modifier) -> Unit)? = null,
    val summary: String? = null,
    val onClick: (() -> Unit)? = null,
)

/** 将 [AppDropdownItem] 转为 Miuix `DropdownItem`。 */
internal fun AppDropdownItem.toDropdownItem(): DropdownItem =
    DropdownItem(
        text = text,
        enabled = enabled,
        selected = selected,
        onClick = onClick,
        icon = icon,
        summary = summary,
    )

/** 将一组 [AppDropdownItem] 转为单个 Miuix `DropdownEntry`。 */
internal fun List<AppDropdownItem>.toDropdownEntry(): DropdownEntry =
    DropdownEntry(items = map { it.toDropdownItem() })

/** 将多组 [AppDropdownItem] 转为 Miuix `DropdownEntry` 列表。 */
internal fun List<List<AppDropdownItem>>.toDropdownEntries(): List<DropdownEntry> =
    map { it.toDropdownEntry() }


