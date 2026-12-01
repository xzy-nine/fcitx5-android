# Agent Note: 内联建议保留 View 实现的系统 API 约束

Status: implemented

## Problem

内联建议（`InlineSuggestionsUi`）依赖系统 `InlineContentView` API，Compose 无法直接承载。工具栏其余部分已迁移到 Compose，若强行把内联建议也改为 Compose，会失去系统 API 的渲染能力。

## Decision

内联建议保留 View 实现，由 `ComposeKawaiiBarComponent` 用 `AndroidView` 包装挂进 Compose 工具栏，仅这一处使用 `AndroidView`。键盘主体仍不用 `AndroidView` 承载，两者不冲突。

## Alternatives considered

**把内联建议改为纯 Compose 实现。** 系统 `InlineContentView` API 没有 Compose 对应物，改用 Compose 会失去内联建议能力。

**从工具栏移除内联建议。** 会放弃该功能，而非解决承载问题。

## Consequences

工具栏主体走 Compose，内联建议作为系统 API 约束的边界保留 View 并经 `AndroidView` 接入。该包装点是 `AndroidView` 在工具栏的唯一用途，不与「键盘树不由 `AndroidView` 承载」的规则冲突。
