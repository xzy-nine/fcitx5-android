/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.Key
import org.fcitx.fcitx5.android.ui.app.AppConfirmButtons
import org.fcitx.fcitx5.android.ui.app.AppDialog
import org.fcitx.fcitx5.android.ui.app.AppDropdownItem
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppListPopup
import org.fcitx.fcitx5.android.ui.app.AppPopupRow
import org.fcitx.fcitx5.android.ui.app.AppTextButton
import org.fcitx.fcitx5.android.ui.app.AppTextField
import org.fcitx.fcitx5.android.ui.app.AppBasicComponent
import org.fcitx.fcitx5.android.ui.app.AppIcon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.ExpandLess
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore1
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.basic.ListPopupDefaults

/** Edit mode of [RawConfigListEditDialog], mirroring the old ListFragment behaviours. */
sealed interface RawListEditMode {
    /** Pick from a fixed enum pool; already used values are hidden. */
    data class Choices(val entries: List<String>, val entriesI18n: List<String>?) : RawListEditMode

    /** Toggle between "True" / "False". */
    data object Bool : RawListEditMode

    /** Free-form integers. */
    data object Number : RawListEditMode

    /** Free-form strings. */
    data object FreeText : RawListEditMode

    /** Key capture entries (edited through [KeyCaptureDialog]). */
    data object Key : RawListEditMode
}

/**
 * 有序列表编辑弹层：用于 fcitx RawConfig 的 EnumList / List 选项。
 * 条目支持重排与删除；添加方式由 [mode] 决定。
 * 外壳走共享 [AppDialog]（OverlayDialog），嵌套的按键捕获弹层经根宿主渲染。
 */
@Composable
fun RawConfigListEditDialog(
    title: String,
    initialEntries: List<String>,
    mode: RawListEditMode,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(true) }
    val entries = remember { mutableStateListOf<String>().apply { addAll(initialEntries) } }
    var showAddPopup by remember { mutableStateOf(false) }
    var keyEditIndex by remember { mutableStateOf(-1) }
    val addState = rememberTextFieldState()
    val listState = rememberLazyListState()

    fun display(value: String): String = when (mode) {
        is RawListEditMode.Choices ->
            mode.entriesI18n?.getOrNull(mode.entries.indexOf(value)) ?: value
        RawListEditMode.Key ->
            runCatching { Key.parse(value).localizedString }
                .getOrDefault(value)
        else -> value
    }

    if (keyEditIndex >= 0) {
        KeyCaptureDialog(
            title = title,
            initialKey = entries.getOrNull(keyEditIndex),
            onConfirm = { serialized ->
                if (keyEditIndex < entries.size) {
                    entries[keyEditIndex] = serialized
                } else {
                    entries.add(serialized)
                }
                keyEditIndex = -1
            },
            onDismiss = { keyEditIndex = -1 },
        )
    }

    AppDialog(
        show = show,
        title = title,
        onDismissRequest = {
            show = false
            onDismiss()
        },
    ) {
        Column(Modifier.fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
            ) {
                items(entries.size) { index ->
                    val value = entries[index]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppBasicComponent(
                            title = display(value),
                            modifier = Modifier.weight(1f),
                            onClick = if (mode == RawListEditMode.Key) {
                                { keyEditIndex = index }
                            } else null,
                        )
                        AppIconButton(
                            onClick = {
                                if (index > 0) {
                                    entries.removeAt(index)
                                    entries.add(index - 1, value)
                                }
                            },
                            enabled = index > 0,
                        ) {
                            AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.ExpandLess), null, Modifier.size(20.dp))
                        }
                        AppIconButton(
                            onClick = {
                                if (index < entries.lastIndex) {
                                    entries.removeAt(index)
                                    entries.add(index + 1, value)
                                }
                            },
                            enabled = index < entries.lastIndex,
                        ) {
                            AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.ExpandMore1), null, Modifier.size(20.dp))
                        }
                        AppIconButton(onClick = { entries.removeAt(index) }) {
                            AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Delete), null, Modifier.size(20.dp))
                        }
                    }
                }
            }

            when (mode) {
                is RawListEditMode.Choices, RawListEditMode.Bool -> {
                    AppTextButton(
                        text = stringResource(R.string.add),
                        onClick = { showAddPopup = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                RawListEditMode.Key -> {
                    AppTextButton(
                        text = stringResource(R.string.add),
                        onClick = { keyEditIndex = entries.size },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppTextField(
                            state = addState,
                            label = stringResource(R.string.add),
                            modifier = Modifier.weight(1f),
                        )
                        AppIconButton(
                            onClick = {
                                val text = addState.text.toString()
                                val valid = when (mode) {
                                    RawListEditMode.Number -> text.toIntOrNull() != null
                                    else -> text.isNotEmpty()
                                }
                                if (valid && text !in entries) {
                                    entries.add(text)
                                }
                            },
                        ) {
                            AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Add), null, Modifier.size(20.dp))
                        }
                    }
                }
            }

            AppConfirmButtons(
                onCancel = {
                    show = false
                    onDismiss()
                },
                onConfirm = {
                    onConfirm(entries.toList())
                    show = false
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }
    }

    if (showAddPopup) {
        val candidates = when (mode) {
            is RawListEditMode.Choices -> mode.entries.filter { it !in entries }
            RawListEditMode.Bool -> listOf("True", "False").filter { it !in entries }
            else -> emptyList()
        }
        AppListPopup(
            show = showAddPopup,
            positionProvider = ListPopupDefaults.DropdownPositionProvider,
            enableWindowDim = false,
            onDismissRequest = { showAddPopup = false },
            onDismissFinished = { showAddPopup = false },
        ) {
            val dismiss = LocalDismissState.current
            candidates.forEachIndexed { index, candidate ->
                AppPopupRow(
                    item = AppDropdownItem(text = display(candidate), selected = false),
                    optionSize = candidates.size,
                    index = index,
                    onClick = {
                        entries.add(candidate)
                        dismiss?.invoke()
                    },
                )
            }
        }
    }
}