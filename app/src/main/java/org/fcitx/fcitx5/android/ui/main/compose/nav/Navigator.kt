/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.fcitx.fcitx5.android.ui.main.compose.AppRoute
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf

private val routeListSerializer = ListSerializer(AppRoute.serializer())
private val routeJson = Json { ignoreUnknownKeys = true }

/** 单栏布局的根路由：首页。 */
val RootRoute: AppRoute = AppRoute.Index

/** 双栏布局右栏的根路由：左栏恒为首页，右栏从关于页开始。 */
val DetailRootRoute: AppRoute = AppRoute.About

/**
 * 导航器：返回栈与返回动作的唯一入口。
 *
 * 三条栈各自对应一个渲染位置：
 * - [backStack]：单栏布局的整栈，根是 [RootRoute]；
 * - [homeStack]：双栏布局的左栏，恒定只有 [RootRoute]，左栏不随跳转离开首页；
 * - [detailStack]：双栏布局的右栏，根是 [DetailRootRoute]。
 *
 * [push] 同时写入 [backStack] 与 [detailStack]，[pop] 同时弹出两者的栈顶，因此切换布局时
 * 已打开页面的相对顺序保持不变。两条可变栈始终保留根项——空返回栈会让 NavDisplay 抛
 * IllegalArgumentException。
 *
 * 每条栈都保持单实例：同值 key 重复入栈会被 miuix-nav 在 reconcile 时拒绝（两个条目抢同一份
 * contentKey 的 rememberSaveable 槽位），[push] 因此把栈内已有的目标移到栈顶而不是再压一份。
 */
class Navigator(
    initialBackStack: List<AppRoute> = listOf(RootRoute),
) {
    /** 单栏布局渲染的栈。 */
    val backStack: NavBackStack = initialBackStack.toNavBackStack()

    /** 双栏布局左栏渲染的栈：只有根首页，不参与入栈与出栈。 */
    val homeStack: NavBackStack = navBackStackOf(RootRoute)

    /** 双栏布局右栏渲染的栈：根是 [DetailRootRoute]，其上接单栏栈除首页外的条目。 */
    val detailStack: NavBackStack = initialBackStack.detailStackOf()

    private fun List<AppRoute>.toNavBackStack(): NavBackStack =
        navBackStackOf(*toTypedArray())

    private fun List<AppRoute>.detailStackOf(): NavBackStack {
        val routes = mutableListOf(DetailRootRoute)
        drop(1).forEach { route ->
            if (route != DetailRootRoute) routes.add(route)
        }
        return routes.toNavBackStack()
    }

    /**
     * 压入路由。
     *
     * 两条栈都按单实例收敛：目标已在栈内时弹出它之上的条目，使其回到栈顶；不在栈内时追加到栈顶。
     * 因此从左栏再次点选右栏已打开过的页面会回到该页面，而不是叠加第二份。
     *
     * @param key 目标路由；[RootRoute] 表示回首页（两条栈都折叠到根）。
     */
    fun push(key: NavKey) {
        if (key == RootRoute) {
            popToRoot()
            return
        }
        pushSingleTop(backStack, key)
        pushSingleTop(detailStack, key)
    }

    private fun pushSingleTop(stack: NavBackStack, key: NavKey) {
        val index = stack.indexOf(key)
        if (index < 0) {
            stack.add(key)
            return
        }
        while (stack.lastIndex > index) stack.removeAt(stack.lastIndex)
    }

    /** 弹出两条可变栈的栈顶；各自只剩根路由时不动作。 */
    fun pop() {
        popTop(backStack)
        popTop(detailStack)
    }

    private fun popTop(stack: NavBackStack) {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    /** 折叠到根路由：单栏栈回到首页，右栏栈回到关于页。 */
    fun popToRoot() {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        while (detailStack.size > 1) detailStack.removeAt(detailStack.lastIndex)
    }

    companion object {
        /**
         * 返回栈的保存与恢复。
         *
         * 只保存单栏栈：左栏栈恒定，右栏栈由单栏栈按构造规则重建，避免多份状态分开持久化后不一致。
         */
        val Saver: Saver<Navigator, String> =
            Saver(
                save = { navigator ->
                    routeJson.encodeToString(
                        routeListSerializer,
                        navigator.backStack.filterIsInstance<AppRoute>(),
                    )
                },
                restore = { encoded ->
                    val saved = routeJson.decodeFromString(routeListSerializer, encoded)
                    Navigator(
                        if (saved.isEmpty() || saved.first() != RootRoute) {
                            listOf(RootRoute) + saved
                        } else {
                            saved
                        }
                    )
                },
            )
    }
}

/**
 * 记住导航器实例，并随宿主保存与恢复返回栈。
 *
 * @param startRoute 首次组合时的根路由；恢复时以保存的返回栈为准。
 */
@Composable
fun rememberNavigator(startRoute: AppRoute = RootRoute): Navigator =
    rememberSaveable(startRoute, saver = Navigator.Saver) {
        Navigator(listOf(startRoute))
    }
