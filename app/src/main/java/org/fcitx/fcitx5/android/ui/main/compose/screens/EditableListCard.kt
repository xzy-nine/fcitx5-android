/*
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Card-wrapped list row with a title, optional switch and edit/delete icon buttons.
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
    Card(
        modifier = cardModifier,
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainerHighest,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        ) {
            if (content != null) {
                content()
            } else {
                Text(
                    text = text,
                    modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                )
            }
            if (checked != null && onCheckedChange != null) {
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit) {
                    if (editIcon != null) editIcon()
                    else Icon(MiuixIcons.Tune, stringResource(R.string.edit), Modifier.size(20.dp))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    if (deleteIcon != null) deleteIcon()
                    else Icon(MiuixIcons.Delete, stringResource(R.string.delete), Modifier.size(20.dp))
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}
