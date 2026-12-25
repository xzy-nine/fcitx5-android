/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme

import kotlinx.serialization.Serializable
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** 主题的 21 个 ARGB 颜色；Custom、Builtin 与 Monet 共用同一组字段。 */
@Serializable
@Parcelize
data class ThemeColors(
    val backgroundColor: Int,
    val barColor: Int,
    val keyboardColor: Int,
    val keyBackgroundColor: Int,
    val keyTextColor: Int,
    val candidateTextColor: Int,
    val candidateLabelColor: Int,
    val candidateCommentColor: Int,
    val altKeyBackgroundColor: Int,
    val altKeyTextColor: Int,
    val accentKeyBackgroundColor: Int,
    val accentKeyTextColor: Int,
    val keyPressHighlightColor: Int,
    val keyShadowColor: Int,
    val popupBackgroundColor: Int,
    val popupTextColor: Int,
    val spaceBarColor: Int,
    val dividerColor: Int,
    val clipboardEntryColor: Int,
    val genericActiveBackgroundColor: Int,
    val genericActiveForegroundColor: Int,
) : Parcelable {
    /**
     * 允许直接用 `0xAARRGGBB` 字面量构造：Kotlin 把超过 Int 上限的十六进制字面量视为 Long。
     */
    constructor(
        backgroundColor: Number,
        barColor: Number,
        keyboardColor: Number,
        keyBackgroundColor: Number,
        keyTextColor: Number,
        candidateTextColor: Number,
        candidateLabelColor: Number,
        candidateCommentColor: Number,
        altKeyBackgroundColor: Number,
        altKeyTextColor: Number,
        accentKeyBackgroundColor: Number,
        accentKeyTextColor: Number,
        keyPressHighlightColor: Number,
        keyShadowColor: Number,
        popupBackgroundColor: Number,
        popupTextColor: Number,
        spaceBarColor: Number,
        dividerColor: Number,
        clipboardEntryColor: Number,
        genericActiveBackgroundColor: Number,
        genericActiveForegroundColor: Number,
    ) : this(
        backgroundColor.toInt(),
        barColor.toInt(),
        keyboardColor.toInt(),
        keyBackgroundColor.toInt(),
        keyTextColor.toInt(),
        candidateTextColor.toInt(),
        candidateLabelColor.toInt(),
        candidateCommentColor.toInt(),
        altKeyBackgroundColor.toInt(),
        altKeyTextColor.toInt(),
        accentKeyBackgroundColor.toInt(),
        accentKeyTextColor.toInt(),
        keyPressHighlightColor.toInt(),
        keyShadowColor.toInt(),
        popupBackgroundColor.toInt(),
        popupTextColor.toInt(),
        spaceBarColor.toInt(),
        dividerColor.toInt(),
        clipboardEntryColor.toInt(),
        genericActiveBackgroundColor.toInt(),
        genericActiveForegroundColor.toInt(),
    )

    /** 可编辑的 21 个颜色字段：序号、标签与读取器。 */
    val editableFields: List<Triple<Int, String, (ThemeColors) -> Int>>
        get() = listOf(
            Triple(0, "backgroundColor") { it.backgroundColor },
            Triple(1, "barColor") { it.barColor },
            Triple(2, "keyboardColor") { it.keyboardColor },
            Triple(3, "keyBackgroundColor") { it.keyBackgroundColor },
            Triple(4, "keyTextColor") { it.keyTextColor },
            Triple(5, "candidateTextColor") { it.candidateTextColor },
            Triple(6, "candidateLabelColor") { it.candidateLabelColor },
            Triple(7, "candidateCommentColor") { it.candidateCommentColor },
            Triple(8, "altKeyBackgroundColor") { it.altKeyBackgroundColor },
            Triple(9, "altKeyTextColor") { it.altKeyTextColor },
            Triple(10, "accentKeyBackgroundColor") { it.accentKeyBackgroundColor },
            Triple(11, "accentKeyTextColor") { it.accentKeyTextColor },
            Triple(12, "keyPressHighlightColor") { it.keyPressHighlightColor },
            Triple(13, "keyShadowColor") { it.keyShadowColor },
            Triple(14, "popupBackgroundColor") { it.popupBackgroundColor },
            Triple(15, "popupTextColor") { it.popupTextColor },
            Triple(16, "spaceBarColor") { it.spaceBarColor },
            Triple(17, "dividerColor") { it.dividerColor },
            Triple(18, "clipboardEntryColor") { it.clipboardEntryColor },
            Triple(19, "genericActiveBackgroundColor") { it.genericActiveBackgroundColor },
            Triple(20, "genericActiveForegroundColor") { it.genericActiveForegroundColor },
        )

    /** 返回替换第 [index] 个颜色字段后的副本。 */
    fun withColor(index: Int, argb: Int): ThemeColors = when (index) {
        0 -> copy(backgroundColor = argb)
        1 -> copy(barColor = argb)
        2 -> copy(keyboardColor = argb)
        3 -> copy(keyBackgroundColor = argb)
        4 -> copy(keyTextColor = argb)
        5 -> copy(candidateTextColor = argb)
        6 -> copy(candidateLabelColor = argb)
        7 -> copy(candidateCommentColor = argb)
        8 -> copy(altKeyBackgroundColor = argb)
        9 -> copy(altKeyTextColor = argb)
        10 -> copy(accentKeyBackgroundColor = argb)
        11 -> copy(accentKeyTextColor = argb)
        12 -> copy(keyPressHighlightColor = argb)
        13 -> copy(keyShadowColor = argb)
        14 -> copy(popupBackgroundColor = argb)
        15 -> copy(popupTextColor = argb)
        16 -> copy(spaceBarColor = argb)
        17 -> copy(dividerColor = argb)
        18 -> copy(clipboardEntryColor = argb)
        19 -> copy(genericActiveBackgroundColor = argb)
        20 -> copy(genericActiveForegroundColor = argb)
        else -> this
    }
}
