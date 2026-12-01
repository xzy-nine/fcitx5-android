# Agent Note: IME 内弹层必须使用 Overlay 并配 Scaffold 宿主

Status: implemented

## Problem

miuix 的 `WindowDialog` 与 `WindowListPopup` 底层是系统 Dialog，需要 Activity window token。在 IME 浮窗层级使用必崩 `BadTokenException`。

`Overlay*` 组件不依赖系统 Dialog（内部只用 `AnimatedVisibility` + `Box` + `zIndex`），但只是把内容注册进 `LocalRootPopupStates`，真正渲染的 `MiuixPopupHost` 由根 `Scaffold` 的 `popupHost` slot 提供。没有 `Scaffold` 时弹层无处渲染。

`Overlay*` 弹层还强依赖 `NavigationEventDispatcherOwner`：miuix `MiuixPopupHost` 的 `PopupEntry`（`MiuixPopupUtils.kt`，`AnimatedVisibility` 之前）无条件调用 `NavigationBackHandler`，其 `NavigationEventHandler` 里 `checkNotNull(LocalNavigationEventDispatcherOwner.current)` 在拿不到 owner 时抛 `IllegalStateException`。该 local 靠 `ViewTreeHostDefaultKey` 从 `LocalView` 沿视图树向上找，Activity 由 `ComponentActivity` 与 `activity-compose` 提供，IME 场景框架不提供。异常发生在 composition 阶段、无法被业务代码捕获，会崩进程。长按剪贴板条目必崩即此因。

## Decision

IME 内禁用 `WindowDialog` / `WindowListPopup`，改用 `Overlay*` 系列同名组件。使用 `Overlay*` 的窗口必须在 Compose 根包一层 `Scaffold`（z 序最高、覆盖整窗），`Scaffold` 用 `containerColor = Color.Transparent` 保留原底色、`contentWindowInsets = WindowInsets(0)`，IME insets 由 `InputView.onApplyWindowInsets` 处理，不二次顶开。

`LifecycleInputMethodService` 实现 `NavigationEventDispatcherOwner` 并挂到 `decorView`，在 `onDestroy` 里 `dispose()`。

## Alternatives considered

**IME 内继续用 `WindowDialog` / `WindowListPopup`。** 依赖 Activity window token，在 IME 浮窗层级必崩 `BadTokenException`。

**只用 `Overlay*` 不加根 `Scaffold`。** `Overlay*` 只注册状态，没有 `MiuixPopupHost` 渲染，弹层无法显示。

**让业务代码捕获 `NavigationEventDispatcherOwner` 缺失的异常。** 异常发生在 composition 阶段，业务代码捕获不到，进程仍会崩。

## Consequences

弹层改走 Overlay 加根 `Scaffold`，IME 内不再触发 `BadTokenException`。`NavigationEventDispatcherOwner` 由 IME 服务提供，补全 owner 链后长按剪贴板等 Overlay 入口不再崩进程。
