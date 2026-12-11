/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.bar

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.input.status.MorePageOrder
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler

/**
 * 工具栏与更多页的布局编辑会话。
 *
 * 唯一持有「正在编辑的布局草稿」的地方：工具栏可停靠行与更多页网格是两个独立
 * ComposeView，但同处一个进程，因此共享这里的 Compose 状态即可实现跨层拖动。
 *
 * 两处布局各自独立：
 * - [draftOrCommitted] 决定哪些按钮停在工具栏、哪些落在更多页的按钮池；
 * - [orderDraftOrCommitted] 决定更多页网格里每个格子的先后。
 *
 * 落盘语义：拖动期间只改草稿；[commit] 才写偏好。[cancel] 丢弃草稿 —— 任何离开更多页的路径
 * （返回、被其他窗口顶掉、视图树销毁）都走 [cancel]，因此「没点完成就离开」不会留下半成品布局。
 */
class ToolbarEditComponent :
    UniqueComponent<ToolbarEditComponent>(),
    Dependent,
    ManagedHandler by managedHandler() {

    private val prefs = AppPrefs.getInstance().keyboard

    /**
     * 读取布局并执行一次性迁移。
     *
     * 旧版把撤销/重做实现为受 `toolbarShowUndoRedo` 控制的两个固定槽位；现在它们是普通按钮。
     * 迁移只在存值里**没有**这两个 id 时发生（老格式），已按新格式存过的布局不受影响，
     * 因此迁移是幂等的：迁移结果写回后，下次读取走「存值已有」分支，直接原样返回。
     */
    private fun readPrefs(): ToolbarLayoutState {
        val dockedRaw = prefs.toolbarDockedButtons.getValue()
        val poolRaw = prefs.toolbarPoolButtons.getValue()
        val sanitized = ToolbarLayout.sanitize(dockedRaw, poolRaw)
        val hadUndoRedoIds = ToolbarLayout.decode(dockedRaw).any {
            it == ToolbarButton.Undo || it == ToolbarButton.Redo
        } || ToolbarLayout.decode(poolRaw).any {
            it == ToolbarButton.Undo || it == ToolbarButton.Redo
        }
        val migrated = ToolbarLayout.migrateUndoRedo(
            state = sanitized,
            hadUndoRedoIds = hadUndoRedoIds,
            showUndoRedo = prefs.toolbarShowUndoRedo.getValue(),
        )
        // 迁移结果与自愈结果都立即回写：避免每次启动重复迁移，也让存值尽快对齐新格式
        if (migrated != sanitized || ToolbarLayout.needsRewrite(sanitized, dockedRaw, poolRaw)) {
            writeLayoutPrefs(migrated)
        }
        return migrated
    }

    /**
     * 已保存（生效中）的布局。
     *
     * 刻意保存在内存里而不是每次读偏好：偏好变更会经本组件的观察者同步进来，
     * 而拖动的每一帧都要读它做落点判定，走 SharedPreferences 太贵。
     */
    private val _committed = MutableStateFlow(readPrefs())
    val committed: StateFlow<ToolbarLayoutState> = _committed.asStateFlow()

    /** 编辑中的草稿；非编辑态恒等于 [committed]。 */
    private val _draft = MutableStateFlow(_committed.value)
    val draft: StateFlow<ToolbarLayoutState> = _draft.asStateFlow()

    /**
     * 渲染用布局：编辑中为草稿，否则为已保存值。
     *
     * 不变量：非编辑态下 [_draft] 恒等于 [_committed]（[beginEdit] 同步、[cancel] 回滚、
     * [commit] 后两者相等、[refreshFromPrefs] 在非编辑态下也同步），因此渲染区只需读这一条流。
     */
    val draftOrCommitted: StateFlow<ToolbarLayoutState> = _draft.asStateFlow()

    private val _editing = MutableStateFlow(false)
    val editing: StateFlow<Boolean> = _editing.asStateFlow()

    /**
     * 重置布局的确认请求。
     *
     * 入口在顶栏（编辑时占用「更多」位），确认层挂在 IME 根组合 —— 两者不在同一棵子树，
     * 用这一条状态衔接。确认层由根组合承载，因此弹出的对话框能盖住顶栏与任意窗口。
     */
    val resetLayoutRequest = MutableStateFlow(false)

    /**
     * 更多页网格的已保存顺序。
     *
     * 只存先后：存值里已不存在的 id 由 [MorePageModel.arrange] 自然忽略，
     * 新出现的格子按默认顺序接在末尾，因此这里不必做补缺。
     */
    private fun readMorePageOrder(): List<String> =
        MorePageOrder.persistable(MorePageOrder.decode(prefs.morePageOrder.getValue()))

    private val _committedOrder = MutableStateFlow(readMorePageOrder())
    val committedOrder: StateFlow<List<String>> = _committedOrder.asStateFlow()

    /** 编辑中的更多页顺序草稿；非编辑态恒等于 [committedOrder]。 */
    private val _orderDraft = MutableStateFlow(_committedOrder.value)

    /** 渲染用顺序：编辑中为草稿，否则为已保存值。 */
    val orderDraftOrCommitted: StateFlow<List<String>> = _orderDraft.asStateFlow()

    /**
     * 拖动的瞬时状态。
     *
     * 放在会话里而不是各渲染区：工具栏行与更多页网格是两个独立 Composition，
     * 只有共享同一份状态才能跨区命中（见 [ToolbarDragState]）。
     */
    val drag = ToolbarDragState().apply {
        // 拖动回调里现取当前布局，避免闭包捕获到重排前的陈旧列表
        layoutProvider = { _draft.value }
    }

    /** 布局偏好被外部改写（如恢复备份）时重读；编辑中被改写则以已保存值覆盖草稿。 */
    private val layoutPrefListener = ManagedPreference.OnChangeListener<String> { _, _ ->
        refreshFromPrefs()
    }
    private val orderPrefListener = ManagedPreference.OnChangeListener<String> { _, _ ->
        refreshOrderFromPrefs()
    }

    fun registerPreferenceListeners() {
        prefs.toolbarDockedButtons.registerOnChangeListener(layoutPrefListener)
        prefs.toolbarPoolButtons.registerOnChangeListener(layoutPrefListener)
        prefs.morePageOrder.registerOnChangeListener(orderPrefListener)
    }

    fun unregisterPreferenceListeners() {
        prefs.toolbarDockedButtons.unregisterOnChangeListener(layoutPrefListener)
        prefs.toolbarPoolButtons.unregisterOnChangeListener(layoutPrefListener)
        prefs.morePageOrder.unregisterOnChangeListener(orderPrefListener)
    }

    /**
     * 拖动松手：按落点提交草稿（不改偏好，偏好只在 [commit] 写）。
     *
     * 三种落点：
     * - [ToolbarDrop.Docked]：按钮进工具栏行或行内重排，只改布局草稿；
     * - [ToolbarDrop.Grid]：格子（按钮或固定功能项）在网格内重排，只改顺序草稿；
     * - null：落在无效区域，草稿不变（回弹）。
     */
    fun applyDrop(id: String, drop: ToolbarDrop?) {
        if (!_editing.value) return
        // 固定功能项不是 ToolbarButton，只能在本区重排
        val button = ToolbarButton.entries.firstOrNull { it.id == id }
        when (drop) {
            is ToolbarDrop.Docked -> {
                if (button == null) return
                val current = _draft.value
                val next = ToolbarLayout.applyDrop(current, button, drop.drop)
                if (next != current) _draft.value = next
            }
            is ToolbarDrop.Grid -> {
                // 从停靠行拖进网格：先把按钮移出停靠行，否则它仍画在顶栏上
                if (button != null && button in _draft.value.docked) {
                    val current = _draft.value
                    val next = ToolbarLayout.moveToPool(current, button, current.pool.size)
                    if (next != current) _draft.value = next
                }
                applyMorePageMove(id, drop.index, drag.gridOrder)
            }
            null -> Unit
        }
    }

    /**
     * 网格里的一格被拖到新位置：按钮与固定功能项走同一条顺序。
     *
     * 顺序草稿可能只覆盖部分格子（首次使用为空），此时先把**当前渲染顺序**
     * 作为基准再移动 —— 否则目标 id 不在草稿里，移动会静默失效。
     */
    fun applyMorePageMove(id: String, toIndex: Int, rendered: List<String>) {
        if (!_editing.value) return
        val base = _orderDraft.value.takeIf { it.isNotEmpty() && id in it } ?: rendered
        val next = MorePageOrder.move(base, id, toIndex)
        if (next != base) _orderDraft.value = next
    }

    /** 重读布局偏好。 */
    private fun refreshFromPrefs() {
        val state = readPrefs()
        _committed.value = state
        // 编辑中不让外部值覆盖草稿：用户手上的拖动结果更权威，cancel 时才回落到已保存值
        if (!_editing.value) {
            _draft.value = state
            _committedOrder.value = readMorePageOrder()
            _orderDraft.value = _committedOrder.value
        }
    }

    /** 重读更多页顺序偏好。 */
    private fun refreshOrderFromPrefs() {
        val order = readMorePageOrder()
        _committedOrder.value = order
        if (!_editing.value) _orderDraft.value = order
    }

    fun beginEdit() {
        if (_editing.value) return
        _draft.value = _committed.value
        _orderDraft.value = _committedOrder.value
        drag.clearGeometry()
        _editing.value = true
    }

    /** 保存草稿。未处于编辑态时是空操作。 */
    fun commit() {
        if (!_editing.value) return
        val state = _draft.value
        val order = _orderDraft.value
        _committed.value = state
        _committedOrder.value = order
        _editing.value = false
        drag.cancel()
        writeLayoutPrefs(state)
        prefs.morePageOrder.setValue(MorePageOrder.encode(MorePageOrder.persistable(order)))
    }

    /** 丢弃草稿。未处于编辑态时是空操作。 */
    fun cancel() {
        if (!_editing.value) return
        _draft.value = _committed.value
        _orderDraft.value = _committedOrder.value
        _editing.value = false
        drag.cancel()
    }

    /** 草稿回到默认布局（仍需 [commit] 才落盘）。顺序清空即回到默认排列。 */
    fun resetDraft() {
        if (!_editing.value) return
        drag.cancel()
        _draft.value = ToolbarLayout.DEFAULT
        _orderDraft.value = emptyList()
    }

    private fun writeLayoutPrefs(state: ToolbarLayoutState) {
        prefs.toolbarDockedButtons.setValue(ToolbarLayout.encode(state.docked))
        prefs.toolbarPoolButtons.setValue(ToolbarLayout.encode(state.pool))
    }
}
