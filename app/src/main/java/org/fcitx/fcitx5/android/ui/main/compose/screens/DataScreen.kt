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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.app.rememberAppSnackbarLauncher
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
import org.fcitx.fcitx5.android.ui.app.AppIcon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.UploadCloud
import org.fcitx.fcitx5.android.ui.app.AppArrowPreference
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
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
    val (context, scope) = rememberPageScope()
    val snackbar = rememberAppSnackbarLauncher()
    val fcitx = rememberFcitxConnection("compose-data-settings")
    var exportTime by remember { mutableLongStateOf(0L) }
    var confirmImport by remember { mutableStateOf(false) }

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
                snackbar.show(R.string.done)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                snackbar.show(e)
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
                org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(context.getString(R.string.exception_user_data_filename, name))
                return@launch
            }
            try {
                // stop fcitx before overwriting files
                FcitxDaemon.stopFcitx()
                val metadata = withContext(Dispatchers.IO) {
                    UserDataImportCompat.import(context.contentResolver.openInputStream(uri)!!).getOrThrow()
                }
                AppUtil.showRestartNotification(context)
                snackbar.show(context.getString(R.string.user_data_imported, formatDateTime(metadata.exportTime)))
                // delay exit to ensure Notification and Toast have been created
                delay(400.milliseconds)
                AppUtil.exit()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FcitxDaemon.startFcitx()
                org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(e.localizedMessage ?: e.stackTraceToString())
            }
        }
    }

    PageScaffold(
        title = stringResource(R.string.data_management),
        onBack = onBack,
    ) {
        item {
            SettingsCard {
                AppArrowPreference(
                    title = stringResource(R.string.browse_user_data_dir),
                    summary = stringResource(R.string.data_browse_summary),
                    onClick = {
                        try {
                            context.startActivity(buildDocumentsProviderIntent())
                        } catch (e: Exception) {
                            snackbar.show(e)
                        }
                    },
                    startAction = { dataRowIcon(MiuixIcons.Symbol.Folder) },
                )
                AppArrowPreference(
                    title = stringResource(R.string.export_user_data),
                    summary = stringResource(R.string.data_export_summary),
                    onClick = {
                        scope.launch {
                            fcitx.runOnReady { save() }
                            exportTime = System.currentTimeMillis()
                            exportLauncher.launch("fcitx5-android_${iso8601UTCDateTime(exportTime)}.zip")
                        }
                    },
                    startAction = { dataRowIcon(MiuixIcons.Symbol.UploadCloud) },
                )
                AppArrowPreference(
                    title = stringResource(R.string.import_user_data),
                    summary = stringResource(R.string.data_import_summary),
                    onClick = { confirmImport = true },
                    startAction = { dataRowIcon(MiuixIcons.Symbol.Import) },
                )
                AppArrowPreference(
                    title = stringResource(R.string.webdav_settings_title),
                    summary = stringResource(R.string.webdav_advanced_summary),
                    onClick = onOpenWebDavSync,
                    startAction = { dataRowIcon(MiuixIcons.Symbol.UploadCloud) },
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
private fun dataRowIcon(symbol: VariableSymbol) {
    AppIcon(
        painter = rememberSymbolPainter(symbol),
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(end = 12.dp)
            .size(22.dp),
    )
}