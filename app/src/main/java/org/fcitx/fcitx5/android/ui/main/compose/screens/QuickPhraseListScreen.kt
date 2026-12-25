/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.quickphrase.CustomQuickPhrase
import org.fcitx.fcitx5.android.data.quickphrase.QuickPhrase
import org.fcitx.fcitx5.android.data.quickphrase.QuickPhraseManager
import org.fcitx.fcitx5.android.sync.webdav.AutoDictSync
import org.fcitx.fcitx5.android.ui.main.compose.dialog.SimpleConfirmDialog
import org.fcitx.fcitx5.android.ui.main.compose.dialog.SimpleTextFieldDialog
import org.fcitx.fcitx5.android.utils.importErrorDialog
import org.fcitx.fcitx5.android.utils.queryFileName
import androidx.compose.ui.res.stringResource
import org.fcitx.fcitx5.android.ui.app.AppRefreshAction
import org.fcitx.fcitx5.android.ui.app.rememberAppRefreshState

/**
 * Compose renderer for the quick phrase list (replaces the View-based QuickPhraseListFragment).
 * Enabled phrases toggle individually; builtin phrases are only toggleable while custom ones can
 * be deleted. Supports create/import via the FAB and reorder by long-press drag.
 */
@Composable
fun QuickPhraseListScreen(
    onEdit: (String) -> Unit,
    onBack: (() -> Unit)?,
) {
    val (context, scope) = rememberPageScope()
    var entries by remember {
        mutableStateOf(QuickPhraseManager.listQuickPhrase())
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<CustomQuickPhrase?>(null) }

    suspend fun reloadSuspend() {
        entries = withContext(Dispatchers.IO) { QuickPhraseManager.listQuickPhrase() }
    }

    fun reload() {
        scope.launch { reloadSuspend() }
    }

    val refreshState = rememberAppRefreshState { reloadSuspend() }

    val importLauncher = rememberUriLauncher(ActivityResultContracts.GetContent()) { uri ->
        scope.launch {
            val fileName = context.contentResolver.queryFileName(uri)
                ?: return@launch
            val ext = fileName.substringAfterLast('.')
            if (ext != QuickPhrase.EXT) {
                org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(context.getString(R.string.exception_quickphrase_filename, fileName))
                return@launch
            }
            val entryName = fileName.substringBeforeLast('.')
            if (entries.any { it.name == entryName }) {
                org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(context.getString(R.string.quickphrase_already_exists))
                return@launch
            }
            val imported = withContext(Dispatchers.IO) {
                QuickPhraseManager.importFromInputStream(
                    context.contentResolver.openInputStream(uri)!!, fileName
                )
            }
            imported.fold(
                onSuccess = { reload() },
                onFailure = { org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(it.localizedMessage ?: it.stackTraceToString()) },
            )
        }
    }

    PageScaffold(
        title = stringResource(R.string.quickphrase_editor),
        onBack = onBack,
        isRefreshing = refreshState.isRefreshing,
        onRefresh = { refreshState.refresh() },
        actions = { AppRefreshAction(refreshState) },
        floatingActionButton = {
            AddFloatingActionButton { showCreateDialog = true }
        },
        contentBottomPadding = 88.dp,
    ) {
        itemsIndexed(entries, key = { _, e -> e.file.absolutePath }) { index, entry ->
                    EditableListCard(
                        text = entry.name,
                        checked = entry.isEnabled,
                        onCheckedChange = {
                            if (entry.isEnabled) entry.disable() else entry.enable()
                            reload()
                        },
                        onEdit = { onEdit(entry.file.name) },
                        onDelete = if (entry is CustomQuickPhrase) ({ pendingDelete = entry }) else null,
                    )
                }
    }

    if (showCreateDialog) {
        SimpleTextFieldDialog(
            title = stringResource(R.string.create_new),
            hint = stringResource(R.string.name),
            value = createName,
            onValueChange = { createName = it },
            onConfirm = {
                val name = createName.trim()
                if (name.isNotBlank()) {
                    QuickPhraseManager.newEmpty(name)
                    reload()
                }
                createName = ""
                showCreateDialog = false
            },
            onDismiss = {
                showCreateDialog = false
                createName = ""
            },
        
)
    }

    pendingDelete?.let { target ->
        SimpleConfirmDialog(
            title = stringResource(R.string.quickphrase_editor),
            message = stringResource(R.string.quickphrase_delete_confirm, target.name),
            onConfirm = {
                target.file.delete()
                AutoDictSync.notifyDictChanged()
                reload()
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        
)
    }
}