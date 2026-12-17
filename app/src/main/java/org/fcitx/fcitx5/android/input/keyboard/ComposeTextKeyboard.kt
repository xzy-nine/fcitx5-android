/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.view.View
import androidx.annotation.Keep
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.FcitxKeyMapping
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.core.KeyState
import org.fcitx.fcitx5.android.core.KeyStates
import org.fcitx.fcitx5.android.core.KeySym
import org.fcitx.fcitx5.android.data.InputFeedbacks
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.input.popup.PopupAction
import org.fcitx.fcitx5.android.input.popup.PopupActionListener
import kotlin.math.absoluteValue

/**
 * 文本键盘的状态层。
 *
 * 键面按**状态 → `KeyDef` 变换**生成：`layout()` 以 [TextKeyboardLayout] 为初始键位，
 * 按当前状态生成新的 `KeyDef` 列表。列表由 [ComposeTextKeyboard] 用 `derivedStateOf`
 * 缓存，只有状态真的变了才重算 —— `KeyDef` 是普通类（identity 判等），不缓存会让下游
 * `ComposeKeyRow` 的 `remember(row, …)` 每次重组都失效。按键原语 [ComposeKey] 不需要知道任何状态。
 *
 * 状态项包括 Caps 态、标点映射、空格键文案、语言切换键可见性、语音图标可见性、回车图标与
 * 字母大写偏好；[transformAction] 与 [transformPopup] 在按键动作派发前做同样态的变换。
 */
class TextKeyboardState(initialReturnDrawable: Int) {

    var capsState: CapsState by mutableStateOf(CapsState.None)
        private set

    var punctuationMapping: Map<String, String> by mutableStateOf(emptyMap())
        private set

    /** 空格键主文本：`ime.displayName` +（有子模式时）` (label|name)`。 */
    var spaceLabel: String by mutableStateOf("")
        private set

    var showLangSwitchKey: Boolean by mutableStateOf(
        AppPrefs.getInstance().keyboard.showLangSwitchKey.getValue()
    )
        private set

    /** 空格键的语音图标是否显示（仅 `SpaceLongPressBehavior.VoiceInput` 时为真）。 */
    var spaceVoiceIconVisible: Boolean by mutableStateOf(
        AppPrefs.getInstance().keyboard.spaceKeyLongPressBehavior.getValue() ==
                SpaceLongPressBehavior.VoiceInput
    )
        private set

    var returnDrawable: Int by mutableStateOf(initialReturnDrawable)
        private set

    /**
     * 字母键副文本是否保持大写。
     *
     * `KeyboardWindow` 是 essential 窗口、`TextKeyboardState` 长期复用，偏好变更必须
     * 走监听即时写入 Compose 状态，否则 `layout()` 重算仍读到旧值。
     */
    var keepLettersUppercase: Boolean by mutableStateOf(
        AppPrefs.getInstance().keyboard.keepLettersUppercase.getValue()
    )
        private set

    @Keep
    private val keepLettersUppercaseListener =
        ManagedPreference.OnChangeListener<Boolean> { _, newValue ->
            keepLettersUppercase = newValue
        }

    init {
        AppPrefs.getInstance().keyboard.keepLettersUppercase
            .registerOnChangeListener(keepLettersUppercaseListener)
    }

    // -----------------------------------------------------------------------
    // 状态变更
    // -----------------------------------------------------------------------

    fun onAttach() {
        capsState = CapsState.None
    }

    fun onInputMethodUpdate(ime: InputMethodEntry) {
        spaceLabel = buildString {
            append(ime.displayName)
            ime.subMode.run { label.ifEmpty { name.ifEmpty { null } } }?.let { append(" ($it)") }
        }
        // 输入法更新时重置 Caps 态
        if (capsState != CapsState.None) {
            capsState = CapsState.None
        }
    }

    fun onPunctuationUpdate(mapping: Map<String, String>) {
        punctuationMapping = mapping
    }

    fun onReturnDrawableUpdate(resourceId: Int) {
        returnDrawable = resourceId
    }

    fun refreshLangSwitchKeyVisibility() {
        showLangSwitchKey = AppPrefs.getInstance().keyboard.showLangSwitchKey.getValue()
    }

    fun refreshSpaceVoiceIcon() {
        spaceVoiceIconVisible =
            AppPrefs.getInstance().keyboard.spaceKeyLongPressBehavior.getValue() ==
                    SpaceLongPressBehavior.VoiceInput
    }

    /** 切换 Caps 态；单击在 None 与 Once 间切换，长按与双击切换 Lock。 */
    fun switchCaps(lock: Boolean = false) {
        capsState = if (lock) {
            if (capsState == CapsState.Lock) {
                CapsState.None
            } else {
                CapsState.Lock
            }
        } else {
            if (capsState == CapsState.None) {
                CapsState.Once
            } else {
                CapsState.None
            }
        }
    }

    // -----------------------------------------------------------------------
    // 动作 / 弹层变换
    // -----------------------------------------------------------------------

    fun transformAction(
        action: KeyAction,
        source: KeyActionListener.Source,
    ): KeyAction = when (action) {
        is KeyAction.FcitxKeyAction -> when (source) {
            KeyActionListener.Source.Keyboard -> when (capsState) {
                CapsState.None ->
                    action.copy(act = action.act.lowercase())

                CapsState.Once -> {
                    val transformed = action.copy(
                        act = action.act.uppercase(),
                        states = KeyStates(KeyState.Virtual, KeyState.Shift)
                    )
                    switchCaps()
                    transformed
                }

                CapsState.Lock -> action.copy(
                    act = action.act.uppercase(),
                    states = KeyStates(KeyState.Virtual, KeyState.CapsLock)
                )
            }

            // 弹层小键盘触发时，Once 态用掉即回落
            KeyActionListener.Source.Popup -> {
                if (capsState == CapsState.Once) switchCaps()
                action
            }
        }

        is KeyAction.CapsAction -> {
            switchCaps(action.lock)
            action
        }

        else -> action
    }

    fun transformPopup(action: PopupAction): PopupAction = when (action) {
        is PopupAction.PreviewAction ->
            action.copy(content = transformPopupPreview(action.content))

        is PopupAction.PreviewUpdateAction ->
            action.copy(content = transformPopupPreview(action.content))

        is PopupAction.ShowKeyboardAction -> when (val keyboard = action.keyboard) {
            is KeyDef.Popup.Keyboard.Preset -> {
                val label = keyboard.label
                if (label.length == 1 && label[0].isLetter()) {
                    action.copy(keyboard = keyboard.copy(label = transformAlphabet(label)))
                } else {
                    action
                }
            }

            is KeyDef.Popup.Keyboard.Explicit -> action
        }

        else -> action
    }

    private fun transformPopupPreview(content: String): String {
        if (content.length != 1) return content
        return if (content[0].isLetter()) {
            transformAlphabet(content)
        } else {
            transformPunctuation(content)
        }
    }

    private fun transformAlphabet(c: String): String = when (capsState) {
        CapsState.None -> c.lowercase()
        else -> c.uppercase()
    }

    private fun transformPunctuation(p: String) = punctuationMapping.getOrDefault(p, p)

    // -----------------------------------------------------------------------
    // 键面：状态 → KeyDef 列表
    // -----------------------------------------------------------------------

    /**
     * 按当前状态生成布局。
     *
     * **每次调用都新建 `KeyDef` 实例**（`KeyDef` 按 identity 判等），调用方必须缓存结果才能让
     * 下游按 `row` 做的 `remember` 命中；[ComposeTextKeyboard] 用 `derivedStateOf` 包裹本方法
     * （状态未变 ⇒ 下游拿到同一份 List 实例）。
     *
     * 语言键隐藏时从行数据中移除该键，其余键按原有percentWidth排布并居中。
     */
    fun layout(): List<List<KeyDef>> = TextKeyboardLayout.map { row ->
        row.mapNotNull(::transformKey)
    }

    private fun transformKey(def: KeyDef): KeyDef? {
        val appearance = def.appearance
        // 隐藏语言键时从键位中移除
        if (appearance.viewId == R.id.button_lang && !showLangSwitchKey) return null

        // Caps 键图标随 Caps 态切换
        if (appearance.viewId == R.id.button_caps && appearance is KeyDef.Appearance.Image) {
            val src = when (capsState) {
                CapsState.None -> R.drawable.ic_capslock_none
                CapsState.Once -> R.drawable.ic_capslock_once
                CapsState.Lock -> R.drawable.ic_capslock_lock
            }
            return def.withAppearance(appearance.copyImage(src = src))
        }

        // 回车键图标由外部提供的资源 id 决定
        if (appearance.viewId == R.id.button_return && appearance is KeyDef.Appearance.Image) {
            return def.withAppearance(appearance.copyImage(src = returnDrawable))
        }

        // 空格键主文本为输入法名，语音图标按偏好显隐
        if (appearance.viewId == R.id.button_space && appearance is KeyDef.Appearance.ImageText) {
            return if (spaceVoiceIconVisible) {
                def.withAppearance(
                    KeyDef.Appearance.ImageText(
                        displayText = spaceLabel,
                        textSize = appearance.textSize,
                        textStyle = appearance.textStyle,
                        src = appearance.src,
                        percentWidth = appearance.percentWidth,
                        variant = appearance.variant,
                        border = appearance.border,
                        margin = appearance.margin,
                        viewId = appearance.viewId,
                        soundEffect = appearance.soundEffect,
                    )
                )
            } else {
                // 图标隐藏 = 只剩居中主文本，等价于一个 Text 键（保留 viewId 以命中特殊形状）
                def.withAppearance(
                    KeyDef.Appearance.Text(
                        displayText = spaceLabel,
                        textSize = appearance.textSize,
                        textStyle = appearance.textStyle,
                        percentWidth = appearance.percentWidth,
                        variant = appearance.variant,
                        border = appearance.border,
                        margin = appearance.margin,
                        viewId = appearance.viewId,
                        soundEffect = appearance.soundEffect,
                    )
                )
            }
        }

        return when (appearance) {
            // 字母键主文本按 Caps 态变换，副文本按标点映射变换
            is KeyDef.Appearance.AltText -> def.withAppearance(
                KeyDef.Appearance.AltText(
                    displayText = appearance.displayText.let { str ->
                        if (str.length != 1 || !str[0].isLetter()) {
                            str
                        } else if (keepLettersUppercase) {
                            str.uppercase()
                        } else {
                            transformAlphabet(str)
                        }
                    },
                    altText = transformPunctuation(appearance.altText),
                    textSize = appearance.textSize,
                    textStyle = appearance.textStyle,
                    percentWidth = appearance.percentWidth,
                    variant = appearance.variant,
                    border = appearance.border,
                    margin = appearance.margin,
                    viewId = appearance.viewId,
                )
            )

            // 其余文本键只对非字母、非空白的首字符做标点映射
            is KeyDef.Appearance.ImageText -> def.withAppearance(
                KeyDef.Appearance.ImageText(
                    displayText = transformPlainText(appearance.displayText),
                    textSize = appearance.textSize,
                    textStyle = appearance.textStyle,
                    src = appearance.src,
                    percentWidth = appearance.percentWidth,
                    variant = appearance.variant,
                    border = appearance.border,
                    margin = appearance.margin,
                    viewId = appearance.viewId,
                    soundEffect = appearance.soundEffect,
                )
            )

            is KeyDef.Appearance.Text -> def.withAppearance(
                KeyDef.Appearance.Text(
                    displayText = transformPlainText(appearance.displayText),
                    textSize = appearance.textSize,
                    textStyle = appearance.textStyle,
                    percentWidth = appearance.percentWidth,
                    variant = appearance.variant,
                    border = appearance.border,
                    margin = appearance.margin,
                    viewId = appearance.viewId,
                    soundEffect = appearance.soundEffect,
                )
            )

            // Image（caps/回车/退格/语言）在各自分支处理或原样保留
            is KeyDef.Appearance.Image -> def
        }
    }

    private fun transformPlainText(text: String): String {
        val first = text.firstOrNull() ?: return text
        if (first.isLetter() || first.isWhitespace()) return text
        return transformPunctuation(text)
    }
}

/** 保留 behaviors / popup，只换键面。 */
private fun KeyDef.withAppearance(appearance: KeyDef.Appearance) =
    KeyDef(appearance, behaviors, popup)

private fun KeyDef.Appearance.Image.copyImage(src: Int) = KeyDef.Appearance.Image(
    src = src,
    percentWidth = percentWidth,
    variant = variant,
    border = border,
    margin = margin,
    viewId = viewId,
    soundEffect = soundEffect,
)

/**
 * 文本键盘渲染：从 [TextKeyboardState] 取键面数据，交给 [ComposeKeyboardRows] 布局。
 *
 * @param split 是否按分体键盘布局
 * @param cancelEpoch 容器层区域手势（如浮动键盘拖动）生效时递增，见 [ComposeKey]
 */
@Composable
fun ComposeTextKeyboard(
    state: TextKeyboardState,
    keyActionListener: KeyActionListener?,
    popupActionListener: PopupActionListener?,
    modifier: Modifier = Modifier,
    split: Boolean = false,
    gapRatio: Float = 0f,
    cancelEpoch: Int = 0,
) {
    val prefs = remember { AppPrefs.getInstance().keyboard }
    // 这两项靠监听即时生效（不重建），故做成响应式
    val hapticOnRepeat = prefs.hapticOnRepeat.preferenceState()
    val spaceSwipeMoveCursor = prefs.spaceSwipeMoveCursor.preferenceState()
    val view = LocalView.current

    // 按键动作与弹层动作在派发前先经过状态层变换
    // 注意用匿名对象而不是 SAM 简写：SAM 不覆写 onKeyActionRelease（默认空实现），
    // 会把空格长按的「物理松手」通知吃掉，导致语音面板松手不停止。
    val transformedKeyActionListener = remember(state, keyActionListener) {
        object : KeyActionListener {
            override fun onKeyAction(action: KeyAction, source: KeyActionListener.Source) {
                keyActionListener?.onKeyAction(state.transformAction(action, source), source)
            }

            override fun onKeyActionRelease(action: KeyAction, source: KeyActionListener.Source) {
                // release 原样透传：press 阶段 transformAction 已消费掉 Caps/Shift 状态，
                // 这里再变换会把长按 Caps 的松手又当成一次状态切换（大写锁多按一次就掉回）
                keyActionListener?.onKeyActionRelease(action, source)
            }
        }
    }
    val transformedPopupActionListener = remember(state, popupActionListener) {
        PopupActionListener { popupActionListener?.onPopupAction(state.transformPopup(it)) }
    }

    // `layout()` 每次调用都产出一份新的 `KeyDef` 列表，而 `KeyDef` 是普通类（identity 判等）：
    // 直接在组合里调用会让下游 `ComposeKeyRow` / `ComposeKeyboardRows` 的 `remember(row, …)`
    // 每次重组都失效（键槽位、分体组宽全量重算）。`derivedStateOf` 按 `layout()` 实际读到的
    // 状态（caps / 标点映射 / 键面变换）缓存结果，状态不变时下游拿到的是同一个 List 实例。
    val rows = remember(state) { derivedStateOf { state.layout() } }.value

    ComposeKeyboardRows(
        rows = rows,
        modifier = modifier.fillMaxSize(),
        split = split,
        gapRatio = gapRatio,
    ) { keyId, def, insets, keyModifier ->
        val swipeSpec = def.spaceAndBackspaceSwipeSpec(spaceSwipeMoveCursor)
        val gestureListener = remember(def, hapticOnRepeat) {
            def.spaceAndBackspaceGestureListener(
                view = view,
                onAction = { action ->
                    transformedKeyActionListener.onKeyAction(
                        action, KeyActionListener.Source.Keyboard
                    )
                },
                hapticOnRepeat = hapticOnRepeat,
            )
        }
        ComposeKey(
            def = def,
            keyId = keyId,
            modifier = keyModifier,
            insets = insets,
            keyActionListener = transformedKeyActionListener,
            popupActionListener = transformedPopupActionListener,
            swipeSpec = swipeSpec,
            onSwipeGesture = gestureListener,
            cancelEpoch = cancelEpoch,
        )
    }
}

/**
 * 空格 / 退格的键型滑行配置：
 * 阈值 `selectionSwipeThreshold(10dp)` 用于横向，纵向禁用；`swipeRepeatEnabled = true`。
 *
 * 空格的启用条件还额外受 `spaceSwipeMoveCursor` 偏好控制。
 */
internal fun KeyDef.spaceAndBackspaceSwipeSpec(
    spaceSwipeMoveCursor: Boolean,
): ComposeKeySwipeSpec? = when (appearance.viewId) {
    // 按 viewId 判（键面变换会重建 KeyDef、丢掉子类类型）；MiniSpaceKey 不参与滑行
    R.id.button_space -> if (spaceSwipeMoveCursor) {
        ComposeKeySwipeSpec(
            thresholdX = KeySwipeThresholds.Selection,
            thresholdY = KeySwipeThresholds.Disabled,
            repeatEnabled = true,
        )
    } else {
        null
    }

    R.id.button_backspace -> ComposeKeySwipeSpec(
        thresholdX = KeySwipeThresholds.Selection,
        thresholdY = KeySwipeThresholds.Disabled,
        repeatEnabled = true,
    )

    else -> null
}

/**
 * 空格 / 退格的键型滑行处理：
 *
 * - 空格：横向按格数依次发左右方向键（`countX > 0` 为右）；
 * - 退格：Move 发 `MoveSelectionAction(count)`，Up 发 `DeleteSelectionAction(totalX)`。
 *
 * @param view 仅用于 `InputFeedbacks.hapticFeedback`（重复振动）
 */
/** 记住一个空格与退格的滑行监听，动作派发给当前按键监听状态。 */
@Composable
internal fun rememberSpaceAndBackspaceGestureListener(
    def: KeyDef,
    view: View,
    listenerState: State<KeyActionListener?>,
    hapticOnRepeat: Boolean,
) = remember(def, hapticOnRepeat) {
    def.spaceAndBackspaceGestureListener(
        view = view,
        onAction = { action ->
            listenerState.value?.onKeyAction(action, KeyActionListener.Source.Keyboard)
        },
        hapticOnRepeat = hapticOnRepeat,
    )
}

internal fun KeyDef.spaceAndBackspaceGestureListener(
    view: View,
    onAction: (KeyAction) -> Unit,
    hapticOnRepeat: Boolean,
): ComposeKeyGestureListener? = when (appearance.viewId) {
    R.id.button_space -> ComposeKeyGestureListener { event ->
        when (event.type) {
            ComposeKeyGestureEvent.Type.Move -> {
                val count = event.countX
                if (count == 0) {
                    false
                } else {
                    val sym = if (count > 0) {
                        FcitxKeyMapping.FcitxKey_Right
                    } else {
                        FcitxKeyMapping.FcitxKey_Left
                    }
                    val action = KeyAction.SymAction(KeySym(sym), KeyStates.Virtual)
                    repeat(count.absoluteValue) {
                        onAction(action)
                        if (hapticOnRepeat) InputFeedbacks.hapticFeedback(view)
                    }
                    true
                }
            }

            else -> false
        }
    }

    R.id.button_backspace -> ComposeKeyGestureListener { event ->
        when (event.type) {
            ComposeKeyGestureEvent.Type.Move -> {
                val count = event.countX
                if (count != 0) {
                    onAction(KeyAction.MoveSelectionAction(count))
                    if (hapticOnRepeat) InputFeedbacks.hapticFeedback(view)
                    true
                } else {
                    false
                }
            }

            ComposeKeyGestureEvent.Type.Up -> {
                onAction(KeyAction.DeleteSelectionAction(event.totalX))
                false
            }

            else -> false
        }
    }

    else -> null
}
