# Agent Note: 工具栏高度按键盘高度的百分比

Status: implemented

## Problem

键盘区高度按屏幕高度百分比缩放（竖屏 30%、横屏 39%），工具栏高度却是固定的 dp 值（竖屏 40、横屏 60）。正常高度的屏幕上两者比例尚可，矮屏——横屏、分屏、悬浮窗——键盘区被压矮而顶栏不变，顶栏占比被放大，与键盘不成比例。候选栏与工具栏同处一行，同样被顶栏高度决定，因此一次改动同时覆盖两者。

## Decision

工具栏高度的偏好改存「占键盘高度的百分比」，实际高度 = 键盘高度 × 百分比，值域 10%–60%，默认竖屏 15%、横屏 30%。

- 纯计算集中在 `input/bar/ToolbarHeight.kt`：`heightPx(keyboardHeightPx, percent)` 与 `percentFromLegacyDp(legacyDp, density, keyboardHeightPx)`。
- `InputView.toolbarHeightPx` 是唯一换算点：用与键盘区相同的 `keyboardHeightPx`（同一 base 与百分比偏好）算出像素高度。
- `ComposeKawaiiBarComponent.toolbarHeight` 改为读该像素值并按宿主密度换成 dp；`ComposeToolbar` 注入 `LocalToolbarHeight` 后，工具栏、候选栏、展开/收起按钮与右侧避让宽度全部同源。
- 设置页预览 `KeyboardPreviewUi` 用同一公式由 `keyboardHeight` 换算顶栏高度。
- 旧键 `toolbar_height` / `toolbar_height_landscape`（dp）在 `Keyboard` 初始化时按迁移时的屏幕密度与键盘高度反推为百分比并删除；新键已存在则不迁移。
- `ComposeKawaiiBarComponent.HEIGHT` 仍保留 dp 口径，但只在脱离 `InputView` 的旁路渲染中兜底，按与 `InputView` 相同的口径由屏幕高度估出键盘高度。

## Alternatives considered

**保留 dp 数值，实际高度取 `min(dp, 键盘高度 × 百分比)`。** 设置语义仍是 dp，只在矮屏钳制；但「正常屏幕」与「矮屏」的分界无人能说清，用户看到的数值与实际高度在两种状态下含义不同。

**按屏幕高度百分比。** 与键盘区脱钩：键盘高度偏好被调小时顶栏不跟，比例又会失配。

**只加绝对上限（如矮屏顶栏最高 48dp）。** 硬编码阈值不随设备与用户设置变化，等于把一次性的屏幕尺寸写死。

**旧值直接丢弃、全部回默认。** 实现最简单，但自定义过顶栏高度的用户会回到默认；按屏幕反推能保住观感，误差只来自迁移时的屏幕与之后实际使用屏幕不同。

## Consequences

- 顶栏高度不再是独立可精确指定的 dp 值：它随键盘高度偏好联动，调小键盘高度会连顶栏一起调矮。
- 百分比偏好的取值范围取代了原有 dp 范围，越界值按边界生效；迁移结果被钳制到 10%–60%，因此迁移时的极端旧值不会原样复现。
- 竖屏在常见设备上约得 40dp（914dp 屏幕 × 30% 键盘高度 × 15% ≈ 41dp），横屏比原先的 60dp 矮一截，这是本次修正的目标。
- 换算只在 `InputView` 一处，其他调用方读 `LocalToolbarHeight` 即可保持一致；新加入工具栏子树的元素若自行写死尺寸会再次脱离比例。
