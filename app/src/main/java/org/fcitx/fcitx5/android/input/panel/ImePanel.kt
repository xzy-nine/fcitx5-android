/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.panel

import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.input.ColdStartTrace
import org.fcitx.fcitx5.android.input.IME_TOP_CORNER_RADIUS_DP
import org.fcitx.fcitx5.android.input.ImeTopExtension
import org.fcitx.fcitx5.android.input.InputView
import org.fcitx.fcitx5.android.input.voice.VoicePanelHost
import org.fcitx.fcitx5.android.utils.toImageBitmap
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import kotlin.math.roundToInt

/**
 * IME 面板：预编辑栏、顶部延伸带、工具栏、当前窗口内容、语音面板、底部留白与导航栏 inset
 * 在同一组合内纵向排列；面板底部对齐 IME 窗口底部。
 */
@Composable
fun ImePanel(
    inputView: InputView,
    modifier: Modifier = Modifier,
) {
    val panelState = inputView.panelState
    val density = LocalDensity.current
    val keyboardHeightDp = with(density) { panelState.keyboardHeightPx.toDp() }
    val sidePaddingDp = with(density) { panelState.sidePaddingPx.toDp() }
    val bottomPaddingDp = with(density) { panelState.bottomPaddingPx.toDp() }
    val navBarInsetDp = with(density) { panelState.navBarInsetPx.toDp() }
    val blurEnabled = panelState.keyboardTuneBlur
    val blurEffect = remember {
        android.graphics.RenderEffect.createBlurEffect(
            14f, 14f, android.graphics.Shader.TileMode.CLAMP
        ).asComposeRenderEffect()
    }
    val appearance = org.fcitx.fcitx5.android.input.keyboard.rememberThemeAppearance()
    val background = remember(appearance) { inputView.panelBackgroundDrawable }
    val backgroundImage = remember(background) {
        if (background is ColorDrawable) null else background.toImageBitmap()
    }

    SideEffect { ColdStartTrace.markOnce("init:keyboardView") }

    val keyboardBodyRect = panelState.keyboardBodyRectInWindow
    LaunchedEffect(keyboardBodyRect, panelState.bottomPaddingPx) {
        if (inputView.keyboardTune.isShown()) {
            inputView.keyboardTune.refresh()
        }
    }

    Box(
        modifier = modifier.onGloballyPositioned {
            ColdStartTrace.markOnce("inputViewAttached")
            ColdStartTrace.markOnce("inputViewLaidOut")
            ColdStartTrace.pass("inputViewLayout")
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            BackgroundLayer(
                inputView = inputView,
                background = background,
                image = backgroundImage,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                // 顶部区：预编辑栏 → 顶部延伸带 → 工具栏
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sidePaddingDp)
                ) {
                    MiuixTheme(controller = remember { ThemeController(ColorSchemeMode.System) }) {
                        val preeditVisible by inputView.composePreedit.preeditVisible.collectAsState()
                        val candidateReceived by inputView.composeKawaiiBar.candidateReceived.collectAsState()
                        AnimatedVisibility(
                            visible = preeditVisible && candidateReceived,
                            enter = expandVertically(
                                expandFrom = Alignment.Top,
                                animationSpec = tween(200),
                            ) + fadeIn(animationSpec = tween(200)),
                            exit = shrinkVertically(
                                shrinkTowards = Alignment.Top,
                                animationSpec = tween(150),
                            ) + fadeOut(animationSpec = tween(150)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { inputView.composePreedit.setHeightPx(it.height) },
                        ) {
                            inputView.composePreedit.PreeditContent(gate = true)
                        }
                        Box(Modifier.fillMaxWidth().height(ImeTopExtension))
                        val toolbarHeightVersion by
                            inputView.composeKawaiiBar.toolbarHeightVersion.collectAsState()
                        key(toolbarHeightVersion) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coordinates ->
                                        val y = coordinates.positionInWindow().y.roundToInt()
                                        if (y != panelState.toolbarTopInWindowPx) {
                                            panelState.toolbarTopInWindowPx = y
                                            inputView.service.requestInsetsRecompute()
                                        }
                                    }
                            ) {
                                inputView.composeKawaiiBar.ToolbarContent()
                            }
                        }
                    }
                }
                // 窗口区：两侧触摸消费条，中间为当前窗口与语音面板
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyboardHeightDp)
                ) {
                    SideTouchEater(sidePaddingDp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .onGloballyPositioned { coordinates ->
                                val bounds = coordinates.boundsInWindow()
                                val rect = Rect(
                                    bounds.left.roundToInt(),
                                    bounds.top.roundToInt(),
                                    bounds.right.roundToInt(),
                                    bounds.bottom.roundToInt(),
                                )
                                if (rect != panelState.keyboardBodyRectInWindow) {
                                    panelState.keyboardBodyRectInWindow = rect
                                }
                            }
                            .graphicsLayer {
                                renderEffect = if (blurEnabled) blurEffect else null
                            }
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            inputView.windowManager.InputWindowContent(Modifier.fillMaxSize())
                            val voiceVisible by inputView.voiceInput.panelVisible.collectAsState()
                            if (voiceVisible) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .consumeAllPointers()
                                ) {
                                    VoicePanelHost(
                                        inputView.voiceInput,
                                        inputView.commonKeyActionListener.listener,
                                    )
                                }
                            }
                        }
                    }
                    SideTouchEater(sidePaddingDp)
                }
                // 底部留白：两侧消费触摸，中间消费触摸
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bottomPaddingDp)
                ) {
                    SideTouchEater(sidePaddingDp)
                    BottomTouchEater(Modifier.weight(1f).fillMaxHeight())
                    SideTouchEater(sidePaddingDp)
                }
                // 导航栏 inset：两侧消费触摸，中间留空
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(navBarInsetDp)
                ) {
                    SideTouchEater(sidePaddingDp)
                    Spacer(Modifier.weight(1f).fillMaxHeight())
                    SideTouchEater(sidePaddingDp)
                }
            }
        }
    }
}

@Composable
private fun BackgroundLayer(
    inputView: InputView,
    background: Drawable,
    image: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val preeditHeightPx by inputView.composePreedit.heightPx.collectAsState()
    val color = (background as? ColorDrawable)?.color
    val density = LocalDensity.current
    Box(
        modifier = modifier.drawWithContent {
            val top = preeditHeightPx.coerceAtMost(size.height.toInt()).toFloat()
            val radius = with(density) { IME_TOP_CORNER_RADIUS_DP.dp.toPx() }
            val path = Path().apply {
                moveTo(0f, top + radius)
                quadraticBezierTo(0f, top, radius, top)
                lineTo(size.width - radius, top)
                quadraticBezierTo(size.width, top, size.width, top + radius)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            val content = { drawContent() }
            clipPath(path) {
                if (color != null) {
                    drawRect(Color(color))
                } else {
                    content()
                }
            }
        }
    ) {
        if (color == null && image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SideTouchEater(width: Dp) {
    Box(Modifier.width(width).consumeAllPointers())
}

@Composable
private fun BottomTouchEater(modifier: Modifier) {
    Box(modifier.consumeAllPointers())
}

private fun Modifier.consumeAllPointers(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent().changes.forEach { it.consume() }
        }
    }
}
