/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.data.haptics

/**
 * 一次按键触感在偏好里的输入：时长（0 = 系统常量）、振幅（0 = 系统默认）、种类强度与锐度。
 *
 * [strength] 与 [sharpness] 都取 0..1；取值来自 [HapticTuningProfile]，用户偏好可逐项覆盖。
 * [kind] 只在时长为 0 时决定交给系统的触感常量。
 */
data class HapticTuning(
    val kind: KeyHaptic,
    val durationMs: Int,
    val amplitude: Int,
    val strength: Float,
    val sharpness: Float,
)

/** 调校强度换算为调校点击效果的档位阈值。 */
data class HapticStrengthTiers(
    val clickFloor: Float = 0.4f,
    val heavyFloor: Float = 0.7f,
) {
    fun select(intensity: Float): TunedClick = when {
        intensity < clickFloor -> TunedClick.Tick
        intensity < heavyFloor -> TunedClick.Click
        else -> TunedClick.HeavyClick
    }
}

/** 规划马达播放时可改的全部参数；默认值即交付的手感。 */
data class HapticTuningProfile(
    val strength: Map<KeyHaptic, Float> = KeyHaptic.entries.associateWith { it.strength },
    val sharpness: Map<KeyHaptic, Float> = KeyHaptic.entries.associateWith { it.sharpness },
    val tiers: HapticStrengthTiers = HapticStrengthTiers(),
    val durationReferenceMs: Int = DurationReferenceMs,
    val tickScaleBoost: Float = 1.8f,
    val minPrimitiveScale: Float = 0.05f,
    val minDurationScale: Float = 0.35f,
    val tickSharpnessFloor: Float = 0.8f,
    val thudSharpnessCeiling: Float = 0.5f,
) {
    fun strengthOf(kind: KeyHaptic): Float = strength[kind] ?: kind.strength
    fun sharpnessOf(kind: KeyHaptic): Float = sharpness[kind] ?: kind.sharpness

    /** 生成 [kind] 在偏好时长与振幅下的输入。 */
    fun tuningFor(kind: KeyHaptic, durationMs: Int, amplitude: Int): HapticTuning =
        HapticTuning(kind, durationMs, amplitude, strengthOf(kind), sharpnessOf(kind))
}

/** 当前生效的调校档案：Android 侧把共享偏好里的覆盖项叠加在默认值上注册进来。 */
object HapticTuningStore {
    /** 取值来源；未注册时使用默认档案。 */
    var provider: (() -> HapticTuningProfile)? = null

    fun current(): HapticTuningProfile = provider?.invoke() ?: HapticTuningProfile()

    fun reset() { provider = null }
}
