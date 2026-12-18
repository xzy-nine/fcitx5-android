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
 * [openBranch] 与 [pushDetail] 同时写入 [backStack] 与 [detailStack]，[pop] 同时弹出两者的
 * 栈顶，因此切换布局时已打开页面的相对顺序保持不变。两条可变栈始终保留根项——空返回栈会让
 * NavDisplay 抛 IllegalArgumentException。
 *
 * 从根导航面选中的二级设置页只保留一个：单栏栈形如 `[首页, 二级页, 详情页...]`，双栏右栏
 * 形如 `[关于, 二级页, 详情页...]`。[openBranch] 重置当前分支，[pushDetail] 只在其上追加
 * 或回到已有详情页。
 *
 * 每条栈都保持单实例：同值 key 重复入栈会被 miuix-nav 在 reconcile 时拒绝（两个条目抢同一份
 * contentKey 的 rememberSaveable 槽位），两个入口都避免再压入同值 key。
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
     * 从根导航面打开设置分支。
     *
     * 两条栈清除根之上的条目后放入 [key]：单栏栈得到 `[首页, key]`，双栏右栏得到
     * `[关于, key]`，栈中原有的二级设置页与详情页一并被替换。目标为根路由时只折叠到根：
     * [RootRoute] 让单栏回首页、右栏回关于页；[DetailRootRoute] 在单栏回到关于页、右栏保持
     * 关于页。
     *
     * @param key 首页、设置搜索或外部入口选中的路由。
     */
    fun openBranch(key: NavKey) {
        if (key == RootRoute || key == DetailRootRoute) {
            popToRoot()
            if (key == DetailRootRoute && backStack.lastOrNull() != DetailRootRoute) {
                backStack.add(key)
            }
            return
        }
        resetBranch(backStack, key)
        resetBranch(detailStack, key)
    }

    private fun resetBranch(stack: NavBackStack, key: NavKey) {
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        stack.add(key)
    }

    /**
     * 在当前分支内压入详情页。
     *
     * 两条栈都把 [key] 追加到栈顶，返回时先回到其父页面；当前二级设置页保持不变。目标为
     * 根路由时按 [openBranch] 处理。
     *
     * @param key 页面内部下钻的目标路由。
     */
    fun pushDetail(key: NavKey) {
        if (key == RootRoute || key == DetailRootRoute) {
            openBranch(key)
            return
        }
        backStack.add(key)
        detailStack.add(key)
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
        /** 序列化当前返回栈；供持久化与返回栈重建验证共用。 */
        fun encodeBackStack(navigator: Navigator): String =
            routeJson.encodeToString(
                routeListSerializer,
                navigator.backStack.filterIsInstance<AppRoute>(),
            )

        /** 从序列化结果重建导航器；缺失或不在首位的首页会补回根位置。 */
        fun decodeBackStack(encoded: String): Navigator {
            val saved = routeJson.decodeFromString(routeListSerializer, encoded)
            return Navigator(
                if (saved.isEmpty() || saved.first() != RootRoute) {
                    listOf(RootRoute) + saved
                } else {
                    saved
                }
            )
        }

        /**
         * 返回栈的保存与恢复。
         *
         * 只保存单栏栈：左栏栈恒定，右栏栈由单栏栈按构造规则重建，避免多份状态分开持久化后不一致。
         */
        val Saver: Saver<Navigator, String> =
            Saver(
                save = { navigator -> encodeBackStack(navigator) },
                restore = { encoded -> decodeBackStack(encoded) },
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
