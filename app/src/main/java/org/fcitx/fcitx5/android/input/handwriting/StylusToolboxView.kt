/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 *
 * custom: 触控笔手写浮动工具箱，保留系统笔事件转派与位置记忆，卡片内容由组合渲染。
 *
 * 宿主是 IME 窗口 decorView 上的透明全屏容器；须配 `requestShowSelf()` 主动保持窗口显示，
 * 工具箱因此不会被 IME 隐藏带走。
 */
package org.fcitx.fcitx5.android.input.handwriting

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import org.fcitx.fcitx5.android.input.keyboard.rememberActiveTheme
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import kotlin.math.roundToInt

/** 工具箱按钮（「收起」已移除，改由手指点击/点非书写区关闭）。 */
enum class StylusToolboxAction {
    Undo,
    Redo,
    Keyboard,
    Enter,
    Space,
    Backspace,
}

/**
 * 手写浮动工具箱：薄 View 壳承载组合卡片，位置按横竖屏持久化。
 *
 * 卡片内容、配色与手势命中由 [StylusToolboxCard] 承担；本类只保留窗口坐标换算、
 * 触控笔事件转派与位置记忆。手写会话期间系统把触控笔事件直接投给
 * `InputMethodService.onStylusHandwritingMotionEvent`，不走窗口触摸分发，
 * 因此 [dispatchStylusEvent] 按坐标把事件转派给卡片的可交互 View。
 */
class StylusToolboxWindow(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** 透明全屏容器（挂在 IME decorView 上，不参与 IME 布局）。 */
    private var rootView: FrameLayout? = null

    /** 承载组合卡片的 View，同时是触控笔事件的转派目标。 */
    private var card: ComposeView? = null

    private var listener: ((StylusToolboxAction) -> Unit)? = null

    /** 当前卡片状态（组合读取，外部 setter 写入）。 */
    private val candidatesState = mutableStateOf(emptyList<String>())
    private val engineLabelState = mutableStateOf<String?>(null)
    private val pickState = mutableStateOf<(Int) -> Unit>({})
    private val handlePressedState = mutableStateOf(false)
    private val actionState = mutableStateOf<(StylusToolboxAction) -> Unit>({})

    /** 卡片在当前窗口坐标中的位置（px）。 */
    private var x = 0
    private var y = 0

    private val cardSize = android.graphics.Point()
    private val screenArea = Rect()
    private val screenSize = android.graphics.Point()
    private val screenInset = Rect()

    private var lastOrientation = Configuration.ORIENTATION_UNDEFINED

    var isShown: Boolean = false
        private set

    init {
        updateScreenInfo()
    }

    fun setOnAction(listener: (StylusToolboxAction) -> Unit) {
        this.listener = listener
        actionState.value = listener
    }

    /**
     * 设置候选行（手写识别候选）。
     *
     * 候选挂在浮动工具箱上、而不是墨迹层：手写会话是 500ms 短会话，系统结束会话会
     * 隐藏墨迹窗口，画在那里的候选随之消失；工具箱跨会话常驻，候选因此能稳定显示与点选。
     *
     * @param onPick 点选回调（下标与 [candidates] 对应）
     */
    fun setCandidates(candidates: List<String>, onPick: (Int) -> Unit) {
        candidatesState.value = candidates
        pickState.value = onPick
    }

    /**
     * 设置当前识别引擎文案。候选行没有候选时显示它；传 null/空白表示不显示。
     */
    fun setEngineLabel(label: String?) {
        engineLabelState.value = label
    }

    /** 屏幕坐标是否落在卡片（含阴影外扩）内。 */
    fun hitTest(screenX: Float, screenY: Float): Boolean =
        isShown && cardRectOnScreen().contains(screenX.toInt(), screenY.toInt())

    /**
     * 把触控笔事件转成卡片本地坐标后派发给工具箱（返回是否被消费）。
     *
     * 手写会话期间系统把所有触控笔事件直接投递给
     * `InputMethodService.onStylusHandwritingMotionEvent`，不再走窗口触摸分发，
     * 因此触控笔点工具箱不会触发按钮点击，而是被当成笔画。这里按坐标判断笔落在卡片上，
     * 再把事件转派给卡片视图，于是工具栏按钮对触控笔同样可用，且手写只发生在工具栏以外。
     */
    fun dispatchStylusEvent(event: MotionEvent): Boolean {
        val cardView = card ?: return false
        val location = IntArray(2)
        cardView.getLocationOnScreen(location)
        val local = MotionEvent.obtain(event)
        local.offsetLocation(-location[0].toFloat(), -location[1].toFloat())
        val handled = runCatching { cardView.dispatchTouchEvent(local) }.getOrDefault(false)
        local.recycle()
        return handled
    }

    /**
     * 显示浮窗（幂等）：把透明全屏容器 `addView` 到传入的宿主 ViewGroup
     * （= IME 窗口的 decorView），卡片用 margin 定位。
     *
     * 宿主必须是 IME 窗口 decorView：依附父窗口的对话框窗口会随 IME 隐藏而不可见。
     * 配合 `requestShowInputView()` 主动保持 IME 窗口显示。
     *
     * @param host IME 窗口 decorView
     */
    fun show(host: ViewGroup) {
        if (isShown) return
        val ctx = context
        val composeCard = ComposeView(ctx).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val theme = rememberActiveTheme()
                val mode = if (Color(theme.keyboardColor).luminance() > 0.5f) {
                    ColorSchemeMode.Light
                } else {
                    ColorSchemeMode.Dark
                }
                MiuixTheme(controller = androidx.compose.runtime.remember(mode) {
                    ThemeController(mode)
                }) {
                    StylusToolboxCard(
                        candidates = candidatesState.value,
                        engineLabel = engineLabelState.value,
                        onAction = { action -> actionState.value(action) },
                        onPick = { index -> pickState.value(index) },
                        onHandleDragStart = { handlePressedState.value = true },
                        onHandleDrag = { delta -> onHandleDrag(delta) },
                        onHandleDragEnd = {
                            handlePressedState.value = false
                            savePosition()
                        },
                        handlePressed = handlePressedState.value,
                    )
                }
            }
        }
        card = composeCard
        val container = FrameLayout(ctx).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            isClickable = false
            addView(
                composeCard,
                FrameLayout.LayoutParams(cardSize.x, cardSize.y),
            )
        }
        rootView = container
        host.addView(
            container,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        isShown = true
        // 位置必须挂载后再应用：margin 要减去 decor 原点，未挂载时拿不到窗口位置。
        applyPosition()
        container.post { applyPosition() }
    }

    /** 隐藏并移除（幂等）。 */
    fun hide() {
        if (!isShown) return
        isShown = false
        val host = rootView?.parent as? ViewGroup
        val container = rootView
        rootView = null
        card = null
        if (host != null && container != null) host.removeView(container)
    }

    /**
     * 取卡片在屏幕坐标中的实际布局矩形（含阴影外扩），未挂载时回落逻辑 [x]/[y]。
     */
    fun cardRectOnScreen(): Rect {
        val shadow = (SHADOW_MARGIN_DP * density()).toInt()
        val cardView = card
        if (cardView != null && cardView.isAttachedToWindow) {
            val location = IntArray(2)
            cardView.getLocationOnScreen(location)
            return Rect(
                location[0] - shadow,
                location[1] - shadow,
                location[0] + cardView.width + shadow,
                location[1] + cardView.height + shadow,
            )
        }
        return Rect(x - shadow, y - shadow, x + cardSize.x + shadow, y + cardSize.y + shadow)
    }

    /** 配置变化：重算安全区并夹取位置。卡片配色随组合读取的键盘主题自动更新。 */
    fun onConfigurationChanged() {
        val before = lastOrientation
        updateScreenInfo()
        if (before != lastOrientation) {
            x = (screenSize.x - cardSize.x) / 2
            y = (screenArea.bottom - DEFAULT_BOTTOM_OFFSET_DP * density()).toInt() - cardSize.y
        }
        clampPosition()
        applyPosition()
    }

    // ------------------------------------------------------------------
    // 拖动（与组合卡片共用 x/y 状态源）
    // ------------------------------------------------------------------

    /** 组合拖柄的位移（px）累加到屏幕坐标并夹取；坐标换算语义与原 View 拖动一致。 */
    private fun onHandleDrag(delta: Offset) {
        x += delta.x.roundToInt()
        y += delta.y.roundToInt()
        clampPosition()
        applyPosition()
    }

    /**
     * 应用位置。
     *
     * [x]/[y] 是屏幕坐标，margin 相对 decorView —— 应用时须减去 decor 原点，
     * 绘制位置才会与 [x]/[y] 一致。
     */
    private fun applyPosition() {
        val container = rootView ?: return
        val cardView = card ?: return
        val origin = IntArray(2)
        container.rootView.getLocationOnScreen(origin)
        val marginX = x - origin[0]
        val marginY = y - origin[1]
        val lp = cardView.layoutParams as? FrameLayout.LayoutParams ?: return
        if (lp.leftMargin == marginX && lp.topMargin == marginY) return
        lp.leftMargin = marginX
        lp.topMargin = marginY
        cardView.layoutParams = lp
        container.invalidate()
    }

    /** 位置夹取到安全区。 */
    private fun clampPosition() {
        val cardW = cardSize.x
        val cardH = cardSize.y
        if (x < screenArea.left) x = screenArea.left
        if (x + cardW > screenArea.right) x = screenArea.right - cardW
        if (y < screenArea.top) y = screenArea.top
        if (y + cardH > screenArea.bottom) y = screenArea.bottom - cardH
    }

    private fun savePosition() {
        val portrait =
            context.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        prefs.edit()
            .putInt(if (portrait) KEY_X_PORT else KEY_X_LAND, x)
            .putInt(if (portrait) KEY_Y_PORT else KEY_Y_LAND, y)
            .apply()
    }

    private fun updateScreenInfo() {
        lastOrientation = context.resources.configuration.orientation
        val metrics = context.resources.displayMetrics
        screenSize.x = metrics.widthPixels
        screenSize.y = metrics.heightPixels
        cardSize.x = (CARD_WIDTH_DP * density()).toInt()
        cardSize.y = (CARD_HEIGHT_DP * density()).toInt()
        screenInset.left = (SCREEN_INSET_SIDE_DP * density()).toInt()
        screenInset.right = screenInset.left
        screenInset.bottom = (SCREEN_INSET_BOTTOM_DP * density()).toInt()
        screenArea.left = screenInset.left
        screenArea.right = screenSize.x - screenInset.right
        screenArea.top = statusBarHeight()
        screenArea.bottom = screenSize.y - navigationBarHeight() - screenInset.bottom
        val portrait = lastOrientation == Configuration.ORIENTATION_PORTRAIT
        x = prefs.getInt(
            if (portrait) KEY_X_PORT else KEY_X_LAND,
            (screenSize.x - cardSize.x) / 2,
        )
        y = prefs.getInt(
            if (portrait) KEY_Y_PORT else KEY_Y_LAND,
            screenArea.bottom - (DEFAULT_BOTTOM_OFFSET_DP * density()).toInt() - cardSize.y,
        )
        clampPosition()
    }

    private fun statusBarHeight(): Int = systemDimen("status_bar_height")

    private fun navigationBarHeight(): Int = systemDimen("navigation_bar_height")

    private fun systemDimen(name: String): Int {
        val id = context.resources.getIdentifier(name, "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else 0
    }

    private fun density(): Float = context.resources.displayMetrics.density

    private companion object {
        const val PREFS_NAME = "fcitx_stylus_toolbox"
        const val KEY_X_PORT = "toolbox_x_port"
        const val KEY_Y_PORT = "toolbox_y_port"
        const val KEY_X_LAND = "toolbox_x_land"
        const val KEY_Y_LAND = "toolbox_y_land"

        /** 卡片尺寸（dp），与 [StylusToolboxCard] 一致。 */
        const val CARD_WIDTH_DP = 194f
        const val CARD_HEIGHT_DP = 116f

        /** 屏幕安全区内缩（dp）。 */
        const val SCREEN_INSET_SIDE_DP = 8f
        const val SCREEN_INSET_BOTTOM_DP = 8f

        /** 默认距底部安全区高度。 */
        const val DEFAULT_BOTTOM_OFFSET_DP = 96f

        /** 阴影外扩（可触摸区域需含阴影）。 */
        const val SHADOW_MARGIN_DP = 8f
    }
}
