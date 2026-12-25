/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input

import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InlineSuggestionsResponse
import androidx.annotation.Keep
import androidx.annotation.RequiresApi
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.CapabilityFlags
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.daemon.launchOnReady
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceProvider
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.bar.ComposeKawaiiBarComponent
import org.fcitx.fcitx5.android.input.bar.ToolbarEditComponent
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcaster
import org.fcitx.fcitx5.android.input.broadcast.PreeditEmptyStateComponent
import org.fcitx.fcitx5.android.input.broadcast.PunctuationComponent
import org.fcitx.fcitx5.android.input.broadcast.ReturnKeyDrawableComponent
import org.fcitx.fcitx5.android.input.candidates.ComposeCandidateActionMenu
import org.fcitx.fcitx5.android.input.candidates.horizontal.ComposeCandidateComponent
import org.fcitx.fcitx5.android.input.clipboard.ClipboardActionMenuComponent
import org.fcitx.fcitx5.android.input.clipboard.ClipboardDeleteAllComponent
import org.fcitx.fcitx5.android.input.dialog.InputMethodPickerComponent
import org.fcitx.fcitx5.android.input.handwriting.HandwritingCandidateFeed
import org.fcitx.fcitx5.android.input.handwriting.HandwritingInputComponent
import org.fcitx.fcitx5.android.input.keyboard.CommonKeyActionListener
import org.fcitx.fcitx5.android.input.keyboard.KeyboardHeightPercentBase
import org.fcitx.fcitx5.android.input.keyboard.KeyboardMetrics
import org.fcitx.fcitx5.android.input.keyboard.KeyboardTuneCompose
import org.fcitx.fcitx5.android.input.keyboard.KeyboardWindow
import org.fcitx.fcitx5.android.input.keyboard.TuneMetrics
import org.fcitx.fcitx5.android.input.panel.ImePanelState
import org.fcitx.fcitx5.android.input.picker.emojiPicker
import org.fcitx.fcitx5.android.input.picker.emoticonPicker
import org.fcitx.fcitx5.android.input.picker.symbolPicker
import org.fcitx.fcitx5.android.input.popup.PopupComponent
import org.fcitx.fcitx5.android.input.preedit.ComposePreeditComponent
import org.fcitx.fcitx5.android.input.status.StatusAreaMenuComponent
import org.fcitx.fcitx5.android.input.voice.VoiceInputComponent
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.mechdancer.dependency.DynamicScope
import org.mechdancer.dependency.manager.wrapToUniqueComponent
import org.mechdancer.dependency.plusAssign
import timber.log.Timber
import kotlin.math.roundToInt

/**
 * IME 面板的组件与状态所有者：持有唯一面板状态 [panelState]、主题背景 Drawable、
 * 各广播组件与窗口管理器，并对外提供输入会话生命周期入口。
 */
class InputView(
    val service: FcitxInputMethodService,
    val fcitx: FcitxConnection,
    val theme: Theme,
) {

    /** 面板共享状态。 */
    val panelState = ImePanelState()

    /** 当前主题与外观偏好对应的背景 Drawable，随主题或外观偏好更新。 */
    internal val panelBackgroundDrawable: Drawable
        get() = ThemeManager.appearance.let { it.theme.backgroundDrawable(it.keyBorder) }

    internal val themedContext = android.view.ContextThemeWrapper(
        service,
        R.style.Theme_InputViewTheme,
    )

    private val scope = DynamicScope()
    private val broadcaster = InputBroadcaster()
    // 按键弹窗层：根组合（createComposeInputView）经 PopupOverlayContent 渲染，故需对外可见
    internal val popup = PopupComponent()
    private val punctuation = PunctuationComponent()
    private val returnKeyDrawable = ReturnKeyDrawableComponent()
    private val preeditEmptyState = PreeditEmptyStateComponent()
    internal val composePreedit = ComposePreeditComponent()
    internal val commonKeyActionListener = CommonKeyActionListener()
    internal val windowManager = InputWindowManager()
    internal val composeKawaiiBar = ComposeKawaiiBarComponent()
    // custom: 工具栏布局编辑会话（跨工具栏/更多页的布局草稿与落盘语义）
    internal val toolbarEdit = ToolbarEditComponent()

    /** 输入法选择层：状态与动作在组件里，渲染挂在 IME 根组合。 */
    internal val inputMethodPicker = InputMethodPickerComponent()
    // Compose 实现的候选栏组件
    private val composeCandidate = ComposeCandidateComponent()
    // 候选操作菜单覆盖层（Compose 调用方长按候选词时在 IME 内弹出的悬浮菜单）：根组合渲染
    internal val candidateActionMenu = ComposeCandidateActionMenu()
    // 剪贴板「删除全部」确认会话：确认层由根组合渲染
    internal val clipboardDeleteAll = ClipboardDeleteAllComponent()
    // 剪切板长按菜单状态：菜单由根组合渲染
    internal val clipboardActionMenu = ClipboardActionMenuComponent()
    // 状态栏子菜单状态：菜单由根组合渲染
    internal val statusAreaMenu = StatusAreaMenuComponent()
    // 键盘调音覆盖层（custom 特色：拖拽调键盘高度/边距/间隙，模糊键盘背景）
    internal val keyboardTune = KeyboardTuneCompose({ keyboardTuneMetrics() }) { setKeyboardTuneBlur(false) }
    // custom: 供工具栏把布局切到手写（见 ComposeKawaiiBarComponent.onToolbarButtonClick）
    internal val keyboardWindow = KeyboardWindow()
    private val symbolPicker = symbolPicker()
    private val emojiPicker = emojiPicker()
    private val emoticonPicker = emoticonPicker()
    // custom: 内置语音输入的会话组件
    internal val voiceInput = VoiceInputComponent()
    // custom: 手写输入的会话组件（独立输入方案）
    internal val handwritingInput = HandwritingInputComponent()

    private fun setupScope() {
        scope += this@InputView.wrapToUniqueComponent()
        scope += service.wrapToUniqueComponent()
        scope += fcitx.wrapToUniqueComponent()
        scope += theme.wrapToUniqueComponent()
        scope += themedContext.wrapToUniqueComponent()
        scope += broadcaster
        scope += popup
        scope += punctuation
        scope += returnKeyDrawable
        scope += preeditEmptyState
        scope += composePreedit
        scope += commonKeyActionListener
        scope += windowManager
        scope += composeKawaiiBar
        scope += toolbarEdit
        scope += inputMethodPicker
        scope += composeCandidate
        scope += candidateActionMenu
        scope += clipboardDeleteAll
        scope += clipboardActionMenu
        scope += statusAreaMenu
        scope += keyboardTune
        scope += voiceInput
        scope += handwritingInput
        HandwritingCandidateFeed.emitter = { words ->
            broadcaster.onCandidateUpdate(
                FcitxEvent.CandidateListEvent.Data(total = -1, candidates = words)
            )
        }
        composeCandidate.onCandidatePicked = { index ->
            if (HandwritingCandidateFeed.isActive) {
                handwritingInput.pickCandidate(index)
            }
        }
        ColdStartTrace.markOnce("scope:register")
        broadcaster.onScopeSetupFinished(scope)
        ColdStartTrace.markOnce("scope:broadcast")
    }

    private val keyboardPrefs = AppPrefs.getInstance().keyboard

    private val focusChangeResetKeyboard by keyboardPrefs.focusChangeResetKeyboard

    /**
     * 上一次 [startInput] 看到的输入框标识，用来区分「同一个框被应用重启输入连接」与「焦点换到了另一个框」。
     */
    private var lastEditorKey: EditorKey? = null

    private val keyboardHeightPercent = keyboardPrefs.keyboardHeightPercent
    private val keyboardHeightPercentLandscape = keyboardPrefs.keyboardHeightPercentLandscape
    private val toolbarHeight = keyboardPrefs.toolbarHeight
    private val toolbarHeightLandscape = keyboardPrefs.toolbarHeightLandscape
    private val keyboardSidePadding = keyboardPrefs.keyboardSidePadding
    private val keyboardSidePaddingLandscape = keyboardPrefs.keyboardSidePaddingLandscape
    private val keyboardBottomPadding = keyboardPrefs.keyboardBottomPadding
    private val keyboardBottomPaddingLandscape = keyboardPrefs.keyboardBottomPaddingLandscape

    private val advancedPrefs = AppPrefs.getInstance().advanced
    private val keyboardHeightPercentBase = advancedPrefs.keyboardHeightPercentBase

    private val keyboardSizePrefs = listOf(
        keyboardHeightPercent,
        keyboardHeightPercentLandscape,
        toolbarHeight,
        toolbarHeightLandscape,
        keyboardSidePadding,
        keyboardSidePaddingLandscape,
        keyboardBottomPadding,
        keyboardBottomPaddingLandscape,
        keyboardHeightPercentBase,
    )

    /**
     * 工具栏高度（像素）：键盘高度 × 占键盘高度的百分比偏好。
     */
    internal val toolbarHeightPx: Int
        get() {
            val percent = when (service.resources.configuration.orientation) {
                Configuration.ORIENTATION_LANDSCAPE -> toolbarHeightLandscape.getValue()
                else -> toolbarHeight.getValue()
            }
            return KeyboardMetrics.toolbarHeightPx(keyboardHeightPx, percent)
        }

    // keyboardHeightPx 的 base 缓存：getRealSize() 走 Binder + Point 分配，
    // displayMetrics 在配置不变时恒定。以 (baseType, configuration.hashCode()) 为键。
    private var cachedBaseType: KeyboardHeightPercentBase? = null
    private var cachedBaseConfig: Int = 0
    private var cachedBase: Int = 0

    private val keyboardHeightPx: Int
        get() {
            val baseType = keyboardHeightPercentBase.getValue()
            val configHash = service.resources.configuration.hashCode()
            val base = if (baseType == cachedBaseType && configHash == cachedBaseConfig) {
                cachedBase
            } else {
                val b = KeyboardMetrics.baseHeightPx(service, baseType)
                cachedBaseType = baseType
                cachedBaseConfig = configHash
                cachedBase = b
                b
            }
            val percent = when (service.resources.configuration.orientation) {
                Configuration.ORIENTATION_LANDSCAPE -> keyboardHeightPercentLandscape
                else -> keyboardHeightPercent
            }.getValue()
            Timber.d("keyboardHeightPx get(): baseType=%s, base=%d, percent=%d", baseType, base, percent)
            return KeyboardMetrics.keyboardHeightPx(base, percent)
        }

    private val keyboardSidePaddingPx: Int
        get() {
            val value = when (service.resources.configuration.orientation) {
                Configuration.ORIENTATION_LANDSCAPE -> keyboardSidePaddingLandscape
                else -> keyboardSidePadding
            }.getValue()
            return (value * service.resources.displayMetrics.density).roundToInt()
        }

    private val keyboardBottomPaddingPx: Int
        get() {
            val value = when (service.resources.configuration.orientation) {
                Configuration.ORIENTATION_LANDSCAPE -> keyboardBottomPaddingLandscape
                else -> keyboardBottomPadding
            }.getValue()
            return (value * service.resources.displayMetrics.density).roundToInt()
        }

    @Keep
    private val onKeyboardSizeChangeListener = ManagedPreferenceProvider.OnChangeListener { key ->
        if (keyboardSizePrefs.any { it.key == key }) {
            updateKeyboardSize()
        }
    }

    init {
        // 冷启动阶段计时：本行之前是各组件与状态的属性初始化
        ColdStartTrace.mark("inputView:props")
        // MUST call before any operation
        setupScope()

        // restore punctuation mapping in case of InputView recreation
        fcitx.launchOnReady {
            punctuation.updatePunctuationMapping(it.statusAreaActionsCached)
        }

        windowManager.addEssentialWindow(keyboardWindow)
        ColdStartTrace.markOnce("init:keyboardWindow")
        windowManager.addEssentialWindow(symbolPicker)
        windowManager.addEssentialWindow(emojiPicker)
        windowManager.addEssentialWindow(emoticonPicker)
        ColdStartTrace.markOnce("init:pickers")
        // show KeyboardWindow by default
        windowManager.attachWindow(KeyboardWindow)
        ColdStartTrace.markOnce("init:attachKeyboard")

        broadcaster.onImeUpdate(fcitx.peek { inputMethodEntryCached })
        ColdStartTrace.markOnce("init:imeUpdateBackground")

        updateKeyboardSize()
        ColdStartTrace.markOnce("init:size")

        keyboardPrefs.registerOnChangeListener(onKeyboardSizeChangeListener)
        advancedPrefs.registerOnChangeListener(onKeyboardSizeChangeListener)
        // 冷启动阶段计时：输入视图构造完成
        ColdStartTrace.mark("inputView")
    }

    private fun updateKeyboardSize() {
        composeKawaiiBar.notifyToolbarHeightChanged()
        panelState.keyboardHeightPx = keyboardHeightPx
        panelState.sidePaddingPx = keyboardSidePaddingPx
        panelState.bottomPaddingPx = keyboardBottomPaddingPx
    }

    // Custom: visual keyboard tuning overlay entry points
    fun showKeyboardTune() {
        keyboardTune.show()
        setKeyboardTuneBlur(true)
    }

    fun hideKeyboardTune() {
        keyboardTune.hide()
        setKeyboardTuneBlur(false)
    }

    fun isKeyboardTuneShown(): Boolean = keyboardTune.isShown()

    private fun setKeyboardTuneBlur(enabled: Boolean) {
        panelState.keyboardTuneBlur = enabled
    }

    /**
     * 调校浮层的几何来自面板窗口区的实测矩形，坐标均为窗口绝对坐标。
     */
    private fun keyboardTuneMetrics(): TuneMetrics {
        val body = panelState.keyboardBodyRectInWindow
        return TuneMetrics(
            isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
            topGuardPx = body.top,
            keyboardRect = Rect(body),
            bottomRect = Rect(body.left, body.bottom, body.right, body.bottom + panelState.bottomPaddingPx),
            heightBasePx = run {
                val pct = if (service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
                    keyboardHeightPercentLandscape.getValue() else keyboardHeightPercent.getValue()
                if (pct > 0) keyboardHeightPx * 100 / pct else service.resources.displayMetrics.heightPixels
            }
        )
    }

    /**
     * 候选操作菜单（Compose 覆盖层）：路由到 ComposeCandidateActionMenu。
     * [anchor] 为窗口绝对坐标 [Rect]。
     */
    fun showCandidateActionMenu(idx: Int, text: String, anchor: Rect) {
        candidateActionMenu.show(idx, text, anchor)
    }

    /**
     * called when [InputView] is about to show, or restart
     */
    fun startInput(info: EditorInfo, capFlags: CapabilityFlags, restarting: Boolean = false) {
        broadcaster.onStartInput(info, capFlags)
        returnKeyDrawable.updateDrawableOnEditorInfo(info)
        val editorKey = EditorKey.of(info)
        val sameEditor = editorKey.isSameAs(lastEditorKey)
        lastEditorKey = editorKey
        Timber.d("startInput: restarting=%s, sameEditor=%s, key=%s", restarting, sameEditor, editorKey)
        if (!restarting || (focusChangeResetKeyboard && !sameEditor)) {
            // 收起语音/手写面板覆盖层（若有）：会话丢弃、资源释放
            voiceInput.closePanel()
            windowManager.attachWindow(KeyboardWindow)
        }
    }

    private var eventHandlerJob: Job? = null

    private fun setupFcitxEventHandler() {
        eventHandlerJob = service.lifecycleScope.launch {
            fcitx.peek { eventFlow }.collect {
                handleFcitxEvent(it)
            }
        }
    }

    var handleEvents = false
        set(value) {
            field = value
            if (field) {
                onStartHandleFcitxEvent()
                if (eventHandlerJob == null) {
                    setupFcitxEventHandler()
                }
            } else {
                eventHandlerJob?.cancel()
                eventHandlerJob = null
            }
        }

    private fun onStartHandleFcitxEvent() {
        val inputPanelData = fcitx.peek { inputPanelCached }
        val inputMethodEntry = fcitx.peek { inputMethodEntryCached }
        val statusAreaActions = fcitx.peek { statusAreaActionsCached }
        arrayOf(
            FcitxEvent.InputPanelEvent(inputPanelData),
            FcitxEvent.IMChangeEvent(inputMethodEntry),
            FcitxEvent.StatusAreaEvent(
                FcitxEvent.StatusAreaEvent.Data(statusAreaActions, inputMethodEntry)
            )
        ).forEach { handleFcitxEvent(it) }
        composeKawaiiBar.markCandidateReceived()
    }

    private fun handleFcitxEvent(it: FcitxEvent<*>) {
        when (it) {
            is FcitxEvent.CandidateListEvent -> {
                // custom: 手写布局期间候选栏归手写（识别候选），不让 fcitx 的候选覆盖
                val feed = HandwritingCandidateFeed
                if (feed.isActive) {
                    broadcaster.onCandidateUpdate(
                        FcitxEvent.CandidateListEvent.Data(
                            total = -1,
                            candidates = feed.words,
                        )
                    )
                } else {
                    broadcaster.onCandidateUpdate(it.data)
                }
            }
            is FcitxEvent.ClientPreeditEvent -> {
                preeditEmptyState.updatePreeditEmptyState(clientPreedit = it.data)
                broadcaster.onClientPreeditUpdate(it.data)
            }
            is FcitxEvent.InputPanelEvent -> {
                preeditEmptyState.updatePreeditEmptyState(preedit = it.data.preedit)
                broadcaster.onInputPanelUpdate(it.data)
            }
            is FcitxEvent.IMChangeEvent -> {
                broadcaster.onImeUpdate(it.data)
            }
            is FcitxEvent.StatusAreaEvent -> {
                punctuation.updatePunctuationMapping(it.data.actions)
                broadcaster.onStatusAreaUpdate(it.data.actions)
            }
            else -> {}
        }
    }

    fun updateSelection(start: Int, end: Int) {
        broadcaster.onSelectionUpdate(start, end)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    fun handleInlineSuggestions(response: InlineSuggestionsResponse): Boolean {
        return composeKawaiiBar.handleInlineSuggestions(response)
    }

    /**
     * 释放输入视图持有的会话与监听资源；之后该实例不再被复用。
     */
    fun release() {
        advancedPrefs.unregisterOnChangeListener(onKeyboardSizeChangeListener)
        keyboardPrefs.unregisterOnChangeListener(onKeyboardSizeChangeListener)
        val feed = HandwritingCandidateFeed
        feed.emitter = null
        feed.clear()
        voiceInput.release()
        handwritingInput.release()
        handleEvents = false
        scope.clear()
    }
}
