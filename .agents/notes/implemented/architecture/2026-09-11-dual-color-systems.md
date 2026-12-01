# Agent Note: fcitx Theme 与 MiuixTheme 两套色源并存

Status: implemented

## Problem

fcitx `Theme` 与 `MiuixTheme.colorScheme` 是两套独立互不相干的颜色体系。Compose 迁移件若读取 fcitx 主题对象，会与 View 侧的色源混用；取色函数若非 `@Composable`，无法访问 `MiuixTheme.colorScheme`。

## Decision

Compose 迁移件（工具栏、候选、数字行、预编辑、状态区、弹窗）一律从 `MiuixTheme.colorScheme` 取色，取色函数如 `getVisuals()` 必须是 `@Composable`。只有 View 侧（主键盘、展开候选、`CandidatesView`、`ToolButton`）仍读 fcitx `Theme`，新 Compose 代码不引用 fcitx 主题对象。

例外是工具栏为与键盘底色形成对比而读原始 `Theme.keyboardColor` 的明度（`ComposeKawaiiBarComponent.getVisuals()`），这是有意为之。

## Alternatives considered

**Compose 迁移件继续读 fcitx `Theme`。** 会把两套独立色源混用，Miuix 组件无法随 `MiuixTheme` 变化。

**取色函数不标 `@Composable`。** 无法读取 `MiuixTheme.colorScheme`。

## Consequences

键盘与候选栏分属两套色源，深色或自定义主题下可能出现色调不匹配。验收动作是在主题设置页切换浅色、深色、自定义主题（含背景图）后检查工具栏、候选栏、键盘三层过渡是否突兀。
