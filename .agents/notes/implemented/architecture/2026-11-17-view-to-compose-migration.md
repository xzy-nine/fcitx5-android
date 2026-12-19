# Agent Note: View 到 Compose 的界面迁移

Status: implemented

## Problem

输入法界面原本全部是 View 实现：`InputView` 是 `ConstraintLayout`，工具栏由 `KawaiiBarComponent` 承担，候选栏、预编辑、Picker、状态区、弹窗、剪贴板、文本编辑各自维护一套 View 适配器。上游 fcitx5-android 持续演进这些文件，custom 分支每合并一次上游都要重新解决冲突。

需要在保留上游合并能力的前提下把界面迁到 Compose，并决定哪些 View 必须保留。

## Decision

IME 面板、工具栏、预编辑、窗口内容与全局覆盖层共用一个根 `ComposeView` 与一份根组合。`FcitxInputMethodService.createComposeInputView()` 返回填满 IME 窗口的根 `ComposeView`，其 `Scaffold` 是全部窗口的 `MiuixPopupHost` 与 `LocalAppSnackbarHost` 唯一宿主；`input/panel/ImePanel.kt` 在根组合内按 `input/panel/ImePanelState.kt` 的状态渲染预编辑栏、顶部延伸带、工具栏、当前窗口内容、语音面板、底部留白与导航栏 inset，覆盖层在同一根组合中位于面板之后。

`InputView` 是不继承 View 的唯一组件，持有 `ImePanelState`、主题背景 Drawable、各广播组件与窗口管理器；`release()` 按 detach 清理顺序注销监听、清空手写候选投喂器、释放语音与手写会话并清空 DynamicScope。`InputWindowManager` 是不持有 View 的唯一组件，`InputWindowContent()` 的 `AnimatedContent` 直接消费 `InputWindow.enterAnimation`／`exitAnimation` 返回的 Compose `EnterTransition`／`ExitTransition`，并受 `advanced.disableAnimation` 控制；非 essential 窗口离开组合即释放状态，`PickerWindow` 以 `initialScrollVersion` 保护初始滚动。

面板几何以布局实测为唯一真源：窗口区与工具栏包装层经 `onGloballyPositioned` 把矩形与工具栏顶位置写入 `ImePanelState`；根 `ComposeView` 的 insets 监听把 `Context.getNavBarBottomInset` 写入 `navBarInsetPx`；`onComputeInsets` 读取 `toolbarTopInWindowPx`，首帧未上报时按窗口高度、工具栏、键盘、底部留白与导航栏 inset 推算。顶部圆角由 Compose `clipPath` 按 `composePreedit.heightPx` 动态裁剪，模糊由窗口区 `graphicsLayer.renderEffect` 作用于窗口内容与语音面板；两侧、底部留白与导航栏 inset 的空白条用 `pointerInput` 消费指针事件。窗口内容与语音面板由 `LocalLayoutDirection.Ltr` provider 包裹，顶部区与全局覆盖层沿用根组合的方向。

主题背景经 `utils/DrawableExt.kt` 的 `Drawable.toImageBitmap()` 转成位图并保留 `colorFilter`，IME 面板与主题预览、缩略图使用同一转换；ColorDrawable 在面板背景层直接绘制色块。`InputWindow` 直接声明 `@Composable abstract fun Content()`，`ComposeWindow` 标记接口与每窗口 `createComposeWindowView` 删除；`input/wm/ComposeWindowHost.kt` 只保留供 `StylusToolboxView` 使用的 `applyImeComposition`。View 层只保留根 `ComposeView` 宿主与 `StylusToolboxView`、`StylusInkView`、`InlineSuggestionsUi` 三处白名单组件。

配色分流：Compose 迁移件读 `MiuixTheme.colorScheme`，主键盘键面经 `keyboard/KeyboardVisuals.kt` 读 fcitx `Theme`。两套色源并存是刻意取舍，现状与验收入口见 [界面架构.md](../../../../Docs/界面/界面架构.md)。

IME 界面此前按窗口单元逐批迁移，各批次的接线链路与断线去向见下列记录。

| 批次 | 记录 |
|---|---|
| 横向候选栏 | [候选栏](2026-11-17-candidate-bar-compose.md) |
| 工具栏与预编辑栏 | [工具栏与预编辑栏](2026-11-17-toolbar-preedit-compose.md) |
| 弹窗层与状态区 | [弹窗与状态区](2026-11-17-popup-status-compose.md) |
| 剪贴板与文本编辑 | [剪贴板与文本编辑](2026-11-17-clipboard-editing-compose.md) |
| 主键盘与 Picker | [主键盘与 Picker](2026-11-17-keyboard-picker-compose.md) |
| 数字键盘历史符号 | [历史符号与符号滑块](2026-11-17-number-keyboard-symbols-compose.md) |
| EditorInfo 窗口 | [EditorInfo](2026-11-17-editorinfo-compose.md) |
| 基础设施与收尾批次 | [基础设施与收尾](2026-11-17-ui-foundation-and-batch.md) |

## Alternatives considered

**一次性全量重写界面**。会与上游文件全面冲突，失去逐个单元回归的能力，迁移期间无法定位是哪个窗口引入的问题。

**继续在 View 上加功能**。每个新功能都要改上游高频文件，合并成本线性增长。

**用 `AndroidView` 统一承载 Compose**。省去宿主改造，但整棵键盘树每帧多测一遍布局，IME 场景下代价不可接受。

**保留临时 `AndroidView(InputView)` 或双路径过渡**。过渡宿主会让 `InputView` 的 View 生命周期与 Compose 面板状态并存，需要额外兼容分支与动画描述；最终形态一次收口为单一根组合与单一状态源，不保留中间态与过渡类型。

**继续用 `androidx.transition`／`TransitionManager` 驱动窗口切换**。窗口动画需要为 View 设置目标与过渡映射；`enterAnimation`／`exitAnimation` 直接返回 Compose 转移并由 `AnimatedContent` 消费，窗口管理器不再持有窗口 View。

**保留每个窗口独立的 `ComposeView` 与各自 `Scaffold`**。弹层与 Snackbar 宿主会在每个独立组合重复，弹层无法跨整窗统一渲染；单一根 `Scaffold` 为全部窗口提供弹层与 Snackbar 宿主，窗口只需实现 `InputWindow.Content()`。

**照搬 Xime 的 `FrameLayout` 高度压缩与 `gravity=BOTTOM` 外层容器**。本仓库的浮动候选窗、窗口弹层与键盘调校浮层依赖填满 IME 窗口的根 `ComposeView` 提供的整窗绝对坐标与触摸区域，故保留填满窗口的根 `ComposeView`。导航栏底部 inset 继续由根 View 的 insets 监听调用 `Context.getNavBarBottomInset` 写入状态，不以 Compose `WindowInsets` 重写。

**把 fcitx `Theme` 全量替换为 `MiuixTheme`**。主键盘键面依赖 fcitx 主题的键盘取色，替换会破坏既有主题设置。

## Consequences

- 新增 IME 界面默认用 Compose；只有系统 API 强制、原生绘制或系统事件转派的场合才保留 View。触控笔工具箱卡片走 Compose（`StylusToolboxCardUi.kt`），`StylusToolboxView.kt` 仅留薄 View 壳承担 `hitTest` 与 `dispatchStylusEvent`，内部 `ComposeView` 承载卡片，未使用 `AndroidView`。
- 迁移完成后断线且有调用方缺失的旧 View 文件删除，删除范围与保留项见[移除断线 View 代码](../simplification/2026-12-02-remove-disconnected-view-code.md)。
- 两套色源并存带来色调不匹配风险，验收需切换浅色、深色、自定义主题（含背景图）逐项检查。
- 根 `Scaffold` 是全部窗口弹层与 Snackbar 的唯一宿主；新增窗口实现 `InputWindow.Content()` 并随根组合渲染，不再创建独立 `ComposeView` 或包 `Scaffold`。
- `InputView` 与 `InputWindowManager` 不再继承 View；`BaseInputView`、`ViewOutlineExt`、`HostLayoutRecovery`、`ComposeWindow` 删除，`InputWindow` 直接声明 `@Composable abstract fun Content()`。
- 面板背景顶部圆角由 Compose `clipPath` 按预编辑高度动态裁剪，模糊由窗口区 `graphicsLayer.renderEffect` 作用于窗口内容与语音面板，两者只覆盖面板对应区域；覆盖层不受影响。
- 窗口内容与语音面板由 `LocalLayoutDirection.Ltr` provider 包裹，保持原每窗口 `ComposeView` 强制 LTR 的布局方向；顶部区与全局覆盖层沿用根组合区域方向。

## Verification

`:app:compileDebugKotlin` 与 `:app:testDebugUnitTest` 通过。IME 源码静态审计确认不再出现 `ConstraintLayout`、splitties View DSL、`ViewOutlineExt`、`HostLayoutRecovery`、`BaseInputView`、`onCreateView()`、`ComposeWindow`、`createComposeWindowView`、`androidx.transition`、`TransitionManager`、`windowManager.view`、`voicePanelView`、`panelVisibleListener` 与 `placeholderOnClickListener`。

未进行真机端到端验证。以下行为由代码审查覆盖，仍需专项真机验证：Compose `clipPath` 顶部圆角与 `graphicsLayer.renderEffect` 模糊的视觉一致性、`pointerInput` 消费条与键盘多指触摸、单一根 `Scaffold` 下 miuix 弹层与 Snackbar 宿主、窗口与语音面板的 LTR provider、`PickerWindow` 初始滚动 guard、首帧 `onComputeInsets` 与 `requestInsetsRecompute()` 时序、essential 窗口离开组合后的状态重建。
