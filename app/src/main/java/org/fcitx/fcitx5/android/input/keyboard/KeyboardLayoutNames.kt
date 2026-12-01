/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

/**
 * 键盘布局名常量。
 *
 * - [Text] 对应 QWERTY 文本布局；
 * - [Number] 对应数字/符号布局。
 *
 * `LayoutSwitchKey` / `KeyboardWindow.currentLayout` 等以字符串标识布局，取值于此。
 */
object KeyboardLayoutNames {
    const val Text = "Text"
    const val Number = "Number"

    /** custom: 手写布局（第三种布局，候选走真正的候选栏）。 */
    const val Handwriting = "Handwriting"
}
