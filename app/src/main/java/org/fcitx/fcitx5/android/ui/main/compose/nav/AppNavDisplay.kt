/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.nav

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 当前渲染列所属的导航器。 */
private val LocalNavigator = staticCompositionLocalOf<Navigator?> { null }

/**
 * 当前渲染的栈是否还有可回退的页面。
 *
 * 同一个路由在两列里可能处于不同深度：关于页在单栏栈里可回退，在右列里是根。页面据此决定
 * 顶栏要不要显示返回按钮。
 */
private val LocalNavCanPop = staticCompositionLocalOf { false }

/**
 * 页面顶栏的返回回调：当前列还能回退时返回 [Navigator.pop]，停在根路由时返回 null。
 *
 * 返回 null 的页面不渲染返回按钮，避免出现点了没反应的控件。
 */
@Composable
fun navBackIfCanPop(): (() -> Unit)? {
    val navigator = LocalNavigator.current ?: return null
    if (!LocalNavCanPop.current) return null
    return { navigator.pop() }
}

/**
 * 应用导航容器：内容背景、返回栈渲染与返回判定的统一入口。
 *
 * 返回只在这一层判定：所渲染的栈还能回退时交给 [Navigator.pop] 同步弹出，停在根路由时
 * 交给调用方处理。容器背景取 `colorScheme.background`，与页面自身底色一致，转场露出的
 * 边缘不会出现第二种颜色。
 *
 * 转场取 [NavTransitions.MiuixDefault]；圆角由 [cornerClipRadius] 供给，分栏等非屏幕边缘
 * 的布局传入 `0.dp`。
 *
 * @param navigator 当前导航器；返回动作同时作用在两条栈上。
 * @param backStack 要渲染的栈：单栏布局取 [Navigator.backStack]，分栏布局取
 *   [Navigator.homeStack] 或 [Navigator.detailStack]。
 * @param modifier 外层容器的修饰符；调用方在此叠加自身的布局约束。
 * @param cornerClipRadius 转场圆角。
 * @param onBack 根路由上的返回动作。
 * @param content 各路由的 `entry<T> { ... }` 注册。
 */
@Composable
fun AppNavDisplay(
    navigator: Navigator,
    backStack: NavBackStack = navigator.backStack,
    modifier: Modifier = Modifier,
    cornerClipRadius: Dp = rememberNavSystemCornerRadius(),
    onBack: (() -> Unit)?,
    content: NavEntryBuilder.() -> Unit,
) {
    val background = MiuixTheme.colorScheme.background
    CompositionLocalProvider(
        LocalNavigator provides navigator,
        LocalNavCanPop provides (backStack.size > 1),
    ) {
        NavDisplay(
            backStack = backStack,
            modifier = modifier
                .clipToBounds()
                .background(background),
            onBack = {
                if (backStack.size > 1) {
                    navigator.pop()
                } else {
                    onBack?.invoke()
                }
            },
            transition = NavTransitions.MiuixDefault,
            effects = NavDisplayEffects(
                cornerClipRadius = cornerClipRadius,
                backdropColor = background,
                blockInputDuringTransition = true,
            ),
            content = content,
        )
    }
}
