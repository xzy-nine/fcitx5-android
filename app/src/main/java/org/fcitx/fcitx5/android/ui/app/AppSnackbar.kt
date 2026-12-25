/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState

/**
 * 当前组合树的 Snackbar 宿主状态。
 *
 * 由 [AppSnackbarHost] 的调用方（`Scaffold` 的 `snackbarHost` 槽）提供，供子树经
 * [rememberAppSnackbar] 取用。默认 null：未提供宿主的组合里调用 showSnackbar 静默无效，
 * 不抛异常。
 */
val LocalAppSnackbarHost = compositionLocalOf<SnackbarHostState?> { null }

/**
 * App 系列 Snackbar 宿主。
 *
 * 放进 `Scaffold` 的 `snackbarHost` 槽：由 Scaffold 负责窗口底部的定位与避让。
 */
@Composable
fun AppSnackbarHost(
    state: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(state = state, modifier = modifier)
}

/** 取当前组合树的 Snackbar 宿主状态；未提供时返回 null。 */
@Composable
fun rememberAppSnackbar(): SnackbarHostState? = LocalAppSnackbarHost.current

/**
 * Snackbar 提示启动器：与 `Context.toast` 同形的方法集合，内部经当前 Snackbar 宿主展示。
 *
 * 未提供宿主时为空操作；用于替换 Compose 页面里的 `context.toast`。
 */
class AppSnackbarLauncher(
    private val context: android.content.Context,
    private val show: (String) -> Unit,
) {
    /** 展示一段文本。 */
    fun show(message: String) = show.invoke(message)

    /** 展示字符串资源。 */
    fun show(@androidx.annotation.StringRes resId: Int) = show(context.getString(resId))

    /** 展示异常的可读消息。 */
    fun show(t: Throwable) = show(t.localizedMessage ?: t.stackTraceToString())
}

/** 取当前组合树的 Snackbar 启动器。 */
@Composable
fun rememberAppSnackbarLauncher(): AppSnackbarLauncher {
    val context = androidx.compose.ui.platform.LocalContext.current
    val host = rememberAppSnackbar()
    val scope = rememberCoroutineScope()
    val show: (String) -> Unit = remember(host, scope) {
        { message ->
            if (host != null) {
                scope.launch { host.showSnackbar(message) }
            }
        }
    }
    return remember(context, show) { AppSnackbarLauncher(context, show) }
}
