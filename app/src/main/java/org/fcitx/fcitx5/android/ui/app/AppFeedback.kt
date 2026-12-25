/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.PullToRefresh
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.NumberPickerDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import androidx.compose.ui.res.stringResource
import org.fcitx.fcitx5.android.R

/** App 系列下拉刷新容器，委托 Miuix `PullToRefresh`。 */
@Composable
fun AppPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        pullToRefreshState = state,
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * 顶栏刷新动作：与下拉刷新共用 [AppRefreshState.refresh] 入口。
 *
 * @param tooltip 可选的长按/悬停提示。
 */
@Composable
fun AppRefreshAction(state: AppRefreshState, tooltip: String? = null) {
    AppIconButton(onClick = { state.refresh() }, tooltip = tooltip) {
        AppIcon(
            painter = rememberSymbolPainter(MiuixIcons.Symbol.Refresh),
            contentDescription = stringResource(R.string.retry),
        )
    }
}

/** App 系列数字滚轮，委托 Miuix `NumberPicker`；仅用于有界节点数值。 */
@Composable
fun AppNumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: (Int) -> String = { it.toString() },
) {
    NumberPicker(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        range = range,
        label = label,
    )
}

/** App 系列进度指示，委托 Miuix `LinearProgressIndicator`（确定进度）。 */
@Composable
fun AppLinearProgressIndicator(
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    LinearProgressIndicator(modifier = modifier, progress = progress)
}

/** App 系列进度指示，委托 Miuix `CircularProgressIndicator`。 */
@Composable
fun AppCircularProgressIndicator(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    strokeWidth: Dp = 3.dp,
) {
    CircularProgressIndicator(modifier = modifier, progress = progress, size = size, strokeWidth = strokeWidth)
}

/** App 系列状态徽标，委托 Miuix `Badge`（无内容时为小圆点）。 */
@Composable
fun AppBadge(
    modifier: Modifier = Modifier,
    containerColor: Color = top.yukonga.miuix.kmp.basic.BadgeDefaults.containerColor,
    contentColor: Color = top.yukonga.miuix.kmp.basic.BadgeDefaults.contentColor,
    text: String? = null,
) {
    if (text != null) {
        Badge(modifier = modifier, containerColor = containerColor, contentColor = contentColor) {
            AppText(text = text)
        }
    } else {
        Badge(modifier = modifier, containerColor = containerColor, contentColor = contentColor)
    }
}

/** App 系列带徽标的锚点容器，委托 Miuix `BadgedBox`。 */
@Composable
fun AppBadgedBox(
    modifier: Modifier = Modifier,
    badge: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    BadgedBox(modifier = modifier, badge = { badge() }) { content() }
}

/** App 系列 Tooltip，委托 Miuix `TooltipBox(text=...)`。 */
@Composable
fun AppTooltip(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    top.yukonga.miuix.kmp.basic.TooltipBox(text = text, modifier = modifier, enabled = enabled, content = content)
}

/** App 系列调色板，委托 Miuix `ColorPalette`。 */
@Composable
fun AppColorPalette(
    color: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier,
    showPreview: Boolean = true,
) {
    top.yukonga.miuix.kmp.basic.ColorPalette(color = color, onColorChanged = onColorChanged, modifier = modifier, showPreview = showPreview)
}

/** App 系列精确取色器，委托 Miuix `ColorPicker`。 */
@Composable
fun AppColorPicker(
    color: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier,
    showPreview: Boolean = true,
) {
    top.yukonga.miuix.kmp.basic.ColorPicker(color = color, onColorChanged = onColorChanged, modifier = modifier, showPreview = showPreview)
}
