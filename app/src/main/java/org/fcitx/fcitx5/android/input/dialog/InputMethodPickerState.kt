/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.dialog

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.daemon.launchOnReady
import org.fcitx.fcitx5.android.input.FcitxInputMethodService
import org.fcitx.fcitx5.android.input.dependency.context
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.utils.AppUtil
import org.fcitx.fcitx5.android.utils.inputMethodManager
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler

/**
 * 输入法选择与「没有更多输入法」提示的状态与动作。
 *
 * 原先两者是 `AlertDialog`（系统窗口）；IME 内的弹层统一由 miuix `Overlay*` 承载、
 * 渲进 IME 根组合的那一个 `MiuixPopupHost`，因此这里只保留状态与动作，
 * 渲染见 [InputMethodPickerOverlay]。
 *
 * [entries] 非空表示选择层打开，[missingInputMethods] 为真表示提示层打开，两者互斥。
 */
class InputMethodPickerComponent :
    UniqueComponent<InputMethodPickerComponent>(),
    Dependent,
    ManagedHandler by managedHandler() {

    private val service: FcitxInputMethodService by manager.inputMethodService()
    private val fcitx by manager.fcitx()
    private val context by manager.context()

    /** 选择层内容；null 表示未打开。 */
    val entries = MutableStateFlow<List<InputMethodData>?>(null)

    /** 当前生效的输入法 uniqueName，用于标出选中项。 */
    val selected = MutableStateFlow("")

    /** 「没有更多输入法」提示层是否打开。 */
    val missingInputMethods = MutableStateFlow(false)

    /**
     * 打开选择层。
     *
     * 列表内容依赖 fcitx 连接，故先等连接就绪再解析；解析为空时不弹层 ——
     * 弹一个空列表比什么都不弹更让人困惑。
     */
    fun showPicker() {
        missingInputMethods.value = false
        fcitx.launchOnReady { api ->
            service.lifecycleScope.launch {
                val resolved = InputMethodData.resolve(api, context)
                if (resolved.isEmpty()) return@launch
                selected.value = api.inputMethodEntryCached.uniqueName
                entries.value = resolved
            }
        }
    }

    /** 打开「没有更多输入法」提示层。 */
    fun showMissing() {
        entries.value = null
        missingInputMethods.value = true
    }

    fun dismiss() {
        entries.value = null
        missingInputMethods.value = false
    }

    /**
     * 选中一条。
     *
     * [InputMethodData.ime] 为真表示系统输入法，交给系统切换；否则是 fcitx 引擎内的
     * 输入法，走 `FcitxAPI.activateIme`。
     */
    fun onSelect(entry: InputMethodData) {
        dismiss()
        if (entry.ime) {
            // 系统输入法：uniqueName 就是 InputMethodInfo.id，直接交给系统切换
            service.window?.window?.let { w ->
                context.inputMethodManager.setInputMethod(w.attributes.token, entry.uniqueName)
            }
        } else {
            fcitx.launchOnReady { api ->
                service.lifecycleScope.launch { api.activateIme(entry.uniqueName) }
            }
        }
    }

    /** 跳转到系统的输入法列表页。 */
    fun openInputMethodSettings() {
        dismiss()
        AppUtil.launchMainToInputMethodList(context)
    }
}
