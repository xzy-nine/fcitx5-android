/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.fcitx.fcitx5.android.ui.app.AppConfirmDialog

/**
 * 确认弹层：标题 + 可选正文 + 取消/确认两键，委托共享 [AppConfirmDialog]。
 */
@Composable
fun SimpleConfirmDialog(
    title: String,
    message: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var show by remember { mutableStateOf(true) }
    AppConfirmDialog(
        show = show,
        title = title,
        summary = message,
        onConfirm = {
            show = false
            onConfirm()
        },
        onDismissRequest = {
            show = false
            onDismiss()
        },
    )
}