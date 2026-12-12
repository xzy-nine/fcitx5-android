/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.status

import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fcitx.fcitx5.android.core.Action
import org.mechdancer.dependency.UniqueComponent

/**
 * 状态栏子菜单状态，弹层由 GlobalLayerHost 渲染。
 */
class StatusAreaMenuComponent : UniqueComponent<StatusAreaMenuComponent>() {

    data class State(val menu: Array<Action>, val anchor: Rect, val width: Int, val height: Int)

    var state by mutableStateOf<State?>(null)
        private set

    /** 菜单动作回调，由状态栏窗口在挂载期间设置。 */
    var onActionClick: ((Action) -> Unit)? = null

    fun show(menu: Array<Action>, anchor: Rect, width: Int, height: Int) {
        state = State(menu, anchor, width, height)
    }

    fun dismiss() {
        state = null
    }
}
