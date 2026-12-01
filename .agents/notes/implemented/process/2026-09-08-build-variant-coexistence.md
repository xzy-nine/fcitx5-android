# Agent Note: debug 与 release 同包名的共存取舍

Status: implemented

## Problem

debug 构建曾带 `.debug` 后缀，可与 release 共存安装。移除该后缀后，两个构建的 `applicationId` 同为 `org.fcitx.fcitx5.android`，签名不同，无法共存安装；切换构建必须先卸载，应用内数据随之丢失。

## Decision

debug 与 release 使用同一 `applicationId`，移除 `.debug` 后缀。切换构建前先在旧版导出数据或做 WebDAV 备份，装新版后用 `UserDataImportCompat` 导入。历史 debug 备份可直接在无后缀包上恢复。

## Alternatives considered

**保留 debug 的 `.debug` 后缀以维持共存。** 会让 debug 与 release 成为两个不同包名，与统一包名的目标冲突。

**切换构建时不备份直接卸载。** 卸载会清除应用内数据，导致用户词库与配置丢失。

## Consequences

构建产物不再能共存，切换构建需要一次备份与恢复，并短暂丢失未备份的数据。历史 debug 备份仍可恢复，迁移路径保持可用。
