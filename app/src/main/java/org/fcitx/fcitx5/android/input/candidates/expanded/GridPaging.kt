/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.candidates.expanded

import androidx.compose.foundation.lazy.grid.LazyGridState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 网格按整屏翻页：目标行首项贴到视口顶部。展开候选与符号选择器共用同一套滚动约定。
 *
 * 动画滚动依赖 Compose 的 MonotonicFrameClock，必须在 [composeScope] 内执行；
 * 作用域尚未就绪时退回 [fallbackScope] 的无动画滚动，避免 IllegalStateException。
 */
fun LazyGridState.scrollPageByScreen(
    forward: Boolean,
    composeScope: CoroutineScope?,
    fallbackScope: CoroutineScope,
    disableAnimation: () -> Boolean,
) {
    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (visible.isEmpty() || info.totalItemsCount <= 0) return
    val viewportStart = info.viewportStartOffset
    val viewportEnd = info.viewportEndOffset
    val completelyVisible = visible.filter {
        it.offset.y >= viewportStart && it.offset.y + it.size.height <= viewportEnd
    }
    val target = computePageTargetIndex(
        firstVisibleIndex = (completelyVisible.firstOrNull() ?: visible.first()).index,
        lastVisibleIndex = (completelyVisible.lastOrNull() ?: visible.last()).index,
        columns = info.maxSpan,
        totalItemsCount = info.totalItemsCount,
        forward = forward,
    )
    val block: suspend CoroutineScope.() -> Unit = {
        if (disableAnimation()) scrollToItem(target) else animateScrollToItem(target)
    }
    if (composeScope != null) composeScope.launch(block = block)
    else fallbackScope.launch { scrollToItem(target) }
}