/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.status

import org.fcitx.fcitx5.android.core.Action
import org.fcitx.fcitx5.android.input.bar.ToolbarButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 更多页数据组装：默认顺序、条件项（编辑模式的重置、debug 的编辑器信息）、
 * 按钮池的可用性透传，以及按存值顺序重排时引擎项的固定位置。
 *
 * [MorePageModel] 是纯函数，但 [Action] 是 fcitx 侧数据类，这里只用到 `shortText`/`icon`/`isChecked`
 * 三个字段，故用最小构造。
 */
class MorePageModelTest {

    private fun action(shortText: String, icon: String = "", checked: Boolean = false) = Action(
        id = 0,
        isSeparator = false,
        isCheckable = checked,
        isChecked = checked,
        name = shortText,
        icon = icon,
        shortText = shortText,
        longText = shortText,
        menu = null,
    )

    private fun all(
        pool: List<ToolbarButton> = emptyList(),
        editing: Boolean = false,
        showEditorInfo: Boolean = false,
        actions: List<Action> = emptyList(),
    ) = MorePageModel.allCells(
        pool = pool,
        usable = { true },
        editing = editing,
        showEditorInfo = showEditorInfo,
        actions = actions,
        iconOf = { 0 },
    )

    /** 去掉引擎项后的固定项，用于断言默认顺序。 */
    private fun fixed(
        editing: Boolean = false,
        showEditorInfo: Boolean = false,
    ) = all(editing = editing, showEditorInfo = showEditorInfo)
        .filterNot { it is MorePageCell.Fcitx || it is MorePageCell.Movable }

    // ---------------------------------------------------------------- 按钮池

    @Test
    fun `pool follows the given button order`() {
        val pool = listOf(ToolbarButton.SplitKeyboard, ToolbarButton.Tune)
        val cells = all(pool = pool).filterIsInstance<MorePageCell.Movable>()
        assertEquals(listOf(ToolbarButton.SplitKeyboard, ToolbarButton.Tune), cells.map { it.button })
    }

    @Test
    fun `pool passes usability through to each cell`() {
        val cells = MorePageModel.allCells(
            pool = listOf(ToolbarButton.Voice, ToolbarButton.Clipboard),
            usable = { it != ToolbarButton.Voice },
            editing = false,
            showEditorInfo = false,
            actions = emptyList(),
            iconOf = { 0 },
        ).filterIsInstance<MorePageCell.Movable>()
        assertEquals(false, cells[0].usable)
        assertEquals(true, cells[1].usable)
    }

    @Test
    fun `pool may be empty when every button is docked`() {
        assertTrue(all().filterIsInstance<MorePageCell.Movable>().isEmpty())
    }

    // ---------------------------------------------------------------- 固定项顺序

    @Test
    fun `fixed order is undo toggle then reload then settings`() {
        assertEquals(
            listOf(
                MorePageCell.UndoRedoToggle,
                MorePageCell.ReloadConfig,
                MorePageCell.Settings,
            ),
            fixed(),
        )
    }

    @Test
    fun `reset layout only appears while editing`() {
        assertTrue(MorePageCell.ResetLayout !in fixed(editing = false))
        assertEquals(
            listOf(
                MorePageCell.UndoRedoToggle,
                MorePageCell.ResetLayout,
                MorePageCell.ReloadConfig,
                MorePageCell.Settings,
            ),
            fixed(editing = true),
        )
    }

    @Test
    fun `editor info cell appears only when the inspector preference is on`() {
        assertTrue(MorePageCell.EditorInfo !in fixed(showEditorInfo = false))
        assertEquals(
            listOf(
                MorePageCell.UndoRedoToggle,
                MorePageCell.ReloadConfig,
                MorePageCell.Settings,
                MorePageCell.EditorInfo,
            ),
            fixed(showEditorInfo = true),
        )
    }

    @Test
    fun `engine actions come last so they cannot shift the stable items`() {
        val cells = all(actions = listOf(action("a"), action("b")))
        assertEquals(
            listOf(
                MorePageCell.UndoRedoToggle,
                MorePageCell.ReloadConfig,
                MorePageCell.Settings,
            ),
            cells.take(3),
        )
        assertEquals(5, cells.size)
        assertEquals("a", (cells[3] as MorePageCell.Fcitx).label)
        assertEquals("b", (cells[4] as MorePageCell.Fcitx).label)
    }

    @Test
    fun `engine action active state comes from the icon suffix or the checked flag`() {
        val cells = all(
            actions = listOf(
                action("punc", icon = "fcitx-punc-active"),
                action("full", icon = "fcitx-fullwidth-inactive"),
                action("checked", checked = true),
            )
        ).filterIsInstance<MorePageCell.Fcitx>()
        assertEquals(listOf(true, false, true), cells.map { it.active })
    }

    @Test
    fun `editing and editor info combine in the documented order`() {
        assertEquals(
            listOf(
                MorePageCell.UndoRedoToggle,
                MorePageCell.ResetLayout,
                MorePageCell.ReloadConfig,
                MorePageCell.Settings,
                MorePageCell.EditorInfo,
            ),
            fixed(editing = true, showEditorInfo = true),
        )
    }

    @Test
    fun `removed jump entries never appear`() {
        // 主题 / 输入法选项 / 虚拟键盘三个跳转项已移除，任何组合下都不应重新出现
        listOf(fixed(), fixed(editing = true), fixed(showEditorInfo = true)).forEach { cells ->
            assertTrue(cells.none { it is MorePageCell.Fcitx })
        }
    }

    // ---------------------------------------------------------------- 按顺序重排

    @Test
    fun `arrange follows the stored order`() {
        val cells = all(pool = listOf(ToolbarButton.Tune))
        val order = listOf(
            MorePageCell.Settings.id,
            MorePageCell.UndoRedoToggle.id,
            ToolbarButton.Tune.id,
        )
        assertEquals(order, MorePageModel.arrange(cells, order).map { it.id }.take(3))
    }

    @Test
    fun `arrange keeps engine actions at the end regardless of the stored order`() {
        val cells = all(actions = listOf(action("a")))
        val arranged = MorePageModel.arrange(
            cells,
            listOf(cells.last { it is MorePageCell.Fcitx }.id),
        )
        assertTrue(arranged.last() is MorePageCell.Fcitx)
    }

    @Test
    fun `arrange appends cells missing from the stored order`() {
        val cells = all()
        val arranged = MorePageModel.arrange(cells, emptyList())
        assertEquals(cells.map { it.id }, arranged.map { it.id })
    }

    @Test
    fun `arrange ignores ids that no longer exist`() {
        val cells = all()
        val arranged = MorePageModel.arrange(cells, listOf("ghost", MorePageCell.Settings.id))
        assertEquals(MorePageCell.Settings, arranged.first())
        assertEquals(cells.size, arranged.size)
    }
}
