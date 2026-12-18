/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.daemon.FcitxDaemon
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceProvider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 公共页面骨架：顶栏 + LazyColumn 内容，统一各设置页的外观与滚动联动。
 *
 * 参考 KernelSU 的 MIUIX 视觉实现：当设备支持 RenderEffect（API 33+）时启用
 * 毛玻璃顶栏（透明模糊顶栏叠加在页面表面之上），否则回退为纯色 surface 顶栏。
 *
 * @param title 页面标题
 * @param onBack 返回按钮回调，null 则不显示返回按钮
 * @param actions 顶栏右侧操作按钮
 * @param bottomBar 底部栏
 * @param floatingActionButton 悬浮操作按钮
 * @param contentBottomPadding 内容区额外的底部留白（有 FAB 时避免最后一项被遮挡）
 * @param listState 列表状态，调用方需要滚动/定位时传入
 * @param content LazyColumn 内容构建器
 */
@Composable
fun PageScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                TopAppBar(
                    color = barColor,
                    title = title,
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Back), contentDescription = null)
                            }
                        }
                    },
                    actions = { actions() },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        containerColor = MiuixTheme.colorScheme.surface,
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .let { m -> if (blurActive) m.layerBackdrop(backdrop) else m },
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding() + contentBottomPadding,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                overscrollEffect = null,
                content = content,
            )
        }
    }
}

/**
 * 捕获页面内容作为毛玻璃背景。minSdk 已提升至 33，因此恒返回非空 backdrop。
 */
@Composable
private fun rememberBlurBackdrop(): LayerBackdrop {
    val surfaceColor = MiuixTheme.colorScheme.surface
    return rememberLayerBackdrop(backgroundColor = surfaceColor)
}

/**
 * 毛玻璃顶栏包装器：用 [backdrop] 对顶栏区域做模糊 + surface 调色。
 * 当未启用模糊时仅透传内容，不产生毛玻璃效果。
 */
@Composable
private fun BlurredBar(
    backdrop: LayerBackdrop?,
    blurActive: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = if (blurActive && backdrop != null) {
            Modifier.textureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                blurRadius = 25f,
                colors = BlurColors(
                    blendColors = listOf(
                        BlendColorEntry(color = MiuixTheme.colorScheme.surface.copy(alpha = 0.87f)),
                    ),
                ),
            )
        } else {
            Modifier
        },
    ) {
        content()
    }
}

/**
 * 页面级运行时作用域：context 与 scope 随页面组合生命周期存在。
 * 支持解构：`val (context, scope) = rememberPageScope()`。
 */
@Stable
class PageScope internal constructor(
    val context: Context,
    val scope: CoroutineScope,
) {
    operator fun component1(): Context = context
    operator fun component2(): CoroutineScope = scope
}

/** 记住当前页面的 [PageScope]。 */
@Composable
fun rememberPageScope(): PageScope {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(context, scope) { PageScope(context, scope) }
}

/**
 * 连接 fcitx 并在页面离开组合时断开。
 * [onDispose] 在 disconnect 之前执行，用于保存等清理。
 */
@Composable
fun rememberFcitxConnection(
    name: String,
    onDispose: (FcitxConnection) -> Unit = {},
): FcitxConnection {
    val connection = remember { FcitxDaemon.connect(name) }
    DisposableEffect(connection) {
        onDispose {
            onDispose(connection)
            FcitxDaemon.disconnect(name)
        }
    }
    return connection
}

/**
 * 监听一个或多个 [ManagedPreferenceProvider] 的变更，返回自增版本号，
 * 用于在 `remember(version)` 中重新读取非 Compose State 的偏好。
 */
@Composable
fun rememberPreferenceVersion(vararg providers: ManagedPreferenceProvider): Int {
    var version by remember { mutableIntStateOf(0) }
    DisposableEffect(*providers) {
        val listener = ManagedPreferenceProvider.OnChangeListener { version += 1 }
        providers.forEach { it.registerOnChangeListener(listener) }
        onDispose { providers.forEach { it.unregisterOnChangeListener(listener) } }
    }
    return version
}

/**
 * 包装返回 `Uri?` 的 ActivityResultContract：结果非空时回调 [onResult]，
 * 统一省略各页 `if (uri == null) return@rememberLauncherForActivityResult` 样板。
 */
@Composable
fun rememberUriLauncher(
    contract: ActivityResultContract<String, Uri?>,
    onResult: (Uri) -> Unit,
): ManagedActivityResultLauncher<String, Uri?> =
    rememberLauncherForActivityResult(contract) { uri ->
        if (uri != null) onResult(uri)
    }
