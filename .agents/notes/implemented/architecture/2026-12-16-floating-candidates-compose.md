# Agent Note: 物理键盘浮动候选窗 Compose 化

Status: implemented

## Problem

物理键盘模式的浮动候选窗由 `CandidatesView`、预编辑与分页 View 组成，触摸转发依赖 `TouchEventReceiverWindow` 的 PopupWindow，锚点定位依赖 View 的 `translationX/Y` 与全局布局监听。该链路独立于 Compose 覆盖层，事件、坐标与触摸转发都各有一套机制。

## Decision

候选窗内容、预编辑、分页与候选条目由 `ComposeFloatingCandidates` 的覆盖层渲染，挂在 `FcitxInputMethodService.createComposeInputView()` 的根组合中，与按键弹窗、候选操作菜单、键盘调校层同级。`FloatingCandidatesHost` 在输入法服务侧持有状态，负责锚点换算与事件开关。

事件源由 `ComposeFloatingCandidates` 订阅 `FcitxConnection.eventFlow` 的 `InputPanelEvent` 与 `PagedCandidateEvent`；`InputDeviceManager` 通过函数式接口在物理键盘模式下开启事件。锚点由 `CursorAnchorInfo` 换算为窗口绝对坐标后写入状态类，偏移由 Compose 的 `Modifier.offset` 应用。候选长按位置通过 `onGloballyPositioned { positionInWindow() }` 取窗口绝对坐标，交给候选操作菜单覆盖层。触摸由候选内容的 `clickable` 直接在覆盖层接收，透明区域让触摸穿透到下层键盘。所有颜色取自 `MiuixTheme.colorScheme`。

`CandidatesView`、`TouchEventReceiverWindow`、`PreeditUi`、`PagedCandidatesUi`、`LabeledCandidateItemUi`、`PaginationUi` 已删除。

## Alternatives considered

**在 View 侧保留锚点计算，仅替换候选内容。** 会让覆盖层与 View 各持一套坐标与生命周期，触摸仍需 PopupWindow 转发，无法收敛到单一组合。

**用 PopupWindow 承载 ComposeView。** 与根覆盖层分属不同窗口，长按菜单锚点必须再做窗口换算，触摸穿透规则也随之复杂化。

**继续沿用 fcitx `Theme` 取色。** 会把 View 色源带进 Compose 覆盖层，破坏两套色源的边界，深浅与自定义主题下无法随 `MiuixTheme` 切换。

## Consequences

- 物理键盘模式只渲染 Compose 覆盖层，事件、坐标与触摸在同一组合中处理。
- 候选窗位置依赖窗口绝对坐标；宿主视图尺寸变化后需重新计算偏移。
- 键盘与候选栏分属两套色源，切换深浅或自定义主题时需要分别检查候选窗与键盘的过渡。
