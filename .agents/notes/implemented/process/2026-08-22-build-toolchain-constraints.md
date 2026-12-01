# Agent Note: 构建工具链的两项环境约束

Status: implemented

## Problem

仓库设置 `core.autocrlf=true`。Gradle 构建会触碰大量文件，在 `git status` 中产生上百个内容为空的假 M，容易被误当作真实改动提交。

Compose 引入要求抬高 miuix 依赖的 java 目标：`miuix-nav` 只有 `0.9.4-rc01` 一版且与 miuix-ui 同版本，其产物是 JVM target 21 字节码，低版本目标无法加载。

## Decision

CRLF 幻影不提交：用 `git add --renormalize .`，或重新 `git status` 刷新索引即可消除。`build-logic/convention/.../Versions.kt` 的 `java` 保持 `VERSION_21`，这是唯一一条为 Compose 引入的上游 build-logic 改动。

## Alternatives considered

**把 CRLF 幻影的假 M 一并提交。** 这些条目的 diff 为空，提交只会污染历史。

**把 java 目标降回 17。** `miuix-nav` 产物是 JVM target 21 字节码，低版本目标加载失败。

## Consequences

`git status` 在构建后可能出现大量假 M，需要按约定刷新索引而非提交。构建环境锁定 Java 21 目标，这是为 Compose 引入的唯一 build-logic 偏移。
