/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import org.fcitx.fcitx5.android.ui.main.compose.screens.EditableListCard
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import androidx.compose.ui.res.stringResource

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember {
        mutableStateOf(QuickPhraseManager.listQuickPhrase())
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<CustomQuickPhrase?>(null) }

    fun reload() {
        entries = QuickPhraseManager.listQuickPhrase()
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val fileName = context.contentResolver.queryFileName(uri)
                ?: return@launch
            val ext = fileName.substringAfterLast('.')
            if (ext != QuickPhrase.EXT) {
                context.importErrorDialog(R.string.exception_quickphrase_filename, fileName)
                return@launch
            }
            val entryName = fileName.substringBeforeLast('.')
            if (entries.any { it.name == entryName }) {
                context.importErrorDialog(R.string.quickphrase_already_exists)
                return@launch
            }
            val imported = withContext(Dispatchers.IO) {
                QuickPhraseManager.importFromInputStream(
                    context.contentResolver.openInputStream(uri)!!, fileName
                )
            }
            imported.fold(
                onSuccess = { reload() },
                onFailure = { context.importErrorDialog(it) },
            )
        }
    }

    PageScaffold(
        title = stringResource(R.string.quickphrase_editor),
        onBack = onBack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.padding(16.dp),
            ) {
                Icon(MiuixIcons.Add, stringResource(R.string.add))
            }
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
