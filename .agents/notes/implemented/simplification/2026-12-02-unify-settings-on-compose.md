# Agent Note: 设置界面统一到 Compose

Status: implemented

## Problem

设置界面原本由 android Preference 的 Fragment 体系承载：每个页面一个 Fragment，公共基类 `ManagedPreferenceFragment`、`FcitxPreferenceFragment`、`PaddingPreferenceFragment` 与动态列表 `BaseDynamicListUi` 各自把偏好或条目渲染成 View。与此同时 Compose 侧已经有等价页面，两套渲染并存。

并存带来三个问题。偏好定义要在描述符与 Fragment 渲染之间对齐，新增设置项要同时改两处。页面的外壳、分节卡片、设置行、加载态与空态各页各写一份，同一外观在二十个文件里重复。导航要维护 Fragment 图与 Compose 路由两条栈，`LegacyScreen`、`LegacyGraph` 与 `SettingsSearchNavigator` 的存在只为把二者接起来。

## Decision

设置界面只保留 Compose 一套渲染，逐条落地：

- **偏好描述符不持有 View。** `ManagedPreferenceUi` 只携带标题、key、默认值、取值范围与启用条件；取值与写值经 `ManagedPreferenceProvider.managedPreferences`。原先由描述符 `createUi(context)` 构造 android Preference 的路径删除。
- **入口标识与路由分离。** `ui/main/settings/SettingsRoute.kt` 只作为外部 Intent 与 IME 内部跳转的标识，由 `compose/SettingsRouteMapping.kt` 的 `toAppRoute()` 映射到 Compose 路由。
- **共享版式组件。** `compose/settings/SettingsComponents.kt` 提供 `SettingsSection`（分节卡片）、`SettingsRow`（设置行）、`SettingsListItem`（列表项）、`SettingsRowIconButton`、`SettingsLoadingPlaceholder`、`SettingsEmptyPlaceholder` 与 `SettingsChip`。各页只声明数据与回调。
- **删除 Fragment 与 legacy 导航。** 23 个 Fragment、`ManagedPreferenceFragment`、`FcitxPreferenceFragment`、`PaddingPreferenceFragment`、`PreferenceScreenFactory`、`FcitxRawConfigStore`、`PreferenceHighlightHelper`、动态列表 View 组件，以及 `LegacyGraph`、`LegacyScreen`、`LegacyNavRuntime`、`SettingsSearchNavigator` 与 `AppRoute.Legacy` 系列路由全部删除。

保留的 View 只剩主题预览链路（`KeyboardPreviewUi` 与其基类链）、按键捕获控件 `KeyPreferenceUi`，以及 IME 侧的系统 API 与原生绘制约束项。

## Alternatives considered

**保留 Fragment 作为上游兼容层。** 上游若新增 Preference 子类页面，合并时可直接接入。代价是设置侧长期存在两套渲染，公共组件无从收敛，`LegacyScreen` 等桥接代码继续存在。

**只统一页面外壳，各页保留自己的行与卡片。** 改动面小，但二十个文件里的卡片色、内边距、加载态仍然各写一份。

**把主题预览也迁到 Compose。** 需要按主题逐项复刻 View 键盘的绘制，收益只是去掉一个 `AndroidView` 包装点；本轮不涉及。

## Consequences

偏好页的外观由 `SettingsComponents.kt` 决定，新增设置项只改 `AppPrefs` 里的描述符登记，自动出现在对应页面。

带参数的设置页（输入法配置、附加组件配置、标点、词典、快捷短语编辑）不再需要 Fragment 容器，入口标识直接携带参数映射到路由。

上游若新增基于 `Preference` 的页面，合并后需要按 Compose 现状重写，旧 Fragment 不再提供回退路径。

`KeyPreferenceUi` 仍是 View，由 `KeyCaptureDialog` 用 `AndroidView` 承载；按键捕获依赖 `KeyEvent` 与 IME 连接，迁移它需要重做事件通路。

## 必需验证

`./gradlew.bat :app:compileDebugKotlin` 通过；`./gradlew.bat :app:testDebugUnitTest` 通过（`VibratorCompatTest` 的 Robolectric 桩缺失为既有失败）；逐页走查主题、附加组件、输入法列表、剪贴板、广播、快捷短语、词典、标点、表格输入法、高级设置与搜索跳转。
