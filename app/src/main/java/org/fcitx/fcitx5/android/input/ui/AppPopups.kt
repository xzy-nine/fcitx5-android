/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils

/**
 * IME 内弹层的统一入口。
 *
 * 调用方经由这里创建 IME 内的弹层。
 */
object AppPopups {

    /** 弹层的默认外部边距：比 miuix 设置页更紧凑，适配 IME 较矮的窗口。 */
    val DefaultOutsideMargin = DpSize(16.dp, 16.dp)

    /** 弹层的默认内部边距。 */
    val DefaultInsideMargin = DpSize(24.dp, 20.dp)
}

/**
 * 模态弹层。
 *
 * 集中管理边距，标题与正文之外的内容由 [content] 提供。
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
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
        outsideMargin = AppPopups.DefaultOutsideMargin,
        insideMargin = AppPopups.DefaultInsideMargin,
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
    OverlayListPopup(
        show = show,
        popupPositionProvider = positionProvider,
        alignment = alignment,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest,
        renderInRootScaffold = renderInRootScaffold,
    ) {
        ListPopupColumn { content() }
    }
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
    DropdownImpl(
        text = text,
        optionSize = optionSize,
        isSelected = selected,
        index = index,
        onSelectedIndexChange = onSelectedIndexChange,
    )
}

/**
 * 自绘弹层。
 *
 * 用于内容形态不接近 miuix 现成组件的场景，外壳走 miuix 弹层机制。
 * （进出场动画、压暗、返回键、宿主归属），内容完全自绘。
 *
 * [renderInRootScaffold] 决定渲进根 Scaffold 还是当前 Scaffold：同一棵组合内有多层弹层时，
 * 低层弹层留在本地宿主，高层进根宿主。
 *
 * @param visible 显示状态（需要可变，弹层内部会回写）。
 * @param enterTransition 进入动画；null 用 miuix 默认。
 * @param exitTransition 退出动画；null 用 miuix 默认。
 * @param enableWindowDim 是否压暗；默认开启，保留 miuix 弹层的阴影与层次。
 * @param renderInRootScaffold 是否渲进根 Scaffold。
 * @param content 自绘内容。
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
    // 关闭请求统一走 visible 回写：弹层据此播退出动画，而不是被父级直接移出组合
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
 * 当前组合树的 Snackbar 宿主状态。
 *
 * 由 [AppSnackbarHost] 的调用方（`Scaffold` 的 `snackbarHost` 槽）提供，供子树经
 * [rememberAppSnackbar] 取用。默认 null：未提供宿主的组合里调用 showSnackbar 会静默无效，
 * 而不是抛异常 —— 弹层在 IME 里是可选能力，缺宿主不应影响打字。
 */
val LocalAppSnackbarHost = compositionLocalOf<SnackbarHostState?> { null }

/**
 * Snackbar 宿主。
 *
 * 放进 `Scaffold` 的 `snackbarHost` 槽：由 Scaffold 负责它在窗口底部的定位与避让，
 * 调用方不必自己算偏移。
 */
@Composable
fun AppSnackbarHost(
    state: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(state = state, modifier = modifier)
}

/**
 * 取当前组合树的 Snackbar 宿主状态；未提供时返回 null。
 *
 * 调用方据此决定是否要弹 Snackbar。
 */
@Composable
fun rememberAppSnackbar(): SnackbarHostState? = LocalAppSnackbarHost.current
