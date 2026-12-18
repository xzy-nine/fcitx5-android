/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.utils

import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.annotation.RequiresApi
import org.fcitx.fcitx5.android.data.haptics.HapticCapabilities
import org.fcitx.fcitx5.android.data.haptics.HapticPlan
import org.fcitx.fcitx5.android.data.haptics.HapticTuningStore
import org.fcitx.fcitx5.android.data.haptics.KeyHaptic
import org.fcitx.fcitx5.android.data.haptics.PrimitiveEffect
import org.fcitx.fcitx5.android.data.haptics.SystemConstant
import org.fcitx.fcitx5.android.data.haptics.TunedClick
import org.fcitx.fcitx5.android.data.haptics.planHaptic

/**
 * 按键触感的播放端：探测马达能力，把 [planHaptic] 的结果交给系统振动服务。
 *
 * 跟随系统时振动声明为触感用途，系统按触感强度缩放，并在关闭触感时一并关闭；强制开启时声明为物理
 * 模拟用途，系统不据触感开关屏蔽它。设备没有振动马达时不播放。
 */
internal object HapticPlayer {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            appContext.getSystemService(Vibrator::class.java)
        }
    }

    private val capabilities: HapticCapabilities by lazy {
        val motor = vibrator
        HapticCapabilities(
            hasAmplitudeControl = motor != null && motor.hasAmplitudeControl(),
            primitives = when {
                motor == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> emptySet()
                else -> primitives(motor)
            },
            tunedClicks = when {
                motor == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R -> false
                else -> tunedClicks(motor)
            }
        )
    }

    /**
     * 播放 [kind]，[amplitude] 与 [durationMs] 取自按键偏好；[force] 为 true 表示不跟随系统触感设置。
     */
    fun play(view: View, kind: KeyHaptic, amplitude: Int, durationMs: Int, force: Boolean) {
        val profile = HapticTuningStore.current()
        val tuning = profile.tuningFor(kind, durationMs, amplitude)
        when (val plan = planHaptic(tuning, capabilities, profile)) {
            is HapticPlan.System -> view.performHapticFeedback(plan.constant.hapticConstant, flags(force))
            is HapticPlan.Primitive ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) vibrate(composition(plan), force)

            is HapticPlan.Predefined ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) vibrate(predefined(plan), force)

            is HapticPlan.OneShot -> vibrate(oneShot(plan), force)
        }
    }

    /** 支持的基础原语；缺少 tick 或 click 时返回空集，退回 one-shot 播放。 */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun primitives(vibrator: Vibrator): Set<PrimitiveEffect> {
        val ids = mapOf(
            PrimitiveEffect.Tick to VibrationEffect.Composition.PRIMITIVE_TICK,
            PrimitiveEffect.Click to VibrationEffect.Composition.PRIMITIVE_CLICK,
            PrimitiveEffect.Thud to VibrationEffect.Composition.PRIMITIVE_THUD,
        )
        val supported = ids.filterValues { vibrator.arePrimitivesSupported(it).firstOrNull() == true }.keys
        return if (PrimitiveEffect.Tick in supported && PrimitiveEffect.Click in supported) supported else emptySet()
    }

    /** 系统调校过的点击效果；三项都支持才用，缺项时退回 one-shot，强度与时长仍可调。 */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun tunedClicks(vibrator: Vibrator): Boolean = vibrator.areEffectsSupported(
        VibrationEffect.EFFECT_TICK,
        VibrationEffect.EFFECT_CLICK,
        VibrationEffect.EFFECT_HEAVY_CLICK,
    ).all { it == Vibrator.VIBRATION_EFFECT_SUPPORT_YES }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun predefined(plan: HapticPlan.Predefined): VibrationEffect =
        VibrationEffect.createPredefined(plan.click.effectId)

    @RequiresApi(Build.VERSION_CODES.S)
    private fun composition(plan: HapticPlan.Primitive): VibrationEffect =
        VibrationEffect.startComposition()
            .addPrimitive(plan.primitive.primitiveId, plan.scale)
            .compose()

    private fun oneShot(plan: HapticPlan.OneShot): VibrationEffect =
        VibrationEffect.createOneShot(
            plan.durationMs.toLong(),
            plan.amplitude ?: VibrationEffect.DEFAULT_AMPLITUDE
        )

    private fun vibrate(effect: VibrationEffect, force: Boolean) {
        val motor = vibrator?.takeIf { it.hasVibrator() } ?: return
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                motor.vibrate(effect, attributes(force))

            force -> motor.vibrate(effect)
            else -> {
                @Suppress("DEPRECATION")
                motor.vibrate(effect, TouchAttributes)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun attributes(force: Boolean): VibrationAttributes = VibrationAttributes.createForUsage(
        if (force) VibrationAttributes.USAGE_PHYSICAL_EMULATION else VibrationAttributes.USAGE_TOUCH
    )

    private fun flags(force: Boolean): Int {
        @Suppress("DEPRECATION") var flags = HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        if (force) {
            @Suppress("DEPRECATION")
            flags = flags or HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
        }
        return flags
    }

    private val SystemConstant.hapticConstant: Int
        get() = when (this) {
            SystemConstant.KeyboardTap -> HapticFeedbackConstants.KEYBOARD_TAP
            SystemConstant.LongPress -> HapticFeedbackConstants.LONG_PRESS
        }

    private val TunedClick.effectId: Int
        get() = when (this) {
            TunedClick.Tick -> VibrationEffect.EFFECT_TICK
            TunedClick.Click -> VibrationEffect.EFFECT_CLICK
            TunedClick.HeavyClick -> VibrationEffect.EFFECT_HEAVY_CLICK
        }

    @get:RequiresApi(Build.VERSION_CODES.S)
    private val PrimitiveEffect.primitiveId: Int
        get() = when (this) {
            PrimitiveEffect.Tick -> VibrationEffect.Composition.PRIMITIVE_TICK
            PrimitiveEffect.Click -> VibrationEffect.Composition.PRIMITIVE_CLICK
            PrimitiveEffect.Thud -> VibrationEffect.Composition.PRIMITIVE_THUD
        }

    /** Android 13 之前，振动用途取自音频属性；sonification 与系统触感反馈同组。 */
    private val TouchAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

}