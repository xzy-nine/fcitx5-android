/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.bar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * 一次拖动的落点。
 *
 * 两区共用同一次手势：指针在工具栏行内即 [Docked]，在更多页网格内即 [Grid]。
 * 判定由指针所在的视口决定，不做跨区猜测 —— 两区在屏幕上不重叠，先命中谁就是谁。
 */
sealed interface ToolbarDrop {

    /** 落在工具栏可停靠行内：交给 [ToolbarLayout.applyDrop] 处理。 */
    data class Docked(val drop: ToolbarLayout.Drop) : ToolbarDrop

    /** 落在更多页网格内：交给 [MorePageOrder.move] 处理。 */
    data class Grid(val index: Int) : ToolbarDrop
}

/**
 * 拖动的瞬时状态。
 *
 * 工具栏行与更多页网格是两个独立 Composition，但同处一个进程、共享同一份快照状态，
 * 因此把「手指在哪、目标是谁」放在这里，两侧各自读写即可实现跨层拖动，
 * 不需要真正的跨 ComposeView 拖放通道。
 *
 * 坐标一律用**窗口绝对坐标**：槽位矩形由两侧用 `boundsInWindow()` 上报，
 * 指针位置由各自的 `onGloballyPositioned` 原点换算，两处口径一致才能互相命中。
 *
 * 落点判定本身是纯函数（[ToolbarLayout.resolveDrop] / [MorePageOrder.insertionIndex]），
 * 这里只负责持有状态与做坐标换算。
 */
class ToolbarDragState {

    /**
     * 当前布局的读取入口，由 [ToolbarEditComponent] 注入。
     *
     * 刻意做成**在拖动回调里现取**而不是由调用方把列表传进来：手势回调跑在
     * `pointerInput` 的挂起块里，该块只在 key 变化时重启，闭包捕获的列表会随着草稿
     * 重排而变成陈旧值（拖动过程中布局每落一次就变一次）。现取可保证插入索引永远
     * 与当前渲染顺序一致。
     */
    internal var layoutProvider: () -> ToolbarLayoutState = { ToolbarLayout.DEFAULT }

    /**
     * 更多页网格**当前渲染出来的**格子 id 顺序，由网格在组合期写入。
     *
     * 必须是渲染顺序而不是偏好里的存值：存值可能只覆盖一部分格子（首次使用为空、
     * 新按钮尚未写入），直接用存值会算不出插入位。
     */
    var gridOrder: List<String> = emptyList()

    /** 正在被拖动的格子 id；null 表示没有拖动进行中。 */
    var dragging by mutableStateOf<String?>(null)
        private set

    /** 被拖动格子对应的可移动按钮；固定功能项为 null（不能拖到工具栏）。 */
    private var draggingButton: ToolbarButton? = null

    /** 手指的窗口绝对坐标（也供边缘自动滚动判断）。 */
    var pointer by mutableStateOf(Offset.Zero)
        private set

    /** 当前落点；null 表示落在无效区域（不高亮、松手回弹）。 */
    var target by mutableStateOf<ToolbarDrop?>(null)
        private set

    /** 可停靠行在窗口里的可视矩形（滚动视口），由行自己上报。 */
    var dockedViewport by mutableStateOf<Rect?>(null)

    /**
     * 可停靠行是否处于 RTL 布局。
     *
     * 横向插入方向只由**可停靠行**决定（更多页窗口被强制 LTR，见 `createComposeWindowView`），
     * 因此由行在上报视口时一并写入，而不是让调用方各自按自己的布局方向传入 ——
     * 否则「从网格拖向 RTL 工具栏」会用到网格的 LTR 方向而算反。
     */
    var dockedRtl by mutableStateOf(false)

    /** 更多页网格在窗口里的可视矩形，由网格自己上报。 */
    var poolViewport by mutableStateOf<Rect?>(null)

    /** 可停靠行里各按钮的窗口矩形。 */
    val dockedSlots = mutableStateMapOf<ToolbarButton, Rect>()

    /** 更多页网格里各格子的窗口矩形，键取自 MorePageCell.id。 */
    val gridSlots = mutableStateMapOf<String, Rect>()

    val isDragging: Boolean get() = dragging != null

    /** 开始拖动一格。[button] 非 null 表示它可移动，能落到工具栏。 */
    fun begin(id: String, button: ToolbarButton?) {
        dragging = id
        draggingButton = button
        target = null
    }

    /**
     * 更新手指位置并重算落点。
     *
     * 判定顺序与视觉一致：指针在工具栏行视口内即落 [ToolbarDrop.Docked]（拖上顶栏、行内重排），
     * 否则在网格视口内落 [ToolbarDrop.Grid]（网格内重排）。两区视口互不重叠。
     */
    fun moveTo(position: Offset) {
        val id = dragging ?: return
        pointer = position

        val inDocked = dockedViewport?.contains(position) == true
        val button = draggingButton
        if (inDocked && button != null) {
            val layout = layoutProvider()
            // 网格区的命中走下面的 ToolbarDrop.Grid 分支，故这里不给池子视口
            target = ToolbarLayout.resolveDrop(
                button = button,
                x = position.x,
                y = position.y,
                docked = layout.docked,
                dockedSlots = dockedSlots.mapValues { it.value.toSlotRect() },
                dockedViewport = dockedViewport?.toSlotRect(),
                pool = emptyList(),
                poolSlots = emptyMap(),
                poolViewport = null,
                rtl = dockedRtl,
            )?.let { ToolbarDrop.Docked(it) }
            return
        }

        val inGrid = poolViewport?.contains(position) == true
        if (!inGrid) {
            target = null
            return
        }
        // 已摘除被拖动者：它自己不参与落点判定
        val order = gridOrder.filterNot { it == id }
        val slots = order.mapNotNull { key -> gridSlots[key]?.toSlotRect() }
        target = if (slots.isEmpty()) {
            null
        } else {
            ToolbarDrop.Grid(
                ToolbarLayout.insertionIndexByCellBounds(slots, position.x, position.y)
            )
        }
    }

    /** 网格落点的高亮矩形（由当前落点与槽位算出）。 */
    fun gridAnchor(): ToolbarLayout.SlotRect? {
        val drop = target as? ToolbarDrop.Grid ?: return null
        val id = dragging ?: return null
        val order = gridOrder.filterNot { it == id }
        val slots = order.mapNotNull { key -> gridSlots[key]?.toSlotRect() }
        return slots.getOrNull(drop.index) ?: slots.lastOrNull()?.let { last ->
            val half = (last.bottom - last.top) / 2f
            ToolbarLayout.SlotRect(
                last.right,
                pointer.y - half,
                last.right + (last.right - last.left),
                pointer.y + half,
            )
        }
    }

    /** 结束拖动并返回落点（调用方据此提交草稿）。 */
    fun end(): ToolbarDrop? {
        val result = target
        dragging = null
        draggingButton = null
        target = null
        return result
    }

    /** 放弃本次拖动。 */
    fun cancel() {
        dragging = null
        draggingButton = null
        target = null
    }

    /** 视图树变化后清掉上报的几何，避免用陈旧矩形做命中判定。 */
    fun clearGeometry() {
        dockedSlots.clear()
        gridSlots.clear()
        dockedViewport = null
        poolViewport = null
    }
}

private fun Rect.toSlotRect() = ToolbarLayout.SlotRect(left, top, right, bottom)
