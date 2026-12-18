# Agent Note: 按键触感的拍点规划与马达分层

Status: implemented

## Problem

按键触感只有一条标准振动调用路径：偏好里的时长与振幅直接构成 one-shot 脉冲；非公开的厂商线性马达反馈接口通过反射调用，并在可用时优先。反射依赖非公开类型与方法签名，系统版本变化即失效，而可用与失效两种情况下同一偏好的手感不同。Android 已通过公开 API 提供马达自带的组合原语与调校点击效果，反射不再是使用马达资源的唯一途径。

## Decision

触感分两层，规划层不引用 Android API。

- `data/haptics/`（规划层）：`KeyHaptic` 表示按下、长按、松开，各带种类强度与「圆钝 ↔ 清脆」锐度；`HapticCapabilities` 描述马达能力；`planHaptic` 把偏好与能力折算为 `HapticPlan`。
- `utils/HapticPlayer.kt`（播放层）：探测马达能力并播放 `HapticPlan`。
- `InputFeedbacks.hapticFeedback(view, kind)` 是唯一入口，调用点只传种类。

可调参数（`AppPrefs.keyboard` 的 `button_*_vibration_*` 偏好，设置页「按键触感」分组）：

| 参数 | 键 | 取值范围 | 默认 |
|---|---|---|---|
| 按下时长 | `button_vibration_press_milliseconds` | 0–100 ms，0 表示系统触感常量 | 30 |
| 长按时长 | `button_vibration_long_press_milliseconds` | 同上 | 24 |
| 按下强度（振幅） | `button_vibration_press_amplitude` | 0–255，0 表示系统默认 | 255 |
| 长按强度（振幅） | `button_vibration_long_press_amplitude` | 同上 | 255 |

这些键与旧实现相同，升级与本地/WebDAV 备份恢复直接读取原值，无需转换；`haptic_on_keypress`、`haptic_on_keyup`、`haptic_on_repeat` 语义不变。

其余可调参数各自独立成键，缺省取默认档案，越界值读取时钳制：

| 参数 | 键 | 默认 |
|---|---|---|
| 各按键强度 | `haptic_press_strength`、`haptic_long_press_strength`、`haptic_key_up_strength` | 0.6 / 0.9 / 0.3 |
| 各按键锐度 | `haptic_press_sharpness`、`haptic_long_press_sharpness`、`haptic_key_up_sharpness` | 0.6 / 0.25 / 0.9 |
| 满强度时长 | `haptic_tune_duration_reference_ms` | 30 ms |
| tick 补偿倍数 | `haptic_tune_tick_scale_boost` | 1.8 |
| 组合原语最小强度 | `haptic_tune_min_primitive_scale` | 0.05 |
| 时长最小折算系数 | `haptic_tune_min_duration_scale` | 0.35 |
| tick / thud 锐度阈值 | `haptic_tune_tick_sharpness_floor` / `haptic_tune_thud_sharpness_ceiling` | 0.8 / 0.5 |
| 调校点击 / 重击阈值 | `haptic_tune_tuned_click_floor` / `haptic_tune_tuned_heavy_floor` | 0.4 / 0.7 |

主设置页「按键触感」只保留按下/长按的时长与振幅四行，以及一行进入「高级触感」子页的入口（`ManagedPreferenceUi.Navigation`，图标为 `R.drawable.mobile_vibrate`）。上述逐键强度/锐度、折算与阈值由 `HapticAdvancedPreferences` 注册并分三组显示在子页。子页是独立路由 `AppRoute.HapticAdvanced`，由宿主导航器压栈；`ManagedPrefsScreen` 只把入口行的 `key` 通过 `onOpenSubpage` 交给宿主，返回与系统返回键均走 `Navigator.pop()`，因此返回栈顺序正确、双栏布局一致。全部触感相关偏好行（`button_vibration_*`、`haptic_*` 键与入口行）统一显示 `R.drawable.mobile_vibrate` 图标，其余设置行保留原图标。`HapticTuningPrefs.kt` 的 `readHapticTuningProfile` 把共享偏好叠加到默认档案，`AppPrefs.init` 通过 `installHapticTuning` 注册到 `HapticTuningStore`，播放时实时读取。备份按整份偏好文件收集，因此新键随 WebDAV 与本地备份一同导出、恢复；`syncToDeviceEncryptedStorage` 也写入子页偏好。

规划规则：

| 条件 | 结果 |
|---|---|
| 时长为 0 | `System`：交给系统触感常量（按下与松开 `KEYBOARD_TAP`，长按 `LONG_PRESS`） |
| 马达支持 tick 与 click 组合原语 | `Primitive`：锐度 ≥ 0.8 用 tick，< 0.5 用 thud（不支持时回退 click），其余用 click |
| 马达支持 tick、click、heavy click 调校效果 | `Predefined`：强度 < 0.4 用 tick，< 0.7 用 click，其余用 heavy click |
| 其余情况 | `OneShot`：时长即脉冲长度，振幅为 0 或无振幅控制时取系统默认强度 |

固定长度效果上的强度为 种类强度（松开 0.3、按下 0.6、长按 0.9）× 振幅 / 255（0 视为满强度）× √(时长 / 30 ms)（钳制在 0.35..1）；组合原语的 tick 再乘 1.8，结果钳制在 0.05..1。

播放层声明振动用途：跟随系统时为触感用途，Android 13 起由系统按触感强度缩放、关闭触感时不播放，之前用 sonification 音频属性；强制开启时为物理模拟用途，系统不据触感开关屏蔽。规划层不按系统版本分支，设备能力只取实际探测结果。

偏好语义：`按键振动时长` 为 0 表示系统常量，其余值在固定长度效果上折算为强度、在 one-shot 路径上作为脉冲长度；`按键振动幅度` 为 0 表示系统默认强度。

反射路径及其封装已删除。前一份记录 [按键振动默认值与 MIUI 线性马达优先](../../archived/feature/2026-12-01-vibration-default-and-miui-linear-motor.md) 已归档。

## Alternatives considered

**保留反射，只在调用失败时回退公开 API。** 反射只在部分设备可用，可用时的强度换算无法验证，非公开签名随系统版本变化，维护成本落在每次系统升级上。

**只调整默认值，不引入拍点与分层。** 线性马达继续走 one-shot，用不上马达自带的效果，手感与系统其它输入界面不一致。

**以系统原生触感为准，全部走 `performHapticFeedback`。** 时长与振幅偏好全部失效，用户已有的调节被丢弃。

**调校效果优先于组合原语，或与 one-shot 一起覆盖所有马达。** 调校效果只有三档强度，不吃振幅的连续值；有振幅控制的马达用 one-shot 能连续调节，因此调校效果只覆盖没有组合原语的马达，one-shot 只在两者都没有时使用。

**另起一套偏好键并丢弃旧的时长/振幅。** 升级后首次启动会读不到用户既有设置，旧备份恢复也会把选择退回默认；保留原键直接读取是唯一能同时覆盖两条路径的做法。

**把所有调校参数留在主「按键触感」分组。** 主页面会被十余行低使用频率的调校项淹没，时长与振幅两项高频参数不再突出；单独子页让主页面只留影响最大的参数。

**默认时长取 50 ms。** 与本项目短促按键反馈不一致，且在无振幅控制的设备上偏长。

## Consequences

- 有组合原语的马达：按下为 click、长按为 thud、松开为 tick，强度随振幅与时长连续变化。
- 有调校效果的马达：按下为 click、长按为 heavy click、松开为 tick，强度只在三档之间跳变。
- 其余马达：按偏好时长与振幅的 one-shot，行为与引入规划层之前一致。
- 固定长度效果的脉冲长度由马达决定，时长只能在 30 ms 以下减弱强度，超过 30 ms 不再增强。
- 规划层不依赖 Android API，JVM 单测覆盖全部层级；播放路径与手感需要真机验证。
- 马达能力在进程内首次播放时探测并缓存，能力变化需重启生效。

## Testing

`app/src/test/java/org/fcitx/fcitx5/android/data/haptics/HapticPlanTest.kt` 覆盖系统常量、原语选择与强度、调校效果档位、one-shot 参数、无振幅控制设备与零值语义。