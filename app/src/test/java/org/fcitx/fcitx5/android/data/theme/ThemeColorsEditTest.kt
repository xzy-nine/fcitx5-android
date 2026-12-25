/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemeColorsEditTest {

    private val base = ThemeColors(
        backgroundColor = 0x01020304,
        barColor = 0x05060708,
        keyboardColor = 0x090A0B0C,
        keyBackgroundColor = 0x0D0E0F10,
        keyTextColor = 0x11121314,
        candidateTextColor = 0x15161718,
        candidateLabelColor = 0x191A1B1C,
        candidateCommentColor = 0x1D1E1F20,
        altKeyBackgroundColor = 0x21222324,
        altKeyTextColor = 0x25262728,
        accentKeyBackgroundColor = 0x292A2B2C,
        accentKeyTextColor = 0x2D2E2F30,
        keyPressHighlightColor = 0x31323334,
        keyShadowColor = 0x35363738,
        popupBackgroundColor = 0x393A3B3C,
        popupTextColor = 0x3D3E3F40,
        spaceBarColor = 0x41424344,
        dividerColor = 0x45464748,
        clipboardEntryColor = 0x494A4B4C,
        genericActiveBackgroundColor = 0x4D4E4F50,
        genericActiveForegroundColor = 0x51525354,
    )

    @Test
    fun editableFieldsCoverAll21Colors() {
        assertEquals(21, base.editableFields.size)
        assertEquals((0..20).toList(), base.editableFields.map { it.first })
    }

    @Test
    fun withColorChangesOnlyTargetField() {
        for ((index, _, getter) in base.editableFields) {
            val updated = base.withColor(index, 0x7F00FF00)
            assertEquals(0x7F00FF00, getter(updated))
            base.editableFields.forEach { (otherIndex, _, otherGetter) ->
                if (otherIndex != index) {
                    assertEquals(otherGetter(base), otherGetter(updated))
                }
            }
            assertNotEquals(base, updated)
        }
    }
}
