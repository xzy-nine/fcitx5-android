/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.settings.theme

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import org.fcitx.fcitx5.android.data.theme.Theme

/**
 * 自定义主题编辑页的预览宿主：承载 [ThemePreviewContent]，不实例化输入键盘 View。
 *
 * 预览尺寸沿用键盘窗口的宽高比，供裁剪入口取用。
 */
class KeyboardPreviewUi(context: Context, theme: Theme) : FrameLayout(context) {

    private var currentTheme by mutableStateOf(theme)
    private var currentBackground by mutableStateOf<Drawable?>(null)

    var intrinsicWidth: Int = -1
        private set

    var intrinsicHeight: Int = -1
        private set

    val root: View get() = this

    var onSizeMeasured: ((Int, Int) -> Unit)? = null

    private val composeView = ComposeView(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        setContent {
            ThemePreviewContent(
                theme = currentTheme,
                background = currentBackground,
            )
        }
    }

    init {
        addView(composeView)
        recalculateSize()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        onSizeMeasured?.invoke(intrinsicWidth, intrinsicHeight)
    }

    fun recalculateSize() {
        val width = context.resources.displayMetrics.widthPixels
        val height = (width * 0.55f).toInt()
        intrinsicWidth = width
        intrinsicHeight = height
        composeView.layoutParams = LayoutParams(width, height)
    }

    fun setPreviewBackground(drawable: Drawable) {
        currentBackground = drawable
    }

    fun setTheme(theme: Theme, background: Drawable? = null) {
        currentTheme = theme
        currentBackground = background
    }
}
