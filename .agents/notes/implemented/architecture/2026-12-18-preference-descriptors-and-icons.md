# Agent Note: 设置偏好描述符与图标

Status: implemented

## Problem

设置页由 Compose 渲染 `ManagedPreferenceUi` 描述符。图标原先由渲染层按控件类型给默认值，无法为单个偏好项指定图标，新增的触感偏好只能继续沿用 `Tune`/`Edit` 等通用图标。偏好项增多后，需要让每项在声明处就确定自己的图标；部分调校参数低使用频率，也不应挤占主设置页。

## Decision

**每个偏好项逐个显式声明图标。** `data/prefs/PrefIcon.kt` 定义两种来源：`PrefIcon.Drawable(@DrawableRes)` 取应用内矢量资源，`PrefIcon.Vector(ImageVector)` 取 Miuix 扩展图标，配 `drawableIcon(...)` 与 `miuixIcon(...)` 简写。`ManagedPreferenceUi` 的抽象基类新增 `val icon: PrefIcon`，`Switch`、`StringList`、`VoiceInputList`、`EditTextInt`、`SeekBarInt`、`TwinSeekBarInt`、`Navigation`、`EditTextFloatUi`、`ManagedThemePreferenceUi` 的构造参数都要求传入；`ManagedPreferenceCategory` 的 `switch` / `enumList` / `int` / `float` / `twinInt` / `voiceInputPreference` 同步要求 `icon` 参数，没有默认值。渲染层 `ComposeManagedPrefsScreen` 只读 `ui.icon`，不按控件类型或键名前缀推断。

**图标选择。** 触感相关偏好行（主页面时长/振幅、触感开关、高级子页 14 项与入口行）统一用 `R.drawable.mobile_vibrate`；其余按语义选最接近的既有矢量资源或 Miuix 图标（如 `ic_cursor_move`、`ic_split_keyboard`、`ic_baseline_space_bar_24`、`ic_baseline_language_24`、`MiuixIcons.Hide`、`Pause`、`Sidebar`、`ListView`、`Mic`、`Settings` 等）。`ThemePrefs` 以别名导入图标辅助函数与 `MiuixIcons`，避免与 `AppPrefs` 形成重复的连续 import 块。

**低使用频率参数收进独立子页。** 偏好项较多的分组可以只保留高频项，并加一行 `ManagedPreferenceUi.Navigation` 入口（标题、摘要、图标）。子页用独立路由（如 `AppRoute.HapticAdvanced`）由 `Navigator.pushDetail` 压栈；`ManagedPrefsScreen` 不持有子页状态，只通过 `onOpenSubpage(key)` 把入口行的页面标识交给宿主，返回与系统返回键都走 `Navigator.pop()`，单栏与双栏栈一致。

**Navigation 行的页面映射。** 虚拟键盘页首个「外观」分组只含主题入口（`THEME_SCREEN_KEY`，图标 `ic_baseline_palette_24`）；剪贴板页末尾追加剪贴板广播入口（`BROADCAST_SCREEN_KEY`，图标 `MiuixIcons.Promotions`，摘要复用广播开关说明）。两者均由 `FcitxComposeApp` 的 `onOpenSubpage` 映射到 `pushDetail(AppRoute.Theme)` 与 `pushDetail(AppRoute.Broadcast)`。数据二级页不在偏好分组内，由 `DataScreen` 承载浏览、导出、导入与 WebDAV 入口。

## Alternatives considered

**按控件类型给默认图标，特殊项再覆盖。** 新增偏好时无需传图标，但默认值把语义决策推迟到渲染层；两个同类型的偏好若语义不同（例如多种开关）只能靠覆盖，且无法从声明处看出最终图标。

**按键名前缀推断图标（如 `haptic_` 前缀用振动图标）。** 规则隐含在字符串命名里，改名或新增前缀即失效，声明处也看不出图标。

**子页在 `ManagedPrefsScreen` 内用本地状态递归渲染。** 无需新增路由，但返回不经过导航器，系统返回键与双栏栈都会错位。

**所有调校参数留在主分组。** 主页面被十余行低频项淹没，高频的时长与振幅不再突出。

## Consequences

- 新增或修改偏好项时必须在声明处给出 `icon`，编译期强制；渲染层不再有图标默认值。
- `PrefIcon` 只描述图标来源，不规定具体图形；图标选择是各偏好声明处的人工决策。
- `Navigation` 行没有对应偏好值，`titleString` 覆盖它以便设置搜索命中。
- 子页路由增加一条 `AppRoute` 分支与一个 `entry`；页面内不再需要子页状态。

## Testing

`./gradlew.bat :app:compileDebugKotlin` 通过（所有构造点都传入 `icon`）；`pnpm run verify-all` 通过；设置页与子页图标显示需设备走查。
