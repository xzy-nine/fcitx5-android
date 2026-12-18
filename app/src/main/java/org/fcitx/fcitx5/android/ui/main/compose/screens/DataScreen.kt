/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.daemon.FcitxDaemon
import org.fcitx.fcitx5.android.data.UserDataImportCompat
import org.fcitx.fcitx5.android.data.UserDataManager
import org.fcitx.fcitx5.android.ui.main.compose.dialog.SimpleConfirmDialog
import org.fcitx.fcitx5.android.ui.main.compose.settings.SettingsCard
import org.fcitx.fcitx5.android.utils.AppUtil
import org.fcitx.fcitx5.android.utils.buildDocumentsProviderIntent
import org.fcitx.fcitx5.android.utils.formatDateTime
import org.fcitx.fcitx5.android.utils.importErrorDialog
import org.fcitx.fcitx5.android.utils.iso8601UTCDateTime
import org.fcitx.fcitx5.android.utils.queryFileName
import org.fcitx.fcitx5.android.utils.toast
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.Import
import top.yukonga.miuix.kmp.icon.extended.UploadCloud
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Duration.Companion.milliseconds

/**
 * 数据二级设置页：浏览应用数据目录、导出/导入本地备份，并提供 WebDAV 云同步详情入口。
 */
@Composable
fun DataScreen(
    onBack: (() -> Unit)?,
    onOpenWebDavSync: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fcitx = remember { FcitxDaemon.connect("compose-data-settings") }
    var exportTime by remember { mutableLongStateOf(0L) }
    var confirmImport by remember { mutableStateOf(false) }

    DisposableEffect(fcitx) {
        onDispose {
            FcitxDaemon.disconnect("compose-data-settings")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)!!.use { out ->
                        UserDataManager.export(out, exportTime).getOrThrow()
                    }
                }
                context.toast(R.string.done)
            } catch (e: Exception) {
                context.toast(e)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = context.contentResolver.queryFileName(uri) ?: return@launch
            if (!name.endsWith(".zip")) {
                context.importErrorDialog(R.string.exception_user_data_filename, name)
                return@launch
            }
            try {
                // stop fcitx before overwriting files
                FcitxDaemon.stopFcitx()
                val metadata = withContext(Dispatchers.IO) {
                    UserDataImportCompat.import(context.contentResolver.openInputStream(uri)!!).getOrThrow()
                }
                AppUtil.showRestartNotification(context)
                context.toast(context.getString(R.string.user_data_imported, formatDateTime(metadata.exportTime)))
                // delay exit to ensure Notification and Toast have been created
                delay(400.milliseconds)
                AppUtil.exit()
            } catch (e: Exception) {
                FcitxDaemon.startFcitx()
                context.importErrorDialog(e)
            }
        }
    }

    PageScaffold(
        title = stringResource(R.string.data_management),
        onBack = onBack,
    ) {
        item {
            SettingsCard {
                ArrowPreference(
                    title = stringResource(R.string.browse_user_data_dir),
                    summary = stringResource(R.string.data_browse_summary),
                    onClick = {
                        try {
                            context.startActivity(buildDocumentsProviderIntent())
                        } catch (e: Exception) {
                            context.toast(e)
                        }
                    },
                    startAction = { dataRowIcon(MiuixIcons.Folder) },
                )
                ArrowPreference(
                    title = stringResource(R.string.export_user_data),
                    summary = stringResource(R.string.data_export_summary),
                    onClick = {
                        scope.launch {
                            fcitx.runOnReady { save() }
                            exportTime = System.currentTimeMillis()
                            exportLauncher.launch("fcitx5-android_${iso8601UTCDateTime(exportTime)}.zip")
                        }
                    },
                    startAction = { dataRowIcon(MiuixIcons.UploadCloud) },
                )
                ArrowPreference(
                    title = stringResource(R.string.import_user_data),
                    summary = stringResource(R.string.data_import_summary),
                    onClick = { confirmImport = true },
                    startAction = { dataRowIcon(MiuixIcons.Import) },
                )
                ArrowPreference(
                    title = stringResource(R.string.webdav_settings_title),
                    summary = stringResource(R.string.webdav_advanced_summary),
                    onClick = onOpenWebDavSync,
                    startAction = { dataRowIcon(MiuixIcons.UploadCloud) },
                )
            }
        }
    }

    if (confirmImport) {
        SimpleConfirmDialog(
            title = stringResource(R.string.import_user_data),
            message = stringResource(R.string.confirm_import_user_data),
            onConfirm = {
                confirmImport = false
                importLauncher.launch("application/zip")
            },
            onDismiss = { confirmImport = false },
        )
    }
}

@Composable
private fun dataRowIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(end = 12.dp)
            .size(22.dp),
    )
}
