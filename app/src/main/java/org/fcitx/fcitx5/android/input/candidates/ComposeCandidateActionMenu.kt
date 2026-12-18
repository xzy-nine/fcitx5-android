/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.candidates

import android.graphics.Rect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.core.CandidateAction
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.data.InputFeedbacks
import org.fcitx.fcitx5.android.data.haptics.KeyHaptic
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.ui.AppListPopup
import org.fcitx.fcitx5.android.input.ui.AppPopupRow
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/** 候选操作菜单状态：锚点用窗口绝对坐标（[Rect]）。 */
data class CandidateActionMenuState(
    val idx: Int,
    val title: String,
    val actions: List<CandidateAction>,
    val anchor: Rect,
)

/**
 * 候选操作菜单。
 *
 * 由根组合在 AndroidView(InputView) 之上渲染。外壳用 AppListPopup（miuix OverlayListPopup），
 * 定位由 PopupPositionProvider 按窗口绝对锚点计算。候选变化时菜单自动消失。
 */
class ComposeCandidateActionMenu :
    UniqueComponent<ComposeCandidateActionMenu>(),
    Dependent,
    ManagedHandler by managedHandler() {

    private val service by manager.inputMethodService()
    private val fcitx by manager.fcitx()

    private val _state = MutableStateFlow<CandidateActionMenuState?>(null)
    val state: StateFlow<CandidateActionMenuState?> = _state.asStateFlow()

    // 请求版本号：show()/dismiss() 每次自增。
    private var requestVersion = 0L

    // 菜单显示期间订阅 Fcitx 事件，候选内容变化即关闭菜单。
    private var watchJob: Job? = null

    fun show(idx: Int, text: String, anchor: Rect) {
        val version = ++requestVersion
        service.lifecycleScope.launch {
            val actions = fcitx.runOnReady { getCandidateActions(idx) }
            if (version != requestVersion) return@launch
            if (actions.isEmpty()) return@launch
            if (_state.value?.idx == idx) return@launch
            _state.value = CandidateActionMenuState(idx, text, actions.toList(), anchor)
            watchCandidates(version)
            val decorView = service.window.window?.decorView
            if (decorView != null && decorView.isAttachedToWindow) {
                InputFeedbacks.hapticFeedback(decorView, KeyHaptic.LongPress)
            }
        }
    }

    /** 候选面板或分页数据变化时关闭菜单。 */
    private fun watchCandidates(version: Long) {
        watchJob?.cancel()
        watchJob = service.lifecycleScope.launch {
            fcitx.peek { eventFlow }.first {
                it is FcitxEvent.InputPanelEvent || it is FcitxEvent.PagedCandidateEvent
            }
            if (version == requestVersion) dismiss()
        }
    }

    fun dismiss() {
        requestVersion++
        watchJob?.cancel()
        watchJob = null
        _state.value = null
    }

    fun triggerAction(action: CandidateAction) {
        val idx = _state.value?.idx ?: return
        fcitx.runIfReady { triggerCandidateAction(idx, action.id) }
    }
}

/** 候选操作菜单的全局层渲染，由 GlobalLayerHost 调用。 */
@Composable
fun ComposeCandidateActionMenu.OverlayContent() {
    val menuState by state.collectAsState()
    val current = menuState ?: return
    CandidateActionMenuPopup(
        state = current,
        onActionClick = { action ->
            triggerAction(action)
            dismiss()
        },
        onDismiss = ::dismiss,
    )
}

/** 菜单弹层：外壳走 AppListPopup，标题用文本行，动作行用 AppPopupRow。 */
@Composable
private fun CandidateActionMenuPopup(
    state: CandidateActionMenuState,
    onActionClick: (CandidateAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val provider = remember(state.anchor) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowBounds: IntRect,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
                popupMargin: IntRect,
                alignment: PopupPositionProvider.Align,
            ): IntOffset {
                val margin = 8.dp.value.roundToInt()
                val x = state.anchor.left.coerceIn(
                    margin,
                    (windowBounds.width - popupContentSize.width - margin).coerceAtLeast(margin)
                )
                val roomBelow = windowBounds.bottom - state.anchor.bottom
                val y = if (roomBelow >= popupContentSize.height + margin || state.anchor.top <= roomBelow) {
                    state.anchor.bottom + margin
                } else {
                    state.anchor.top - popupContentSize.height - margin
                }
                return IntOffset(
                    x,
                    y.coerceIn(margin, (windowBounds.height - popupContentSize.height - margin).coerceAtLeast(margin))
                )
            }

            override fun getMargins(): PaddingValues = PaddingValues(8.dp)
        }
    }
    AppListPopup(
        show = true,
        positionProvider = provider,
        onDismissRequest = onDismiss,
    ) {
        Text(
            text = state.title,
            color = MiuixTheme.colorScheme.primary,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
        if (state.actions.isNotEmpty()) {
            HorizontalDivider()
        }
        state.actions.forEachIndexed { index, action ->
            if (action.isSeparator) {
                HorizontalDivider()
            } else {
                AppPopupRow(
                    text = action.text,
                    optionSize = state.actions.size,
                    index = index,
                    onSelectedIndexChange = { onActionClick(action) },
                )
            }
        }
    }
}