/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * App 系列模态弹层。
 *
 * 默认形态委托 Miuix `OverlayDialog`，集中管理边距；[glass] 为 true 时走毛玻璃形态，
 * 委托 `GlassDialog`，由 [backdrop] 采样页面内容。两种形态都需由根 `Scaffold` 提供 `popupHost`，
 * 始终组合、只切 [show]，隐藏动画不会被跳过。
 *
 * @param show 是否显示。
 * @param title 标题；null 表示无标题。
 * @param summary 正文；null 表示无正文。
 * @param onDismissRequest 请求关闭（点外部或返回）。
 * @param glass 是否使用毛玻璃形态。
 * @param backdrop 毛玻璃采样的页面背景；null 使用不透明回退底色。
 * @param renderInRootScaffold 是否在根 Scaffold 渲染；嵌套弹层统一走根宿主。
 * @param onDismissFinished 隐藏动画完成回调。
 * @param enableWindowDim 是否压暗背景。
 * @param content 主体内容，通常是 [AppConfirmButtons]、[AppGlassDialogButtons] 或输入控件；毛玻璃形态的按钮行用后者。
 */
@Composable
fun AppDialog(
    show: Boolean,
    title: String?,
    summary: String? = null,
    onDismissRequest: () -> Unit,
    renderInRootScaffold: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    enableWindowDim: Boolean = true,
    glass: Boolean = false,
    backdrop: Backdrop? = null,
    content: @Composable () -> Unit,
) {
    if (glass) {
        GlassDialog(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = backdrop,
            enableWindowDim = enableWindowDim,
            renderInRootScaffold = renderInRootScaffold,
            title = title,
            summary = summary,
            onDismissFinished = onDismissFinished,
            content = content,
        )
    } else {
        OverlayDialog(
            show = show,
            title = title,
            summary = summary,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            enableWindowDim = enableWindowDim,
            outsideMargin = AppPopups.DefaultOutsideMargin,
            insideMargin = AppPopups.DefaultInsideMargin,
            renderInRootScaffold = renderInRootScaffold,
            content = content,
        )
    }
}

/**
 * 弹层底部等宽的取消/确认按钮行。
 *
 * @param onCancel 取消动作。
 * @param onConfirm 确认动作。
 * @param modifier 行修饰符；默认撑满可用宽度。
 * @param cancelText 取消按钮文案。
 * @param confirmText 确认按钮文案。
 * @param confirmEnabled 确认按钮是否可用。
 * @param confirmColors 确认按钮配色；默认主色文字按钮。
 */
@Composable
fun AppConfirmButtons(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    cancelText: String = stringResource(R.string.cancel),
    confirmText: String = stringResource(R.string.ok),
    confirmEnabled: Boolean = true,
    confirmColors: TextButtonColors = ButtonDefaults.textButtonColorsPrimary(),
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        TextButton(
            text = cancelText,
            onClick = onCancel,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            text = confirmText,
            onClick = onConfirm,
            modifier = Modifier.weight(1f),
            enabled = confirmEnabled,
            colors = confirmColors,
        )
    }
}

/**
 * 毛玻璃弹层的取消/确认按钮行，配合 [AppDialog] 的 `glass = true` 形态使用。
 *
 * 两个 [GlassDialogButton] 等宽排列，复用 `GlassDialog` 的材质表面，不单独采样或模糊。
 * 确认键使用 `GlassDialogButtonRole.Primary`，取消键使用 `GlassDialogButtonRole.Normal`。
 *
 * @param onCancel 取消动作。
 * @param onConfirm 确认动作。
 * @param modifier 行修饰符；默认撑满可用宽度。
 * @param cancelText 取消按钮文案。
 * @param confirmText 确认按钮文案。
 * @param confirmEnabled 确认按钮是否可用。
 */
@Composable
fun AppGlassDialogButtons(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    cancelText: String = stringResource(R.string.cancel),
    confirmText: String = stringResource(R.string.ok),
    confirmEnabled: Boolean = true,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        GlassDialogButton(
            onClick = onCancel,
            modifier = Modifier.weight(1f),
            role = GlassDialogButtonRole.Normal,
        ) {
            Text(
                text = cancelText,
                style = MiuixTheme.textStyles.button,
                textAlign = TextAlign.Center,
            )
        }
        GlassDialogButton(
            onClick = onConfirm,
            modifier = Modifier.weight(1f),
            enabled = confirmEnabled,
            role = GlassDialogButtonRole.Primary,
        ) {
            Text(
                text = confirmText,
                style = MiuixTheme.textStyles.button,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * 确认类弹层：标题 + 可选正文 + 取消/确认两键。
 *
 * @param show 是否显示。
 * @param title 标题。
 * @param summary 正文。
 * @param onConfirm 确认动作；调用方负责关闭。
 * @param onDismissRequest 取消或点外部/返回。
 * @param confirmText 确认按钮文案。
 * @param dismissText 取消按钮文案。
 * @param confirmEnabled 确认按钮是否可用。
 * @param glass 是否使用毛玻璃形态；为 true 时按钮行改用 [AppGlassDialogButtons]。
 * @param backdrop 毛玻璃采样的页面背景。
 */
@Composable
fun AppConfirmDialog(
    show: Boolean,
    title: String,
    summary: String? = null,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    confirmText: String = stringResource(R.string.ok),
    dismissText: String = stringResource(R.string.cancel),
    confirmEnabled: Boolean = true,
    glass: Boolean = false,
    backdrop: Backdrop? = null,
) {
    AppDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
        glass = glass,
        backdrop = backdrop,
    ) {
        if (glass) {
            AppGlassDialogButtons(
                onCancel = onDismissRequest,
                onConfirm = onConfirm,
                confirmText = confirmText,
                cancelText = dismissText,
                confirmEnabled = confirmEnabled,
            )
        } else {
            AppConfirmButtons(
                onCancel = onDismissRequest,
                onConfirm = onConfirm,
                confirmText = confirmText,
                cancelText = dismissText,
                confirmEnabled = confirmEnabled,
            )
        }
    }
}
