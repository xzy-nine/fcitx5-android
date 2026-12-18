/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.data.haptics

import kotlin.math.sqrt

/** 系统触感常量：[SystemConstant] 交给 `View.performHapticFeedback`，长度与强度由系统决定。 */
enum class SystemConstant {
    KeyboardTap,
    LongPress,
}

/** 马达自带的组合原语，长度由马达决定，可按强度缩放。 */
enum class PrimitiveEffect {
    /** 最轻、最清脆的点击。 */
    Tick,

    /** 标准点击。 */
    Click,

    /** 厚重、低沉的一击。 */
    Thud,
}

/** 马达调校过的系统点击效果，长度与强度固定。 */
enum class TunedClick {
    Tick,
    Click,
    HeavyClick,
}

/** 一次按键触感在给定马达上的播放方式。 */
sealed interface HapticPlan {

    /** 交给系统触感常量。 */
    data class System(val constant: SystemConstant) : HapticPlan

    /** 组合原语，[scale] 为 0..1 的强度。 */
    data class Primitive(val primitive: PrimitiveEffect, val scale: Float) : HapticPlan

    /** 调校效果，强度只体现在所选效果的档位上。 */
    data class Predefined(val click: TunedClick) : HapticPlan

    /** one-shot 脉冲，[amplitude] 为 null 表示系统默认强度。 */
    data class OneShot(val durationMs: Int, val amplitude: Int?) : HapticPlan
}

/** 马达能播放的触感层级。能力只描述设备实际探测到的结果，不含系统版本分支。 */
data class HapticCapabilities(
    val hasAmplitudeControl: Boolean,
    val primitives: Set<PrimitiveEffect>,
    val tunedClicks: Boolean,
)

/** 时长折算为强度时的满强度时长，ms。 */
const val DurationReferenceMs = 30

/**
 * 按种类默认值与马达能力决定播放方式；见 [planHaptic(HapticTuning, HapticCapabilities, HapticTuningProfile)]。
 */
fun planHaptic(
    kind: KeyHaptic,
    amplitude: Int,
    durationMs: Int,
    capabilities: HapticCapabilities,
): HapticPlan = planHaptic(
    HapticTuningProfile().tuningFor(kind, durationMs, amplitude),
    capabilities,
    HapticTuningProfile(),
)

/**
 * 按偏好输入 [tuning]、马达能力与调校档案 [profile] 决定播放方式。
 *
 * 时长为 0 交给系统触感常量。有组合原语时按原语播放，有调校效果时按效果档位播放，两者都按
 * 强度 × 振幅 × 时长的平方根折算强度；都没有时播放 one-shot：时长即脉冲长度，振幅为 0 或马达
 * 无振幅控制时取系统默认强度。
 */
fun planHaptic(
    tuning: HapticTuning,
    capabilities: HapticCapabilities,
    profile: HapticTuningProfile = HapticTuningProfile(),
): HapticPlan {
    val intensity = intensity(tuning, profile)
    if (tuning.durationMs <= 0) return HapticPlan.System(systemConstant(tuning.kind))
    if (capabilities.primitives.isNotEmpty()) {
        val primitive = primitive(tuning.sharpness, capabilities.primitives, profile)
        return HapticPlan.Primitive(primitive, primitiveScale(primitive, intensity, profile))
    }
    if (capabilities.tunedClicks) return HapticPlan.Predefined(profile.tiers.select(intensity))
    val effectiveAmplitude = tuning.amplitude.takeIf { it != 0 && capabilities.hasAmplitudeControl }
    return HapticPlan.OneShot(tuning.durationMs, effectiveAmplitude)
}

private fun systemConstant(kind: KeyHaptic): SystemConstant = when (kind) {
    KeyHaptic.LongPress -> SystemConstant.LongPress
    KeyHaptic.KeyUp, KeyHaptic.Press -> SystemConstant.KeyboardTap
}

/** 锐度选效果族：不支持的厚重原语退回标准点击。 */
private fun primitive(
    sharpness: Float,
    available: Set<PrimitiveEffect>,
    profile: HapticTuningProfile,
): PrimitiveEffect = when {
    sharpness >= profile.tickSharpnessFloor && PrimitiveEffect.Tick in available -> PrimitiveEffect.Tick
    sharpness < profile.thudSharpnessCeiling && PrimitiveEffect.Thud in available -> PrimitiveEffect.Thud
    else -> PrimitiveEffect.Click
}

/** 强度：种类强度上限 × 振幅（0 视为满强度）× 时长的平方根衰减。 */
private fun intensity(tuning: HapticTuning, profile: HapticTuningProfile): Float {
    val amplitudeFactor = if (tuning.amplitude <= 0) 1f else (tuning.amplitude / 255f).coerceIn(0f, 1f)
    val durationFactor = sqrt(tuning.durationMs / profile.durationReferenceMs.toFloat())
        .coerceIn(profile.minDurationScale, 1f)
    return (tuning.strength.coerceIn(0f, 1f) * amplitudeFactor * durationFactor).coerceIn(0f, 1f)
}

/** 组合原语的 tick 在满刻度处本身偏弱，按固定倍数补足。 */
private fun primitiveScale(primitive: PrimitiveEffect, intensity: Float, profile: HapticTuningProfile): Float {
    val boost = if (primitive == PrimitiveEffect.Tick) profile.tickScaleBoost else 1f
    return (intensity * boost).coerceIn(profile.minPrimitiveScale, 1f)
}