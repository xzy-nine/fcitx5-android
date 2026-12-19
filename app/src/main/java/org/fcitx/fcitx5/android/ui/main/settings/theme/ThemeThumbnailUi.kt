/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.settings.theme

import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.utils.toImageBitmap
import top.yukonga.miuix.kmp.basic.Icon

enum class ThemeThumbnailState { Normal, Selected, LightMode, DarkMode }

/**
 * 主题缩略图：用主题背景与键面色块拼贴，选中态以图标标记。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ThemeThumbnail(
    theme: Theme,
    state: ThemeThumbnailState,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val foreground = Color(theme.colors.altKeyTextColor)
    val backgroundImage = remember(theme) { theme.backgroundDrawable().toImageBitmap() }
    Box(
        modifier
            .size(128.dp, 92.dp)
            .shadow(2.dp, shape)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Image(
            bitmap = backgroundImage,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Column(Modifier.fillMaxSize()) {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(Color(theme.colors.barColor))
            )
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 6.dp)) {
                Spacer(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(theme.colors.spaceBarColor))
                )
            }
            Spacer(Modifier.height(4.dp))
            Spacer(
                Modifier
                    .align(Alignment.End)
                    .padding(end = 4.dp, bottom = 4.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color(theme.colors.accentKeyBackgroundColor))
            )
        }
        if (state != ThemeThumbnailState.Normal) {
            val icon = when (state) {
                ThemeThumbnailState.Selected -> R.drawable.ic_baseline_check_24
                ThemeThumbnailState.LightMode -> R.drawable.ic_baseline_light_mode_24
                ThemeThumbnailState.DarkMode -> R.drawable.ic_baseline_dark_mode_24
                ThemeThumbnailState.Normal -> R.drawable.ic_baseline_check_24
            }
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.align(Alignment.Center).size(60.dp),
            )
        }
        if (theme is Theme.Custom) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(44.dp)
                    .combinedClickable(onClick = onEdit)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_edit_24),
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.align(Alignment.Center).size(24.dp),
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && theme is Theme.Monet) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_auto_awesome_24),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.align(Alignment.TopStart).padding(5.dp).size(22.dp),
            )
        }
    }
}
