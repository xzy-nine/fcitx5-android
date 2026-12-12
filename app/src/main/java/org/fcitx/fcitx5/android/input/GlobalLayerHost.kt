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
import org.fcitx.fcitx5.android.input.candidates.ComposeCandidateActionMenu
import org.fcitx.fcitx5.android.input.candidates.OverlayContent
import org.fcitx.fcitx5.android.input.clipboard.ClipboardActionMenuComponent
import org.fcitx.fcitx5.android.input.clipboard.ClipboardActionMenuOverlay
import org.fcitx.fcitx5.android.input.clipboard.ClipboardDeleteAllComponent
import org.fcitx.fcitx5.android.input.status.StatusAreaMenuComponent
import org.fcitx.fcitx5.android.input.status.StatusAreaMenuOverlay
import org.fcitx.fcitx5.android.input.ui.AppDialog
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton

/**
 * IME 全局层宿主，挂在根组合，覆盖整个输入窗口。
 *
 * 全局层在此统一声明，不渲染在窗口自己的组合里。
 */
@Composable
fun GlobalLayerHost(
    toolbarEdit: ToolbarEditComponent,
    clipboardDeleteAll: ClipboardDeleteAllComponent,
    candidateActionMenu: ComposeCandidateActionMenu,
    clipboardActionMenu: ClipboardActionMenuComponent,
    statusAreaMenu: StatusAreaMenuComponent,
) {
    candidateActionMenu.OverlayContent()
    ClipboardActionMenuOverlay(component = clipboardActionMenu)
    StatusAreaMenuOverlay(component = statusAreaMenu)
    val resetLayout by toolbarEdit.resetLayoutRequest.collectAsState()
    AppDialog(
        show = resetLayout,
        title = stringResource(R.string.more_page_reset_confirm_title),
        summary = stringResource(R.string.more_page_reset_confirm_msg),
        onDismissRequest = { toolbarEdit.resetLayoutRequest.value = false },
    ) {
        ConfirmButtons(
            confirmLabel = R.string.ok,
            onConfirm = {
                toolbarEdit.resetDraft()
                toolbarEdit.resetLayoutRequest.value = false
            },
            onDismiss = { toolbarEdit.resetLayoutRequest.value = false },
        )
    }

    AppDialog(
        show = clipboardDeleteAll.visible,
        title = clipboardDeleteAll.title,
        onDismissRequest = { clipboardDeleteAll.dismiss() },
    ) {
        ConfirmButtons(
            confirmLabel = R.string.delete,
            onConfirm = { clipboardDeleteAll.confirm() },
            onDismiss = { clipboardDeleteAll.dismiss() },
        )
    }
}

/** 取消 / 确认两键。 */
@Composable
private fun ConfirmButtons(
    confirmLabel: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(
            text = stringResource(R.string.cancel),
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            text = stringResource(confirmLabel),
            onClick = onConfirm,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
    }
}
