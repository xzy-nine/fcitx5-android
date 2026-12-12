/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.mechdancer.dependency.UniqueComponent

/**
 * 剪切板长按菜单状态，弹层由 GlobalLayerHost 渲染。
 */
class ClipboardActionMenuComponent : UniqueComponent<ClipboardActionMenuComponent>() {

    data class State(val entry: ClipboardEntry, val anchor: Offset)

    var state by mutableStateOf<State?>(null)
        private set

    var visible by mutableStateOf(false)
        private set

    /** 菜单动作回调，由剪贴板窗口在挂载期间设置。 */
    var callbacks by mutableStateOf<ClipboardCallbacks?>(null)

    fun show(entry: ClipboardEntry, anchor: Offset) {
        state = State(entry, anchor)
        visible = true
    }

    fun dismiss() {
        visible = false
    }

    fun onDismissFinished() {
        state = null
    }
}
