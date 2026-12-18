/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 xzy-nine
 */
package org.fcitx.fcitx5.android.data.prefs

import androidx.annotation.DrawableRes
import top.yukonga.miuix.kmp.symbol.VariableSymbol

/**
 * 设置行首图标：应用矢量资源或 Miuix 图标库中的图标。
 *
 * 每个偏好项在自己的描述符里显式声明图标，渲染层不再按控件类型或键名前缀推断。
 */
sealed interface PrefIcon {

    /** 应用内矢量资源（`R.drawable.*`）。 */
    data class Drawable(@DrawableRes val res: Int) : PrefIcon

    /** Miuix 扩展图标（`MiuixIcons.Symbol.*`）。 */
    data class Vector(val symbol: VariableSymbol) : PrefIcon
}

/** 简写：使用应用内矢量资源。 */
fun drawableIcon(@DrawableRes res: Int): PrefIcon = PrefIcon.Drawable(res)

/** 简写：使用 Miuix 图标。 */
fun miuixIcon(symbol: VariableSymbol): PrefIcon = PrefIcon.Vector(symbol)
