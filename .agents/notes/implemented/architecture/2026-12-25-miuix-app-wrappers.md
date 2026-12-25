# Agent Note: Miuix 统一封装与组件升级

Status: implemented

## Problem

设置页与 IME 各自直接调用 Miuix 的 Window 与 Overlay 组件，弹层宿主分散在不完整的根组合上，Window 系列与 Overlay 系列并存。基础控件（Text、IconButton、Card、偏好行）在各页面重复传参，玻璃顶栏与纯色顶栏在页面内手写两套实现，刷新、提示、角标与取色的能力散落在单个页面。不同形态的同一种控件若各建一套独立封装，调用方还要在多个封装名之间选择。

## Decision

**统一封装。** 设置页与 IME 共用 `ui/app` 的 `App*` 组件作为 Miuix 唯一入口；调用方不直接引用 `Window*`、`Overlay*`、`Glass*` 或 `glassPanel`。`input/ui/AppPopups.kt` 委托共享实现，不再是第二套弹层封装。`AppDialog`、`AppBottomSheet`、`AppListPopup`、`AppDropdownPreference` 等弹层进入根 `Scaffold` 的 `popupHost`；设置根组合 `FcitxComposeApp` 用 `AppRootScaffold` 承载 `AppSnackbarHost` 与 `AppErrorDialogHost`，`LocalAppSnackbarHost` 是设置与 IME 共享的 Snackbar 状态键，`AppErrorDialogState` 承载导入等全局错误弹层。

**同一组件的形态由参数切换。** 毛玻璃是 `AppCard`、`AppSurface`、`AppTabRow`、`AppIconButton`、`AppTopAppBar`、`AppDialog`、`AppBottomSheet`、`AppDropdownPreference` 的 `glass = true` 形态，分别委托 `GlassCard`、`Modifier.glassPanel`、`GlassTabRow`、`GlassIconButton`、`GlassTopAppBar`、`GlassDialog`、`GlassBottomSheet`、`GlassDropdownPreference`；默认形态仍委托原 Miuix 组件。

**玻璃默认关闭。** 各 `App*` 的 `glass` 默认 `false`，当前设置页与 IME 均不启用玻璃形态，也不提供开启它的 UI 控制；`backdrop` 由调用方按需传入，`null` 时回退不透明底色。`PageScaffold` 的顶栏为纯色 surface。

**刷新。** `PageScaffold` 的 `isRefreshing`/`onRefresh` 将列表内容包进 `AppPullToRefresh`，顶栏刷新按钮经 `AppRefreshState.refresh()` 与下拉共用同一入口与防重入；无 `PageScaffold` 的 IME 剪贴板列表在内容区直接包 `AppPullToRefresh`，由顶栏按钮触发同一重载。

**数值分流。** RawConfig 有界节点（`min != null && max != null && max > min`）显示当前值，点击在 `AppDialog` 内用 `AppNumberPicker` 滚轮选择，确认后写入；有界非节点（`ManagedPreferenceUi` 的整数、滑块、双滑块与浮点、语音调试参数）用 `AppSliderPreference`，步长与显示格式由 `NumericFormat.kt` 给出；范围超出 `MAX_SLIDER_STEPS`（10000）个刻度、步长非正或无界时回退 `EditValueDialog` 文本输入。`sliderStepsOrNull` 用 `Long` 计算刻度数，`AppSliderPreference` 入口把 `steps` 钳制到 `0..SLIDER_STEPS_LIMIT`，避免 Miuix `Slider` 的刻度数组长度溢出。旧 `NumberSliderInput` 与 `ExpandableNumberPreference` 删除。

**主题取色。** `CustomThemeActivity` 是 Compose 宿主，`CustomThemeEditor.kt` 的 `CustomThemeEditorContent` 负责预览、深色键、亮度、删除确认与 21 个 `ThemeColors` 字段的编辑；`ThemeColors.editableFields` 与 `withColor` 是字段到 ARGB 的单一映射，编辑用 `AppColorPalette` 与 `AppColorPicker`，保存经 `ThemeManager.saveTheme` 落盘。

## Alternatives considered

**继续保留 `AppGlass*` 独立组件。** 调用方要在 `AppTopAppBar` 与 `AppGlassTopAppBar` 等同位组件之间选择，默认形态与玻璃形态的默认参数、文档与升级路径各自维护；统一为同一入口的 `glass` 形态后，调用点只需切换参数，Miuix 升级只落在一处。

**只保留玻璃形态。** 纯色顶栏与不透明弹层仍是 IME 紧凑界面、无背景页面的需要；`glass` 参数保留两条实现路径，由调用方按页面是否记录背景选择。

**刷新按钮与下拉各走独立回调。** 两处入口各自刷新会出现状态不同步与重复并发；统一为同一刷新函数，按钮与下拉共享加载状态与防重入。

**主题编辑保留 View 版 Activity 另加颜色页。** 21 个颜色行、弹层取色与保存态用 Compose 一次性表达，避免再维护一套 View 布局与另一份颜色字段表。

## Consequences

Miuix 组件只在 `ui/app` 内出现，页面与 IME 代码只依赖 `App*`。玻璃形态默认关闭，启用时调用方需自行提供 `backdrop`；其运行时观感依赖 `miuix-glass` 的 `RuntimeShader`（minSdk 33），未在设备上做仪器验证。所有整数、浮点滑块都经 `sliderStepsOrNull` 判定可表达刻度，超限回退文本输入；`clipboard_limit`、`clipboard_item_timeout` 等上限为 `Int.MAX_VALUE` 的偏好因此走文本编辑。`CustomThemeActivity` 重写后仅编译与单元测试通过，裁剪、保存、删除的 Activity 结果回调未做运行时冒烟。

## 必需验证

`:app:compileDebugKotlin` 与 `:app:testDebugUnitTest`（含 `ThemeColorsEditTest`）通过；静态审计 `Window*`、`ui/main` 直连 `window/overlay`、Compose 页 `context.toast` 与旧数值控件残留均为 0。`pnpm run test:docs` 通过。
