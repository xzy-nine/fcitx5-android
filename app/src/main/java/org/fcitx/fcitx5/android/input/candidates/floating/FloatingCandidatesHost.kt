/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.candidates.floating

import android.graphics.Rect
import android.view.View
import android.view.inputmethod.CursorAnchorInfo
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.input.FcitxInputMethodService

/**
 * 物理键盘浮动候选窗在输入法服务侧的宿主。
 *
 * 负责把 CursorAnchorInfo 换算成窗口坐标、按设备模式开关事件接收、转发候选操作菜单。
 * Compose 覆盖层由 [state] 渲染，输入法服务只保留锚点入口与覆盖层挂点。
 */
class FloatingCandidatesHost(
    private val service: FcitxInputMethodService,
    fcitx: FcitxConnection,
) {
    val state = ComposeFloatingCandidates(
        fcitx,
        onCandidateAction = { idx, text, anchor -> showActionMenu(idx, text, anchor) },
        onRectChanged = { service.requestInsetsRecompute() },
    )

    /** 候选窗在 IME 窗口中的矩形；供服务扩展 touchableRegion。 */
    fun windowRect(): Rect? = state.windowRect()

    private val anchorPosition = FloatArray(4)

    fun setHandleEvents(enabled: Boolean) {
        state.handleEvents = enabled
    }

    fun refresh() {
        state.refresh()
    }

    fun setBottomInsets(insets: Int) {
        state.setBottomInsets(insets)
    }

    /**
     * 把锚点换算成窗口坐标后交给候选窗。
     *
     * [contentSize] 是输入法窗口尺寸，[decorLocation] 是 decorView 在屏幕上的位置；
     * 锚点经 info.matrix 映射为屏幕坐标后减去 decorLocation，得到窗口绝对坐标。
     */
    fun updateCursorAnchor(
        info: CursorAnchorInfo,
        contentSize: FloatArray,
        decorLocation: FloatArray,
    ) {
        val bounds = info.getCharacterBounds(0)
        if (bounds != null) {
            val horizontal = if (service.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
                bounds.right
            } else {
                bounds.left
            }
            anchorPosition[0] = horizontal
            anchorPosition[1] = bounds.bottom
            anchorPosition[2] = horizontal
            anchorPosition[3] = bounds.top
        } else {
            anchorPosition[0] = info.insertionMarkerHorizontal
            anchorPosition[1] = info.insertionMarkerBottom
            anchorPosition[2] = info.insertionMarkerHorizontal
            anchorPosition[3] = info.insertionMarkerTop
        }
        if (anchorPosition.any(Float::isNaN)) {
            state.updateAnchorToBottomLeft(contentSize)
            return
        }
        info.matrix.mapPoints(anchorPosition)
        anchorPosition[0] -= decorLocation[0]
        anchorPosition[1] -= decorLocation[1]
        anchorPosition[2] -= decorLocation[0]
        anchorPosition[3] -= decorLocation[1]
        state.updateAnchor(anchorPosition, contentSize)
    }

    fun updateAnchorToBottomLeft(contentSize: FloatArray) {
        state.updateAnchorToBottomLeft(contentSize)
    }

    /** 候选长按操作菜单：锚点为窗口绝对坐标。 */
    fun showActionMenu(idx: Int, text: String, anchor: Rect) {
        service.showFloatingCandidateActionMenu(idx, text, anchor)
    }
}
