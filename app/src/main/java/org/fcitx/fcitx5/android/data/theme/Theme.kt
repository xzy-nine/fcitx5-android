/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme

import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import org.fcitx.fcitx5.android.utils.DarkenColorFilter
import org.fcitx.fcitx5.android.utils.RectSerializer
import org.fcitx.fcitx5.android.utils.alpha
import org.fcitx.fcitx5.android.utils.appContext
import java.io.File

/**
 * 主题：名称、深浅标记与 21 个 ARGB 颜色。
 *
 * 颜色统一存于 [colors]；子类只补充各自特有的背景或构造入口。
 */
@Serializable
sealed class Theme : Parcelable {

    abstract val name: String
    abstract val isDark: Boolean

    abstract val colors: ThemeColors

    open fun backgroundDrawable(keyBorder: Boolean = false): Drawable {
        return ColorDrawable(if (keyBorder) colors.backgroundColor else colors.keyboardColor)
    }

    @Serializable
    @Parcelize
    data class Custom(
        override val name: String,
        override val isDark: Boolean,
        /**
         * absolute paths of cropped and src png files
         */
        val backgroundImage: CustomBackground?,
        override val colors: ThemeColors,
    ) : Theme() {
        @Parcelize
        @Serializable
        data class CustomBackground(
            val croppedFilePath: String,
            val srcFilePath: String,
            val brightness: Int = 70,
            val cropRect: @Serializable(RectSerializer::class) Rect?,
            val cropRotation: Int = 0
        ) : Parcelable {
            fun toDrawable(): Drawable? {
                val cropped = File(croppedFilePath)
                if (!cropped.exists()) return null
                val bitmap = BitmapFactory.decodeStream(cropped.inputStream()) ?: return null
                return BitmapDrawable(appContext.resources, bitmap).apply {
                    colorFilter = DarkenColorFilter(100 - brightness)
                }
            }
        }

        override fun backgroundDrawable(keyBorder: Boolean): Drawable {
            return backgroundImage?.toDrawable() ?: super.backgroundDrawable(keyBorder)
        }
    }

    @Parcelize
    data class Builtin(
        override val name: String,
        override val isDark: Boolean,
        override val colors: ThemeColors,
    ) : Theme() {

        fun deriveCustomNoBackground(name: String) =
            Custom(name, isDark, null, colors)

        fun deriveCustomBackground(
            name: String,
            croppedBackgroundImage: String,
            originBackgroundImage: String,
            brightness: Int = 70,
            cropBackgroundRect: Rect? = null,
            cropBackgroundRotation: Int = 0
        ) = Custom(
            name,
            isDark,
            Custom.CustomBackground(
                croppedBackgroundImage,
                originBackgroundImage,
                brightness,
                cropBackgroundRect,
                cropBackgroundRotation
            ),
            colors
        )
    }

    @Parcelize
    data class Monet(
        override val name: String,
        override val isDark: Boolean,
        override val colors: ThemeColors,
    ) : Theme() {
        constructor(
            isDark: Boolean,
            surfaceContainer: Int,
            surfaceContainerHigh: Int,
            surfaceBright: Int,
            onSurface: Int,
            primary: Int,
            onPrimary: Int,
            secondaryContainer: Int,
            onSurfaceVariant: Int,
        ) : this(
            name = "Monet" + if (isDark) "Dark" else "Light",
            isDark = isDark,
            colors = ThemeColors(
                backgroundColor = surfaceContainer,
                barColor = surfaceContainerHigh,
                keyboardColor = surfaceContainer,
                keyBackgroundColor = surfaceBright,
                keyTextColor = onSurface,
                candidateTextColor = onSurface,
                candidateLabelColor = onSurface,
                candidateCommentColor = onSurfaceVariant,
                altKeyBackgroundColor = secondaryContainer,
                altKeyTextColor = onSurfaceVariant,
                accentKeyBackgroundColor = primary,
                accentKeyTextColor = onPrimary,
                keyPressHighlightColor = onSurface.alpha(if (isDark) 0.2f else 0.12f),
                keyShadowColor = 0x000000,
                popupBackgroundColor = surfaceContainer,
                popupTextColor = onSurface,
                spaceBarColor = surfaceBright,
                dividerColor = surfaceBright,
                clipboardEntryColor = surfaceBright,
                genericActiveBackgroundColor = primary,
                genericActiveForegroundColor = onPrimary,
            )
        )

        @OptIn(ExperimentalStdlibApi::class)
        fun toCustom() = Custom(
            name = name + "#" + colors.accentKeyBackgroundColor.toHexString(), // Use primary color as identifier
            isDark = isDark,
            backgroundImage = null,
            colors = colors,
        )
    }
}
