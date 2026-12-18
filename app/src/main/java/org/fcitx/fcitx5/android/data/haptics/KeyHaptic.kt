/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.data.haptics

/**
 * 按键触感种类。
 *
 * [strength] 是默认的种类强度上限（0..1），[sharpness] 是默认的「圆钝 ↔ 清脆」位置（0 最圆钝，1 最清脆）。
 * 实际值由 [HapticTuningProfile] 给出，用户可经偏好键 `haptic_<name>_strength` / `haptic_<name>_sharpness` 覆盖。
 */
enum class KeyHaptic(val strength: Float, val sharpness: Float) {
    /** 按键按下。 */
    Press(0.6f, 0.6f),

    /** 长按。 */
    LongPress(0.9f, 0.25f),

    /** 按键松开。 */
    KeyUp(0.3f, 0.9f),
    ;

    /** 偏好键前缀中的小写形式：`haptic_<id>_strength`、`haptic_<id>_sharpness`。 */
    val id: String get() = name.lowercase()

    companion object {
        /** 偏好键中的种类名到种类的映射，按 [id] 查找。 */
        fun byId(id: String): KeyHaptic? = entries.firstOrNull { it.id == id }
    }
}
