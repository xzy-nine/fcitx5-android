/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import org.fcitx.fcitx5.android.input.ui.AppDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 输入法选择层与「没有更多输入法」提示层。
 *
 * 挂在 IME 根组合：它与顶栏同处一个 ComposeView，共享根组合那层 Scaffold 提供的
 * `MiuixPopupHost`。
 *
 * 两个弹层都**始终组合、只切 `show`**：按状态条件包裹会让状态一置 false 就移除组合，
 * 隐藏动画与 `onDismissFinished` 全被跳过。
 */
@Composable
fun InputMethodPickerOverlay(component: InputMethodPickerComponent) {
    val entries by component.entries.collectAsState()
    val selected by component.selected.collectAsState()
    val missing by component.missingInputMethods.collectAsState()

    AppDialog(
        show = missing,
        title = stringResource(R.string.no_more_input_methods),
        summary = stringResource(R.string.add_more_input_methods),
        onDismissRequest = { component.dismiss() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = stringResource(android.R.string.cancel),
                onClick = { component.dismiss() },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = stringResource(R.string.add),
                onClick = { component.openInputMethodSettings() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }

    AppDialog(
        show = entries != null,
        title = stringResource(R.string.choose_input_method),
        onDismissRequest = { component.dismiss() },
    ) {
        val list = entries.orEmpty()
        Column {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                itemsIndexed(list) { index, entry ->
                    // 引擎输入法与系统输入法之间插分隔线
                    if (index > 0 && list[index - 1].ime != entry.ime) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    BasicComponent(
                        title = entry.name,
                        // 选中态用摘要位标出，不额外自绘标记
                        summary = if (entry.uniqueName == selected) {
                            stringResource(R.string.enabled)
                        } else null,
                        onClick = { component.onSelect(entry) },
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            TextButton(
                text = stringResource(R.string.input_methods),
                onClick = { component.openInputMethodSettings() },
                modifier = Modifier.fillMaxWidth().padding(8.dp),
            )
        }
    }
}

