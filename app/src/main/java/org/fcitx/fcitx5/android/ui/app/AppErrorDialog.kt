/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.fcitx.fcitx5.android.R

/**
 * 应用级错误弹层状态：任意协程/非 Compose 代码可写入错误消息，由根组合的 [AppErrorDialogHost] 展示。
 */
object AppErrorDialogState {
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun show(text: String) {
        _message.value = text
    }

    fun dismiss() {
        _message.value = null
    }
}

/** 根组合内的错误弹层宿主：使用共享 [AppDialog] 展示 [AppErrorDialogState] 的消息。 */
@Composable
fun AppErrorDialogHost() {
    val message by AppErrorDialogState.message.collectAsState()
    AppDialog(
        show = message != null,
        title = stringResource(R.string.import_error),
        summary = message,
        onDismissRequest = { AppErrorDialogState.dismiss() },
    ) {
        AppTextButton(
            text = stringResource(R.string.ok),
            onClick = { AppErrorDialogState.dismiss() },
            modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
        )
    }
}
