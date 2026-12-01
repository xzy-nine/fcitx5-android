# Agent Note: 语音模型家族支持范围的技术边界

Status: implemented

## Problem

语音家族判定按模型自身元数据还原。部分家族的元数据构造不读取任何 `metadata_props`，无法从模型文件自身判断家族；另一些家族的 Kotlin API 未暴露必要配置字段。把它们纳入支持范围会导致误判或在构造阶段失败。

## Decision

支持范围限定为可从模型元数据还原且 API 暴露完整配置的家族：在线 transducer（含 NeMo、parakeet）、paraformer、zipformer2-ctc、nemo-ctc、t-one；离线 transducer、paraformer、whisper、sense-voice、zipformer-ctc、nemo-ctc、wenet-ctc、firered（含 ctc）、medasr、telespeech、dolphin。

不支持 Moonshine、Qwen3-ASR、Omnilingual（构造不读任何元数据，无法从模型自身还原）、在线 WeNet CTC（Kotlin API 的 `OnlineModelConfig` 未暴露 `wenetCtc` 字段），以及 rknn、qnn、axera、ascend、spacemit 等特殊芯片后端。判不出的家族拒绝（`VoiceModelClassifier.Result.Unknown`），不做试错回退。

## Alternatives considered

**支持 Omnilingual、Qwen3-ASR、Moonshine。** 这些家族构造不读元数据，无法从模型自身还原家族信息，强行支持会误判。

**支持在线 WeNet CTC。** Kotlin API 的 `OnlineModelConfig` 未暴露 `wenetCtc` 字段，无法构造正确配置。

**支持 rknn、qnn、axera、ascend、spacemit 后端。** 属于特殊芯片后端，不在当前 runtime 能力范围。

## Consequences

支持范围是当前 runtime 与 API 能力的反映，不是可配置开关。新家族纳入支持前需确认其元数据可自描述且 API 暴露完整配置；否则只能拒绝，不能靠试错回退。
