/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.data.prefs

import android.content.SharedPreferences
import org.fcitx.fcitx5.android.data.haptics.HapticStrengthTiers
import org.fcitx.fcitx5.android.data.haptics.HapticTuningProfile
import org.fcitx.fcitx5.android.data.haptics.HapticTuningStore
import org.fcitx.fcitx5.android.data.haptics.KeyHaptic


/**
 * 触感调校偏好的键名与读取。
 *
 * 每个可调量一个键，缺省时取 [HapticTuningProfile] 的默认值；键值域内的偏差在读取时钳制。读取不写回，
 * 因此升级与备份恢复后旧键值原样保留并参与换算。
 */
internal object HapticTuningKeys {
    const val REFERENCE_MS = "haptic_tune_duration_reference_ms"
    const val TICK_BOOST = "haptic_tune_tick_scale_boost"
    const val MIN_PRIMITIVE_SCALE = "haptic_tune_min_primitive_scale"
    const val MIN_DURATION_SCALE = "haptic_tune_min_duration_scale"
    const val TICK_FLOOR = "haptic_tune_tick_sharpness_floor"
    const val THUD_CEILING = "haptic_tune_thud_sharpness_ceiling"
    const val TUNED_CLICK_FLOOR = "haptic_tune_tuned_click_floor"
    const val TUNED_HEAVY_FLOOR = "haptic_tune_tuned_heavy_floor"

    fun strengthKey(kind: KeyHaptic) = "haptic_${kind.id}_strength"
    fun sharpnessKey(kind: KeyHaptic) = "haptic_${kind.id}_sharpness"

    /** 全量键名，供注册与变更监听。 */
    val all: List<String> = buildList {
        add(REFERENCE_MS)
        add(TICK_BOOST)
        add(MIN_PRIMITIVE_SCALE)
        add(MIN_DURATION_SCALE)
        add(TICK_FLOOR)
        add(THUD_CEILING)
        add(TUNED_CLICK_FLOOR)
        add(TUNED_HEAVY_FLOOR)
        KeyHaptic.entries.forEach { add(strengthKey(it)); add(sharpnessKey(it)) }
    }
}

/** 把共享偏好里的覆盖项叠加到默认档案上；缺省与越界值取默认或钳制到合法区间。 */
internal fun readHapticTuningProfile(prefs: SharedPreferences): HapticTuningProfile {
    val defaults = HapticTuningProfile()
    fun float(key: String, default: Float, range: ClosedFloatingPointRange<Float>): Float =
        runCatching {
            when (val v = prefs.all[key]) {
                is Float -> v
                is Int -> v.toFloat()
                is Long -> v.toFloat()
                else -> default
            }
        }.getOrDefault(default).coerceIn(range)

    fun int(key: String, default: Int, range: IntRange) =
        runCatching { prefs.getInt(key, default) }.getOrDefault(default).coerceIn(range)

    return HapticTuningProfile(
        strength = KeyHaptic.entries.associateWith {
            float(HapticTuningKeys.strengthKey(it), defaults.strengthOf(it), 0f..1f)
        },
        sharpness = KeyHaptic.entries.associateWith {
            float(HapticTuningKeys.sharpnessKey(it), defaults.sharpnessOf(it), 0f..1f)
        },
        tiers = HapticStrengthTiers(
            clickFloor = float(HapticTuningKeys.TUNED_CLICK_FLOOR, defaults.tiers.clickFloor, 0f..1f),
            heavyFloor = float(HapticTuningKeys.TUNED_HEAVY_FLOOR, defaults.tiers.heavyFloor, 0f..1f),
        ),
        durationReferenceMs = int(HapticTuningKeys.REFERENCE_MS, defaults.durationReferenceMs, 1..1000),
        tickScaleBoost = float(HapticTuningKeys.TICK_BOOST, defaults.tickScaleBoost, 0.1f..4f),
        minPrimitiveScale = float(HapticTuningKeys.MIN_PRIMITIVE_SCALE, defaults.minPrimitiveScale, 0f..1f),
        minDurationScale = float(HapticTuningKeys.MIN_DURATION_SCALE, defaults.minDurationScale, 0f..1f),
        tickSharpnessFloor = float(HapticTuningKeys.TICK_FLOOR, defaults.tickSharpnessFloor, 0f..1f),
        thudSharpnessCeiling = float(HapticTuningKeys.THUD_CEILING, defaults.thudSharpnessCeiling, 0f..1f),
    )
}

/** 以共享偏好为取值来源注册到 [HapticTuningStore]，使播放端在每次播放时读到最新档案。 */
internal fun installHapticTuning(prefs: SharedPreferences) {
    HapticTuningStore.provider = { readHapticTuningProfile(prefs) }
}