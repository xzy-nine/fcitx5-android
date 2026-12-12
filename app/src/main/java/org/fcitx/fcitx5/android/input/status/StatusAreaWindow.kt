/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2025 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.status

import android.os.Build
import android.view.View
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.Action
import org.fcitx.fcitx5.android.core.SubtypeManager
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.daemon.launchOnReady
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.FcitxInputMethodService
import org.fcitx.fcitx5.android.input.bar.ComposeKawaiiBarComponent
import org.fcitx.fcitx5.android.input.bar.ToolbarEditComponent
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcastReceiver
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.editorinfo.EditorInfoWindow
import org.fcitx.fcitx5.android.input.keyboard.preferenceState
import org.fcitx.fcitx5.android.input.wm.ComposeWindow
import org.fcitx.fcitx5.android.input.wm.InputWindow
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.fcitx.fcitx5.android.input.wm.createComposeWindowView
import org.fcitx.fcitx5.android.utils.AppUtil
import org.mechdancer.dependency.manager.must

/**
 * 更多页（状态区）。
 *
 * 兼作工具栏布局的编辑页：上半是按钮池（未停靠的可移动按钮），下半是固定功能项
 * （撤销/重做显隐开关、重置布局、重载配置、输入法设置、编辑器信息、fcitx 引擎状态项）。
 *
 * 本页的入口全部落在网格格子里，因此不实现 `barExtension()`：
 * 顶栏右侧固定位留给工具栏布局的「编辑 / 完成」。
 */
class StatusAreaWindow : InputWindow.ExtendedInputWindow<StatusAreaWindow>(),
    InputBroadcastReceiver, ComposeWindow {

    private val service: FcitxInputMethodService by manager.inputMethodService()
    private val fcitx: FcitxConnection by manager.fcitx()
    private val windowManager: InputWindowManager by manager.must()
    private val bar: ComposeKawaiiBarComponent by manager.must()
    private val toolbarEdit: ToolbarEditComponent by manager.must()
    private val actionMenu: StatusAreaMenuComponent by manager.must()

    private val prefs = AppPrefs.getInstance()

    private val editorInfoInspector = prefs.internal.editorInfoInspector

    /** fcitx 引擎状态项：由广播更新，只驱动固定段末尾那部分。 */
    private val _actions = MutableStateFlow<List<Action>>(emptyList())

    private fun activateAction(action: Action) {
        fcitx.launchOnReady {
            it.activateAction(action.id)
        }
    }

    private fun onReloadConfig() {
        fcitx.launchOnReady { f ->
            f.reloadConfig()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                SubtypeManager.syncWith(f.enabledIme())
            }
            service.lifecycleScope.launch {
                Toast.makeText(service, R.string.done, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(): View = createComposeWindowView(context) { Content() }

    /**
     * 窗口内容。
     *
     * 本窗口不包 miuix Scaffold，弹层宿主由 IME 根组合提供（见
     * FcitxInputMethodService.createComposeInputView），本窗口与顶栏、剪贴板窗口
     * 共用同一个 MiuixPopupHost，任何一处弹出的 Overlay 都能盖住整个 IME。
     */
    @Composable
    override fun Content() {
        MorePageContent()
    }

    @Composable
    private fun MorePageContent() {
        val layout by bar.toolbarLayout.collectAsState()
        val order by toolbarEdit.orderDraftOrCommitted.collectAsState()
        val editing by toolbarEdit.editing.collectAsState()
        val actions by _actions.collectAsState()
        val splitKeyboardEnabled = prefs.keyboard.splitKeyboard.preferenceState()

        // 引擎项由广播更新，不进顺序偏好；[MorePageModel.arrange] 会把它们恒排在末尾
        val cells = MorePageModel.arrange(
            cells = MorePageModel.allCells(
                pool = layout.pool,
                usable = { bar.isButtonUsable(it) },
                editing = editing,
                showEditorInfo = editorInfoInspector.getValue(),
                actions = actions,
                iconOf = { drawableFromActionIcon(it) },
            ),
            order = order,
        )

        MorePageGrid(
            cells = cells,
            splitKeyboardEnabled = splitKeyboardEnabled,
            editing = editing,
            // 拖动状态恒注入：非编辑态的长按是进入编辑的入口
            drag = toolbarEdit.drag,
            onDropCell = { id, target -> toolbarEdit.applyDrop(id, target) },
            onBeginEdit = { toolbarEdit.beginEdit() },
            onMoveableClick = { bar.onToolbarButtonClick(it) },
            onFcitxClick = ::activateAction,
            onFcitxMenuAction = ::activateAction,
            menuComponent = actionMenu,
            onReloadConfig = ::onReloadConfig,
            onSettings = { AppUtil.launchMain(context) },
            onEditorInfo = { windowManager.attachWindow(EditorInfoWindow()) },
        )
    }

    /** 引擎项的图标映射沿用 [StatusAreaEntry.fromAction] 的口径。 */
    private fun drawableFromActionIcon(action: Action): Int =
        StatusAreaEntry.fromAction(action).icon


    override fun onStatusAreaUpdate(actions: Array<Action>) {
        _actions.value = actions.toList()
    }

    override fun onAttached() {
        actionMenu.onActionClick = ::activateAction
        fcitx.launchOnReady {
            val data = it.statusArea()
            service.lifecycleScope.launch {
                onStatusAreaUpdate(data)
            }
        }
    }

    override fun onDetached() {
        actionMenu.onActionClick = null
        actionMenu.dismiss()
    }
}
