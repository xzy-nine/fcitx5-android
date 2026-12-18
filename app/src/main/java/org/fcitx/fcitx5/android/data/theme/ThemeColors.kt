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
}
