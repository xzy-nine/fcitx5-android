# Agent Note: 窗口顶栏扩展改为 Compose 槽位并删除中转 View

Status: implemented

## Problem

`InputWindow.ExtendedInputWindow.onCreateBarExtension()` 返回 `View?`。三个窗口（编辑器信息、文本编辑、剪贴板）各自 new 一颗 `ToolButton`，工具栏侧再用 `AndroidView` 把它挂进组合。链路上有三次无谓中转：窗口构造 View、工具栏包装 View、View 自己承担按下反馈。这些窗口的页面本身已是 `ComposeWindow`，只有这颗按钮留在 View，色源也因此被迫读 fcitx `Theme` 而不是 `MiuixTheme`。

本记录同时修正两份既有记录中已经过时的事实陈述：[剪贴板与文本编辑 Compose 化](2026-11-17-clipboard-editing-compose.md) 与 [主键盘、Picker 与数字键盘 Compose 化](2026-11-17-keyboard-picker-compose.md) 仍把 `ToolButton` 当作在用组件；[fcitx Theme 与 MiuixTheme 两套色源并存](2026-09-11-dual-color-systems.md) 仍把 `ToolButton` 列进 View 侧取色清单。三处事实均已不成立。

## Decision

`ExtendedInputWindow.barExtension()` 返回 `(@Composable () -> Unit)?`，默认 null。工具栏在自己的组合里调用它，扩展件与工具栏共用 `LocalToolbarHeight`、`ToolbarVisuals` 与按下反馈。

扩展件统一用 `ComposeToolbar.ToolbarIconButton`（由 private 改为对内可见），它与工具栏自带图标按钮同形：尺寸取工具栏高度、圆形、`inputFeedback()` 触觉与音效。

`ToolButton` 删除，`bar/ui/` 目录只余 `idle/InlineSuggestionsUi.kt`。

同时删除三个无调用方的 View 文件：`candidates/CandidateItemUi.kt`、`candidates/CandidateViewHolder.kt`、`clipboard/ClipboardInstructionUi.kt`。前两者只被彼此引用，第三者自剪贴板迁到 `ComposeClipboard` 后失去调用方。

## Alternatives considered

**保留 `onCreateBarExtension(): View?`，只把 `ToolButton` 换成 Compose 内部实现。** 接口仍要返回 View，`AndroidView` 包装点仍在，色源仍跨不过去；三个实现各自还得维护一个 View 宿主。

**返回 `@Composable` 但让窗口自己 new `ComposeView`。** 每个窗口多一个独立 composition，弹层宿主与 owner 链要各自补齐，比直接复用工具栏的组合更贵。

**把扩展按钮改成工具栏按钮池里的一个可停靠按钮。** 扩展的生命周期跟随窗口（进入剪贴板页才有「删除全部」），按钮池是用户可编辑的持久布局，两者语义不同，混在一起会让布局编辑出现只在特定窗口短暂的项。

**给 `ToolbarIconButton` 复制一份进 `input/wm`。** 两份实现必然在尺寸与反馈上漂移，而扩展按钮存在的意义正是与工具栏按钮同形。

## Consequences

窗口扩展不再需要 View 载体，新增扩展只要写一个 `@Composable`。`ToolButton` 的按下涟漪改由 `inputFeedback()` 提供，外观随 `MiuixTheme` 与工具栏视觉配置，不再读 fcitx `Theme`。

代价是扩展件必须在工具栏的组合作用域内调用，不能持有跨窗口的长生命周期状态；当前三个扩展都是无状态按钮，不构成限制。

`CustomGestureView` 与主题预览 View 键盘链已删除，见[主题预览链迁移到 Compose](../simplification/2026-12-12-theme-preview-compose.md)。

## Testing

`./gradlew.bat :app:compileDebugKotlin` 通过。三个扩展按钮的点击行为（复制 EditorInfo、打开剪贴板、删除全部并弹确认）需在设备上逐项确认。
