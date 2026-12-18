/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.data.haptics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticPlanTest {

    private fun composed() = HapticCapabilities(
        hasAmplitudeControl = true,
        primitives = setOf(PrimitiveEffect.Tick, PrimitiveEffect.Click, PrimitiveEffect.Thud),
        tunedClicks = true,
    )

    private fun tuned() = HapticCapabilities(
        hasAmplitudeControl = true,
        primitives = emptySet(),
        tunedClicks = true,
    )

    private fun oneShotMotor(hasAmplitudeControl: Boolean = true) = HapticCapabilities(
        hasAmplitudeControl = hasAmplitudeControl,
        primitives = emptySet(),
        tunedClicks = false,
    )

    private fun primitive(plan: HapticPlan) = plan as HapticPlan.Primitive

    @Test
    fun zeroDurationDefersToSystemConstants() {
        val motor = composed()
        assertEquals(HapticPlan.System(SystemConstant.KeyboardTap), planHaptic(KeyHaptic.Press, 255, 0, motor))
        assertEquals(HapticPlan.System(SystemConstant.LongPress), planHaptic(KeyHaptic.LongPress, 255, 0, motor))
        // 松开按键走系统轻点：Android 8.1 起 KEYBOARD_RELEASE 与 KEYBOARD_TAP 同值，不再按版本区分
        assertEquals(HapticPlan.System(SystemConstant.KeyboardTap), planHaptic(KeyHaptic.KeyUp, 255, 0, motor))
    }


    @Test
    fun primitivesFollowKindSharpness() {
        val motor = composed()
        assertEquals(PrimitiveEffect.Click, primitive(planHaptic(KeyHaptic.Press, 255, 30, motor)).primitive)
        assertEquals(PrimitiveEffect.Thud, primitive(planHaptic(KeyHaptic.LongPress, 255, 24, motor)).primitive)
        assertEquals(PrimitiveEffect.Tick, primitive(planHaptic(KeyHaptic.KeyUp, 255, 30, motor)).primitive)
    }

    @Test
    fun missingThudFallsBackToClick() {
        val motor = composed().copy(primitives = setOf(PrimitiveEffect.Tick, PrimitiveEffect.Click))
        assertEquals(PrimitiveEffect.Click, primitive(planHaptic(KeyHaptic.LongPress, 255, 30, motor)).primitive)
    }

    @Test
    fun primitiveScaleCombinesKindAmplitudeAndDuration() {
        val motor = composed()
        assertEquals(0.6f, primitive(planHaptic(KeyHaptic.Press, 255, 30, motor)).scale, 1e-4f)

        val halfAmplitude = primitive(planHaptic(KeyHaptic.Press, 128, 30, motor))
        assertEquals(0.6f * 128 / 255f, halfAmplitude.scale, 1e-4f)

        val longPress = primitive(planHaptic(KeyHaptic.LongPress, 255, 24, motor))
        assertEquals(0.9f * 0.8944f, longPress.scale, 1e-3f)
    }

    @Test
    fun tickIsBoosted() {
        val motor = composed()
        assertEquals(0.54f, primitive(planHaptic(KeyHaptic.KeyUp, 255, 30, motor)).scale, 1e-4f)
        assertEquals(0.3f * 128 / 255f * 1.8f, primitive(planHaptic(KeyHaptic.KeyUp, 128, 30, motor)).scale, 1e-4f)
    }

    @Test
    fun durationBelowReferenceWeakensAndAboveDoesNotStrengthen() {
        val motor = composed()
        assertEquals(0.6f * 0.4082f, primitive(planHaptic(KeyHaptic.Press, 255, 5, motor)).scale, 1e-3f)
        assertEquals(0.6f * 0.35f, primitive(planHaptic(KeyHaptic.Press, 255, 1, motor)).scale, 1e-4f)
        assertEquals(0.6f, primitive(planHaptic(KeyHaptic.Press, 255, 100, motor)).scale, 1e-4f)
    }

    @Test
    fun zeroAmplitudeMeansFullStrength() {
        val motor = composed()
        assertEquals(0.6f, primitive(planHaptic(KeyHaptic.Press, 0, 30, motor)).scale, 1e-4f)
    }

    @Test
    fun scaleNeverDropsBelowFloor() {
        val plan = primitive(planHaptic(KeyHaptic.Press, 10, 30, composed()))
        assertTrue(plan.scale >= 0.05f)
    }

    @Test
    fun tunedClicksFollowKindAndStrength() {
        val motor = tuned()
        assertEquals(HapticPlan.Predefined(TunedClick.Click), planHaptic(KeyHaptic.Press, 255, 30, motor))
        assertEquals(HapticPlan.Predefined(TunedClick.HeavyClick), planHaptic(KeyHaptic.LongPress, 255, 24, motor))
        assertEquals(HapticPlan.Predefined(TunedClick.Tick), planHaptic(KeyHaptic.KeyUp, 255, 30, motor))
    }

    @Test
    fun tunedClicksStepDownWithAmplitudeAndDuration() {
        val motor = tuned()
        assertEquals(HapticPlan.Predefined(TunedClick.Tick), planHaptic(KeyHaptic.Press, 128, 30, motor))
        assertEquals(HapticPlan.Predefined(TunedClick.Tick), planHaptic(KeyHaptic.Press, 255, 5, motor))
    }

    @Test
    fun oneShotKeepsPreferenceDurationAndAmplitude() {
        val plan = planHaptic(KeyHaptic.Press, 200, 30, oneShotMotor()) as HapticPlan.OneShot
        assertEquals(30, plan.durationMs)
        assertEquals(200, plan.amplitude)
    }

    @Test
    fun motorWithoutAmplitudeControlIgnoresAmplitudePreference() {
        val plan = planHaptic(KeyHaptic.LongPress, 200, 24, oneShotMotor(hasAmplitudeControl = false)) as HapticPlan.OneShot
        assertEquals(24, plan.durationMs)
        assertNull(plan.amplitude)
    }

    @Test
    fun zeroAmplitudeUsesDefaultStrengthInOneShot() {
        val plan = planHaptic(KeyHaptic.Press, 0, 30, oneShotMotor()) as HapticPlan.OneShot
        assertNull(plan.amplitude)
    }

    @Test
    fun profileStrengthOverrideChangesScale() {
        val profile = HapticTuningProfile(
            strength = mapOf(KeyHaptic.Press to 0.5f),
        )
        val tuning = profile.tuningFor(KeyHaptic.Press, 30, 255)
        val plan = planHaptic(tuning, composed(), profile)
        assertEquals(0.5f, primitive(plan).scale, 1e-4f)
        // 未覆盖的种类保持默认强度
        assertEquals(0.9f, profile.strengthOf(KeyHaptic.LongPress), 1e-4f)
    }

    @Test
    fun profileSharpnessOverrideSwitchesPrimitiveFamily() {
        val profile = HapticTuningProfile(sharpness = mapOf(KeyHaptic.Press to 0.95f))
        val tuning = profile.tuningFor(KeyHaptic.Press, 30, 255)
        assertEquals(PrimitiveEffect.Tick, primitive(planHaptic(tuning, composed(), profile)).primitive)

        val round = HapticTuningProfile(sharpness = mapOf(KeyHaptic.Press to 0.2f))
        val roundTuning = round.tuningFor(KeyHaptic.Press, 30, 255)
        assertEquals(PrimitiveEffect.Thud, primitive(planHaptic(roundTuning, composed(), round)).primitive)
    }

    @Test
    fun profileTiersOverrideTunedClicks() {
        val profile = HapticTuningProfile(tiers = HapticStrengthTiers(clickFloor = 0.2f, heavyFloor = 0.5f))
        // Press 满强度 0.6：默认档位落 click，改阈值后落到 heavy click；振幅 128 时回落到 tick
        assertEquals(HapticPlan.Predefined(TunedClick.Click), planHaptic(HapticTuningProfile().tuningFor(KeyHaptic.Press, 30, 255), tuned()))
        assertEquals(HapticPlan.Predefined(TunedClick.HeavyClick), planHaptic(profile.tuningFor(KeyHaptic.Press, 30, 255), tuned(), profile))
        assertEquals(HapticPlan.Predefined(TunedClick.Click), planHaptic(profile.tuningFor(KeyHaptic.Press, 30, 128), tuned(), profile))
    }

    @Test
    fun profileReferenceAndBoostAdjustScaling() {
        val profile = HapticTuningProfile(durationReferenceMs = 60, tickScaleBoost = 1.0f)
        val press = planHaptic(profile.tuningFor(KeyHaptic.Press, 30, 255), composed(), profile)
        assertEquals(0.6f * kotlin.math.sqrt(0.5f), primitive(press).scale, 1e-4f)

        // tickScaleBoost 关掉补偿后，keyUp tick 只剩自身强度
        assertEquals(0.3f * kotlin.math.sqrt(0.5f), primitive(planHaptic(profile.tuningFor(KeyHaptic.KeyUp, 30, 255), composed(), profile)).scale, 1e-4f)

        // 默认 1.8 倍补偿乘在折半后的强度上，不被上限顶到 1
        val defaultBoost = HapticTuningProfile(durationReferenceMs = 60, tickScaleBoost = 1.8f)
        assertEquals(
            0.3f * kotlin.math.sqrt(0.5f) * 1.8f,
            primitive(planHaptic(defaultBoost.tuningFor(KeyHaptic.KeyUp, 30, 255), composed(), defaultBoost)).scale,
            1e-4f,
        )
    }

    @Test
    fun profileFloorsAndCeilingsClampScaling() {
        val floor = HapticTuningProfile(minPrimitiveScale = 0.2f)
        val press = floor.tuningFor(KeyHaptic.Press, 30, 10)
        assertEquals(0.2f, primitive(planHaptic(press, composed(), floor)).scale, 1e-4f)

        val duration = HapticTuningProfile(minDurationScale = 0.5f)
        val short = duration.tuningFor(KeyHaptic.Press, 1, 255)
        assertEquals(0.3f, primitive(planHaptic(short, composed(), duration)).scale, 1e-4f)
    }

    @Test
    fun profileStrengthIsClampedToUnitRange() {
        val profile = HapticTuningProfile(strength = mapOf(KeyHaptic.Press to 2f))
        val tuning = profile.tuningFor(KeyHaptic.Press, 30, 255)
        assertEquals(1f, primitive(planHaptic(tuning, composed(), profile)).scale, 1e-4f)
    }

    @Test
    fun tuningCarriesKindSoSystemConstantFollowsKind() {
        val profile = HapticTuningProfile()
        assertEquals(
            HapticPlan.System(SystemConstant.LongPress),
            planHaptic(profile.tuningFor(KeyHaptic.LongPress, 0, 255), composed(), profile)
        )
        assertFalse(profile.tuningFor(KeyHaptic.Press, 0, 255).kind == KeyHaptic.KeyUp)
    }
}