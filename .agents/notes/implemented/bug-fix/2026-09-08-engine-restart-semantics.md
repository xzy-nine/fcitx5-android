# Agent Note: 引擎重启与词库恢复的进程重建

Status: implemented

## Problem

词库或表格导入必须在引擎不覆盖数据的前提下进行。分步调用 `stopFcitx()` 与 `startFcitx()` 时，两者都不持 `FcitxDaemon` 的锁，中间任意 `connect()` 都会抢先 `start()`，使引擎在词库被覆盖期间仍在运行，表现为按键有反应但无法上屏，只能重启应用。

WebDAV 恢复词库后，即使引擎侧已完全重启（`ReadyEvent` 正常），IME 与引擎之间的连接状态仍不会复位，按键有触摸反馈但 JNI 侧收不到任何输入事件。只重启引擎不能恢复输入。

## Decision

重启 fcitx 统一走 `FcitxDaemon.restartFcitx()`，它在锁内原子完成 stop 与 start。词库与表格导入都用它。只有整体用户数据导入用 `stopFcitx()`，且随后必须重启进程。

WebDAV 恢复词库后必须重启进程。手动「下载并恢复词库」成功后走 `AppUtil.showRestartNotification` 加 `exit`，与偏好恢复一致。`AutoDictSync` 自动恢复同样重建进程，但只在键盘隐藏时：退出前复查两次（恢复后与延迟 1 秒），任一次可见就放弃本次重启，且只调用 `AppUtil.exit()`，不发通知、不启动界面。

## Alternatives considered

**分步调用 `stopFcitx()` 与 `startFcitx()`。** 两者都不持 `FcitxDaemon` 的锁，中间的 `connect()` 会抢先 `start()`，让引擎在数据覆盖期间运行。

**词库恢复后只调用 `restartFcitx()`。** 引擎侧虽已就绪，IME 与引擎的连接状态不会复位，输入仍然失效。

**`AutoDictSync` 恢复后立即重启进程。** 键盘可见时重启会打断用户输入，因此改为两次复查、只在隐藏时退出。

## Consequences

词库与表格导入获得原子重启，不再因并发 `connect()` 在覆盖数据期间运行引擎。词库恢复的代价是必须重建进程：手动路径发通知由用户确认，自动路径只在键盘隐藏时静默退出，用户会经历一次应用重启。

## Related

- [事件排空循环必须活到取消为止](2026-11-21-event-loop-liveness.md)
- [维护态与展示状态同步退出](2026-12-01-maintenance-state-recovery.md)
