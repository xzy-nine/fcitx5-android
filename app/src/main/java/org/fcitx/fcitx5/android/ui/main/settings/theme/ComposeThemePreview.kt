/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.settings.theme

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import org.fcitx.fcitx5.android.data.InputFeedbacks
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.bar.ComposeToolbar
import org.fcitx.fcitx5.android.input.bar.IdleSubState
import org.fcitx.fcitx5.android.input.bar.KawaiiBarStateMachine
import org.fcitx.fcitx5.android.input.bar.ToolbarCallbacks
import org.fcitx.fcitx5.android.input.bar.ToolbarDragState
import org.fcitx.fcitx5.android.input.bar.ToolbarHeight
import org.fcitx.fcitx5.android.input.bar.ToolbarLayout
import org.fcitx.fcitx5.android.input.bar.toolbarVisualsFor
import org.fcitx.fcitx5.android.input.keyboard.ComposeTextKeyboardContent
import org.fcitx.fcitx5.android.input.keyboard.TextKeyboardLayout
import org.fcitx.fcitx5.android.input.keyboard.buildKeyboardVisualsFromPrefs
import org.fcitx.fcitx5.android.input.keyboard.gapRatioFromBlankPercent
import org.fcitx.fcitx5.android.input.keyboard.isSplitAllowedByRatio
import org.fcitx.fcitx5.android.input.keyboard.preferenceState

/** 把主题背景 Drawable 转为 Compose 可绘制的位图。 */
internal fun Drawable.toPreviewImageBitmap(): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null) return bitmap.asImageBitmap()
    val width = intrinsicWidth.coerceAtLeast(1)
    val height = intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    bounds = Rect(0, 0, width, height)
    draw(canvas)
    return bitmap.asImageBitmap()
}

/**
 * 设置页主题预览：按主题渲染 IME 的工具栏与文本键盘。
 *
 * 工具栏复用 [ComposeToolbar]，键盘复用 [ComposeTextKeyboardContent]；两者在 [Column] 中
 * 上下分区，工具栏高度占自身与键盘合计高度的比例与 IME 一致。按钮与按键保留按下反馈与触感、
 * 音效，但不接功能动作与弹层。分体开关、缝隙比例与键盘视觉参数都来自键盘偏好，随屏幕方向
 * 选择对应偏好；空格文案、回车动作图标、标点映射等运行时状态不在静态预览中呈现。
 * [background] 用于自定义主题编辑页实时展示裁剪后的背景。
 */
@Composable
fun ThemePreviewContent(
    theme: Theme,
    background: Drawable? = null,
    modifier: Modifier = Modifier,
) {
    val landscape =
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current
    val prefs = remember { ThemeManager.prefs }
    val keyboardPrefs = remember { AppPrefs.getInstance().keyboard }
    val visuals = remember(
        theme,
        landscape,
        prefs.keyBorder.getValue(),
        prefs.keyBorderStroke.getValue(),
        prefs.keyRippleEffect.getValue(),
        prefs.keyRadius.getValue(),
        prefs.keyHorizontalMargin.getValue(),
        prefs.keyHorizontalMarginLandscape.getValue(),
        prefs.keyVerticalMargin.getValue(),
        prefs.keyVerticalMarginLandscape.getValue(),
    ) {
        buildKeyboardVisualsFromPrefs(theme, landscape)
    }
    val splitRequested = keyboardPrefs.splitKeyboard.preferenceState()
    val splitThreshold = keyboardPrefs.splitKeyboardThreshold.preferenceState()
    val blankRatio = (
        if (landscape) keyboardPrefs.splitKeyboardBlankRatioLandscape
        else keyboardPrefs.splitKeyboardBlankRatio
    ).preferenceState()
    val gapRatio = gapRatioFromBlankPercent(blankRatio)
    val toolbarHeightPercent = (
        if (landscape) keyboardPrefs.toolbarHeightLandscape
        else keyboardPrefs.toolbarHeight
    ).preferenceState()
    val toolbarVisuals = remember(theme) { toolbarVisualsFor(theme) }
    val toolbarCallbacks = remember { ToolbarCallbacks() }
    val toolbarDrag = remember { ToolbarDragState() }
    val drawable = remember(theme, background, visuals.bordered) {
        background ?: theme.backgroundDrawable(visuals.bordered)
    }
    val image = remember(drawable) { drawable.toPreviewImageBitmap() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        InputFeedbacks.syncSystemPrefs()
    }
    BoxWithConstraints(modifier) {
        val clampedToolbarPercent = ToolbarHeight.clampPercent(toolbarHeightPercent)
        val toolbarHeight = maxHeight * (clampedToolbarPercent / (100f + clampedToolbarPercent))
        val keyboardHeight = maxHeight - toolbarHeight
        val widthPx = with(density) { maxWidth.roundToPx() }
        val keyboardHeightPx = with(density) { keyboardHeight.roundToPx() }
        val split = splitRequested && isSplitAllowedByRatio(
            widthPx, keyboardHeightPx, splitThreshold
        )
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Column(Modifier.fillMaxSize()) {
            ComposeToolbar(
                barState = KawaiiBarStateMachine.State.Idle,
                idleSubState = IdleSubState.Toolbar,
                titleData = null,
                callbacks = toolbarCallbacks,
                visuals = toolbarVisuals,
                splitKeyboardEnabled = split,
                menuRotation = 270f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(toolbarHeight),
                toolbarHeight = toolbarHeight,
                dockedButtons = ToolbarLayout.DEFAULT.docked,
                poolButtons = ToolbarLayout.DEFAULT.pool,
                drag = toolbarDrag,
            )
            ComposeTextKeyboardContent(
                rows = TextKeyboardLayout,
                keyActionListener = null,
                popupActionListener = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                split = split,
                gapRatio = gapRatio,
                visuals = visuals,
            )
        }
    }
}
