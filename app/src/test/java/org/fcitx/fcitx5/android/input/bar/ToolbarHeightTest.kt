/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.bar

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 工具栏高度按「占键盘高度的百分比」换算。
 *
 * 全部是纯计算，可在 JVM 单测里覆盖，包括矮屏、越界百分比与旧 dp 值的迁移。
 */
class ToolbarHeightTest {

    @Test
    fun `height follows keyboard height proportionally`() {
        // 同一百分比在矮屏上得到更矮的顶栏，这正是矮屏不再被顶栏吃掉高度所依赖的性质
        assertEquals(120, ToolbarHeight.heightPx(keyboardHeightPx = 800, percent = 15))
        assertEquals(60, ToolbarHeight.heightPx(keyboardHeightPx = 400, percent = 15))
    }

    @Test
    fun `percent below range is clamped to minimum`() {
        assertEquals(ToolbarHeight.MIN_PERCENT, ToolbarHeight.clampPercent(0))
        assertEquals(ToolbarHeight.MIN_PERCENT, ToolbarHeight.clampPercent(ToolbarHeight.MIN_PERCENT - 1))
    }

    @Test
    fun `percent above range is clamped to maximum`() {
        assertEquals(ToolbarHeight.MAX_PERCENT, ToolbarHeight.clampPercent(100))
        assertEquals(ToolbarHeight.MAX_PERCENT, ToolbarHeight.clampPercent(ToolbarHeight.MAX_PERCENT + 1))
    }

    @Test
    fun `clamped percent also applies to height`() {
        assertEquals(
            ToolbarHeight.heightPx(keyboardHeightPx = 1000, percent = ToolbarHeight.MAX_PERCENT),
            ToolbarHeight.heightPx(keyboardHeightPx = 1000, percent = 200),
        )
    }

    @Test
    fun `legacy dp value converts to the percent that reproduces it`() {
        // 40dp、密度 3、键盘高 1200px：40*3/1200 = 10%
        assertEquals(10, ToolbarHeight.percentFromLegacyDp(40, 3f, 1200))
        // 60dp、密度 2、键盘高 800px：60*2/800 = 15%
        assertEquals(15, ToolbarHeight.percentFromLegacyDp(60, 2f, 800))
    }

    @Test
    fun `legacy conversion clamps and tolerates a zero keyboard height`() {
        // 转换结果超出范围时按边界生效，而不是写出非法偏好
        assertEquals(ToolbarHeight.MAX_PERCENT, ToolbarHeight.percentFromLegacyDp(80, 3f, 400))
        assertEquals(
            ToolbarHeight.DEFAULT_PORTRAIT_PERCENT,
            ToolbarHeight.percentFromLegacyDp(40, 3f, 0),
        )
    }
}
