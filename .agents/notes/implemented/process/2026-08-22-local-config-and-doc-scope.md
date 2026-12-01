# Agent Note: 本地 IDE 配置与文档来源边界

Status: implemented

## Problem

`.trae/hooks.json` 是本地 Trae IDE 的命令拦截钩子配置，与项目无关。删除或修改会破坏本地 IDE 行为。上游 README 描述官方功能集，不含 custom 分支的额外能力；把上游 README 当作 custom 功能清单会漏掉派生改动。

## Decision

保留 `.trae/hooks.json`，不删不改。custom 分支的额外能力以 `Docs/约定/README.md` 的 custom 特性清单为准，不以根 README 或上游 README 为准。

## Alternatives considered

**删除 `.trae/hooks.json`。** 与项目无关但属于本地 IDE 配置，删除会破坏本地命令拦截。

**用上游 README 作为 custom 功能清单。** 上游 README 只描述官方功能集，不含 custom 增量。

## Consequences

本地 IDE 配置保持原样。custom 能力清单与上游功能集分离，读者需按分支选择对应来源。
