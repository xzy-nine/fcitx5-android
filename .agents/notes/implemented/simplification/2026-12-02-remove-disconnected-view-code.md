# Agent Note: 移除断线 View 实现并统一 Compose 设置界面

Status: implemented

## Problem

View 到 Compose 的迁移按窗口单元分批落地，每批都把旧 View 实现的接线断开但保留文件，仓库里因此积压了大量无调用方的类：工具栏、候选栏、展开候选、Picker 页面、弹窗层、剪贴板、文本编辑、编辑器信息与设置页 Fragment。保留它们只有一个理由——上游再改这些文件时按 custom 侧现状接入 Compose——而断线文件既不受上游改动约束，也不参与编译错误暴露，反而让后来者无法判断某个类是否还在生产路径上。

## Decision

无调用方的文件一律删除，不论来源；只有系统 API 强制或需要原生绘制的 View 保留。

删除的键鼠输入层 View：`KawaiiBarComponent` 与其 `ui/` 子组件、`HorizontalCandidateComponent` 与适配器、展开候选的 `BaseExpandedCandidateWindow` 系列与装饰/适配器、`PickerPageUi`/`PickerPagesAdapter`/`PickerLayout`/`PickerTabsUi`/`PickerPaginationUi`、`PopupMenuUi`/`PopupEntryUi`/`PopupKeyboardUi`/`PopupContainerUi`、`ClipboardUi` 与其适配器、`TextEditingUi`/`TextEditingButton`、`EditorInfoUi`、`StatusAreaAdapter`/`StatusAreaEntryUi`、`PreeditComponent`、`NumberKeyboard`、`RecentSymbolsView`、`SegmentContainer`。

删除的设置页 View：`ThemeFragment`、`ThemeListFragment`、`ThemeSettingsFragment`、`ThemeListAdapter`、`SetupFragment` 及其布局 `fragment_setup.xml`；导航图删除与其绑定的目的地：`ThemeFragment` 从 legacy graph 与 `SettingsRoute.createGraph` 移除，`SettingsRoute.Theme` 只保留为入口标识，由 `appRouteOf` 映射到 `AppRoute.Theme`。设置界面全部由 Compose 渲染：主题页是 `compose/screens/ThemeScreen.kt`，引导页是 `ui/setup/SetupScreen.kt`。

保留的 View 分两类：

- 系统 API 或原生绘制强制：保留窗口本体的 `PickerWindow`、`StylusInkView`、`InlineSuggestionsUi`。
- 主题预览链路：主题页预览现由 [ComposeThemePreview](2026-12-12-theme-preview-compose.md) 绘制；`KeyboardPreviewUi` 只作为自定义主题编辑页的 `ComposeView` 宿主。View 键盘链已删除，`KeyboardTuneOverlay.kt` 中的 `TuneMetrics` 随 `KeyboardTuneCompose` 保留。

## Alternatives considered

**只删 custom 私有文件，上游断线文件继续保留。** 遗留断线代码仍在仓库里，读者仍要逐文件确认是否在用，规则也无法用「文件是否有调用方」机械判定。

**把主题预览也迁到 Compose。** 需要按主题逐项复刻 View 键盘的绘制，收益仅是删除一个 `AndroidView` 包装点，回归面覆盖所有内置与自定义主题，与本次的清理目标不成比例。后续由[主题预览链迁移到 Compose](2026-12-12-theme-preview-compose.md) 部分取代。

**一次性重写全部界面。** 与上游文件全面冲突，失去按窗口单元回归的能力。

## Consequences

断线文件删除后无法再对照旧实现，行为差异只能回到提交历史里查。

上游改动这些已删文件时不会产生合并冲突：custom 侧按 Compose 现状接入，缺失的 View 文件不再需要「顺手迁移」。反过来，若上游改动仍需 custom 保留同名符号（例如 `KeyboardLayoutNames` 的布局名、`NumberKeyboardRows` 的行数据、`PickerDensity` 的密度规格），这些符号已由 custom 侧的独立文件持有，与上游 View 类脱钩。

主题预览已迁到 Compose，View 键盘链不再参与编译，见[主题预览链迁移到 Compose](2026-12-12-theme-preview-compose.md)。

## 必需验证

`./gradlew.bat :app:compileDebugKotlin` 通过，`./gradlew.bat :app:testFxDebugUnitTest` 通过；`git diff main -- <仍在上游的文件>` 只剩追加行与非 UI 文件的零差异。
