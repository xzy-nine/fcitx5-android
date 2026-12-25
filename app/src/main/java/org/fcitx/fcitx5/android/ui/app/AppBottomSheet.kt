/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet

/**
 * App 系列底部弹层。
 *
 * 默认形态委托 Miuix `OverlayBottomSheet`；[glass] 为 true 时走毛玻璃形态，委托 `GlassBottomSheet`，
 * 由 [backdrop] 采样页面内容。
 * 需由 `Scaffold` 提供 `popupHost`；[renderInRootScaffold] 为 true 时由根 Scaffold 渲染。
 * 隐藏动画完成后经 [onDismissFinished] 通知调用方移除组合。
 *
 * @param show 是否显示。
 * @param title 标题；null 表示无标题。
 * @param onDismissRequest 请求关闭。
 * @param onDismissFinished 隐藏动画完成回调。
 * @param renderInRootScaffold 是否在根 Scaffold 渲染。
 * @param glass 是否使用毛玻璃形态。
 * @param backdrop 毛玻璃采样的页面背景；null 使用不透明回退底色。
 * @param modifier 弹层修饰符。
 * @param enableWindowDim 是否压暗背景。
 * @param content 主体内容；毛玻璃形态的顶部标题内边距由 `progressiveBlur` 决定，默认 0.dp。
 */
@Composable
fun AppBottomSheet(
    show: Boolean,
    title: String? = null,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    renderInRootScaffold: Boolean = true,
    modifier: Modifier = Modifier,
    enableWindowDim: Boolean = true,
    glass: Boolean = false,
    backdrop: Backdrop? = null,
    content: @Composable () -> Unit,
) {
    if (glass) {
        GlassBottomSheet(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = backdrop,
            modifier = modifier,
            enableWindowDim = enableWindowDim,
            renderInRootScaffold = renderInRootScaffold,
            onDismissFinished = onDismissFinished,
            title = title,
            content = { content() },
        )
    } else {
        OverlayBottomSheet(
            show = show,
            modifier = modifier,
            title = title,
            enableWindowDim = enableWindowDim,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            renderInRootScaffold = renderInRootScaffold,
            content = content,
        )
    }
}
