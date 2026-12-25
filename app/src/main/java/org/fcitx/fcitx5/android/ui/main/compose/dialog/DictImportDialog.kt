/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.app.AppConfirmButtons
import org.fcitx.fcitx5.android.ui.app.AppDialog

/**
 * 从外部文件导入拼音词典的确认弹层，委托共享 App 弹层封装。
 */
@Composable
internal fun DictImportDialog(
    uri: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(
        show = uri != null,
        title = stringResource(R.string.pinyin_dict),
        summary = stringResource(R.string.whether_import_dict),
        onDismissRequest = onDismiss,
    ) {
        AppConfirmButtons(
            onCancel = onDismiss,
            onConfirm = { uri?.let(onConfirm) },
        )
    }
}