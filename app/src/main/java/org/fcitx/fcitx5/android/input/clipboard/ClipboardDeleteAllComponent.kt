/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.data.clipboard.ClipboardManager
import org.fcitx.fcitx5.android.input.FcitxInputMethodService
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler

/**
 * 「删除全部」的确认会话，弹层由 [org.fcitx.fcitx5.android.input.GlobalLayerHost] 渲染。
 */
class ClipboardDeleteAllComponent :
    UniqueComponent<ClipboardDeleteAllComponent>(),
    Dependent,
    ManagedHandler by managedHandler() {

    private val service: FcitxInputMethodService by manager.inputMethodService()

    /** 弹层是否显示。 */
    var visible by mutableStateOf(false)
        private set

    /** 弹层标题，隐藏后保留。 */
    var title by mutableStateOf("")
        private set

    /** 删除结果回调，由窗口在挂载期间设置。 */
    var onDeleted: ((List<Int>) -> Unit)? = null

    private var skipPinned = false

    fun show(title: String, skipPinned: Boolean) {
        this.title = title
        this.skipPinned = skipPinned
        visible = true
    }

    fun dismiss() {
        visible = false
    }

    /** 确认删除：关闭弹层，执行删除，交回结果。 */
    fun confirm() {
        visible = false
        service.lifecycleScope.launch {
            val ids = ClipboardManager.deleteAll(skipPinned)
            if (ids.isNotEmpty()) onDeleted?.invoke(ids.toList())
        }
    }
}
