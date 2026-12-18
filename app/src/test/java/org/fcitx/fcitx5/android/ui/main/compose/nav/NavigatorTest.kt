/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.compose.nav

import org.fcitx.fcitx5.android.ui.main.compose.AppRoute
import org.fcitx.fcitx5.android.ui.main.compose.PrefCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorTest {

    private val home = AppRoute.Index
    private val about = AppRoute.About
    private val theme = AppRoute.Theme
    private val advanced = AppRoute.Prefs(PrefCategory.Advanced)
    private val webDav = AppRoute.WebDavSync
    private val data = AppRoute.Data
    private val broadcast = AppRoute.Broadcast
    private val keyboard = AppRoute.Prefs(PrefCategory.Keyboard)
    private val clipboard = AppRoute.Prefs(PrefCategory.Clipboard)
    private val models = AppRoute.ModelMarketHome
    private val asr = AppRoute.ModelMarket("asr")

    private fun Navigator.single(): List<AppRoute> = backStack.filterIsInstance<AppRoute>()

    private fun Navigator.detail(): List<AppRoute> = detailStack.filterIsInstance<AppRoute>()

    private fun Navigator.homePane(): List<AppRoute> = homeStack.filterIsInstance<AppRoute>()

    @Test
    fun `openBranch replaces previous secondary pages in both stacks`() {
        val navigator = Navigator()

        navigator.openBranch(theme)
        navigator.openBranch(advanced)
        navigator.openBranch(AppRoute.Prefs(PrefCategory.Clipboard))

        assertEquals(listOf(home, AppRoute.Prefs(PrefCategory.Clipboard)), navigator.single())
        assertEquals(listOf(about, AppRoute.Prefs(PrefCategory.Clipboard)), navigator.detail())
        assertEquals(listOf(home), navigator.homePane())
    }

    @Test
    fun `openBranch drops detail chain under previous secondary page`() {
        val navigator = Navigator()

        navigator.openBranch(advanced)
        navigator.pushDetail(webDav)
        navigator.openBranch(theme)

        assertEquals(listOf(home, theme), navigator.single())
        assertEquals(listOf(about, theme), navigator.detail())
    }

    @Test
    fun `pushDetail keeps parent and returns one level at a time`() {
        val navigator = Navigator()

        navigator.openBranch(models)
        navigator.pushDetail(asr)
        navigator.pushDetail(AppRoute.HandwritingGestureDemo)

        assertEquals(listOf(about, models, asr, AppRoute.HandwritingGestureDemo), navigator.detail())

        navigator.pop()
        assertEquals(listOf(about, models, asr), navigator.detail())
        navigator.pop()
        assertEquals(listOf(about, models), navigator.detail())
        navigator.pop()
        assertEquals(listOf(about), navigator.detail())
        assertEquals(listOf(home), navigator.single())
    }

    @Test
    fun `openBranch on root collapses single stack to home`() {
        val navigator = Navigator()
        navigator.openBranch(advanced)
        navigator.pushDetail(webDav)

        navigator.openBranch(home)

        assertEquals(listOf(home), navigator.single())
        assertEquals(listOf(about), navigator.detail())
    }

    @Test
    fun `openBranch on About adds one entry in single stack and keeps detail root`() {
        val navigator = Navigator()

        navigator.openBranch(about)
        navigator.openBranch(about)

        assertEquals(listOf(home, about), navigator.single())
        assertEquals(listOf(about), navigator.detail())
        navigator.openBranch(about)
        assertEquals(listOf(home, about), navigator.single())
    }

    @Test
    fun `pushDetail on About resets branch instead of duplicating root`() {
        val navigator = Navigator()
        navigator.openBranch(advanced)
        navigator.pushDetail(webDav)

        navigator.pushDetail(about)

        assertEquals(listOf(home, about), navigator.single())
        assertEquals(listOf(about), navigator.detail())
    }

    @Test
    fun `saved stack restores secondary page and its detail chain`() {
        val navigator = Navigator()
        navigator.openBranch(models)
        navigator.pushDetail(asr)

        val encoded = Navigator.encodeBackStack(navigator)
        val restored = Navigator.decodeBackStack(encoded)

        assertEquals(listOf(home, models, asr), restored.single())
        assertEquals(listOf(about, models, asr), restored.detail())
        restored.pop()
        restored.pop()
        assertEquals(listOf(home), restored.single())
        assertEquals(listOf(about), restored.detail())
    }

    @Test
    fun `theme is pushed under keyboard and returns to keyboard`() {
        val navigator = Navigator()
        navigator.openBranch(keyboard)

        navigator.pushDetail(theme)
        assertEquals(listOf(home, keyboard, theme), navigator.single())
        assertEquals(listOf(about, keyboard, theme), navigator.detail())

        navigator.pop()
        assertEquals(listOf(home, keyboard), navigator.single())
        assertEquals(listOf(about, keyboard), navigator.detail())
    }

    @Test
    fun `broadcast is pushed under clipboard and returns to clipboard`() {
        val navigator = Navigator()
        navigator.openBranch(clipboard)

        navigator.pushDetail(broadcast)
        assertEquals(listOf(home, clipboard, broadcast), navigator.single())
        assertEquals(listOf(about, clipboard, broadcast), navigator.detail())

        navigator.pop()
        assertEquals(listOf(home, clipboard), navigator.single())
        assertEquals(listOf(about, clipboard), navigator.detail())
    }

    @Test
    fun `data is a secondary page and WebDAV is its detail`() {
        val navigator = Navigator()
        navigator.openBranch(data)
        navigator.pushDetail(webDav)

        assertEquals(listOf(home, data, webDav), navigator.single())
        assertEquals(listOf(about, data, webDav), navigator.detail())
        navigator.pop()
        assertEquals(listOf(home, data), navigator.single())
        assertEquals(listOf(about, data), navigator.detail())
        navigator.pop()
        assertEquals(listOf(home), navigator.single())
        assertEquals(listOf(about), navigator.detail())
    }

    @Test
    fun `switching secondary page replaces previous nested detail`() {
        val navigator = Navigator()
        navigator.openBranch(keyboard)
        navigator.pushDetail(theme)
        navigator.openBranch(clipboard)
        navigator.pushDetail(broadcast)
        navigator.openBranch(data)

        assertEquals(listOf(home, data), navigator.single())
        assertEquals(listOf(about, data), navigator.detail())
    }
}
