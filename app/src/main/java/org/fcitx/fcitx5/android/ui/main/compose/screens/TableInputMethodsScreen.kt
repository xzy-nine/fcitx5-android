/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import android.app.NotificationChannel
import android.net.Uri
import android.app.NotificationManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import org.fcitx.fcitx5.android.ui.app.AppErrorDialogState
import org.fcitx.fcitx5.android.ui.app.AppRefreshAction
import org.fcitx.fcitx5.android.ui.app.rememberAppRefreshState
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.table.TableBasedInputMethod
import org.fcitx.fcitx5.android.data.table.TableManager
import org.fcitx.fcitx5.android.data.table.dict.Dictionary
import org.fcitx.fcitx5.android.daemon.FcitxDaemon
import org.fcitx.fcitx5.android.ui.main.compose.dialog.SimpleConfirmDialog
import org.fcitx.fcitx5.android.utils.importErrorDialog
import org.fcitx.fcitx5.android.utils.notificationManager
import org.fcitx.fcitx5.android.utils.queryFileName

private const val CHANNEL_ID = "table_dict"
private var IMPORT_ID = 0

/**
 * Compose renderer for the table input method list (replaces the View-based
 * TableInputMethodFragment). Supports zip import, replace-dict via the row's settings button and
 * removal; every mutation restarts fcitx afterward.
 */
@Composable
fun TableInputMethodsScreen(onBack: (() -> Unit)?) {
    val (context, scope) = rememberPageScope()
    var entries by remember { mutableStateOf(TableManager.inputMethods()) }
    var deleteTarget by remember { mutableStateOf<TableBasedInputMethod?>(null) }
    var replaceTarget by remember { mutableStateOf<TableBasedInputMethod?>(null) }

    // Create the import-progress notification channel once per screen lifetime.
    remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.notificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.table_im),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { description = CHANNEL_ID },
            )
        }
    }

    suspend fun reloadSuspend() {
        entries = withContext(Dispatchers.IO) { TableManager.inputMethods() }
    }

    fun reload() {
        scope.launch { reloadSuspend() }
    }

    val refreshState = rememberAppRefreshState { reloadSuspend() }

    fun notifyImporting(fileName: String, id: Int) {
        context.notificationManager.notify(
            id,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_baseline_library_books_24)
                .setContentTitle(context.getString(R.string.table_im))
                .setContentText("${context.getString(R.string.importing)} $fileName")
                .setOngoing(true)
                .setProgress(100, 0, true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build(),
        )
    }

    /**
     * 带进度通知的导入执行外壳：文件名由 [fileNameOf] 解析并校验，返回 null 表示放弃；
     * 导入失败经全局错误弹层报告，无论成败都取消进度通知。
     */
    fun runImport(uri: Uri, fileNameOf: (String) -> String?, importAction: suspend (String) -> Unit) {
        scope.launch {
            val uriName = context.contentResolver.queryFileName(uri) ?: return@launch
            val validatedName = fileNameOf(uriName) ?: return@launch
            val importId = IMPORT_ID++
            try {
                notifyImporting(validatedName, importId)
                importAction(validatedName)
                reload()
            } catch (e: Exception) {
                AppErrorDialogState.show(e.localizedMessage ?: e.stackTraceToString())
            } finally {
                runCatching { context.notificationManager.cancel(importId) }
            }
        }
    }

    val zipLauncher = rememberUriLauncher(ActivityResultContracts.GetContent()) { uri ->
        runImport(
            uri = uri,
            fileNameOf = { name ->
                name.takeIf { it.endsWith(".zip") }
                    ?: run {
                        AppErrorDialogState.show(context.getString(R.string.exception_table_im_filename, name))
                        null
                    }
            },
            importAction = { name ->
                withContext(Dispatchers.IO) {
                    val inputStream = context.contentResolver.openInputStream(uri)!!
                    TableManager.importFromZip(inputStream).getOrThrow()
                    FcitxDaemon.restartFcitx()
                }
                Unit
            },
        )
    }

    val replaceLauncher = rememberUriLauncher(ActivityResultContracts.GetContent()) { uri ->
        val im = replaceTarget ?: return@rememberUriLauncher
        replaceTarget = null
        runImport(
            uri = uri,
            fileNameOf = { name ->
                name.takeIf { Dictionary.Type.fromFileName(it) != null }
                    ?: run {
                        AppErrorDialogState.show(context.getString(R.string.exception_table_dict_filename, name))
                        null
                    }
            },
            importAction = { dictName ->
                val imported = withContext(Dispatchers.IO) {
                    val dictStream = context.contentResolver.openInputStream(uri)!!
                    val result =
                        TableManager.replaceTableDict(im, dictName, dictStream).getOrThrow()
                    FcitxDaemon.restartFcitx()
                    result
                }
                im.table = imported
            },
        )
    }

    deleteTarget?.let { target ->
        SimpleConfirmDialog(
            title = stringResource(R.string.table_im),
            message = stringResource(R.string.table_im_delete_confirm, target.name),
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            target.delete().getOrThrow()
                            FcitxDaemon.restartFcitx()
                        }
                        reload()
                    } catch (e: Exception) {
                        org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(e.localizedMessage ?: e.stackTraceToString())
                    }
                }
            },
            onDismiss = { deleteTarget = null },
        
)
    }

    replaceTarget?.let { im ->
        SimpleConfirmDialog(
            title = stringResource(
                if (im.tableFileExists) R.string.update_table
                else R.string.table_file_does_not_exist_title,
            ),
            message = stringResource(
                if (im.tableFileExists) R.string.table_dict_replace_message
                else R.string.table_file_does_not_exist_message,
                im.tableFileName,
            ),
            onConfirm = {
                replaceLauncher.launch("*/*")
            },
            onDismiss = { replaceTarget = null },
        
)
    }

    PageScaffold(
        title = stringResource(R.string.table_im),
        onBack = onBack,
        contentBottomPadding = 88.dp,
        isRefreshing = refreshState.isRefreshing,
        onRefresh = { refreshState.refresh() },
        actions = { AppRefreshAction(refreshState) },
        floatingActionButton = {
            AddFloatingActionButton { zipLauncher.launch("application/zip") }
        },
    ) {
                itemsIndexed(entries, key = { _, e -> e.file.absolutePath }) { _, entry ->
                    EditableListCard(
                        text = entry.name,
                        onEdit = { replaceTarget = entry },
                        onDelete = { deleteTarget = entry },
                    )
                }
    }
}