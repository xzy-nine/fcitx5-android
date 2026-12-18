/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.content.Context
import android.graphics.Point
import android.os.Build
import org.fcitx.fcitx5.android.input.bar.ToolbarHeight
import org.fcitx.fcitx5.android.utils.windowManager

/**
 * 键盘区与工具栏的共享像素换算。
 *
 * 键盘高度取显示高度基准乘以键盘高度百分比，工具栏高度取键盘高度的百分比。
 * 预览与 IME 使用同一组换算。
 */
object KeyboardMetrics {

    /** 键盘高度百分比所乘的显示高度基准。 */
    fun baseHeightPx(context: Context, base: KeyboardHeightPercentBase): Int = when (base) {
        KeyboardHeightPercentBase.DisplayMetrics -> context.resources.displayMetrics.heightPixels
        KeyboardHeightPercentBase.RealSize -> Point().also {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display
            } else {
                context.windowManager.defaultDisplay
            }.getRealSize(it)
        }.y
    }

    fun keyboardHeightPx(baseHeightPx: Int, keyboardHeightPercent: Int): Int =
        baseHeightPx * keyboardHeightPercent / 100

    fun toolbarHeightPx(keyboardHeightPx: Int, toolbarHeightPercent: Int): Int =
        ToolbarHeight.heightPx(keyboardHeightPx, toolbarHeightPercent)

    /** 键盘区与工具栏合计高度。 */
    fun totalHeightPx(keyboardHeightPx: Int, toolbarHeightPercent: Int): Int =
        keyboardHeightPx + toolbarHeightPx(keyboardHeightPx, toolbarHeightPercent)
}
