# Agent Note: Compose 宿主与 IME owner 链的约束

Status: implemented

## Problem

`ComposeView` 是 final 类，不能作为宿主基类继承；`setContent` 是它的成员函数，不需要 import。把 Compose 宿主写成子类会失败。

在 IME 视图树挂 `ComposeView` 必须补齐 ViewTree owner 链：`setViewTreeLifecycleOwner`、`setViewTreeSavedStateRegistryOwner`、`setViewTreeViewModelStoreOwner`、`setViewTreeNavigationEventDispatcherOwner`。缺任何一个都会让依赖对应 owner 的 Compose API 失效。`SavedStateRegistryOwner` 本身继承 `LifecycleOwner`。`viewModelStore` 是 `ViewModelStoreOwner` 的接口成员，必须写 `override val`，不能再额外声明同名字段。

## Decision

Compose 宿主用工厂函数包装，不继承 `ComposeView`。`input/LifecycleInputMethodService.kt` 实现四条 owner 链并统一挂到 IME 的 `decorView`，后续直接复用，不重复挂载。该服务同时实现 `NavigationEventDispatcherOwner` 并在 `onDestroy` 里 `dispose()`。

设置导航只有 Compose 一套：路由在 `compose/AppRoute.kt`，`NavDisplay` 直接承载全部页面；`SettingsRoute` 只作为既有 Intent extra 与跳转目标的兼容入口，经 `appRouteOf` 映射成 `AppRoute`。新增页面除 IME 外均用 Compose，不用 View。

## Alternatives considered

**用 `AndroidView` 承载整棵键盘树。** 互操作会给整棵键盘树每帧多测一遍布局，因此 IME 宿主由 `FrameLayout` 直接承载 `InputView`，覆盖层用 `ComposeView`，不套 `AndroidView`。

**继承 `ComposeView` 做宿主。** `ComposeView` 是 final 类，无法继承。

**在每个挂载点重复设置 owner 链。** `LifecycleInputMethodService` 已统一挂在 `decorView`，重复挂载多余且易遗漏。

**给 `ViewModelStoreOwner` 额外声明 `viewModelStore` 字段。** `viewModelStore` 已是接口成员，重复声明会冲突；应写 `override val`。

**新增页面继续用 View。** 与 Compose 统一的导航和渲染路径不符。

## Consequences

宿主创建走工厂函数，owner 链一处实现全局复用。IME 内 `ComposeView` 依赖 `LifecycleInputMethodService` 的挂载， `NavigationEventDispatcherOwner` 是根 dispatcher、无输入源，handler 永不触发，返回键行为不变。新增页面统一走 Compose。
