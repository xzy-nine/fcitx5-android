/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.status

import org.fcitx.fcitx5.android.input.bar.ToolbarLayout

/**
 * 更多页网格顺序的编解码与纯计算。
 *
 * 顺序里的每个 id 都取自 [MorePageCell.id]，这里不重复定义任何 id：格子是什么、
 * 叫什么由 [MorePageModel] 拥有，本对象只管「先后」。
 */
object MorePageOrder {

    fun encode(order: List<String>): String = order.joinToString(",")

    fun decode(raw: String): List<String> = raw.split(',').filter { it.isNotEmpty() }

    /**
     * 剪掉不持久化的 id 并去重。
     *
     * 引擎状态项的 id 由 action 决定、每次进入都可能不同，落盘会让存值不断膨胀；
     * 它们恒排末尾（见 [MorePageModel.arrange]），不进顺序。
     */
    fun persistable(order: List<String>): List<String> =
        order.filterNot { it.startsWith(MorePageCell.FCITX_PREFIX) }.distinct()

    /** 把 [id] 移到 [toIndex]（语义：先摘除自身，再插到剩余列表的第 [toIndex] 位）。 */
    fun move(order: List<String>, id: String, toIndex: Int): List<String> {
        if (id !in order) return order
        return order.toMutableList().apply {
            remove(id)
            add(toIndex.coerceIn(0, size), id)
        }
    }

    /** 网格落点插入位：取中心距最近的一格，再按指针落在该格中心哪一侧决定插在其前/后。 */
    fun insertionIndex(
        order: List<String>,
        slots: Map<String, ToolbarLayout.SlotRect>,
        x: Float,
        y: Float,
    ): Int = ToolbarLayout.insertionIndexByCellBounds(order.mapNotNull { slots[it] }, x, y)
}
