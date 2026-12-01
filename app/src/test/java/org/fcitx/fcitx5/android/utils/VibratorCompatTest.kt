/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VibratorCompatTest {
    @Test
    fun noMiuiImplementationKeepsStandardVibrationFallback() {
        assertFalse(MiuiHapticFeedback.available)
        assertFalse(MiuiHapticFeedback.perform(MiuiHapticFeedback.effectId(false, false), 1.0))
    }

    @Test
    fun invocationModesMapToDistinctEffectsWithLongPressPrecedence() {
        val tap = MiuiHapticFeedback.effectId(false, false)
        val longPress = MiuiHapticFeedback.effectId(true, false)
        val keyUp = MiuiHapticFeedback.effectId(false, true)
        assertEquals(3, setOf(tap, longPress, keyUp).size)
        assertEquals(longPress, MiuiHapticFeedback.effectId(true, true))
    }
}
