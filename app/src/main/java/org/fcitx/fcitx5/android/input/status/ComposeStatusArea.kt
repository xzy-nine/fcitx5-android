/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.status

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.Action
import org.fcitx.fcitx5.android.input.bar.ToolbarButton
import org.fcitx.fcitx5.android.input.bar.ToolbarButtonIcon
import org.fcitx.fcitx5.android.input.bar.ToolbarButtonSpec
import org.fcitx.fcitx5.android.input.bar.ToolbarDragState
import org.fcitx.fcitx5.android.input.bar.ToolbarLayout
import org.fcitx.fcitx5.android.input.bar.fixedButtonRing
import org.fcitx.fcitx5.android.input.bar.ToolbarDrop
import org.fcitx.fcitx5.android.input.bar.inputFeedback
import org.fcitx.fcitx5.android.input.bar.toolbarDragSource
import org.fcitx.fcitx5.android.input.bar.toolbarDropViewport
import org.fcitx.fcitx5.android.input.bar.toolbarEdgeAutoScroll
import org.fcitx.fcitx5.android.input.bar.toolbarGridOrder
import org.fcitx.fcitx5.android.input.bar.toolbarGridSlot
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * 更多页的 Compose 渲染层（纯 UI，无业务逻辑）。
 *
 * 单一 4 列网格：可移动按钮与固定功能项混排，顺序由 [order] 决定，两者都能长按拖动重排。
 * 「固定」只表示该格子不参与工具栏的停靠关系（[MorePageCell.Movable] 才能拖到工具栏），
 * 不表示位置锁定；编辑模式下固定项以虚线圈标出。
 *
 * 引擎状态项恒排在末尾：数量与内容由引擎决定，不参与重排。
 *
 * 颜色一律取 [MiuixTheme] 系统主题；fcitx 项带子菜单时以 Compose 弹层展开
 * （不用系统 PopupMenu：IME 浮窗内会抛 BadTokenException）。
 *
 * [editing] 为真时除撤销开关与重置外的固定项置灰不可点 —— 编辑期间只应拖动，
 * 点到设置页/主题等会造成编辑会话被顶掉。
 */
@Composable
fun MorePageGrid(
    cells: List<MorePageCell>,
    splitKeyboardEnabled: Boolean,
    editing: Boolean,
    showUndoRedo: Boolean,
    // 布局拖动：仅编辑模式下由调用方注入（非编辑态传 null，不接管任何手势）
    drag: ToolbarDragState?,
    onDropCell: (String, ToolbarDrop?) -> Unit,
    onMoveableClick: (ToolbarButton) -> Unit,
    onFcitxClick: (Action) -> Unit,
    onFcitxMenuAction: (Action) -> Unit,
    onToggleUndoRedo: () -> Unit,
    onReloadConfig: () -> Unit,
    onSettings: () -> Unit,
    onEditorInfo: () -> Unit,
    onResetLayout: () -> Unit,
) {
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current

    // 落点判定要的是渲染顺序，不是偏好存值
    if (drag != null) toolbarGridOrder(drag, cells.map { it.id })

    if (drag != null && editing) {
        toolbarEdgeAutoScroll(
            drag = drag,
            inPool = true,
            horizontal = false,
            edgePx = with(density) { 48.dp.toPx() },
            maxStepPx = with(density) { 20.dp.toPx() },
            scrollBy = { gridState.scrollBy(it) },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val rootWidthPx = constraints.maxWidth
        val rootHeightPx = constraints.maxHeight
        // 记录每个格子相对根节点的位置，作为子菜单锚点（boundsInRoot 已含滚动偏移）
        val cellBounds = remember { mutableStateMapOf<String, Rect>() }
        var menu by remember { mutableStateOf<StatusMenuState?>(null) }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                // 视口登记在网格容器上：命中判定要的是「网格当前可见的范围」
                .then(
                    if (drag != null) Modifier.toolbarDropViewport(drag, inPool = true)
                    else Modifier
                )
        ) {
            // key 让重排时的位移与新增项的出现都成为可动画的变化；
            // 没有 key 时 LazyGrid 按位置复用，顺序一变就是直接换内容，看不出移动过程
            items(cells.size, key = { cells[it].id }) { index ->
                val cell = cells[index]
                val isDragging = drag?.dragging == cell.id
                MorePageCellItem(
                    cell = cell,
                    splitKeyboardEnabled = splitKeyboardEnabled,
                    editing = editing,
                    showUndoRedo = showUndoRedo,
                    isDragging = isDragging,
                    // 固定项：编辑时以虚线圈说明它与可移动按钮不是一类
                    ringed = editing && cell !is MorePageCell.Movable,
                    modifier = Modifier
                        .fillMaxWidth()
                        // 重排与新增都走位移：animateItem 的 placementSpec 把格子在旧位置与
                        // 新位置之间插值，其余格子同时让位。淡入淡出关掉 —— 顺序变化时
                        // 需要看到「谁移到哪」，而不是原地换内容。
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        )
                        .onGloballyPositioned {
                            cellBounds[cell.id] = it.boundsInRoot()
                        }
                        .then(
                            if (drag != null) Modifier.toolbarGridSlot(drag, cell.id)
                            else Modifier
                        )
                        .then(
                            if (drag != null) {
                                Modifier.toolbarDragSource(
                                    drag = drag,
                                    id = cell.id,
                                    // 只有可移动按钮能落到工具栏；固定功能项为 null
                                    button = (cell as? MorePageCell.Movable)?.button,
                                    enabled = editing,
                                ) { target -> onDropCell(cell.id, target) }
                            } else Modifier
                        ),
                    onClick = {
                        when (cell) {
                            is MorePageCell.Movable -> onMoveableClick(cell.button)
                            is MorePageCell.Fcitx -> {
                                if (!cell.action.menu.isNullOrEmpty()) {
                                    menu = cellBounds[cell.id]?.let {
                                        StatusMenuState(cell.action.menu, it)
                                    }
                                } else {
                                    menu = null
                                    onFcitxClick(cell.action)
                                }
                            }
                            MorePageCell.UndoRedoToggle -> onToggleUndoRedo()
                            MorePageCell.ResetLayout -> onResetLayout()
                            MorePageCell.ReloadConfig -> onReloadConfig()
                            MorePageCell.Settings -> onSettings()
                            MorePageCell.EditorInfo -> onEditorInfo()
                        }
                    },
                )
            }
        }

        menu?.let { state ->
            StatusAreaMenu(
                menu = state.menu,
                anchor = state.anchor,
                rootWidth = rootWidthPx,
                rootHeight = rootHeightPx,
                onDismiss = { menu = null },
                onActionClick = { action ->
                    menu = null
                    onFcitxMenuAction(action)
                },
            )
        }
    }
}

private class StatusMenuState(val menu: Array<Action>, val anchor: Rect)

/**
 * 网格里的一格。
 *
 * 两类格子共用同一套外观（圆形底 + 图标 + 文案），差异只有取色与可点性：
 * - 可移动按钮：可用取 secondaryContainer，不可用置灰；
 * - 固定功能项：激活态（引擎项打开、撤销开关打开）取 primary，编辑期间不可点的置灰。
 *
 * 编辑模式下所有格子都可被拖动；可移动按钮在编辑期间不可点（避免误触），
 * 固定项里只有撤销开关与重置可点 —— 它们是「编辑这次布局」的操作。
 */
@Composable
private fun MorePageCellItem(
    cell: MorePageCell,
    splitKeyboardEnabled: Boolean,
    editing: Boolean,
    showUndoRedo: Boolean,
    isDragging: Boolean,
    /** 是否为固定功能项画虚线圈（仅编辑模式）。 */
    ringed: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val clickable = when (cell) {
        is MorePageCell.Movable -> cell.usable && !editing
        MorePageCell.UndoRedoToggle, MorePageCell.ResetLayout -> true
        else -> !editing
    }
    val active = when (cell) {
        is MorePageCell.Fcitx -> cell.active
        MorePageCell.UndoRedoToggle -> showUndoRedo
        else -> false
    }
    val dimmed = !clickable
    val circleColor = when {
        dimmed -> MiuixTheme.colorScheme.surfaceContainerHighest
        active -> MiuixTheme.colorScheme.primary
        else -> MiuixTheme.colorScheme.secondaryContainer
    }
    val contentColor = when {
        dimmed -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        active -> MiuixTheme.colorScheme.onPrimary
        else -> MiuixTheme.colorScheme.onSecondaryContainer
    }
    val label = cellLabel(cell)
    Column(
        modifier = modifier.height(96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        IconButton(
            onClick = onClick,
            enabled = clickable,
            modifier = Modifier
                .inputFeedback()
                .then(
                    if (ringed) {
                        Modifier.fixedButtonRing(
                            MiuixTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                        )
                    } else Modifier
                ),
            backgroundColor = circleColor,
            cornerRadius = 24.dp,
            minWidth = 48.dp,
            minHeight = 48.dp,
        ) {
            val tint = if (isDragging) contentColor.copy(alpha = 0f) else contentColor
            Box(Modifier.semantics { contentDescription = label }) {
                when (cell) {
                    is MorePageCell.Movable -> ToolbarButtonIcon(
                        button = cell.button,
                        tint = tint,
                        splitKeyboardEnabled = splitKeyboardEnabled,
                        modifier = Modifier.size(24.dp),
                    )
                    is MorePageCell.Fcitx -> Icon(
                        painter = painterResource(cell.icon),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                    else -> {
                        val iconRes = fixedCellIcon(cell)
                        if (iconRes != 0) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(24.dp),
                            )
                        } else {
                            Text(
                                text = firstCharacter(label),
                                color = tint,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 固定项的图标；fcitx 项走 [MorePageCell.Fcitx.icon]，可移动按钮由 [ToolbarButtonIcon] 画。 */
private fun fixedCellIcon(cell: MorePageCell): Int = when (cell) {
    MorePageCell.UndoRedoToggle -> R.drawable.ic_baseline_undo_24
    MorePageCell.ResetLayout -> R.drawable.ic_baseline_settings_backup_restore_24
    MorePageCell.ReloadConfig -> R.drawable.ic_baseline_sync_24
    MorePageCell.Settings -> R.drawable.ic_baseline_settings_24
    MorePageCell.EditorInfo -> R.drawable.ic_baseline_info_24
    is MorePageCell.Fcitx, is MorePageCell.Movable -> 0
}

/** 格子文案；fcitx 项用引擎给的短文本，按钮用 [ToolbarButtonSpec]。 */
@Composable
private fun cellLabel(cell: MorePageCell): String = when (cell) {
    is MorePageCell.Movable -> stringResource(ToolbarButtonSpec.labelOf(cell.button))
    is MorePageCell.Fcitx -> cell.label
    MorePageCell.UndoRedoToggle -> stringResource(R.string.more_page_undo_redo_toggle)
    MorePageCell.ResetLayout -> stringResource(R.string.more_page_reset_layout)
    MorePageCell.ReloadConfig -> stringResource(R.string.reload_config)
    MorePageCell.Settings -> stringResource(R.string.more_page_settings)
    MorePageCell.EditorInfo -> stringResource(R.string.more_page_editor_info)
}

/**
 * fcitx 子菜单：以纯 Compose 弹层渲染，锚定在触发格子下方。
 *
 * 不用 Android PopupMenu（IME 浮窗内会抛 BadTokenException），
 * 也不用 miuix Window* 弹层（底层是系统 Dialog，同样必崩）。
 * 行渲染与配色全部走 miuix [DropdownImpl] / [MiuixTheme] 默认值。
 */
@Composable
private fun StatusAreaMenu(
    menu: Array<Action>,
    anchor: Rect,
    rootWidth: Int,
    rootHeight: Int,
    onDismiss: () -> Unit,
    onActionClick: (Action) -> Unit,
) {
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    Box(modifier = Modifier.fillMaxSize()) {
        // 点击空白处关闭
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss)
        )
        Surface(
            modifier = Modifier
                .offset {
                    val menuHeight = menuSize.height.coerceAtLeast(0).toFloat()
                    val x = anchor.left.coerceIn(
                        0f,
                        (rootWidth - menuSize.width).coerceAtLeast(0).toFloat()
                    )
                    val y = if (anchor.bottom + menuHeight > rootHeight) {
                        (anchor.top - menuHeight).coerceAtLeast(0f)
                    } else {
                        anchor.bottom
                    }
                    IntOffset(x.roundToInt(), y.roundToInt())
                }
                .onSizeChanged { menuSize = it }
                .widthIn(min = 160.dp),
            shape = RoundedCornerShape(12.dp),
            color = MiuixTheme.colorScheme.surfaceContainer,
            shadowElevation = 8.dp,
        ) {
            Column {
                menu.forEachIndexed { index, action ->
                    if (action.isSeparator) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    } else {
                        Box(modifier = Modifier.inputFeedback()) {
                            DropdownImpl(
                                text = action.shortText,
                                optionSize = menu.size,
                                isSelected = false,
                                index = index,
                                onSelectedIndexChange = { onActionClick(action) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun firstCharacter(s: String): String {
    if (s.isEmpty()) return ""
    return s.codePointAt(0).let { String(Character.toChars(it)) }
}
