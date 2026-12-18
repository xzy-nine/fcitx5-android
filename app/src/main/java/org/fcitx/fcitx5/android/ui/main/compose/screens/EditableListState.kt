/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * 可编辑条目列表的界面状态：条目列表、编辑目标与新建标记。
 *
 * [editTarget] 的键为条目下标，新建时为 -1；[isNew] 区分新建与修改已有条目。
 */
@Stable
class EditableListState<T> internal constructor() {
    var entries by mutableStateOf<List<T>>(emptyList())
    var editTarget by mutableStateOf<Pair<Int, T>?>(null)
        private set
    var isNew by mutableStateOf(false)
        private set

    /** 以 [entry] 进入新建状态。 */
    fun startNew(entry: T) {
        editTarget = -1 to entry
        isNew = true
    }

    /** 进入 [index] 处已有条目的编辑状态。 */
    fun edit(index: Int, entry: T) {
        editTarget = index to entry
        isNew = false
    }

    /** 删除 [index] 处条目后调用 [save] 持久化。 */
    fun delete(index: Int, save: () -> Unit) {
        entries = entries.toMutableList().apply { removeAt(index) }
        save()
    }

    /** 关闭编辑弹窗。 */
    fun clearEdit() {
        editTarget = null
    }

    /** 提交编辑弹窗：新建时追加 [updated]，否则替换 [index] 处条目，随后保存并关闭弹窗。 */
    fun commitEdit(index: Int, updated: T, save: () -> Unit) {
        entries = if (isNew) entries + updated
        else entries.toMutableList().apply { set(index, updated) }
        save()
        clearEdit()
    }
}

@Composable
fun <T> rememberEditableListState(): EditableListState<T> = remember { EditableListState() }

/** 绑定 [state] 的可编辑行：编辑进入 [EditableListState.editTarget]，删除从列表移除并保存。 */
@Composable
fun <T> EditableListCard(
    state: EditableListState<T>,
    index: Int,
    entry: T,
    text: String,
    save: () -> Unit,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    EditableListCard(
        text = text,
        checked = checked,
        onCheckedChange = onCheckedChange,
        onEdit = { state.edit(index, entry) },
        onDelete = { state.delete(index, save) },
    )
}
