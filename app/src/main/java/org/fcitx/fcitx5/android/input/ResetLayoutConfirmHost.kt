/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.input.bar.ToolbarEditComponent
import org.fcitx.fcitx5.android.input.ui.AppDialog
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton

/**
 * 重置布局的确认层。
 *
 * 入口在顶栏（编辑时占用「更多」位），确认层挂在 **IME 根组合**：它与顶栏同处一个
 * ComposeView，因此共享根组合那层 Scaffold 提供的 `MiuixPopupHost`。
 *
 * **不能按 show 条件包裹整个 OverlayDialog**：那样状态一置 false，组合立即移除，
 * 弹层的隐藏动画与 `onDismissFinished` 都被跳过；按钮的点击虽已触发 dismiss，
 * 视觉上却像是「没反应」。改为始终组合、只切 `show` 参数，由弹层自己播放动画。
 *
 * 状态由 [ToolbarEditComponent.resetLayoutRequest] 承载，调用方只负责置起与清除。
 */
@Composable
fun ResetLayoutConfirmHost(toolbarEdit: ToolbarEditComponent) {
    val show by toolbarEdit.resetLayoutRequest.collectAsState()
    val dismiss = { toolbarEdit.resetLayoutRequest.value = false }
    AppDialog(
        show = show,
        title = stringResource(R.string.more_page_reset_confirm_title),
        summary = stringResource(R.string.more_page_reset_confirm_msg),
        onDismissRequest = dismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = stringResource(R.string.cancel),
                onClick = dismiss,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = stringResource(R.string.ok),
                onClick = {
                    toolbarEdit.resetDraft()
                    dismiss()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}
