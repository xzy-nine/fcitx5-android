/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.fcitx.fcitx5.android.core.Key
import org.fcitx.fcitx5.android.ui.app.AppConfirmButtons
import org.fcitx.fcitx5.android.ui.app.AppDialog
import org.fcitx.fcitx5.android.ui.main.settings.KeyPreferenceUi

/**
 * 按键捕获弹层：用 AndroidView 承载 View 版 [KeyPreferenceUi]，外壳走共享 [AppDialog]。
 * [onConfirm] 接收序列化后的按键字符串（可经 [Key.parse] 往返）。
 */
@Composable
fun KeyCaptureDialog(
    title: String,
    initialKey: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var show by remember { mutableStateOf(true) }
    val keyUi = remember { mutableStateOf<KeyPreferenceUi?>(null) }

    AppDialog(
        show = show,
        title = title,
        onDismissRequest = {
            show = false
            onDismiss()
        },
        renderInRootScaffold = true,
    ) {
        Column(Modifier.fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    KeyPreferenceUi(ctx).apply {
                        initialKey?.takeIf { it.isNotEmpty() }?.let { text ->
                            runCatching { setKey(Key.parse(text)) }
                        }
                    }.also { keyUi.value = it }.root
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
            )
            AppConfirmButtons(
                onCancel = {
                    show = false
                    onDismiss()
                },
                onConfirm = {
                    keyUi.value?.lastKey?.let { key ->
                        onConfirm(key.toString())
                    }
                    show = false
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }
    }
}
