/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.dialog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.ui.app.AppConfirmButtons
import org.fcitx.fcitx5.android.ui.app.AppDialog
import org.fcitx.fcitx5.android.ui.app.AppTextField

/**
 * 单行文本输入弹层，供编辑型偏好与无界数值使用。
 * [onConfirm] 返回 false 表示输入无效，弹层保持打开。
 */
@Composable
fun EditValueDialog(
    title: String,
    initialText: String,
    onConfirm: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var show by remember { mutableStateOf(true) }
    val state = rememberTextFieldState(initialText)
    val currentConfirm by rememberUpdatedState(onConfirm)
    AppDialog(
        show = show,
        title = title,
        onDismissRequest = {
            show = false
            onDismiss()
        },
    ) {
        AppTextField(
            state = state,
            label = title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        )
        AppConfirmButtons(
            onCancel = {
                show = false
                onDismiss()
            },
            onConfirm = {
                if (currentConfirm(state.text.toString())) {
                    show = false
                    onDismiss()
                }
            },
        )
    }
}