/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.status

import org.fcitx.fcitx5.android.core.Action
import org.fcitx.fcitx5.android.input.bar.ToolbarButton

/**
 * 更多页网格里的一格。
 *
 * [id] 是格子的持久化标识，也是排序与落点判定的唯一凭据：按钮取
 * [ToolbarButton.id]，固定功能项取各自的常量，引擎状态项由 action id 派生且不持久化。
 * 每个格子的 id 只在这里定义一次。
 */
sealed interface MorePageCell {

    val id: String

    /** 可移动按钮（当前未停靠，故显示在按钮池里）。 */
    data class Movable(
        val button: ToolbarButton,
        /** 当前是否可用；不可用时置灰，但编辑模式下仍可拖到工具栏。 */
        val usable: Boolean,
    ) : MorePageCell {
        override val id: String get() = button.id
    }

    /** fcitx 引擎状态项（中英标点、全半角、简繁、预测等）。 */
    data class Fcitx(
        val action: Action,
        val label: String,
        val icon: Int,
        val active: Boolean,
    ) : MorePageCell {
        override val id: String get() = FCITX_PREFIX + action.id
    }

    /** 撤销/重做两个固定槽位的显隐开关（图标格子，点击切换）。 */
    data object UndoRedoToggle : MorePageCell {
        override val id: String = "undo_redo"
    }

    /** 恢复默认按钮布局；仅编辑模式下出现。 */
    data object ResetLayout : MorePageCell {
        override val id: String = "reset_layout"
    }

    /** 重载 fcitx 配置。 */
    data object ReloadConfig : MorePageCell {
        override val id: String = "reload_config"
    }

    /** 打开输入法应用设置。 */
    data object Settings : MorePageCell {
        override val id: String = "settings"
    }

    /** 编辑器信息检查器；仅在 debug 偏好开启时出现。 */
    data object EditorInfo : MorePageCell {
        override val id: String = "editor_info"
    }

    companion object {
        /** 引擎状态项 id 的前缀；这类格子不持久化。 */
        const val FCITX_PREFIX = "fcitx:"

        /** 固定功能项，顺序即默认出现顺序；不含引擎状态项。 */
        val FIXED: List<MorePageCell> = listOf(
            UndoRedoToggle,
            ReloadConfig,
            Settings,
            EditorInfo,
        )

        /** 全部固定功能项（含仅编辑模式可见的 [ResetLayout]），供按 id 反查。 */
        val FIXED_BY_ID: Map<String, MorePageCell> =
            (FIXED + ResetLayout).associateBy { it.id }

        /** 按 id 反查固定功能项；按钮与引擎项返回 null。 */
        fun fixedById(id: String): MorePageCell? = FIXED_BY_ID[id]
    }
}

/**
 * 更多页的数据组装。
 *
 * 纯函数：输入池子、开关与引擎项，输出单一网格的格子列表，便于单测固定顺序与条件项。
 *
 * 可移动按钮与固定功能项共用同一条列表，两者都能拖动重排：「固定」只表示该格子不参与
 * 工具栏的停靠关系，不表示位置锁定。引擎状态项数量由引擎决定且不持久化，恒排在末尾。
 */
object MorePageModel {

    /**
     * 尚未排布的格子全集，顺序即默认顺序：
     * 固定项（撤销开关 → 重置[仅编辑] → 重载配置 → 设置 → 编辑器信息[条件]）→ 引擎项 → 按钮池。
     */
    fun allCells(
        pool: List<ToolbarButton>,
        usable: (ToolbarButton) -> Boolean,
        editing: Boolean,
        showEditorInfo: Boolean,
        actions: List<Action>,
        iconOf: (Action) -> Int,
    ): List<MorePageCell> = buildList {
        add(MorePageCell.UndoRedoToggle)
        if (editing) add(MorePageCell.ResetLayout)
        add(MorePageCell.ReloadConfig)
        add(MorePageCell.Settings)
        if (showEditorInfo) add(MorePageCell.EditorInfo)
        actions.forEach {
            add(
                MorePageCell.Fcitx(
                    action = it,
                    label = it.shortText,
                    icon = iconOf(it),
                    active = it.icon.endsWith("-active") || it.isChecked,
                )
            )
        }
        pool.forEach { add(MorePageCell.Movable(it, usable(it))) }
    }

    /**
     * 按 [order] 排布 [cells]。
     *
     * 引擎项不持久化，恒按引擎给出的顺序排在末尾；其余格子按 [order] 里的先后排，
     * [order] 未覆盖的（首次使用、刚拖进池子的按钮）按 [cells] 的默认顺序接在后面。
     * 存值里已不存在的 id 自然忽略，因此换引擎、删按钮都不会留下空洞。
     */
    fun arrange(cells: List<MorePageCell>, order: List<String>): List<MorePageCell> {
        val (fcitx, ordered) = cells.partition { it is MorePageCell.Fcitx }
        val byId = ordered.associateBy { it.id }
        val head = order.mapNotNull { byId[it] }.distinctBy { it.id }
        val rest = ordered.filterNot { it.id in order }
        return head + rest + fcitx
    }
}
