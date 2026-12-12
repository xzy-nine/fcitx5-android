/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2024 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.view.WindowInsets
import androidx.core.view.WindowInsetsCompat
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.data.theme.ThemePrefs
import splitties.dimensions.dp
import kotlin.math.max

private const val FALLBACK_NAVBAR_HEIGHT = 48

/**
 * android.R.dimen.navigation_bar_frame_height
 * https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-11.0.0_r48/services/core/java/com/android/server/wm/DisplayPolicy.java#3221
 * https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-11.0.0_r48/services/core/java/com/android/server/wm/DisplayPolicy.java#3059
 */
fun Context.navbarFrameHeight(): Int {
    @SuppressLint("DiscouragedApi")
    val resId = resources.getIdentifier("navigation_bar_frame_height", "dimen", "android")
    return try {
        resources.getDimensionPixelSize(resId)
    } catch (e: Resources.NotFoundException) {
        dp(FALLBACK_NAVBAR_HEIGHT)
    }
}

/** 导航栏使用 Full 背景时，视图需要为系统导航栏预留的底部空间。 */
fun Context.getNavBarBottomInset(windowInsets: WindowInsets): Int {
    if (ThemeManager.prefs.navbarBackground.getValue() != ThemePrefs.NavbarBackground.Full) {
        return 0
    }
    val insets = WindowInsetsCompat.toWindowInsetsCompat(windowInsets)
    val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
    val mandatory = insets.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures())
    var insetsBottom = max(navBars.bottom, mandatory.bottom)
    if (insetsBottom <= 0) {
        val gesturesBottom = insets.getInsets(WindowInsetsCompat.Type.systemGestures()).bottom
        if (gesturesBottom > 0) {
            insetsBottom = max(gesturesBottom, navbarFrameHeight())
        }
    }
    return insetsBottom
}
