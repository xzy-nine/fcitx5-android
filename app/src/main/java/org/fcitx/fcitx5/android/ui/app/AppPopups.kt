/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.app

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * App 系列弹层的共享默认值。
 *
 * IME 与设置页的弹层边距共用同一口径：比 Miuix 设置页更紧凑，适配 IME 较矮的窗口。
 */
object AppPopups {

    /** 弹层的默认外部边距。 */
    val DefaultOutsideMargin = DpSize(16.dp, 16.dp)

    /** 弹层的默认内部边距。 */
    val DefaultInsideMargin = DpSize(24.dp, 20.dp)
}
