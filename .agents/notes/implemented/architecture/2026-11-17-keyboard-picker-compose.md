# Agent Note: 主键盘、Picker 与数字键盘 Compose 化

Status: implemented

## Problem

主键盘 `KeyboardWindow`、Picker 窗口与数字键盘原本各自维护 View 布局。数字键盘横屏分体还涉及历史符号与符号滑块。

## Decision

主键盘由 `ComposeTextKeyboard` 承担，行数据从 `TextKeyboard` 复用；Picker 迁到 `ComposePickerPage` 与 `ComposePickerSplitUi`；数字键盘迁到 `ComposeNumberKeyboard`，历史符号在 `ComposeRecentSymbols`，符号滑块是同文件的 `ComposeSymbolSlider`。

接线链路：

- 布局名常量收敛到 `KeyboardLayoutNames`；`TextKeyboard.Name` 委托给它。
- 数字键盘行数据 `NumberKeyboardRows.kt` 为单一实例 val。
- 分体布局为左 45% 历史符号、右 45% 符号滑块或 9 宫格，中间 10% 分隔。
- Picker 中栏用 `LazyVerticalGrid` 铺 `PickerGridLayout` 槽位，密度由 `PickerDensity.columnCount` 封顶。
- 数字键盘上屏走 `input/keyboard/ComposeKeyColumn.kt`。

`NumberKeyboard`、`RecentSymbolsView`、`PickerPageUi`、`PickerPagesAdapter`、`PickerLayout` 及 Picker 标签栏与分页指示已删除，见 [移除断线 View 代码](../simplification/2026-12-02-remove-disconnected-view-code.md)。

仍在用的 View：`keyboard/TextKeyboard.kt` 被设置页 `KeyboardPreviewUi` 实例化，`Layout` 同时被 `ComposeTextKeyboard` 读取；`keyboard/BaseKeyboard.kt`、`KeyView.kt`、`SymbolSliderKeyView.kt` 是其基类链；`keyboard/CustomGestureView.kt` 被 `ToolButton` 依赖。

## Alternatives considered

**主键盘整体重写不复用行数据**。会让 View 预览与 Compose 键盘的键位产生分叉。

**Picker 与数字键盘分开迁移**。两者共享 `PickerDensity` 与 `PickerGridLayout` 的密度计算，分开会重复实现。

## Consequences

- 键位定义只改 `KeyboardLayoutNames` 与 `NumberKeyboardRows`。
- `TextKeyboard` 因其基类链被主题预览使用，不能当作断线文件清理。
- Picker 密度变化要同时验证展开候选与 Picker 两侧。
