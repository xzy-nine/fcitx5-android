/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.utils

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log

private const val TAG = "VibratorCompat"

// MIUI 线性马达效果 ID，供 MiuiHapticFeedbackUtil.performHapticFeedback 使用。
// 取值与小米定制输入法的 MIUI_KEYBOARD / MIUI_FLICK / MIUI_TAP_NORMAL 一致。
private const val MIUI_KEYBOARD_TAP = 0x1000000F
private const val MIUI_KEYBOARD_LONG_PRESS = 0x10000003
private const val MIUI_KEYBOARD_TAP_LIGHT = 0x10000001

/**
 * MIUI 线性马达效果封装。miui.util.HapticFeedbackUtil 不属于公开 Android SDK，
 * 因此通过反射检测并调用；任何一步失败都返回不可用，让调用方回退标准振动 API。
 */
@SuppressLint("PrivateApi")
internal object MiuiHapticFeedback {
    private val utilClass: Class<*>? by lazy {
        runCatching { Class.forName("miui.util.HapticFeedbackUtil") }
            .onFailure { Log.i(TAG, "MIUI 线性马达接口不可用", it) }
            .getOrNull()
    }

    private val supported: Boolean by lazy {
        val clazz = utilClass ?: return@lazy false
        val method = runCatching {
            clazz.getMethod("isSupportLinearMotorVibrate", Int::class.javaPrimitiveType)
        }.getOrNull() ?: return@lazy false
        runCatching {
            (method.invoke(null, MIUI_KEYBOARD_TAP) as? Boolean) == true
        }.getOrDefault(false)
    }

    private val performMethod: java.lang.reflect.Method? by lazy {
        val clazz = utilClass ?: return@lazy null
        runCatching {
            clazz.getMethod(
                "performHapticFeedback",
                Int::class.javaPrimitiveType,
                Double::class.javaPrimitiveType,
                String::class.java
            )
        }.getOrNull()
    }

    private var instance: Any? = null

    internal val available: Boolean
        get() = supported && performMethod != null

    internal fun install(context: Context): Boolean {
        if (!available) return false
        if (instance != null) return true
        val clazz = utilClass ?: return false
        instance = runCatching {
            clazz.getConstructor(Context::class.java, Boolean::class.javaPrimitiveType)
                .newInstance(context, true)
        }.getOrElse {
            Log.w(TAG, "无法创建 MIUI 线性马达反馈实例", it)
            null
        }
        return instance != null
    }

    /**
     * 按 [0.0, 1.0] 的 [intensity] 触发线性马达效果。
     * 平台不支持或系统 API 拒绝时返回 false，由调用方回退标准振动 API。
     */
    internal fun perform(effectId: Int, intensity: Double): Boolean {
        val target = instance ?: return false
        val method = performMethod ?: return false
        return runCatching {
            method.invoke(target, effectId, intensity, "USAGE_PHYSICAL_EMULATION") as? Boolean == true
        }.getOrDefault(false)
    }

    internal fun effectId(longPress: Boolean, keyUp: Boolean): Int = when {
        longPress -> MIUI_KEYBOARD_LONG_PRESS
        keyUp -> MIUI_KEYBOARD_TAP_LIGHT
        else -> MIUI_KEYBOARD_TAP
    }
}
