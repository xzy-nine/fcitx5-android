# Agent Note: 语音平台扩展方式与录音权限入口

Status: implemented

## Problem

在线语音平台没有插件框架。若在运行时引入 `assets/plugins` 或 Lua 脚本层，会引入动态代码加载与额外的生命周期管理，而这些平台是固定的内置实现。

`FcitxInputMethodService` 是 Service，没有 Activity 上下文，无法直接申请运行时权限。在 IME 里直接调用 `requestPermissions` 不会得到可用的授权结果。

## Decision

新增在线平台等于写一个 `OnlineAsrProvider` 实现（声明 id、名称、`streamsAudio`、`streamsText`、`isConfigured`、`settings()`、`newSession()`）并在 `OnlineAsrRegistry.providers` 注册一项，设置页与配置表单自动渲染其字段。不引入运行期脚本层。

录音权限经透明中转的 `VoicePermissionActivity` 申请，结果写入 `VoicePermissionState` 这个同进程 StateFlow，IME 面板据此刷新，不在 IME 里直接 `requestPermissions`。

## Alternatives considered

**用 `assets/plugins` 或 Lua 实现在线平台。** 会引入运行期脚本层与动态代码加载，内置 provider 不需要。

**在 IME Service 里直接 `requestPermissions`。** Service 没有 Activity 上下文，授权结果不可用。

## Consequences

扩展在线平台只需实现接口并注册，配置 UI 自动跟随描述符生成。权限流程经独立 Activity，结果通过同进程 StateFlow 传递，IME 面板可据此刷新。
