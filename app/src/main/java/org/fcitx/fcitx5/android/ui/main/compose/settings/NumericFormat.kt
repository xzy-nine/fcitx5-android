/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.settings

import java.util.Locale
import kotlin.math.roundToInt

/** 数值格式化：按 [decimals] 输出固定小数位。 */
internal fun formatNumber(value: Float, decimals: Int): String =
    if (decimals <= 0) value.roundToInt().toString()
    else String.format(Locale.US, "%.${decimals}f", value)

/** 按 [decimals] 四舍五入。 */
internal fun roundToDecimals(value: Float, decimals: Int): Float {
    if (decimals <= 0) return value.roundToInt().toFloat()
    var factor = 1f
    repeat(decimals) { factor *= 10f }
    return (value * factor).roundToInt() / factor
}

/**
 * 滑块刻度上限：Miuix `Slider` 会为 `steps + 2` 个刻度分配数组并逐个绘制，
 * 刻度数过大时既无操作意义又会使数组长度溢出为负；超出此上限的范围回退文本输入。
 */
internal const val MAX_SLIDER_STEPS = 10_000

/**
 * 计算滑块刻度数；区间超出 [MAX_SLIDER_STEPS] 或步长非正时返回 null，由调用方回退文本输入。
 *
 * @param span 取值跨度（max - min）。
 * @param step 步长；必须为正。
 */
internal fun sliderStepsOrNull(span: Long, step: Long): Int? {
    if (step <= 0L || span <= 0L) return null
    val steps = span / step - 1L
    return if (steps in 0L..MAX_SLIDER_STEPS.toLong()) steps.toInt() else null
}

/**
 * 浮点区间对应的滑块刻度数；区间无效、步长非正或刻度数超过 [MAX_SLIDER_STEPS] 时返回 null。
 */
internal fun sliderStepsOrNull(min: Float, max: Float, step: Float): Int? {
    if (!(step > 0f) || !(max > min)) return null
    val raw = (max - min) / step
    if (!raw.isFinite() || raw < 0f || raw > MAX_SLIDER_STEPS + 1f) return null
    return (raw.toInt() - 1).coerceAtLeast(0)
}

/** 将滑块值按步长对齐到最近刻度并夹回范围。 */
internal fun snapSliderValue(value: Float, min: Float, max: Float, step: Float, decimals: Int): Float {
    val realStep = if (step > 0f) step else 1f
    val clamped = value.coerceIn(min, max)
    val steps = ((clamped - min) / realStep).roundToInt()
    return roundToDecimals((min + steps * realStep).coerceIn(min, max), decimals)
}
