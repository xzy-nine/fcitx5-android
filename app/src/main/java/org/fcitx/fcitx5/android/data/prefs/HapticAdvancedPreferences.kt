/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.data.prefs

import android.content.SharedPreferences
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.haptics.KeyHaptic
import org.fcitx.fcitx5.android.data.prefs.drawableIcon

/**
 * 高级触感配置子页的偏好：除按键时长与振幅外的全部调校参数。
 *
 * 每个参数各自独立成键，缺省取 [org.fcitx.fcitx5.android.data.haptics.HapticTuningProfile] 的默认值；
 * 读取经 [readHapticTuningProfile] 完成，本类只负责注册偏好与设置页行。
 */
class HapticAdvancedPreferences(sharedPreferences: SharedPreferences) :
    ManagedPreferenceCategory(R.string.button_haptic_advanced_title, sharedPreferences) {

    val pressStrength: ManagedPreference.PFloat
    val longPressStrength: ManagedPreference.PFloat
    val keyUpStrength: ManagedPreference.PFloat
    val pressSharpness: ManagedPreference.PFloat
    val longPressSharpness: ManagedPreference.PFloat
    val keyUpSharpness: ManagedPreference.PFloat
    val durationReferenceMs: ManagedPreference.PInt
    val tickBoost: ManagedPreference.PFloat
    val minPrimitiveScale: ManagedPreference.PFloat
    val minDurationScale: ManagedPreference.PFloat
    val tickSharpnessFloor: ManagedPreference.PFloat
    val thudSharpnessCeiling: ManagedPreference.PFloat
    val tunedClickFloor: ManagedPreference.PFloat
    val tunedHeavyFloor: ManagedPreference.PFloat

    init {
        val defaults = readHapticTuningProfile(sharedPreferences)
        pressStrength = float(
            R.string.button_haptic_press_strength, HapticTuningKeys.strengthKey(KeyHaptic.Press),
            defaults.strengthOf(KeyHaptic.Press), 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        longPressStrength = float(
            R.string.button_haptic_long_press_strength, HapticTuningKeys.strengthKey(KeyHaptic.LongPress),
            defaults.strengthOf(KeyHaptic.LongPress), 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        keyUpStrength = float(
            R.string.button_haptic_key_up_strength, HapticTuningKeys.strengthKey(KeyHaptic.KeyUp),
            defaults.strengthOf(KeyHaptic.KeyUp), 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        pressSharpness = float(
            R.string.button_haptic_press_sharpness, HapticTuningKeys.sharpnessKey(KeyHaptic.Press),
            defaults.sharpnessOf(KeyHaptic.Press), 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        longPressSharpness = float(
            R.string.button_haptic_long_press_sharpness, HapticTuningKeys.sharpnessKey(KeyHaptic.LongPress),
            defaults.sharpnessOf(KeyHaptic.LongPress), 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        keyUpSharpness = float(
            R.string.button_haptic_key_up_sharpness, HapticTuningKeys.sharpnessKey(KeyHaptic.KeyUp),
            defaults.sharpnessOf(KeyHaptic.KeyUp), 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        durationReferenceMs = int(
            R.string.button_haptic_duration_reference, HapticTuningKeys.REFERENCE_MS,
            defaults.durationReferenceMs, 1, 1000, "ms",
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        tickBoost = float(
            R.string.button_haptic_tick_boost, HapticTuningKeys.TICK_BOOST,
            defaults.tickScaleBoost, 0.1f, 4f, step = 0.1f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        minPrimitiveScale = float(
            R.string.button_haptic_min_primitive_scale, HapticTuningKeys.MIN_PRIMITIVE_SCALE,
            defaults.minPrimitiveScale, 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        minDurationScale = float(
            R.string.button_haptic_min_duration_scale, HapticTuningKeys.MIN_DURATION_SCALE,
            defaults.minDurationScale, 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        tickSharpnessFloor = float(
            R.string.button_haptic_tick_floor, HapticTuningKeys.TICK_FLOOR,
            defaults.tickSharpnessFloor, 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        thudSharpnessCeiling = float(
            R.string.button_haptic_thud_ceiling, HapticTuningKeys.THUD_CEILING,
            defaults.thudSharpnessCeiling, 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        tunedClickFloor = float(
            R.string.button_haptic_tuned_click_floor, HapticTuningKeys.TUNED_CLICK_FLOOR,
            defaults.tiers.clickFloor, 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        tunedHeavyFloor = float(
            R.string.button_haptic_tuned_heavy_floor, HapticTuningKeys.TUNED_HEAVY_FLOOR,
            defaults.tiers.heavyFloor, 0f, 1f, step = 0.05f, decimals = 2,
            icon = drawableIcon(R.drawable.mobile_vibrate)
        )
        groups = listOf(
            SubGroup(
                R.string.group_haptic_shape,
                listOf(
                    pressStrength.key,
                    longPressStrength.key,
                    keyUpStrength.key,
                    pressSharpness.key,
                    longPressSharpness.key,
                    keyUpSharpness.key,
                )
            ),
            SubGroup(
                R.string.group_haptic_scaling,
                listOf(
                    durationReferenceMs.key,
                    tickBoost.key,
                    minPrimitiveScale.key,
                    minDurationScale.key,
                )
            ),
            SubGroup(
                R.string.group_haptic_thresholds,
                listOf(
                    tickSharpnessFloor.key,
                    thudSharpnessCeiling.key,
                    tunedClickFloor.key,
                    tunedHeavyFloor.key,
                )
            ),
        )
    }

    companion object {
        /** 设置页入口行的页面标识；与偏好键命名空间隔离。 */
        const val SCREEN_KEY = "haptic_advanced"
    }
}