/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import org.fcitx.fcitx5.android.ui.app.AppDialog as SharedAppDialog
import org.fcitx.fcitx5.android.ui.app.AppListPopup as SharedAppListPopup
import org.fcitx.fcitx5.android.ui.app.AppPopupRow as SharedAppPopupRow
import org.fcitx.fcitx5.android.ui.app.AppPopups as SharedAppPopups
import org.fcitx.fcitx5.android.ui.app.AppDropdownItem
import org.fcitx.fcitx5.android.ui.app.AppSnackbarHost as SharedAppSnackbarHost
import org.fcitx.fcitx5.android.ui.app.rememberAppSnackbar as sharedRememberAppSnackbar

/**
 * IME 内弹层的统一入口。
 *
 * 调用方经由这里创建 IME 内的弹层；边距与共享 App 系列同一口径。
 */
object AppPopups {

    /** 弹层的默认外部边距：比 miuix 设置页更紧凑，适配 IME 较矮的窗口。 */
    val DefaultOutsideMargin = SharedAppPopups.DefaultOutsideMargin

    /** 弹层的默认内部边距。 */
    val DefaultInsideMargin = SharedAppPopups.DefaultInsideMargin
}

/**
 * 模态弹层，委托共享 [SharedAppDialog]。
 *
 * @param show 是否显示。**始终组合、只切本参数** —— 按状态条件包裹组件会让隐藏动画被跳过。
 * @param title 标题；null 表示无标题。
 * @param summary 正文；null 表示无正文。
 * @param onDismissRequest 请求关闭（点外部或返回）。
 * @param renderInRootScaffold 是否在根 Scaffold 渲染。
 * @param content 主体内容，通常是若干按钮。
 */
@Composable
fun AppDialog(
    show: Boolean,
    title: String?,
    summary: String? = null,
    onDismissRequest: () -> Unit,
    renderInRootScaffold: Boolean = true,
    content: @Composable () -> Unit,
) {
    SharedAppDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
        renderInRootScaffold = renderInRootScaffold,
        content = content,
    )
}

/**
 * 锚点式列表弹层。
 *
 * 用于「点某个格子后在它附近弹出选项列表」的形态。内容以 [ListPopupColumn] 承载，
 * 每行用 [AppPopupRow] 渲染。
 *
 * @param show 是否显示。
 * @param positionProvider 锚点定位策略；调用方自行决定对齐方式。
 * @param onDismissRequest 请求关闭。
 * @param enableWindowDim 是否压暗背景。
 * @param renderInRootScaffold 是否在根 Scaffold 渲染。
 * @param content 列表内容，通常是一串 [AppPopupRow]。
 */
@Composable
fun AppListPopup(
    show: Boolean,
    positionProvider: PopupPositionProvider,
    onDismissRequest: () -> Unit,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.TopStart,
    enableWindowDim: Boolean = true,
    renderInRootScaffold: Boolean = true,
    content: @Composable () -> Unit,
) {
    SharedAppListPopup(
        show = show,
        positionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        alignment = alignment,
        enableWindowDim = enableWindowDim,
        renderInRootScaffold = renderInRootScaffold,
    ) { content() }
}

/**
 * 列表弹层里的一行。
 *
 * 集中行渲染：调用方只给文字与选中态，行高、按下反馈与配色由 miuix 默认值决定。
 */
@Composable
fun AppPopupRow(
    text: String,
    optionSize: Int,
    index: Int,
    selected: Boolean = false,
    onSelectedIndexChange: (Int) -> Unit,
) {
    SharedAppPopupRow(
        item = AppDropdownItem(text = text, selected = selected),
        optionSize = optionSize,
        index = index,
        onClick = { onSelectedIndexChange(index) },
    )
}

/**
 * 供自绘弹层复用的内边距。
 *
 * 与 [AppPopups] 的边距保持同一口径。
 */
@Composable
fun AppPopupContentPadding(): PaddingValues = PaddingValues(
    horizontal = AppPopups.DefaultInsideMargin.width,
    vertical = AppPopups.DefaultInsideMargin.height,
)

/**
 * 当前组合树的 Snackbar 宿主状态（委托共享 [org.fcitx.fcitx5.android.ui.app.LocalAppSnackbarHost]）。
 */
val LocalAppSnackbarHost = org.fcitx.fcitx5.android.ui.app.LocalAppSnackbarHost

/**
 * Snackbar 宿主，委托共享 [org.fcitx.fcitx5.android.ui.app.AppSnackbarHost]。
 */
@Composable
fun AppSnackbarHost(
    state: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SharedAppSnackbarHost(state = state, modifier = modifier)
}

/**
 * 取当前组合树的 Snackbar 宿主状态；未提供时返回 null。
 */
@Composable
fun rememberAppSnackbar(): SnackbarHostState? = sharedRememberAppSnackbar()
