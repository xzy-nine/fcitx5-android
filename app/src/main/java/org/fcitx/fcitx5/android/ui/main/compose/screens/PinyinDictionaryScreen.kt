/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.reloadPinyinDict
import org.fcitx.fcitx5.android.data.pinyin.PinyinDictManager
import org.fcitx.fcitx5.android.data.pinyin.dict.LibIMEDictionary
import org.fcitx.fcitx5.android.data.pinyin.dict.PinyinDictionary
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.sync.webdav.AutoDictSync
import org.fcitx.fcitx5.android.ui.main.compose.dialog.SimpleConfirmDialog
import org.fcitx.fcitx5.android.utils.importErrorDialog
import androidx.compose.ui.res.stringResource
import org.fcitx.fcitx5.android.ui.app.AppRefreshAction
import org.fcitx.fcitx5.android.ui.app.rememberAppRefreshState

/**
 * Compose renderer for the pinyin dictionary list (replaces the View-based
 * PinyinDictionaryFragment). Dictionaries toggle individually and user dictionaries can be removed;
 * changes are reloaded into fcitx.
 */
@Composable
fun PinyinDictionaryScreen(initialUri: String? = null, onBack: (() -> Unit)?) {
    val (context, scope) = rememberPageScope()
    val fcitx: FcitxConnection = rememberFcitxConnection("compose-pinyin-dict")
    var entries by remember { mutableStateOf(PinyinDictManager.listDictionaries()) }
    var pendingDelete by remember { mutableStateOf<LibIMEDictionary?>(null) }

    suspend fun reloadSuspend() {
        entries = withContext(Dispatchers.IO) { PinyinDictManager.listDictionaries() }
        fcitx.runIfReady { reloadPinyinDict() }
    }

    fun reload() {
        scope.launch { reloadSuspend() }
    }

    val refreshState = rememberAppRefreshState { reloadSuspend() }

    fun importUri(uri: Uri) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    PinyinDictManager.importFromInputStream(
                        context.contentResolver.openInputStream(uri)!!, "dict"
                    ).getOrThrow()
                }
                reload()
            } catch (e: Exception) {
                org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(e.localizedMessage ?: e.stackTraceToString())
            }
        }
    }

    val importLauncher = rememberUriLauncher(ActivityResultContracts.GetContent()) { uri ->
        importUri(uri)
    }

    LaunchedEffect(initialUri) {
        if (!initialUri.isNullOrEmpty()) {
            val uri = Uri.parse(initialUri)
            importUri(uri)
        }
    }

    PageScaffold(
        title = stringResource(R.string.pinyin_dict),
        onBack = onBack,
        contentBottomPadding = 88.dp,
        isRefreshing = refreshState.isRefreshing,
        onRefresh = { refreshState.refresh() },
        actions = { AppRefreshAction(refreshState) },
        floatingActionButton = {
            AddFloatingActionButton { importLauncher.launch("*/*") }
        },
    ) {
                items(entries, key = { it.file.absolutePath }) { entry ->
                    EditableListCard(
                        text = entry.name,
                        checked = (entry as? LibIMEDictionary)?.isEnabled ?: true,
                        onCheckedChange = { checked ->
                            (entry as? LibIMEDictionary)?.let {
                                if (checked) it.enable() else it.disable()
                                reload()
                            }
                        },
                        onDelete = if (entry is LibIMEDictionary) ({ pendingDelete = entry }) else null,
                    )
                }
    }

    pendingDelete?.let { target ->
        SimpleConfirmDialog(
            title = stringResource(R.string.delete),
            message = stringResource(R.string.pinyin_dict_delete_confirm, target.name),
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