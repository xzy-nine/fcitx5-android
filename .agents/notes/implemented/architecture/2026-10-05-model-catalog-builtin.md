# Agent Note: 模型清单内置化，放弃远程索引

Status: implemented

## Problem

模型市场曾依赖远程索引（`ModelIndex`、`voiceIndexUrl`）与 `kaml` 反序列化。远程索引要求网络可达且需维护索引服务，清单内容与本地可导入资产可能不一致。

## Decision

清单全部内置，不设远程索引。语音模型内置 9 条官方 release 资产，由 `VoiceModelCatalog` 登记；分类实现在 `data/voice/VoiceMarketCategory.kt` 与 `data/handwriting/DigitalInkMarketCategory.kt`。仍支持用户手动导入清单外归档到模型根目录：`refreshIndex` 每次从文件系统派生导入项。

## Alternatives considered

**保留 `ModelIndex` / `voiceIndexUrl` 远程索引。** 依赖网络与索引服务，且索引与本地资产可能不一致。

**用 `kaml` 解析外部清单文件。** 会重新引入已移除的外部清单依赖，与内置化目标冲突。

## Consequences

模型清单随版本固定，不需要网络即可展示。升级 sherpa AAR 时须按新版本 release 复核 `VoiceModelCatalog` 的资产名，否则内置条目会指向不存在的资产。清单外模型通过文件系统派生的导入项呈现。
