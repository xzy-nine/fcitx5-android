# Agent Note: 广播配对在本机 Keystore 的持久化边界

Status: implemented

## Problem

广播配对记录存在 Room `databases/broadcast_db`，`PairedAppEntity.keyAlias` 指向本机 Keystore 密钥，由配对码建立且不可迁移。把该库纳入备份并在另一台设备恢复时，密钥别名指向的密钥不存在，配对记录无法工作。

## Decision

备份经 `BroadcastBackupFilter` 剔除 `broadcast_db`，不随用户数据迁移。导入不改动本机已有的有效配对，因为本机 Keystore 密钥仍在，配对继续可用。配对仍由 `data/broadcast/*` 与 `BroadcastPairingService.kt` / `IBroadcastPairingService.aidl` 承担。

## Alternatives considered

**把 `broadcast_db` 纳入备份并跨机恢复。** 密钥别名指向本机 Keystore，跨机后密钥不存在，恢复的配对不可用。

**导入时覆盖本机已有配对。** 会丢弃仍然有效的本机配对，且无法恢复。

## Consequences

配对关系不跨设备迁移，每台设备需独立配对。备份体积与内容不含该库，导入保持本机配对不变。
