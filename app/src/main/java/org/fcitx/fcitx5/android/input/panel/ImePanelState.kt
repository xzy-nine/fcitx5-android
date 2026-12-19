/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.panel

import android.graphics.Rect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * IME 面板的尺寸、可见性、几何与模糊状态，是面板、服务与输入设备管理器共享的单一状态源。
 */
class ImePanelState {

    /** 键盘内容区高度（px）。 */
    var keyboardHeightPx by mutableIntStateOf(0)

    /** 键盘两侧触摸消费条宽度（px）。 */
    var sidePaddingPx by mutableIntStateOf(0)

    /** 键盘下方留白高度（px）。 */
    var bottomPaddingPx by mutableIntStateOf(0)

    /** 根组合为导航栏预留的底部 inset（px），由根 View 的 insets 监听写入。 */
    var navBarInsetPx by mutableIntStateOf(0)

    /** 面板是否显示；物理键盘模式为 false。 */
    var keyboardVisible by mutableStateOf(true)

    /** 键盘调校浮层打开时的模糊开关。 */
    var keyboardTuneBlur by mutableStateOf(false)

    /** 工具栏顶部在窗口中的 y（px），-1 表示尚未上报。 */
    var toolbarTopInWindowPx by mutableIntStateOf(-1)

    /** 窗口内容区在窗口中的矩形（px），由窗口区 Box 的 onGloballyPositioned 上报。 */
    var keyboardBodyRectInWindow by mutableStateOf(Rect())
}
