# Agent Note: 主题外观统一实时快照

Status: implemented

## Problem

主题与主题外观偏好（边框、描边、ripple、圆角、边距、标点位置、导航栏背景、文本/剪贴板圆角）分属 `Theme` 与 `ThemePrefs` 两份数据源。主题页预览与键面视觉只在换主题对象或屏幕方向变化时重建，主题外观偏好不经由任何可观察状态暴露；`rememberKeyboardVisuals()` 与预览的 `remember(...)` 都是快照读取，修改圆角、边距等配置后预览与 IME 键面仍显示旧值。`InputView` 的 `keyBorder` 与背景 Drawable、`PopupComponent` 的圆角/边距、`PickerWindow` 的键边框、`ComposeKey` 的标点位置、`NavigationBarManager` 的键边框与导航栏背景各自在构造期读取一次，刷新点分散。

## Decision

`ThemeManager.appearance`（`ThemeManager.ThemeAppearance`）是主题与主题外观偏好的统一只读快照，字段包括 `theme`、`keyBorder`、`keyBorderStroke`、`keyRippleEffect`、`keyRadius`、横纵边距（含横屏变体）、`punctuationPosition`、`navbarBackground`、`textEditingButtonRadius`、`clipboardEntryRadius` 与递增的 `revision`。`refreshAppearance()` 在 `fireChange()`、`init()`、`onSystemPlatteChange()` 与 `setNormalModeTheme()` 时重读偏好并写入该 Compose 状态。`onThemePrefsChange` 监听 `ThemeManager.prefs`：日夜模式偏好变化先重算 `activeTheme`；其余偏好直接走 `fireChange()`。

Compose 侧唯一观察入口是 `input/keyboard/KeyboardVisuals.kt` 的 `rememberThemeAppearance()`。`rememberKeyboardVisuals()` 由快照经 `ThemeAppearance.toKeyboardVisuals(landscape)` 生成键面视觉；`rememberActiveTheme()` 返回快照主题；`ComposeThemePreview` 用 `rememberThemeAppearance()` 叠加本地主题覆盖后换算；`ImePanel` 背景随快照重建，`PopupComponent` 的 `PopupVisuals` 与边距按快照计算，`PickerWindow` 的 `bordered`、`ComposeKey` 的 `punctuationPosition`、`NavigationBarManager` 的导航栏配置与键边框、`InputView.panelBackgroundDrawable` 均从当前快照读取。

## Alternatives considered

**只在 `rememberKeyboardVisuals()` 内监听各个 `ManagedPreference`。** 预览仍需手动重复注册同样的偏好，弹层、导航栏、面板背景各自保留构造期快照，主题与外观分成两路更新，无法统一在同一快照上判断一致性。

**让每个使用方直接监听 `ThemeManager.prefs` 的 `OnChangeListener`。** 监听只在 `ComposeManagedPrefsScreen` 写值后调用 `fireChange` 时触发，直接写入 `SharedPreferences` 或 `saveTheme` 的事件没有统一入口；多处分散监听也重复实现快照组装。

## Consequences

主题与外观配置在任一处写入后，主题页预览、自定义主题编辑预览、IME 键面、弹层、Picker 与导航栏都通过同一 `appearance` 状态更新；主题页配置区的滑块、开关与下拉面板变化实时反映到预览。`ThemeManager` 作为 `object` 持有 Compose `mutableStateOf`，读取 `appearance` 的 Compose 组合在值变化时重组；非 Compose 调用方直接读 `ThemeManager.appearance` 或 `activeTheme`，无生命周期订阅。自定义主题编辑页保留本地 `editorTheme` 覆盖，未保存的草稿不影响 IME 与主题页预览。

## 必需验证

`:app:compileDebugKotlin` 与 `pnpm run test:docs` 通过。按要求不新增测试；真机滑动/切换主题后预览实时刷新需设备侧验证。
