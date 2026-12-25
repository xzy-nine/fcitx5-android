# Agent Note: 主题预览链迁移到 Compose

Status: implemented

## Problem

设置页主题预览通过 `KeyboardPreviewUi` 实例化 View 版 `TextKeyboard`，连带 `BaseKeyboard`、`KeyView`、`CustomGestureView`、`AutoScaleTextView`、`SymbolSliderKeyView` 参与编译。主题缩略图与新建入口仍是 View，由 `AndroidView` 包装。主键盘已由 `ComposeTextKeyboard` 渲染，View 链只服务于静态预览。

## Decision

主题页预览由 `ComposeThemePreview.kt` 复用 IME 的共享渲染入口：工具栏直接调用 `ComposeToolbar`，配色由 `toolbarVisualsFor(theme)` 从当前主题生成，使用默认停靠布局与分体状态；键盘经 `ComposeTextKeyboardContent` 渲染，键位取 `TextKeyboardLayout`，绘制走 `ComposeKeyboardRows` / `ComposeKey`，视觉参数由 `rememberThemeAppearance()` 经 `toKeyboardVisuals(landscape)` 按屏幕方向从主题与主题外观偏好生成，主题或外观偏好变化即实时重组。两者在 `Column` 中上下分区，工具栏占合计高度的比例与 IME 相同；屏幕方向决定工具栏、键盘与分体缝隙所取的百分比偏好。按钮与按键保留点击、按下反馈与触感、音效，动作与弹层回调为空，不提交输入、不弹层。空格文案、回车动作图标、标点映射与 Caps 状态属于 IME 会话状态，静态预览不呈现。`ThemeThumbnailUi.kt` 与 `NewThemeEntryUi.kt` 改为 Compose 组件，直接由 `ThemeScreen.kt` 调用。自定义主题编辑页保留 `KeyboardPreviewUi` 作为 `ComposeView` 宿主，供裁剪入口读取预览尺寸并实时更新背景。

`ThemeScreen` 的预览容器高度、`InputView.keyboardHeightPx` 与 `InputView.toolbarHeightPx` 经 `input/keyboard/KeyboardMetrics.kt` 共用显示高度基准与百分比换算。

`CapsState` 与文本键盘键位从 `TextKeyboard.kt` 移到 `TextKeyboardLayout.kt`，由 `TextKeyboardState` 使用。删除 `TextKeyboard`、`BaseKeyboard`、`KeyView`、`KeyViewExt`、`CustomGestureView`、`SymbolSliderKeyView`、`AutoScaleTextView` 与 `KeyDrawable`。`Docs/界面/界面架构.md` 与相关 Agent Note 同步现状。

此决策部分取代[移除断线 View 代码](2026-12-02-remove-disconnected-view-code.md)中「保留主题预览 View 链」的结论，与[主键盘、Picker 与数字键盘 Compose 化](../architecture/2026-11-17-keyboard-picker-compose.md)共同描述当前结构。

## Alternatives considered

**保留 View 键盘预览。** 键面与 IME 一致，但整条 View 链继续参与编译，与释放断线代码的目标冲突。

**把 `CustomThemeActivity` 整体改为 Compose。** 需要迁移裁剪启动器、工具栏、开关与亮度滑块，超出预览链迁移范围；当前用 `ComposeView` 宿主保留原 Activity 的接线。

**在预览中构造 `TextKeyboardState` 拉取引擎状态。** 空格文案、回车动作图标与标点映射随 IME 会话变化，设置页不承担会话连接；预览复用相同键位与键渲染，会话态字段保留默认。

## Consequences

预览与 IME 共用工具栏、键位、键渲染与视觉桥，键面与工具栏外观随主题和键盘偏好变化，主题页配置区修改边框、描边、圆角、边距、标点位置或切换主题时预览即时刷新，工具栏与首行按键不会重叠。空格文案、回车动作图标、标点映射与 Caps 态不在预览中呈现，因此预览是主题外观样例而非实时 IME 截图。按键与工具栏按钮的点击、触感与音效走共享渲染内的反馈接线，动作回调为空；预览在 `ON_RESUME` 时调用 `InputFeedbacks.syncSystemPrefs()`，使跟随系统的触感与音效判定在设置界面进程内也读到当前系统开关。自定义主题编辑页的预览尺寸由固定宽高比给出，裁剪入口沿用原回调。文本键盘行数据与 Caps 状态的归属改到 Compose 侧，View 基类链删除后不再需要上游同名文件对照。

## 必需验证

`./gradlew.bat :app:compileDebugKotlin` 与 `pnpm run test:docs` 通过。
