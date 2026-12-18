# Agent Note: 重复基线按当前状态登记

Status: implemented

## Problem

`verify-duplication` 在空基线上检出 86 条克隆（2 条 P1、84 条 P3），门禁长期为红，无法区分新增重复与已确认存量。

## Decision

按当前扫描结果登记 86 条指纹到 `baselines/duplication-baseline.json`，门禁只在新克隆超出该集合时失败。P1 为 `KeyDef` 外观构造参数段，P3 为各文件固定 import 块，均已在[重复消除记录](2026-12-18-duplication-elimination.md)确认。基线只允许调低；新增重复仍按层逐条处理。

## Alternatives considered

- 保持空基线，继续逐条消除：86 条中 P3 为固定 import 块，消除收益低且会反复新增；空基线让门禁长期不可用。
- 调高基线并停止消除 P1/P3：会把新增重复一并接受，门禁失去约束力。

## Consequences

`pnpm run verify-duplication` 通过，报告 86 条均在基线内。重复消除记录中的剩余结构性重复说明保持有效；新增克隆仍失败并列出层级。
