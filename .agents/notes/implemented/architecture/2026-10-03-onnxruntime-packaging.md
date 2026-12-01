# Agent Note: 语音 ONNX runtime 的单一来源与打包

Status: implemented

## Problem

离线语音用官方 sherpa-onnx AAR（`app/libs/sherpa-onnx-1.13.8.aar`，Apache-2.0）。该 AAR 自带各 ABI 的 `libonnxruntime.so` 与 `libsherpa-onnx-{jni,c-api}.so`，并把后者链接到 `VERS_1.28.2`。若直接引入，包内会出现多份 runtime，且链接目标版本不匹配。

`packaging { jniLibs { excludes += "**/libonnxruntime.so" } }` 不区分来源，会把唯一一份 runtime 也排掉，实测 APK 里 0 份，语音启动即 `UnsatisfiedLinkError`。

## Decision

`libonnxruntime.so` 由 `ai.onnxruntime` 提供，语音只保留一份。`sherpa-ort-align` 插件（`build-logic/convention/.../SherpaOrtAlignPlugin.kt`）在构建期产出打过补丁的 AAR 副本：摘掉其自带的 `libonnxruntime.so`，把 `libsherpa-onnx-{jni,c-api}.so` 的 ELF 版本需求从 `VERS_1.28.2` 改写到 `VERS_1.28.0`，使其链接到 `com.microsoft.onnxruntime:onnxruntime-android`（`libs.onnxruntime.android`）提供的 runtime。app 侧用 `implementation(files(<stripped aar>))` 引入该副本，不用 CMake `IMPORTED` 目标。

打包用 `pickFirsts += "**/libonnxruntime.so"` 兜底，不用 `excludes`。`libs.versions.toml` 的 `onnxruntimeAndroid` 与插件里的 `toTag`（`VERS_1.28.0`）必须对齐。验证方式是 `unzip -l app-debug.apk | grep libonnxruntime` 必须看到恰好 1 份 `libonnxruntime.so` 与 1 份 `libonnxruntime4j_jni.so`。

## Alternatives considered

**直接用 sherpa-onnx AAR 自带的 runtime。** 会引入多份 `libonnxruntime.so` 且链接目标版本不匹配。

**用 `jniLibs { excludes += "**/libonnxruntime.so" }` 去重。** 不区分来源，会把唯一一份也排掉，语音启动即 `UnsatisfiedLinkError`。

**保留手写 ONNX 引擎的 runtime。** 手写引擎已移除，该依赖的 Java API 已无使用者，只留唯一一份 runtime 即可。

## Consequences

runtime 来源唯一，链接版本由构建期插件统一改写并锁定。升级 AAR 时必须同步改文件名、插件常量、Gradle 依赖与 `NOTICE.md`；该二进制 47.8 MB，接近 GitHub 单文件 50 MB 警告线。版本不对齐会在真机上 `UnsatisfiedLinkError`。
