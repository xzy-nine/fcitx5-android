/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.bar

import kotlin.math.roundToInt

/**
 * 工具栏高度的百分比口径。
 *
 * 偏好保存的是「占键盘高度的百分比」，实际高度由键盘高度算出；键盘高度本身按
 * `keyboardHeightPercent*` 随屏幕尺寸缩放，因此矮屏（横屏、分屏）上工具栏按同一比例变矮，
 * 不会固定占据过多高度。
 */
object ToolbarHeight {

    /** 竖屏默认百分比。 */
    const val DEFAULT_PORTRAIT_PERCENT = 15

    /** 横屏默认百分比。 */
    const val DEFAULT_LANDSCAPE_PERCENT = 30

    const val MIN_PERCENT = 10

    const val MAX_PERCENT = 60

    /** 把百分比钳制到设置范围；越界值按边界生效。 */
    fun clampPercent(percent: Int): Int = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)

    /** 工具栏高度（像素）= 键盘高度 × 百分比。 */
    fun heightPx(keyboardHeightPx: Int, percent: Int): Int =
        keyboardHeightPx * clampPercent(percent) / 100

    /**
     * 旧版 dp 高度换算为百分比：按迁移时的屏幕密度与键盘高度反推，结果钳制到设置范围。
     *
     * 键盘高度不可用（为 0）时返回竖屏默认值。
     */
    fun percentFromLegacyDp(legacyDp: Int, density: Float, keyboardHeightPx: Int): Int {
        if (keyboardHeightPx <= 0) return DEFAULT_PORTRAIT_PERCENT
        return clampPercent((legacyDp * density * 100f / keyboardHeightPx).roundToInt())
    }
}
