/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** 把 Drawable 绘制为 Compose [ImageBitmap]，保留 colorFilter 等绘制效果。 */
fun Drawable.toImageBitmap(): ImageBitmap =
    if (this is BitmapDrawable && bitmap != null && colorFilter == null) {
        bitmap.asImageBitmap()
    } else {
        val width = intrinsicWidth.coerceAtLeast(1)
        val height = intrinsicHeight.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bounds = Rect(0, 0, width, height)
        draw(Canvas(bitmap))
        bitmap.asImageBitmap()
    }
