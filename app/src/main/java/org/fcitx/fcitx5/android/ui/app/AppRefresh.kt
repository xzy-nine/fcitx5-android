/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 列表页的手动刷新状态：防重入、驱动下拉指示器，并提供顶栏刷新按钮。
 *
 * 下拉刷新与顶栏按钮共用 [refresh] 入口；刷新进行中再次触发会被忽略。
 *
 * @param scope 执行刷新协程的作用域；默认取当前组合的 rememberCoroutineScope。
 * @param refreshAction 刷新动作；返回时结束 [isRefreshing]。
 */
@Stable
class AppRefreshState internal constructor(
    private val scope: CoroutineScope,
    private val refreshAction: suspend () -> Unit,
) {
    /** 是否正在刷新；驱动下拉指示器与防重入。 */
    var isRefreshing by mutableStateOf(false)
        private set

    /** 触发刷新；正在刷新时忽略本次调用。 */
    fun refresh() {
        if (isRefreshing) return
        isRefreshing = true
        scope.launch {
            try {
                refreshAction()
            } finally {
                isRefreshing = false
            }
        }
    }
}

/** 记住列表页的 [AppRefreshState]。 */
@Composable
fun rememberAppRefreshState(refreshAction: suspend () -> Unit): AppRefreshState {
    val scope = rememberCoroutineScope()
    return remember(scope) { AppRefreshState(scope, refreshAction) }
}
