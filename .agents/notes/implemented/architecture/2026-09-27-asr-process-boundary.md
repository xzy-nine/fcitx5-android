# Agent Note: :asr 进程与主进程子系统的隔离

Status: implemented

## Problem

内置语音识别跑在 `android:process=":asr"` 的独立进程，该进程只做 dlopen 与读模型文件。`FcitxApplication.onCreate` 里的 `getProcessName().endsWith(":asr")` 早退守卫若被删除，会在 `:asr` 进程里初始化 `ClipboardManager`（Room）与 `AutoDictSync`（网络同步），造成多进程同开 Room 或凭空后台同步。

`:asr` 没有 `AppPrefs`。AIDL 的 `startAsr` 与 `prepareAsr` 若传 modelDir 让服务自己读偏好或猜家族，判错会让原生构造函数走 `_Exit` 直接杀掉 `:asr`。

## Decision

保留 `FcitxApplication.onCreate` 的 `:asr` 早退守卫，`:asr` 进程不碰主进程的 Room、偏好与网络同步组件。家族、角色到文件的绝对路径与多语参数由 app 侧 `VoiceModelStore.resolve()` 判定并解析，AIDL 只传已判定的结果，不传 modelDir。家族判不出时拒绝（`VoiceModelClassifier.Result.Unknown`），不做运行期试错回退。

## Alternatives considered

**删掉早退守卫让初始化统一。** 会在 `:asr` 里初始化 Room 与网络同步，导致多进程同开数据库或凭空后台同步。

**AIDL 传 modelDir，在 `:asr` 里读偏好并判断家族。** `:asr` 没有 `AppPrefs`，且家族判错会触发 `_Exit` 杀进程。

**家族判不出时运行期试错回退。** 原生构造失败即 `_Exit`，无法回退，只能事前拒绝。

## Consequences

`:asr` 保持单职责，不引入主进程子系统。家族判定集中在 app 侧，AIDL 契约传递判定结果，要求 `VoiceModelStore.resolve()` 在 IO 线程调用：`metadata_props` 在 protobuf 里排在 `graph` 之后，读取它要顺序跳过整个 onnx，因此判定是 IO 密集的。市场页的 `isReady` 只做文件形状判定。未知家族被拒绝，不会误构造原生引擎。
