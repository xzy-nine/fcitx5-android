# Agent Note: 固定节拍探针的协议版本与数据可比性

Status: implemented

## Problem

固定节拍探针 `CadenceCandidateTapTest.kt` 的早期版本递归搜索整个视图树来定位目标 View，窗口回调成本高且影响节拍测量。产物清单同时存在 `cached_letters` 与 `fixed_cadence_100ms_input_manager_async_cached_targets_v2` 两种协议，协议与探针摘要不同的样本不能相互比较。

## Decision

探针提前缓存目标 View 与坐标，窗口回调只检查该目标的位置与附着状态。固定的是计划节拍；注入线程迟到仍独立报告，实际保持时长从注入 DOWN 起至少 20ms，DOWN 迟到不压缩触摸。

产物清单必须使用 `fixed_cadence_100ms_input_manager_async_cached_targets_v2` 协议与本次探针摘要。旧 `cached_letters` 数据仍可分析，但不能混作本次测量；旧记录按其原始探针摘要与策略解释。带 trace 的归因与无 trace 性能对照分别报告，trace 是独立 pilot，不并入无 trace 对照。

## Alternatives considered

**窗口回调里递归搜索整个视图树。** 每次回调都要遍历，成本高且干扰节拍测量；改为提前缓存目标并只检查位置与附着状态。

**把旧 `cached_letters` 样本并入当前测量。** 协议与探针摘要不同，数据不可比，会得出无依据的结论。

**把 trace pilot 并入无 trace 对照。** 两者采集条件不同，合并会污染对照结果。

## Consequences

探针产物以协议名与探针摘要标识，跨协议样本只能各自解释，不能混合统计。数据可比性由协议一致性保证，而非由样本数量保证。
