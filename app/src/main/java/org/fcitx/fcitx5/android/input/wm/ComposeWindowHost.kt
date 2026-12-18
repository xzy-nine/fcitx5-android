/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.wm

import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import org.fcitx.fcitx5.android.input.keyboard.rememberActiveTheme
import org.fcitx.fcitx5.android.input.ui.AppSnackbarHost
import org.fcitx.fcitx5.android.input.ui.LocalAppSnackbarHost
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * IME 浮层 ComposeView 的公共宿主：强制 LTR、按 View 树生命周期释放组合，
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

/**
 * 为 [ComposeWindow] 创建统一的 View 宿主（ComposeView + MiuixTheme + 弹层宿主）。
 *
 * **弹层宿主必须在这里**：miuix 的 `OverlayDialog` / `OverlayListPopup` 通过
 * CompositionLocal 找 `MiuixPopupHost`，而 CompositionLocal 不跨 `ComposeView` 边界。
 * 每个窗口都是独立的 ComposeView 与独立 composition，在 IME 根组合包一层 Scaffold
 * 对这些窗口**不可见**，窗口内的弹层会静默不渲染。因此宿主就放在窗口自己的组合根上：
 * 每个窗口各有一个，彼此独立，弹层覆盖自己的整块内容。
 *
 * **深浅跟随键盘主题而非系统**：IME 的底色由 fcitx 主题决定，用户常让键盘主题与系统
 * 深浅不一致。此处按 `theme.keyboardColor` 的明度二选一，与工具栏取前景色的口径相同，
 * 否则深色键盘上会弹出浅色弹层。
 *
 * 同一个 Scaffold 的 `snackbarHost` 槽承载 Snackbar：位置与避让由 Scaffold 计算，
 * 子树经 [LocalAppSnackbarHost] 取用。
 *
 * 背景透明以沿用键盘主题底图；IME 的 insets 由 `InputView` 自行处理，故清零。
 * 强制 LTR 布局方向，保证内部绝对定位（如子菜单锚定）不受 RTL 反转影响。
 */
fun createComposeWindowView(
    context: Context,
    content: @Composable () -> Unit,
): ComposeView = ComposeView(context).applyImeComposition {
    val snackbarHostState = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalAppSnackbarHost provides snackbarHostState) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { AppSnackbarHost(snackbarHostState) },
        ) {
            // insets 已清零，padding 恒为 0；调用方内容本就自己铺满窗口
            content()
        }
    }
}
