/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.app.AppFloatingActionButton
import org.fcitx.fcitx5.android.ui.app.AppIcon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

/** 页面新增用的悬浮按钮：带 16dp 外边距与加号图标。 */
@Composable
fun AddFloatingActionButton(onClick: () -> Unit) {
    AppFloatingActionButton(
        onClick = onClick,
        modifier = Modifier.padding(16.dp),
    ) {
        AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Add), stringResource(R.string.add))
    }
}