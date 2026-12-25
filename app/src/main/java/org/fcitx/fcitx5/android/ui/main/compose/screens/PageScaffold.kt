/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.daemon.FcitxDaemon
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceProvider
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppPullToRefresh
import org.fcitx.fcitx5.android.ui.app.AppScaffold
import org.fcitx.fcitx5.android.ui.app.AppTopAppBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 公共页面骨架：顶栏 + LazyColumn 内容，统一各设置页的外观与滚动联动。
 *
 * 顶栏为纯色 surface；毛玻璃形态由 [AppTopAppBar] 的 `glass` 参数提供，默认关闭。
 *
 * @param title 页面标题
 * @param onBack 返回按钮回调，null 则不显示返回按钮
 * @param actions 顶栏右侧操作按钮
 * @param bottomBar 底部栏
 * @param floatingActionButton 悬浮操作按钮
 * @param contentBottomPadding 内容区额外的底部留白（有 FAB 时避免最后一项被遮挡）
 * @param listState 列表状态，调用方需要滚动/定位时传入
 * @param isRefreshing 是否正在刷新；true 时启用下拉刷新容器并显示指示器
 * @param onRefresh 下拉触发刷新回调；与顶部刷新按钮共用同一刷新入口
 * @param content LazyColumn 内容构建器
 */
@Composable
fun PageScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
    listState: LazyListState = rememberLazyListState(),
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    AppScaffold(
        topBar = {
            AppTopAppBar(
                title = title,
                navigationIcon = {
                    if (onBack != null) {
                        AppIconButton(onClick = onBack) {
                            AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Back), contentDescription = null)
                        }
                    }
                },
                actions = { actions() },
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        containerColor = MiuixTheme.colorScheme.surface,
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            val list: @Composable () -> Unit = {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding(),
                        bottom = paddingValues.calculateBottomPadding() + contentBottomPadding,
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    overscrollEffect = null,
                    content = content,
                )
            }
            if (onRefresh != null) {
                AppPullToRefresh(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) { list() }
            } else {
                list()
            }
        }
    }
}

/**
 * 页面级运行时作用域：context 与 scope 随页面组合生命周期存在。
 * 支持解构：`val (context, scope) = rememberPageScope()`。
 */
@Stable
class PageScope internal constructor(
    val context: Context,
    val scope: CoroutineScope,
) {
    operator fun component1(): Context = context
    operator fun component2(): CoroutineScope = scope
}

/** 记住当前页面的 [PageScope]。 */
@Composable
fun rememberPageScope(): PageScope {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(context, scope) { PageScope(context, scope) }
}

/**
 * 连接 fcitx 并在页面离开组合时断开。
 * [onDispose] 在 disconnect 之前执行，用于保存等清理。
 */
@Composable
fun rememberFcitxConnection(
    name: String,
    onDispose: (FcitxConnection) -> Unit = {},
): FcitxConnection {
    val connection = remember { FcitxDaemon.connect(name) }
    DisposableEffect(connection) {
        onDispose {
            onDispose(connection)
            FcitxDaemon.disconnect(name)
        }
    }
    return connection
}

/**
 * 监听一个或多个 [ManagedPreferenceProvider] 的变更，返回自增版本号，
 * 用于在 `remember(version)` 中重新读取非 Compose State 的偏好。
 */
@Composable
fun rememberPreferenceVersion(vararg providers: ManagedPreferenceProvider): Int {
    var version by remember { mutableIntStateOf(0) }
    DisposableEffect(*providers) {
        val listener = ManagedPreferenceProvider.OnChangeListener { version += 1 }
        providers.forEach { it.registerOnChangeListener(listener) }
        onDispose { providers.forEach { it.unregisterOnChangeListener(listener) } }
    }
    return version
}

/**
 * 包装返回 `Uri?` 的 ActivityResultContract：结果非空时回调 [onResult]，
 * 统一省略各页 `if (uri == null) return@rememberLauncherForActivityResult` 样板。
 */
@Composable
fun rememberUriLauncher(
    contract: ActivityResultContract<String, Uri?>,
    onResult: (Uri) -> Unit,
): ManagedActivityResultLauncher<String, Uri?> =
    rememberLauncherForActivityResult(contract) { uri ->
        if (uri != null) onResult(uri)
    }