/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.candidates.floating

import android.graphics.Rect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.CandidateWord
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.daemon.launchOnReady
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.preedit.ComposePreedit
import org.fcitx.fcitx5.android.input.preedit.PreeditState
import org.fcitx.fcitx5.android.input.preedit.PreeditVisuals
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/** 物理键盘浮动候选窗的状态。覆盖层铺满 IME 窗口，锚点与偏移均为窗口坐标。 */
data class FloatingCandidatesUiState(
    val inputPanel: FcitxEvent.InputPanelEvent.Data = FcitxEvent.InputPanelEvent.Data(),
    val paged: FcitxEvent.PagedCandidateEvent.Data = FcitxEvent.PagedCandidateEvent.Data.Empty,
)

/**
 * 物理键盘浮动候选窗的状态持有类。订阅 Fcitx 事件并驱动 Compose 覆盖层；
 * [updateAnchor] 与 [updateAnchorToBottomLeft] 接收窗口绝对坐标。
 */
class ComposeFloatingCandidates(
    private val fcitx: FcitxConnection,
    private val onCandidateAction: (Int, String, Rect) -> Unit,
    private val onRectChanged: () -> Unit,
) : UniqueComponent<ComposeFloatingCandidates>(),
    Dependent,
    ManagedHandler by managedHandler() {

    private val prefs = AppPrefs.getInstance().candidates
    private val orientation by prefs.orientation
    private val windowMinWidth by prefs.windowMinWidth
    private val windowPadding by prefs.windowPadding
    private val windowRadius by prefs.windowRadius
    private val fontSize by prefs.fontSize
    private val itemPaddingVertical by prefs.itemPaddingVertical
    private val itemPaddingHorizontal by prefs.itemPaddingHorizontal

    private val _uiState = MutableStateFlow(FloatingCandidatesUiState())
    val uiState: StateFlow<FloatingCandidatesUiState> = _uiState.asStateFlow()

    private var eventHandlerJob: Job? = null

    /** 锚点：horizontal、bottom、top，窗口绝对坐标。 */
    private var anchorPosition = FloatArray(3)
    private var parentSize = FloatArray(2)
    private var bottomInsets = 0

    private var contentWidth = 0
    private var contentHeight = 0
    private var offsetSetter: ((IntOffset) -> Unit)? = null

    /** 候选窗在 IME 窗口中的矩形；服务据此扩展触摸区域。null 表示当前不可见。 */
    @Volatile
    private var candidatesRect: Rect? = null

    /** 供服务读取当前候选窗矩形，扩展 IME 的 touchableRegion。 */
    fun windowRect(): Rect? = candidatesRect

    var handleEvents: Boolean = false
        set(value) {
            field = value
            if (field) {
                startEvents()
            } else {
                eventHandlerJob?.cancel()
                eventHandlerJob = null
            }
        }

    private fun startEvents() {
        val panel = fcitx.peek { inputPanelCached }
        handleEvent(FcitxEvent.InputPanelEvent(panel))
        if (eventHandlerJob == null) {
            eventHandlerJob = fcitx.lifecycleScope.launch {
                fcitx.peek { eventFlow }.collect(::handleEvent)
            }
        }
    }

    private fun handleEvent(event: FcitxEvent<*>) {
        when (event) {
            is FcitxEvent.InputPanelEvent -> {
                _uiState.value = _uiState.value.copy(inputPanel = event.data)
            }
            is FcitxEvent.PagedCandidateEvent -> {
                _uiState.value = _uiState.value.copy(paged = event.data)
            }
            else -> {}
        }
        updateOffset()
    }

    /** 偏好变化后重读候选尺寸与位置。 */
    fun refresh() = updateOffset()

    /** 由服务侧的 CursorAnchorInfo 更新窗口绝对锚点。 */
    fun updateAnchor(anchor: FloatArray, parent: FloatArray) {
        anchorPosition = anchor.copyOf(3)
        parentSize = parent.copyOf(2)
        updateOffset()
    }

    /** 锚点无效时贴到窗口左下角。 */
    fun updateAnchorToBottomLeft(parent: FloatArray) {
        anchorPosition = floatArrayOf(0f, parent[1] - bottomInsets, parent[1] - bottomInsets)
        parentSize = parent.copyOf(2)
        updateOffset()
    }

    fun setBottomInsets(insets: Int) {
        bottomInsets = insets
        updateOffset()
    }

    private fun updateOffset() {
        val setter = offsetSetter ?: return
        val (parentWidth, parentHeight) = parentSize
        if (contentWidth == 0 || contentHeight == 0 || parentWidth <= 0f || parentHeight <= 0f) {
            updateRect(null)
            return
        }
        val (horizontal, bottom, top) = anchorPosition
        val x = horizontal.roundToInt().coerceIn(0, maxOf(0, parentWidth.roundToInt() - contentWidth))
        val bottomLimit = parentHeight - bottomInsets
        val bottomSpace = bottomLimit - bottom
        val y = if (bottom + contentHeight > bottomLimit && top > bottomSpace) {
            top - contentHeight
        } else {
            bottom
        }
        val offsetY = y.roundToInt().coerceIn(0, maxOf(0, parentHeight.roundToInt() - contentHeight))
        setter(IntOffset(x, offsetY))
        updateRect(Rect(x, offsetY, x + contentWidth, offsetY + contentHeight))
    }

    private fun updateRect(rect: Rect?) {
        if (candidatesRect == rect) return
        candidatesRect = rect
        onRectChanged()
    }

    @Composable
    fun OverlayContent(modifier: Modifier = Modifier) {
        val state by uiState.collectAsState()
        val visible = state.inputPanel.preedit.isNotEmpty() ||
            state.paged.candidates.isNotEmpty() ||
            state.inputPanel.auxUp.isNotEmpty() ||
            state.inputPanel.auxDown.isNotEmpty()
        if (!visible) {
            updateRect(null)
            return
        }

        var offset by remember { mutableStateOf(IntOffset.Zero) }
        offsetSetter = { offset = it }
        val minWidth = windowMinWidth.dp
        val cornerRadius = windowRadius.dp

        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .wrapContentSize()
                    .offset { offset }
                    .onSizeChanged { size ->
                        if (size.width != contentWidth || size.height != contentHeight) {
                            contentWidth = size.width
                            contentHeight = size.height
                            updateOffset()
                        }
                    }
                    .background(
                        color = MiuixTheme.colorScheme.surface,
                        shape = RoundedCornerShape(cornerRadius),
                    )
                    .padding(windowPadding.dp),
            ) {
                ComposePreedit(
                    state = buildPreeditState(state.inputPanel),
                    visuals = PreeditVisuals(
                        textColor = MiuixTheme.colorScheme.onSurface,
                        highlightColor = MiuixTheme.colorScheme.primary,
                        backgroundColor = Color.Transparent,
                    ),
                )
                PagedCandidatesContent(
                    data = state.paged,
                    vertical = when (orientation) {
                        FloatingCandidatesOrientation.Automatic ->
                            state.paged.layoutHint == FcitxEvent.PagedCandidateEvent.LayoutHint.Vertical
                        FloatingCandidatesOrientation.Vertical -> true
                        FloatingCandidatesOrientation.Horizontal -> false
                    },
                    minWidth = minWidth,
                    fontSize = fontSize.sp,
                    itemPaddingHorizontal = itemPaddingHorizontal.dp,
                    itemPaddingVertical = itemPaddingVertical.dp,
                    onCandidateClick = { index -> fcitx.launchOnReady { it.select(index) } },
                    onCandidateLongClick = { index, candidate, windowPosition ->
                        onCandidateAction(
                            index,
                            candidate.text,
                            android.graphics.Rect(
                                windowPosition.x.roundToInt(),
                                windowPosition.y.roundToInt(),
                                windowPosition.x.roundToInt(),
                                windowPosition.y.roundToInt(),
                            ),
                        )
                    },
                    onPrevPage = { fcitx.launchOnReady { it.offsetCandidatePage(-1) } },
                    onNextPage = { fcitx.launchOnReady { it.offsetCandidatePage(1) } },
                    modifier = Modifier.heightIn(max = 320.dp),
                )
            }
        }
    }

    private fun buildPreeditState(panel: FcitxEvent.InputPanelEvent.Data): PreeditState {
        val preedit = panel.preedit.toString()
        val upText = if (panel.auxUp.isEmpty()) preedit else panel.auxUp.toString() + preedit
        val upCursor = panel.preedit.cursor.let {
            if (it < 0 || panel.auxUp.isEmpty()) it else panel.auxUp.length + it
        }
        val downText = panel.auxDown.toString()
        val visible = upText.isNotEmpty() || downText.isNotEmpty()
        return PreeditState(
            upText = upText,
            upCursor = if (visible) upCursor else -1,
            downText = downText,
            visible = visible,
        )
    }
}

@Composable
private fun PagedCandidatesContent(
    data: FcitxEvent.PagedCandidateEvent.Data,
    vertical: Boolean,
    minWidth: Dp,
    fontSize: TextUnit,
    itemPaddingHorizontal: Dp,
    itemPaddingVertical: Dp,
    onCandidateClick: (Int) -> Unit,
    onCandidateLongClick: (Int, CandidateWord, Offset) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (data.candidates.isEmpty()) return
    fun LazyListScope.candidates() {
        itemsIndexed(data.candidates) { index, candidate ->
            CandidateItem(
                candidate = candidate,
                active = index == data.cursorIndex,
                fontSize = fontSize,
                horizontalPadding = itemPaddingHorizontal,
                verticalPadding = itemPaddingVertical,
                onClick = { onCandidateClick(index) },
                onCandidateLongClick = { point -> onCandidateLongClick(index, candidate, point) },
                modifier = Modifier.wrapContentSize(),
            )
        }
    }
    @Composable
    fun Pagination() {
        if (data.hasPrev || data.hasNext) {
            Row(
                modifier = Modifier.wrapContentSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageArrow(
                    icon = R.drawable.ic_baseline_arrow_prev_24,
                    enabled = data.hasPrev,
                    onClick = onPrevPage,
                )
                PageArrow(
                    icon = R.drawable.ic_baseline_arrow_next_24,
                    enabled = data.hasNext,
                    onClick = onNextPage,
                )
            }
        }
    }
    Box(modifier = modifier.widthIn(min = minWidth).wrapContentWidth()) {
        if (vertical) {
            LazyColumn(modifier = Modifier.wrapContentWidth()) {
                candidates()
                item { Pagination() }
            }
        } else {
            LazyRow(modifier = Modifier.wrapContentWidth(), verticalAlignment = Alignment.Bottom) {
                candidates()
                item { Pagination() }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CandidateItem(
    candidate: CandidateWord,
    active: Boolean,
    fontSize: TextUnit,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    onClick: () -> Unit,
    onCandidateLongClick: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    // 本 item 左上角在窗口坐标系中的位置，与按压点相加得到长按的窗口绝对坐标。
    val itemOrigin = remember { mutableStateOf(Offset.Zero) }
    // 最近一次按压点（本 item 局部坐标）。
    val pressOffset = remember { mutableStateOf(Offset.Zero) }
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                pressOffset.value = interaction.pressPosition
            }
        }
    }
    Row(
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInWindow()
                if (position != itemOrigin.value) itemOrigin.value = position
            }
            .background(if (active) colors.primary else Color.Transparent)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = { onCandidateLongClick(itemOrigin.value + pressOffset.value) },
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = candidate.label,
            color = if (active) colors.onPrimary else colors.onSurfaceVariantSummary,
            fontSize = fontSize,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
        )
        Text(
            text = candidate.text,
            color = if (active) colors.onPrimary else colors.onSurface,
            fontSize = fontSize,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
        )
        if (candidate.comment.isNotBlank()) {
            if (candidate.spaceBetweenComment) {
                Text(text = " ", color = colors.onSurfaceVariantSummary, fontSize = fontSize)
            }
            Text(
                text = candidate.comment,
                color = if (active) colors.onPrimary else colors.onSurfaceVariantSummary,
                fontSize = fontSize,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PageArrow(
    icon: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier
            .size(24.dp)
            .clickable(enabled = enabled, onClick = onClick),
        tint = if (enabled) MiuixTheme.colorScheme.onSurface
        else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.4f),
    )
}
