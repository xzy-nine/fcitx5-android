/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.wm

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import org.fcitx.fcitx5.android.input.keyboard.rememberActiveTheme
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * 为独立 ComposeView 薄壳设置强制 LTR、按 View 树生命周期释放组合，
 * 并在键盘主题明度对应的 MiuixTheme 内渲染 [content]。
 */
fun ComposeView.applyImeComposition(content: @Composable () -> Unit): ComposeView = apply {
    layoutDirection = View.LAYOUT_DIRECTION_LTR
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        val theme = rememberActiveTheme()
        val mode = if (Color(theme.colors.keyboardColor).luminance() > 0.5f) {
            ColorSchemeMode.Light
        } else {
            ColorSchemeMode.Dark
        }
        MiuixTheme(controller = remember(mode) { ThemeController(mode) }) {
            content()
        }
    }
}
