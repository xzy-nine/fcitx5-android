/*
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.app.AppCard
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppSwitch
import org.fcitx.fcitx5.android.ui.app.AppText
import org.fcitx.fcitx5.android.ui.main.compose.settings.SettingsCard
import org.fcitx.fcitx5.android.ui.app.AppIcon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

/**
 * 可编辑列表行：标题（或自定义内容）、可选开关与编辑/删除图标按钮。
 * 由 [AppCard]、[AppSwitch]、[AppIconButton] 组成，统一走 App 系列封装。
 */
@Composable
fun EditableListCard(
    text: String,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    editIcon: (@Composable () -> Unit)? = null,
    deleteIcon: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
    cardModifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
) {
    SettingsCard(
        modifier = cardModifier,
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        ) {
            if (content != null) {
                content()
            } else {
                AppText(
                    text = text,
                    modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                )
            }
            if (checked != null && onCheckedChange != null) {
                AppSwitch(checked = checked, onCheckedChange = onCheckedChange)
            }
            if (onEdit != null) {
                AppIconButton(onClick = onEdit) {
                    if (editIcon != null) editIcon()
                    else AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Tune), stringResource(R.string.edit), Modifier.size(20.dp))
                }
            }
            if (onDelete != null) {
                AppIconButton(onClick = onDelete) {
                    if (deleteIcon != null) deleteIcon()
                    else AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Delete), stringResource(R.string.delete), Modifier.size(20.dp))
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}