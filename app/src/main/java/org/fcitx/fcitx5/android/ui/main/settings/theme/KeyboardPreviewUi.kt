/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2024 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.settings.theme

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.data.theme.ThemePrefs.NavbarBackground
import org.fcitx.fcitx5.android.input.bar.ToolbarHeight
import org.fcitx.fcitx5.android.input.keyboard.TextKeyboard
import org.fcitx.fcitx5.android.utils.navbarFrameHeight
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.dsl.constraintlayout.below
import splitties.views.dsl.constraintlayout.centerHorizontally
import splitties.views.dsl.constraintlayout.centerInParent
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.horizontalMargin
import splitties.views.dsl.core.imageView
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.view
import splitties.views.imageDrawable

class KeyboardPreviewUi(override val ctx: Context, val theme: Theme) : Ui {

    var intrinsicWidth: Int = -1
        private set

    var intrinsicHeight: Int = -1
        private set

    private val keyboardPrefs = AppPrefs.getInstance().keyboard
    private val keyboardHeightPercent by keyboardPrefs.keyboardHeightPercent
    private val keyboardHeightPercentLandscape by keyboardPrefs.keyboardHeightPercentLandscape
    private val toolbarHeight by keyboardPrefs.toolbarHeight
    private val toolbarHeightLandscape by keyboardPrefs.toolbarHeightLandscape
    private val keyboardSidePadding by keyboardPrefs.keyboardSidePadding
    private val keyboardSidePaddingLandscape by keyboardPrefs.keyboardSidePaddingLandscape
    private val keyboardBottomPadding by keyboardPrefs.keyboardBottomPadding
    private val keyboardBottomPaddingLandscape by keyboardPrefs.keyboardBottomPaddingLandscape
    private val splitKeyboardPref = keyboardPrefs.splitKeyboard
    private val splitThresholdPref = keyboardPrefs.splitKeyboardThreshold

    private val keyboardSidePaddingPx: Int
        get() {
            val value = when (ctx.resources.configuration.orientation) {
                Configuration.ORIENTATION_LANDSCAPE -> keyboardSidePaddingLandscape
                else -> keyboardSidePadding
            }
            return ctx.dp(value)
        }

    private val keyboardBottomPaddingPx: Int
        get() {
            val value = when (ctx.resources.configuration.orientation) {
                Configuration.ORIENTATION_LANDSCAPE -> keyboardBottomPaddingLandscape
                else -> keyboardBottomPadding
            }
            return ctx.dp(value)
        }

    private val navbarBackground = ThemeManager.prefs.navbarBackground
    private val keyBorderPref = ThemeManager.prefs.keyBorder
    private val keyBorder by keyBorderPref
    private val keyBorderStroke = ThemeManager.prefs.keyBorderStroke
    private val keyRippleEffect = ThemeManager.prefs.keyRippleEffect
    private val keyHorizontalMargin = ThemeManager.prefs.keyHorizontalMargin
    private val keyHorizontalMarginLandscape = ThemeManager.prefs.keyHorizontalMarginLandscape
    private val keyVerticalMargin = ThemeManager.prefs.keyVerticalMargin
    private val keyVerticalMarginLandscape = ThemeManager.prefs.keyVerticalMarginLandscape
    private val keyRadius = ThemeManager.prefs.keyRadius

    private val navbarBkgChangeListener = ManagedPreference.OnChangeListener<Any> { _, _ ->
        recalculateSize()
    }
    private val splitPrefListener = ManagedPreference.OnChangeListener<Boolean> { _, _ ->
        refreshSplitLayout()
    }
    private val splitThresholdListener = ManagedPreference.OnChangeListener<Float> { _, _ ->
        refreshSplitLayout()
    }

    private val themeAppearanceChangeListener = ManagedPreference.OnChangeListener<Any> { _, _ ->
        setTheme(theme)
    }

    private val bkg = imageView {
        scaleType = ImageView.ScaleType.CENTER_CROP
    }

    /** 顶栏高度（像素）：与 IME 一致，按「占键盘高度的百分比」由键盘高度换算。 */
    private val barHeightPx: Int
        get() {
            val percent = when (ctx.resources.configuration.orientation) {
                Configuration.ORIENTATION_LANDSCAPE -> toolbarHeightLandscape
                else -> toolbarHeight
            }
            return ToolbarHeight.heightPx(keyboardHeight, percent)
        }

    private val fakeKawaiiBar = view(::View)

    private var keyboardWidth = -1
    private var keyboardHeight = -1
    private lateinit var fakeKeyboardWindow: TextKeyboard

    private val fakeInputView = constraintLayout {
        add(bkg, lParams {
            centerInParent()
        })
        add(fakeKawaiiBar, lParams(height = barHeightPx) {
            centerHorizontally()
        })
    }

    override val root = object : FrameLayout(ctx) {
        init {
            add(fakeInputView, lParams())
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            recalculateSize()
            onSizeMeasured?.invoke(intrinsicWidth, intrinsicHeight)
            navbarBackground.registerOnChangeListener(navbarBkgChangeListener)
            splitKeyboardPref.registerOnChangeListener(splitPrefListener)
            splitThresholdPref.registerOnChangeListener(splitThresholdListener)
            keyBorderPref.registerOnChangeListener(themeAppearanceChangeListener)
            keyBorderStroke.registerOnChangeListener(themeAppearanceChangeListener)
            keyRippleEffect.registerOnChangeListener(themeAppearanceChangeListener)
            keyHorizontalMargin.registerOnChangeListener(themeAppearanceChangeListener)
            keyHorizontalMarginLandscape.registerOnChangeListener(themeAppearanceChangeListener)
            keyVerticalMargin.registerOnChangeListener(themeAppearanceChangeListener)
            keyVerticalMarginLandscape.registerOnChangeListener(themeAppearanceChangeListener)
            keyRadius.registerOnChangeListener(themeAppearanceChangeListener)
        }

        override fun onConfigurationChanged(newConfig: Configuration?) {
            recalculateSize()
        }

        override fun onDetachedFromWindow() {
            navbarBackground.unregisterOnChangeListener(navbarBkgChangeListener)
            splitKeyboardPref.unregisterOnChangeListener(splitPrefListener)
            splitThresholdPref.unregisterOnChangeListener(splitThresholdListener)
            keyBorderPref.unregisterOnChangeListener(themeAppearanceChangeListener)
            keyBorderStroke.unregisterOnChangeListener(themeAppearanceChangeListener)
            keyRippleEffect.unregisterOnChangeListener(themeAppearanceChangeListener)
            keyHorizontalMargin.unregisterOnChangeListener(themeAppearanceChangeListener)
            keyHorizontalMarginLandscape.unregisterOnChangeListener(themeAppearanceChangeListener)
            keyVerticalMargin.unregisterOnChangeListener(themeAppearanceChangeListener)
            keyVerticalMarginLandscape.unregisterOnChangeListener(themeAppearanceChangeListener)
            keyRadius.unregisterOnChangeListener(themeAppearanceChangeListener)
            super.onDetachedFromWindow()
        }
    }

    var onSizeMeasured: ((Int, Int) -> Unit)? = null

    /**
     * 预览容器的实测宽度；未提供时取整个屏幕宽度。
     *
     * 分栏布局里预览只占一栏，用屏幕宽度换算出的键盘高度会偏大，预览被横向压扁并纵向裁掉。
     */
    var containerWidthPx: Int? = null

    private fun keyboardWindowAspectRatio(): Pair<Int, Int> {
        val resources = ctx.resources
        val displayMetrics = resources.displayMetrics
        val w = containerWidthPx ?: displayMetrics.widthPixels
        val h = displayMetrics.heightPixels
        val hPercent = when (resources.configuration.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> keyboardHeightPercentLandscape
            else -> keyboardHeightPercent
        }
        return w to (h * hPercent / 100)
    }

    init {
        val (w, h) = keyboardWindowAspectRatio()
        keyboardWidth = w
        keyboardHeight = h
        // 顶栏高度由键盘高度换算，属性初始化阶段键盘高度尚未算出，这里补一次
        fakeKawaiiBar.updateLayoutParams<ConstraintLayout.LayoutParams> {
            height = barHeightPx
        }
        setTheme(theme)
    }

    fun recalculateSize() {
        val (w, h) = keyboardWindowAspectRatio()
        keyboardWidth = w
        keyboardHeight = h
        fakeKeyboardWindow.updateLayoutParams<ConstraintLayout.LayoutParams> {
            height = keyboardHeight
            horizontalMargin = keyboardSidePaddingPx
        }
        fakeKawaiiBar.updateLayoutParams<ConstraintLayout.LayoutParams> {
            height = barHeightPx
        }
        intrinsicWidth = keyboardWidth
        // KawaiiBar height + WindowManager view height
        intrinsicHeight = barHeightPx + keyboardHeight
        // extra bottom padding
        intrinsicHeight += keyboardBottomPaddingPx
        // windowInsets navbar padding
        if (navbarBackground.getValue() == NavbarBackground.Full) {
            ViewCompat.getRootWindowInsets(root)?.also {
                // IME window has different navbar height when system navigation in "gesture navigation" mode
                // thus the inset from Activity root window is unreliable
                if (it.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom > 0 ||
                    // in case navigation hint was hidden ...
                    it.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures()).bottom > 0
                ) {
                    intrinsicHeight += ctx.navbarFrameHeight()
                }
            }
        }
        fakeInputView.updateLayoutParams<FrameLayout.LayoutParams> {
            width = intrinsicWidth
            height = intrinsicHeight
        }
    }

    fun setBackground(drawable: Drawable) {
        bkg.imageDrawable = drawable
    }

    fun setTheme(theme: Theme, background: Drawable? = null) {
        setBackground(background ?: theme.backgroundDrawable(keyBorder))
        if (this::fakeKeyboardWindow.isInitialized) {
            fakeKeyboardWindow.onDetach()
            fakeInputView.removeView(fakeKeyboardWindow)
        }
        fakeKawaiiBar.backgroundColor = if (keyBorder) Color.TRANSPARENT else theme.barColor
        fakeKeyboardWindow = TextKeyboard(ctx, theme).also {
            it.onAttach()
        }
        fakeInputView.apply {
            add(fakeKeyboardWindow, lParams(matchConstraints, keyboardHeight) {
                below(fakeKawaiiBar)
                centerHorizontally(keyboardSidePaddingPx)
            })
        }
        refreshSplitLayout()
    }

    private fun refreshSplitLayout() {
        if (this::fakeKeyboardWindow.isInitialized) {
            fakeKeyboardWindow.post {
                fakeKeyboardWindow.refreshLayoutForPrefs()
                fakeKeyboardWindow.requestLayout()
            }
        }
    }
}
