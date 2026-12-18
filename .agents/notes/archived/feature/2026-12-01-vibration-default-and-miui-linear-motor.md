# Agent Note: 按键振动默认值与 MIUI 线性马达优先

Status: implemented
Archived: 2026-12-18

## Problem

本项目的按键振动默认时长很短，且只使用 Android 标准振动 API。小米定制版输入法在本机表现为优先调用线性马达效果，并使用与系统标准 one-shot 不同的默认强度，因此默认值和调用路径需要与该平台行为对齐。

## Decision

按键振动默认时长改为 30 ms，振幅保持 255；长按与系统默认行为未被重新指定。MIUI 设备通过反射调用 `miui.util.HapticFeedbackUtil` 的线性马达效果接口，振动强度按 `amplitude / 255.0` 传入；反射检测、实例创建或效果调用任一步失败时，回退到原有的 `VibrationEffect.createOneShot` / `performHapticFeedback` 路径。

## Alternatives considered

- 仅调整默认时长与振幅，不引入 MIUI 线性马达路径：会让小米设备继续走标准 one-shot，无法使用系统效果资源。
- 把偏好改成百度式 1–100 单档位：需要改偏好项与设置界面，并丢失用户现有的时长/振幅选择。
- 默认时长取 50 ms：与本项目短促按键反馈不一致，且在无振幅控制的设备上偏长。

## Consequences

MIUI 上按键振动由系统效果资源决定时长与音色，偏好中的时长值只用于判断是否启用振动及回退路径的时长。线性马达接口不在公开 SDK 中，反射路径随 MIUI 版本变化可能失效；失效时行为与非 MIUI 设备一致。标准 API 仍覆盖长按、系统默认时长与无振幅控制的设备。
