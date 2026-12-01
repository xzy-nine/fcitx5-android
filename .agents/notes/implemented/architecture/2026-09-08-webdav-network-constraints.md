# Agent Note: WebDAV 与网络访问的线程、权限与客户端约束

Status: implemented

## Problem

`github.xzynine.webdav` 底层用 OkHttp 同步 `execute()`，在主线程调用会抛 `NetworkOnMainThreadException`，其 `message` 为 null，UI 只显示兜底文案「操作失败」，看不出真实原因。

Android 17 的 `ACCESS_LOCAL_NETWORK` 是拆分权限，只在 `targetSdk = 37` 下生效。目标 SDK 小于 37 时凭 `INTERNET` 隐式获得局域网访问权，声明该权限无意义，`LocalNetworkPermission.isGranted()` 直接返回 true。未授权时表现为静默 TCP 超时，而非明确报错。

权限请求框只能从 Activity 或 Compose 弹出，后台链路与引擎侧没有可用的 Activity 上下文。OkHttp 4.x 没有 `fastFallback`，同域名某个 IP 或 IPv6 不可达时只能逐个解析地址各等满 `connectTimeout`，表现为 `SocketTimeoutException`，而 `curl` 访问同一 URL 秒开，容易被误判成设备网络问题。

## Decision

`WebDavSyncEngine` 的每个公开 suspend 方法都用 `withContext(Dispatchers.IO)`。`Versions.targetSdk` 与子模块清单的 `ACCESS_LOCAL_NETWORK` 声明成对存在，单独改任一侧都测不出效果。

请求入口只在 Activity 或 Compose：`WebDavSyncScreen` 各网络入口走 `rememberLocalNetworkPermissionGate().ensure(url)`。后台链路（`AutoDictSync` 的自动上传与下载）在显式判断 `LocalNetworkGuard.isDenied()` 后静默跳过，不调用 `ensure()`。引擎侧 `LocalNetworkGuard.require()` 抛出的 `LocalNetworkPermissionRequiredException` 在 `listRemotePrefs` 与 `listRemoteDictFiles` 里必须重新抛出，否则 `runCatching` 会把权限错误当成「云端没有备份」，界面显示「已是最新」而不提示授权。

HTTP 客户端锁定 OkHttp 5.x（`libs.okhttp = 5.4.0`），语音在线 provider（火山、MiMo）与 WebDAV 共用。

## Alternatives considered

**把 WebDAV 调用留在主线程。** 会抛 `message` 为 null 的 `NetworkOnMainThreadException`，只显示兜底文案。

**后台链路也调用 `ensure()` 请求权限。** 后台没有 Activity 上下文，弹不出权限框。

**在 `listRemotePrefs` / `listRemoteDictFiles` 吞掉权限异常。** 会显示「已是最新」而不提示授权，用户无法知道需要授权。

**退回 OkHttp 4.12.0。** 缺少 `fastFallback`，某个 IP 或 IPv6 不可达时会等满 `connectTimeout`，表现为超时而不提示原因。

## Consequences

网络调用统一在 IO 线程执行，权限前置条件与请求入口绑定 UI 层。未授权时仍是静默超时，排查需先确认权限。HTTP 客户端固定 5.x，依赖其 `fastFallback` 规避单地址不可达的长时间等待。
