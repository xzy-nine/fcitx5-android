/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

/** 文本键盘的 Caps 状态，由 [TextKeyboardState] 持有并驱动键面变换。 */
enum class CapsState { None, Once, Lock }

/** 文本键盘的初始键位，供 [TextKeyboardState.layout] 按状态变换后交给 Compose 渲染。 */
val TextKeyboardLayout: List<List<KeyDef>> = listOf(
    listOf(
        AlphabetKey("Q", "1"),
        AlphabetKey("W", "2"),
        AlphabetKey("E", "3"),
        AlphabetKey("R", "4"),
        AlphabetKey("T", "5"),
        AlphabetKey("Y", "6"),
        AlphabetKey("U", "7"),
        AlphabetKey("I", "8"),
        AlphabetKey("O", "9"),
        AlphabetKey("P", "0")
    ),
    listOf(
        AlphabetKey("A", "@"),
        AlphabetKey("S", "*"),
        AlphabetKey("D", "+"),
        AlphabetKey("F", "-"),
        AlphabetKey("G", "="),
        AlphabetKey("H", "/"),
        AlphabetKey("J", "#"),
        AlphabetKey("K", "("),
        AlphabetKey("L", ")")
    ),
    listOf(
        CapsKey(),
        AlphabetKey("Z", "'"),
        AlphabetKey("X", ":"),
        AlphabetKey("C", "\""),
        AlphabetKey("V", "?"),
        AlphabetKey("B", "!"),
        AlphabetKey("N", "~"),
        AlphabetKey("M", "\\"),
        BackspaceKey()
    ),
    listOf(
        LayoutSwitchKey("?123", KeyboardLayoutNames.Number),
        CommaKey(0.1f, KeyDef.Appearance.Variant.Alternative),
        LanguageKey(),
        SpaceKey(),
        SymbolKey(".", 0.1f, KeyDef.Appearance.Variant.Alternative),
        ReturnKey()
    )
)
