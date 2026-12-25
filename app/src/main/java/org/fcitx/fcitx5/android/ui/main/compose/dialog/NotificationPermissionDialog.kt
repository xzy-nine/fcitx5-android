/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.dialog

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.ui.app.AppConfirmButtons
import org.fcitx.fcitx5.android.ui.app.AppDialog

/** 通知权限引导：弹层外壳与按钮行走共享 App 封装。 */
@Composable
fun NotificationPermissionFlow() {
    val context = LocalContext.current
    var needNotifications by AppPrefs.getInstance().internal.needNotifications
    var showDialog by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        needNotifications = granted
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                needNotifications = true
            } else if (needNotifications) {
                showDialog = true
            }
        }
    }

    AppDialog(
        show = showDialog,
        title = stringResource(R.string.notification_permission_title),
        summary = stringResource(R.string.notification_permission_message),
        onDismissRequest = { showDialog = false },
    ) {
        AppConfirmButtons(
            onCancel = {
                needNotifications = false
                showDialog = false
            },
            cancelText = stringResource(R.string.i_do_not_need_it),
            confirmText = stringResource(R.string.grant_permission),
            onConfirm = {
                showDialog = false
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
        )
    }
}