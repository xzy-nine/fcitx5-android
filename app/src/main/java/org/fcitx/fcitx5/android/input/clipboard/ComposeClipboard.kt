/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.clipboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.fcitx.fcitx5.android.input.bar.LongPressDelayProvider
import org.fcitx.fcitx5.android.input.bar.inputFeedback
import org.fcitx.fcitx5.android.input.ui.rememberAppSnackbar
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 剪贴板条目长按操作/确认等交互回调 */
data class ClipboardCallbacks(
    val onPaste: (ClipboardEntry) -> Unit,
    val onPasteText: (String) -> Unit,
    val onPin: (Int) -> Unit,
    val onUnpin: (Int) -> Unit,
    val onEdit: (Int) -> Unit,
    val onShare: (ClipboardEntry) -> Unit,
    val onDelete: (Int) -> Unit,
    val onEnableListening: () -> Unit,
)

// 条目渲染数据缓存：同时缓存摘录正文与实体 chips，首次异步计算，之后滚动复用，
// 分词/截断在 IO 线程执行。
// key 含 text，条目编辑后缓存自然失效。
// 使用有上限的 LRU，并由互斥锁保护跨线程读写（分词在 IO 线程完成）。
private class CardData(val display: String, val chips: List<ClipboardTextAnalyzer.Entity>)
private val EMPTY_CARD_DATA = CardData("", emptyList())
private const val CARD_CACHE_MAX = 256
private val cardCacheLock = Any()
private val cardCache = object : LinkedHashMap<CardCacheKey, CardData>(64, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CardCacheKey, CardData>) =
        size > CARD_CACHE_MAX
}
private data class CardCacheKey(val id: Int, val text: String, val mask: Boolean)

private fun readCardCache(entry: ClipboardEntry, maskSensitive: Boolean): CardData? =
    synchronized(cardCacheLock) { cardCache[CardCacheKey(entry.id, entry.text, maskSensitive)] }

private fun writeCardCache(entry: ClipboardEntry, maskSensitive: Boolean, data: CardData) {
    synchronized(cardCacheLock) {
        cardCache[CardCacheKey(entry.id, entry.text, maskSensitive)] = data
    }
}

@Composable
private fun rememberCardData(
    entry: ClipboardEntry,
    maskSensitive: Boolean,
): CardData {
    return produceState<CardData>(
        initialValue = readCardCache(entry, maskSensitive) ?: EMPTY_CARD_DATA,
        key1 = entry.id,
        key2 = maskSensitive,
        key3 = entry.text,
    ) {
        val cached = readCardCache(entry, maskSensitive)
        if (cached != null) {
            value = cached
        } else {
            val masked = entry.sensitive && maskSensitive
                value = withContext(Dispatchers.IO) {
                CardData(
                    display = excerptClipboardText(entry.text, mask = masked),
                    chips = if (masked) emptyList() else ClipboardTextAnalyzer.analyze(entry.text),
                )
            }
            writeCardCache(entry, maskSensitive, value)
        }
    }.value
}

/**
 * 分页占位项的 LazyList key。
 *
 * [LazyPagingItems] 允许某位置的条目暂时为 null，此时无法用 `entry.id` 作 key。
 * 用独立类型包裹下标，与真实条目的 `Int` id 不相撞。
 */
private data class IndexKey(val index: Int)

/** 剪贴板主页 Compose 渲染：按 [state] 显示启用提示 / 空提示 / 条目列表。 */
@Composable
fun ClipboardListContent(
    state: ClipboardStateMachine.State,
    entries: LazyPagingItems<ClipboardEntry>,
    maskSensitive: Boolean,
    callbacks: ClipboardCallbacks,
    menuComponent: ClipboardActionMenuComponent,
    pendingDeleteIds: List<Int>,
    onUndoDelete: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onLongPress = remember(menuComponent) {
        { entry: ClipboardEntry, offset: Offset -> menuComponent.show(entry, offset) }
    }
    Box(modifier = modifier.fillMaxSize()) {
        when (state) {
            ClipboardStateMachine.State.EnableListening -> EnableListeningUi(callbacks.onEnableListening)
            ClipboardStateMachine.State.AddMore -> AddMoreUi()
            ClipboardStateMachine.State.Normal -> ClipboardEntryList(
                entries,
                maskSensitive,
                callbacks,
                onRetry,
                onLongPress,
            )
        }
        // 撤销入口：每次删除都重新弹一条 Snackbar，动作即撤销。
        // key 用数量而非「是否为空」：连续删除时计数要立刻刷新，而不是等上一条播完。
        // 时长与窗口侧的软删除清理窗口一致，两者各自由状态驱动，不互相依赖。
        val snackbar = rememberAppSnackbar()
        val undoMessage = stringResource(R.string.num_items_deleted, pendingDeleteIds.size)
        val undoLabel = stringResource(R.string.undo)
        LaunchedEffect(pendingDeleteIds.size) {
            if (pendingDeleteIds.isEmpty() || snackbar == null) return@LaunchedEffect
            // 先收掉上一条。
            snackbar.newestSnackbarData()?.dismiss()
            val result = snackbar.showSnackbar(
                message = undoMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onUndoDelete()
        }
    }
}

@Composable
private fun ClipboardEntryList(
    entries: LazyPagingItems<ClipboardEntry>,
    maskSensitive: Boolean,
    callbacks: ClipboardCallbacks,
    onRetry: () -> Unit,
    onLongPress: (ClipboardEntry, Offset) -> Unit,
) {
    // 长按阈值走偏好（AppPrefs.keyboard.longPressDelay）。
    LongPressDelayProvider {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                count = entries.itemCount,
                key = { index -> entries.peek(index)?.id ?: IndexKey(index) }) { index ->
                // 分页下条目可能因刷新暂时为 null（占位/被移除），跳过以免 NPE。
                // key 退化为 IndexKey。
                val entry = entries[index] ?: return@items
                ClipboardEntryCard(
                    entry = entry,
                    maskSensitive = maskSensitive,
                    callbacks = callbacks,
                    onLongPress = onLongPress,
                )
            }
            when (val append = entries.loadState.append) {
                is LoadState.Loading -> item(key = "paging_loading") { PagingFooterLoading() }
                is LoadState.Error -> item(key = "paging_error") {
                    PagingFooterError(onRetry = onRetry)
                }
                // 首屏（refresh）失败时 append 不会触发，单独提示并提供重试
                else -> Unit
            }
            if (entries.loadState.refresh is LoadState.Error) {
                item(key = "paging_refresh_error") { PagingFooterError(onRetry = onRetry) }
            }
        }
    }
}

/** 分页加载中页脚（追加下一页时显示） */
@Composable
private fun PagingFooterLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = null,
            size = 24.dp,
            strokeWidth = 3.dp,
        )
    }
}

/** 分页加载失败页脚：给出重试入口 */
@Composable
private fun PagingFooterError(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            text = stringResource(R.string.retry),
            onClick = onRetry,
            modifier = Modifier.inputFeedback(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClipboardEntryCard(
    entry: ClipboardEntry,
    maskSensitive: Boolean,
    callbacks: ClipboardCallbacks,
    onLongPress: (ClipboardEntry, Offset) -> Unit,
) {
    val cardData = rememberCardData(entry, maskSensitive)
    val display = cardData.display
    val chips = cardData.chips
    val containerCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
    // 回调在卡片内部 remember：对外参数保持稳定（entry / Boolean / 稳定的 callbacks /
    // 稳定的 onLongPress），卡片可被 skip。
    val onPaste = remember(entry, callbacks) { { callbacks.onPaste(entry) } }
    val onChipClick = remember(callbacks) { { text: String -> callbacks.onPasteText(text) } }
    val onLongPressAction = remember(entry, onLongPress) {
        { offset: Offset -> onLongPress(entry, offset) }
    }
    // pointerInput 的 key 只有 entry.id，回调必须走 rememberUpdatedState 取最新值，
    // callbacks / onLongPress 变化时同步更新手势闭包。
    val currentOnPaste by rememberUpdatedState(onPaste)
    val currentOnLongPressAction by rememberUpdatedState(onLongPressAction)
    // 无障碍标签：onClick/customAction 的语义 lambda 非 Composable，需先取出字符串
    val pasteLabel = stringResource(R.string.paste)
    val moreOptionsLabel = stringResource(R.string.more_options)
    // 触摸锚点：用于长按菜单跟随点击位置浮现
    val tapHandler = Modifier
        .onGloballyPositioned { containerCoords.value = it }
        .pointerInput(entry.id) {
            detectTapGestures(
                onTap = { currentOnPaste() },
                onLongPress = { offset ->
                    val windowOffset = containerCoords.value?.localToWindow(offset) ?: offset
                    currentOnLongPressAction(windowOffset)
                },
            )
        }
    Box(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .inputFeedback()
                .then(tapHandler)
                // 无障碍语义：卡片本体可点即粘贴，并额外暴露「更多操作」自定义动作以触发
                // 长按菜单（编辑/置顶/删除），与触摸手势路径互为补充；芯片各自保留独立语义。
                .semantics {
                    role = Role.Button
                    contentDescription = display
                    onClick(label = pasteLabel) {
                        currentOnPaste()
                        true
                    }
                    customActions = listOf(
                        CustomAccessibilityAction(label = moreOptionsLabel) {
                            currentOnLongPressAction(Offset.Zero)
                            true
                        }
                    )
                },
            cornerRadius = 12.dp,
            insideMargin = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 10.dp),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceVariant),
            // 按压反馈由 miuix 的 Sink 提供；手势由 tapHandler 处理。
            pressFeedbackType = PressFeedbackType.Sink,
        ) {
            Text(
                text = display,
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            if (chips.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    chips.forEach { entity ->
                        val show =
                            entity.value.take(12) + if (entity.value.length > 12) "…" else ""
                        Surface(
                            onClick = { onChipClick(entity.value) },
                            modifier = Modifier.inputFeedback(),
                            shape = RoundedCornerShape(10.dp),
                            color = MiuixTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = show,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
        // 钉住标记叠加在右下角
        if (entry.pinned) {
            Icon(
                painter = painterResource(R.drawable.ic_outline_push_pin_24),
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .padding(end = 2.dp, bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun EnableListeningUi(onEnable: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
    ) {
        Text(
            text = stringResource(R.string.clipboard_listening_disabled),
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            modifier = Modifier.padding(12.dp, 8.dp),
        )
        Button(
            onClick = onEnable,
            modifier = Modifier
                .align(Alignment.End)
                .inputFeedback(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            Text(
                text = stringResource(R.string.enable_listening),
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun AddMoreUi() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_baseline_content_paste_24),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(90.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.clipboard_empty_hint),
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** 剪切板长按菜单的全局层渲染，由 GlobalLayerHost 调用。 */
@Composable
fun ClipboardActionMenuOverlay(component: ClipboardActionMenuComponent) {
    val current = component.state ?: return
    val callbacks = component.callbacks ?: return
    val entry = current.entry
    val anchorOffset = current.anchor
    val pinned = entry.pinned
    val positionProvider = remember(anchorOffset) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowBounds: IntRect,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
                popupMargin: IntRect,
                alignment: PopupPositionProvider.Align,
            ): IntOffset {
                val maxX = (windowBounds.right - popupContentSize.width - popupMargin.right)
                    .coerceAtLeast(windowBounds.left)
                val maxY = (windowBounds.bottom - popupContentSize.height - popupMargin.bottom)
                    .coerceAtLeast(windowBounds.top)
                return IntOffset(
                    x = (anchorOffset.x.toInt() + popupMargin.left).coerceIn(windowBounds.left, maxX),
                    y = (anchorOffset.y.toInt() + popupMargin.top).coerceIn(windowBounds.top, maxY),
                )
            }

            override fun getMargins(): PaddingValues = PaddingValues(8.dp)
        }
    }
    val optionSize = 4
    OverlayListPopup(
        show = component.visible,
        popupPositionProvider = positionProvider,
        alignment = PopupPositionProvider.Align.TopStart,
        enableWindowDim = true,
        onDismissRequest = { component.dismiss() },
        onDismissFinished = { component.onDismissFinished() },
    ) {
        ListPopupColumn {
            ActionMenuItem(
                iconResId = R.drawable.ic_baseline_push_pin_24,
                text = if (pinned) stringResource(R.string.unpin) else stringResource(R.string.pin),
                optionSize = optionSize,
                index = 0,
                onDismiss = { component.dismiss() },
            ) {
                if (pinned) callbacks.onUnpin(entry.id) else callbacks.onPin(entry.id)
            }
            ActionMenuItem(
                iconResId = R.drawable.ic_baseline_edit_24,
                text = stringResource(R.string.edit),
                optionSize = optionSize,
                index = 1,
                onDismiss = { component.dismiss() },
            ) { callbacks.onEdit(entry.id) }
            ActionMenuItem(
                iconResId = R.drawable.ic_baseline_share_24,
                text = stringResource(R.string.share),
                optionSize = optionSize,
                index = 2,
                onDismiss = { component.dismiss() },
            ) { callbacks.onShare(entry) }
            ActionMenuItem(
                iconResId = R.drawable.ic_baseline_delete_24,
                text = stringResource(R.string.delete),
                optionSize = optionSize,
                index = 3,
                onDismiss = { component.dismiss() },
            ) { callbacks.onDelete(entry.id) }
        }
    }
}

/**
 * 弹层菜单中的一行，复用 miuix [DropdownImpl]：
 * 自带 `selectable` + `LocalIndication` 按压高亮、图标格与行内边距规范。
 */
/**
 * 弹层菜单中的一行，复用 miuix [DropdownImpl]。
 *
 * 点击后**先收起菜单再执行动作**：DropdownImpl 自身不负责关闭宿主弹层，
 * 缺这一步会让菜单停在原地 —— 删除条目时尤其明显，被删的那条已从列表消失而菜单还在。
 */
@Composable
private fun ActionMenuItem(
    iconResId: Int,
    text: String,
    optionSize: Int,
    index: Int,
    onDismiss: () -> Unit,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val iconTint = MiuixTheme.colorScheme.onSurfaceVariantSummary
    val item = DropdownItem(
        text = text,
        icon = { modifier ->
            Icon(
                painter = painterResource(iconResId),
                contentDescription = null,
                tint = iconTint,
                modifier = modifier.size(20.dp),
            )
        },
    )
    DropdownImpl(
        item = item,
        optionSize = optionSize,
        isSelected = false,
        index = index,
        onSelectedIndexChange = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onDismiss()
            onClick()
        },
    )
}
