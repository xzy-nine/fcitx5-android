/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.bar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.input.status.MorePageCell
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/** 拖动件的宽度：与网格格子同宽的量级，便于「拖出来还是那一格」。 */
private val DRAG_GHOST_WIDTH = 72.dp

/** 拖动件里圆形底的中心到格子顶端的距离（圆底 48dp，其中心在 24dp 处）。 */
private val DRAG_GHOST_ICON_CENTER = 24.dp

/**
 * 拖动浮层：跟随手指的拖动件 + 目标槽高亮。
 *
 * 挂在 IME 根组合、铺满整个 IME 窗口，因此它的坐标系就是**窗口绝对坐标**，
 * 与 [ToolbarDragState] 里上报的槽位矩形口径一致，可以直接拿矩形做位移。
 *
 * 只**绘制**不消费触摸（没有任何 pointer handler）：工具栏行与更多页网格各自持有手势，
 * 这里若也参与命中就会抢走它们的事件。
 *
 * 拖动件画的是被拖格子的完整样子（圆形底 + 图标 + 文案），而不只是一个图标：
 * 手指拖的是「那一格」，它应当整体跟手，落下时才能与网格里的格子对得上。
 */
@Composable
fun ToolbarDragOverlay(
    drag: ToolbarDragState,
    modifier: Modifier = Modifier,
) {
    val draggingId = drag.dragging ?: return
    val density = LocalDensity.current
    val pointer = drag.pointer

    Box(modifier = modifier.fillMaxSize()) {
        // 目标槽高亮画在拖动件之下，避免反过来遮住手指
        (drag.target as? ToolbarDrop.Docked)?.drop?.anchor?.let { anchor ->
            HighlightSlot(anchor)
        }
        drag.gridAnchor()?.let { anchor ->
            HighlightSlot(anchor)
        }

        val halfWidthPx = with(density) { DRAG_GHOST_WIDTH.toPx() / 2f }
        val iconCenterPx = with(density) { DRAG_GHOST_ICON_CENTER.toPx() }
        Box(
            modifier = Modifier
                .offset {
                    // 以圆形底对准手指：横向居中、纵向把圆底中心落在手指处
                    IntOffset(
                        (pointer.x - halfWidthPx).roundToInt(),
                        (pointer.y - iconCenterPx).roundToInt(),
                    )
                }
                .size(DRAG_GHOST_WIDTH)
                // 半透明 + 轻微放大：能看清被拖的是哪一格，同时明确「它浮起来了」
                .graphicsLayer {
                    alpha = 0.9f
                    scaleX = 1.08f
                    scaleY = 1.08f
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            DragGhost(draggingId)
        }
    }
}

/**
 * 拖动件的格内容：与网格格子同构（圆底 + 图标 + 文案）。
 *
 * 不复用网格的格子 Composable：那个带点击与长按拖手势，浮层里必须完全无手势，
 * 否则会抢走正在被它跟随的那次拖动。
 */
@Composable
private fun DragGhost(id: String) {
    val button = ToolbarButton.entries.firstOrNull { it.id == id }
    val fixed = MorePageCell.fixedById(id)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (button != null) {
                ToolbarButtonIcon(
                    button = button,
                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                GhostFixedIcon(cell = fixed, tint = MiuixTheme.colorScheme.onSecondaryContainer)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = ghostLabel(button, fixed),
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 固定功能项的图标：按 id 反查，id 与图标由 [MorePageCell] 系列拥有，这里不再抄一份。 */
@Composable
private fun GhostFixedIcon(cell: MorePageCell?, tint: Color) {
    val iconRes = when (cell) {
        MorePageCell.UndoRedoToggle -> R.drawable.ic_baseline_undo_24
        MorePageCell.ResetLayout -> R.drawable.ic_baseline_settings_backup_restore_24
        MorePageCell.ReloadConfig -> R.drawable.ic_baseline_sync_24
        MorePageCell.Settings -> R.drawable.ic_baseline_settings_24
        MorePageCell.EditorInfo -> R.drawable.ic_baseline_info_24
        else -> 0
    }
    if (iconRes != 0) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** 拖动件的文案：可移动按钮用按钮标签，固定功能项用各自字符串。 */
@Composable
private fun ghostLabel(button: ToolbarButton?, cell: MorePageCell?): String = when {
    button != null -> stringResource(ToolbarButtonSpec.labelOf(button))
    cell != null -> stringResource(
        when (cell) {
            MorePageCell.UndoRedoToggle -> R.string.more_page_undo_redo_toggle
            MorePageCell.ResetLayout -> R.string.more_page_reset_layout
            MorePageCell.ReloadConfig -> R.string.reload_config
            MorePageCell.Settings -> R.string.more_page_settings
            else -> R.string.more_page_editor_info
        }
    )
    else -> ""
}

/** 目标槽高亮：半透明主题色圆角块，尺寸取自槽位矩形。 */
@Composable
private fun HighlightSlot(anchor: ToolbarLayout.SlotRect) {
    val density = LocalDensity.current
    val width = with(density) { (anchor.right - anchor.left).toDp() }
    val height = with(density) { (anchor.bottom - anchor.top).toDp() }
    Box(
        modifier = Modifier
            .offset { IntOffset(anchor.left.roundToInt(), anchor.top.roundToInt()) }
            .size(width = width, height = height)
            .clip(RoundedCornerShape(8.dp))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.22f))
    )
}
