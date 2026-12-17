/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

/**
 * 键盘网格的纯布局计算：不依赖 View 或 Compose，全部宽度都是父容器宽度的百分比。
 *
 * 行分组宽度见 [SplitKeyboardLayoutMath]（`computeRowGroupPercents` 等），此处不重复。
 */

/**
 * 一行里单个键的水平槽位。
 *
 * 注意 [marginStart] / [marginEnd] 是按该键自身宽度归一化的比例，不是父容器比例。
 */
data class KeySlot(
    /** 对应 `matchConstraintPercentWidth` */
    val percentWidth: Float,
    /** 对应 `layoutMarginLeft`，0f 表示无边距 */
    val marginStart: Float = 0f,
    /** 对应 `layoutMarginRight`，0f 表示无边距 */
    val marginEnd: Float = 0f,
)

/**
 * 计算普通行的键槽位。
 *
 * [expandKeypressArea] 为真且该行总宽小于 1 时，把两侧剩余空间均分给首尾键，并让内容内缩
 * （视觉宽度不变、触摸区变宽）。
 *
 * @param widthScale 分体键盘用来把半行重新归一化到组内宽度，整行布局传 1f
 * @param allowExpand 分体键盘的半行不参与扩展
 */
fun computeKeyRowSlots(
    row: List<KeyDef>,
    widthScale: Float = 1f,
    allowExpand: Boolean = true,
    expandKeypressArea: Boolean = false,
): List<KeySlot> {
    if (row.isEmpty()) return emptyList()
    val slots = row.map { def ->
        val base = def.appearance.percentWidth
        KeySlot(percentWidth = if (base == 0f) 0f else base * widthScale)
    }
    if (!allowExpand || !expandKeypressArea) return slots

    // 0f 表示占满剩余空间，按 1f 计入总宽
    var totalWidth = 0f
    slots.forEach { totalWidth += if (it.percentWidth != 0f) it.percentWidth else 1f }
    if (totalWidth >= 1f) return slots

    val free = (1f - totalWidth) / 2f
    // 归一化分母使用扩展前的首/尾键宽度
    val firstScaled = slots.first().percentWidth
    val lastScaled = slots.last().percentWidth
    val list = slots.toMutableList()
    list[0] = list[0].copy(
        percentWidth = firstScaled + free,
        marginStart = if (firstScaled + free > 0f) free / (firstScaled + free) else 0f,
    )
    // 单键行时 first 与 last 是同一个槽位，percentWidth 累加两次。
    val lastIndex = list.lastIndex
    list[lastIndex] = list[lastIndex].copy(
        percentWidth = list[lastIndex].percentWidth + free,
        marginEnd = if (lastScaled + free > 0f) free / (lastScaled + free) else 0f,
    )
    return list
}

/**
 * 分体键盘里非空格行的组内宽度分配。
 *
 * 三个组内占比（[leftInGroup] + [gapInGroup] + [rightInGroup]）在同一行里之和为 1，
 * 直接作为 `matchConstraintPercentWidth` 使用。
 *
 * 奇数行在 `splitRowAtMiddle` 里左右共享中间键，[halfKeyInGroup] 让边界键向缝隙各突出
 * 半个键，形成分体键盘的阶梯错列。
 */
data class SplitRowSpec(
    val leftRow: List<KeyDef>,
    val rightRow: List<KeyDef>,
    /** 整组占父容器的比例 */
    val groupPercent: Float,
    val leftInGroup: Float,
    val gapInGroup: Float,
    val rightInGroup: Float,
    val leftScale: Float,
    val rightScale: Float,
    val halfKeyInGroup: Float,
)

fun computeSplitRowSpec(
    row: List<KeyDef>,
    gapRatio: Float,
    groupPercent: Float,
): SplitRowSpec {
    val (leftRow, rightRow) = splitRowAtMiddle(row)
    val leftRaw = splitRowWidthPercent(leftRow)
    val rightRaw = splitRowWidthPercent(rightRow)
    val totalRaw = (leftRaw + rightRaw).coerceAtLeast(1e-6f)
    val scale = (groupPercent / totalRaw).coerceAtLeast(0f)
    val leftWidth = leftRaw * scale
    val rightWidth = rightRaw * scale
    val groupTotal = (leftWidth + rightWidth + gapRatio).coerceAtMost(1f)
    val protrude = row.size % 2 == 1
    val gapInGroup = if (groupTotal > 0f) gapRatio / groupTotal else 0f
    // 半键突出量不得超过缝隙的一半（gapInGroup / 2），否则缝隙宽度 gapInGroup - 2*halfKeyInGroup
    // 会变成负百分比（gapInGroup = 0 时尤其如此），ConstraintLayout 不接受负的 matchConstraintPercentWidth
    val halfKeyInGroup = if (protrude && groupTotal > 0f) {
        (0.05f * scale / groupTotal).coerceAtMost(gapInGroup / 2f)
    } else {
        0f
    }
    return SplitRowSpec(
        leftRow = leftRow,
        rightRow = rightRow,
        groupPercent = groupTotal,
        leftInGroup = if (groupTotal > 0f) leftWidth / groupTotal else 0f,
        gapInGroup = gapInGroup,
        rightInGroup = if (groupTotal > 0f) rightWidth / groupTotal else 0f,
        leftScale = if (leftRaw > 0f) 1f / leftRaw else 1f,
        rightScale = if (rightRaw > 0f) 1f / rightRaw else 1f,
        halfKeyInGroup = halfKeyInGroup,
    )
}

/**
 * 分体键盘里含空格行的宽度分配。
 *
 * 与 [SplitRowSpec] 的差别：空格键**不参与** `splitRowAtMiddle` 均分，而是独立占据
 * 中间剩余宽度，左右两侧各按 `1 - gapRatio` 收缩。
 */
data class SpaceSplitSpec(
    val leftRow: List<KeyDef>,
    val spaceDef: KeyDef,
    val rightRow: List<KeyDef>,
    val leftWidth: Float,
    val spaceWidth: Float,
    val rightWidth: Float,
    val leftScale: Float,
    val rightScale: Float,
)

/** 该行没有空格键时返回 null（调用方回退到 [computeKeyRowSlots]）。 */
fun computeSpaceSplitSpec(row: List<KeyDef>, gapRatio: Float): SpaceSplitSpec? {
    // 按 viewId 判空格键（键面变换会重建 KeyDef、丢掉子类类型），见 isSpaceKeyDef
    val spaceIndex = row.indexOfFirst { isSpaceKeyDef(it) }
    if (spaceIndex < 0) return null
    val leftRow = row.subList(0, spaceIndex)
    val rightRow = row.subList(spaceIndex + 1, row.size)
    val leftRaw = splitRowWidthPercent(leftRow)
    val rightRaw = splitRowWidthPercent(rightRow)
    val ratio = (1f - gapRatio).coerceAtLeast(0f)
    val leftWidth = (leftRaw * ratio).coerceAtLeast(0f)
    val rightWidth = (rightRaw * ratio).coerceAtLeast(0f)
    return SpaceSplitSpec(
        leftRow = leftRow,
        spaceDef = row[spaceIndex],
        rightRow = rightRow,
        leftWidth = leftWidth,
        spaceWidth = (1f - leftWidth - rightWidth).coerceAtLeast(0f),
        rightWidth = rightWidth,
        leftScale = if (leftRaw > 0f) 1f / leftRaw else 1f,
        rightScale = if (rightRaw > 0f) 1f / rightRaw else 1f,
    )
}

/**
 * 空白比例偏好（百分比整数，`split_keyboard_blank_ratio`）→ 缝隙比例。
 */
fun gapRatioFromBlankPercent(blankRatioPercent: Int): Float =
    (blankRatioPercent / 100f).coerceIn(0f, 0.9f)

/**
 * 宽高比超过阈值才允许分体键盘。高度未知（<= 0，旋转/配置变更时的瞬时回调）时返回 false。
 * 宽高比超过阈值时允许分体布局。
 */
fun isSplitAllowedByRatio(width: Int, height: Int, threshold: Float): Boolean =
    height > 0 && (width.toFloat() / height.toFloat()) > threshold

/** 每行高度占比。 */
fun rowHeightPercent(rowCount: Int): Float = if (rowCount <= 0) 0f else 1f / rowCount
