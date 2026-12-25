/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 *
 * custom: 触控笔手写浮动工具箱卡片，承载拖柄、按钮、候选行与卡片底。
 */
package org.fcitx.fcitx5.android.input.handwriting

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.input.bar.inputFeedback
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppSurface
import org.fcitx.fcitx5.android.ui.app.AppText
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 卡片尺寸（dp）：116 = 拖柄 22 + 第一行 38 + 第二行 32 + 候选行 24。 */
private val CardWidth = 194.dp
private val CardHeight = 116.dp
private val HandleHeight = 22.dp
private val FirstRowHeight = 38.dp
private val SecondRowHeight = 32.dp
private val CandidateRowHeight = 24.dp

private val CircleSize = 34.dp
private val PillHeight = 30.dp
private val PillGap = 4.dp
private val EdgeMargin = 8.dp
private val CandidatePadding = 8.dp

private val CardCorner = 18.dp
private val HandleBarWidth = 28.dp
private val HandleBarHeight = 4.dp

@Composable
private fun cardColor(): Color = MiuixTheme.colorScheme.surfaceVariant

@Composable
private fun fillColor(): Color = MiuixTheme.colorScheme.secondaryContainer

@Composable
private fun iconColor(): Color = MiuixTheme.colorScheme.onSurface

@Composable
private fun accentColor(): Color = MiuixTheme.colorScheme.primary

@Composable
private fun onAccentColor(): Color = MiuixTheme.colorScheme.onPrimary

@Composable
private fun engineLabelColor(): Color = MiuixTheme.colorScheme.onSurfaceVariantSummary

/**
 * 工具箱卡片：所有可见元素均由组合渲染，配色直接取 [MiuixTheme.colorScheme]。
 *
 * 拖柄手势由外部传入，位置与命中判定由薄 View 统一持有，卡片不自行维护坐标。
 */
@Composable
internal fun StylusToolboxCard(
    candidates: List<String>,
    engineLabel: String?,
    onAction: (StylusToolboxAction) -> Unit,
    onPick: (Int) -> Unit,
    onHandleDragStart: () -> Unit,
    onHandleDrag: (Offset) -> Unit,
    onHandleDragEnd: () -> Unit,
    handlePressed: Boolean,
) {
    AppSurface(
        modifier = Modifier.size(CardWidth, CardHeight),
        shape = RoundedCornerShape(CardCorner),
        color = cardColor(),
        shadowElevation = 8.dp,
    ) {
        Column(Modifier.fillMaxSize()) {
            DragHandle(
                pressed = handlePressed,
                onStart = onHandleDragStart,
                onDrag = onHandleDrag,
                onEnd = onHandleDragEnd,
            )
            FirstRow(onAction)
            SecondRow(onAction)
            CandidateRow(candidates, engineLabel, onPick)
        }
    }
}

@Composable
private fun DragHandle(
    pressed: Boolean,
    onStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onEnd: () -> Unit,
) {
    val barColor = if (pressed) iconColor().copy(alpha = 0.4f) else iconColor().copy(alpha = 0.2f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HandleHeight)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onStart() },
                    onDrag = { _, delta -> onDrag(delta) },
                    onDragEnd = { onEnd() },
                    onDragCancel = { onEnd() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(HandleBarWidth, HandleBarHeight)
                .background(barColor, RoundedCornerShape(HandleBarHeight / 2)),
        )
    }
}

@Composable
private fun FirstRow(onAction: (StylusToolboxAction) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FirstRowHeight),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleButton(StylusToolboxAction.Undo, R.drawable.ic_baseline_undo_24, onAction)
        CircleButton(StylusToolboxAction.Redo, R.drawable.ic_baseline_redo_24, onAction)
        CircleButton(StylusToolboxAction.Keyboard, R.drawable.ic_baseline_keyboard_24, onAction)
        CircleButton(StylusToolboxAction.Backspace, R.drawable.ic_baseline_backspace_24, onAction)
    }
}

@Composable
private fun SecondRow(onAction: (StylusToolboxAction) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(SecondRowHeight)
            .padding(horizontal = EdgeMargin),
        horizontalArrangement = Arrangement.spacedBy(PillGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(
            StylusToolboxAction.Space,
            R.drawable.ic_baseline_space_bar_24,
            onAction,
            Modifier.weight(1f),
        )
        PillButton(
            StylusToolboxAction.Enter,
            R.drawable.ic_baseline_keyboard_return_24,
            onAction,
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun CandidateRow(
    candidates: List<String>,
    engineLabel: String?,
    onPick: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(CandidateRowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (candidates.isEmpty()) {
            val label = engineLabel?.takeIf { it.isNotBlank() }
            if (label != null) {
                AppText(
                    text = label,
                    color = engineLabelColor(),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = CandidatePadding),
                )
            }
            return@Row
        }
        candidates.forEachIndexed { index, text ->
            AppText(
                text = text,
                color = iconColor(),
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxHeight()
                    .inputFeedback()
                    .clickable { onPick(index) }
                    .padding(horizontal = CandidatePadding),
            )
        }
    }
}

@Composable
private fun CircleButton(
    action: StylusToolboxAction,
    iconRes: Int,
    onAction: (StylusToolboxAction) -> Unit,
) {
    ToolboxButton(
        action = action,
        iconRes = iconRes,
        onAction = onAction,
        size = CircleSize,
        shape = RoundedCornerShape(50),
    )
}

@Composable
private fun PillButton(
    action: StylusToolboxAction,
    iconRes: Int,
    onAction: (StylusToolboxAction) -> Unit,
    modifier: Modifier,
) {
    ToolboxButton(
        action = action,
        iconRes = iconRes,
        onAction = onAction,
        size = null,
        shape = RoundedCornerShape(50),
        modifier = modifier.height(PillHeight),
    )
}

@Composable
private fun ToolboxButton(
    action: StylusToolboxAction,
    iconRes: Int,
    onAction: (StylusToolboxAction) -> Unit,
    size: Dp?,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
) {
    val accent = action == StylusToolboxAction.Backspace || action == StylusToolboxAction.Enter
    val background = if (accent) accentColor() else fillColor()
    val tint = if (accent) onAccentColor() else iconColor()
    val sizeModifier = if (size != null) Modifier.size(size) else Modifier
    AppIconButton(
        onClick = { onAction(action) },
        modifier = modifier.then(sizeModifier),
        backgroundColor = background,
        cornerRadius = if (size != null) size / 2 else PillHeight / 2,
    ) {
        AppIcon(
            painter = painterResource(iconRes),
            contentDescription = action.name,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}