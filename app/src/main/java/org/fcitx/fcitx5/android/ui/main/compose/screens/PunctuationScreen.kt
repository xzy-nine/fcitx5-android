/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.getPunctuationConfig
import org.fcitx.fcitx5.android.data.punctuation.PunctuationManager
import org.fcitx.fcitx5.android.data.punctuation.PunctuationMapEntry
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.daemon.FcitxDaemon
import org.fcitx.fcitx5.android.ui.main.compose.settings.SettingsEmptyPlaceholder
import org.fcitx.fcitx5.android.ui.main.compose.settings.SettingsLoadingPlaceholder
import org.fcitx.fcitx5.android.ui.main.compose.dialog.SimpleThreeFieldDialog

/**
 * Compose renderer for the punctuation map editor (replaces the View-based
 * PunctuationEditorFragment). Entries are key->mapping(+altMapping) triples saved to fcitx.
 */
@Composable
fun PunctuationScreen(
    title: String,
    lang: String?,
    onBack: (() -> Unit)?,
) {
    val scope = rememberCoroutineScope()
    val fcitx: FcitxConnection = remember { FcitxDaemon.connect("compose-punctuation") }
    val effectiveLang = lang ?: "zh_CN"
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    val listState = rememberEditableListState<PunctuationMapEntry>()
    val entries = listState.entries
    // labels come from the fcitx config description (same as the legacy fragment, no hardcoding)
    var keyLabel by remember { mutableStateOf("") }
    var mappingLabel by remember { mutableStateOf("") }
    var altMappingLabel by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try {
            val raw = fcitx.runOnReady { getPunctuationConfig(effectiveLang) }
            listState.entries = PunctuationManager.parseRawConfig(raw)
            // parse the description of the map-entry options for the edit dialog field labels
            raw["desc"][PunctuationManager.MAP_ENTRY_CONFIG].subItems?.forEach {
                val desc = it["Description"].value
                when (it.name) {
                    PunctuationManager.KEY -> keyLabel = desc
                    PunctuationManager.MAPPING -> mappingLabel = desc
                    PunctuationManager.ALT_MAPPING -> altMappingLabel = desc
                }
            }
        } catch (e: Exception) {
            // fcitx may not be reachable (daemon down / service restart); fail gracefully
            // instead of leaving the screen stuck on the loading spinner forever
            loadFailed = true
        }
        loading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            FcitxDaemon.disconnect("compose-punctuation")
        }
    }

    fun save() {
        scope.launch {
            fcitx.runOnReady { PunctuationManager.save(this, effectiveLang, entries) }
        }
    }

    if (loading) {
        SettingsLoadingPlaceholder()
        return
    }

    if (loadFailed) {
        SettingsEmptyPlaceholder(title = stringResource(R.string.failed_to_load_config))
        return
    }

    PageScaffold(
        title = title,
        onBack = onBack,
        contentBottomPadding = 88.dp,
        floatingActionButton = {
            AddFloatingActionButton { listState.startNew(PunctuationMapEntry("", "", "")) }
        },
    ) {
                itemsIndexed(entries) { index, entry ->
                    EditableListCard(
                        state = listState,
                        index = index,
                        entry = entry,
                        text = "${entry.key}\u2003→\u2003${entry.mapping} ${entry.altMapping}",
                        save = ::save,
                    )
                }
    }

    listState.editTarget?.let { (index, entry) ->
        SimpleThreeFieldDialog(
            title = title,
            field1Label = keyLabel,
            field2Label = mappingLabel,
            field3Label = altMappingLabel,
            value1 = entry.key,
            value2 = entry.mapping,
            value3 = entry.altMapping,
            onConfirm = { key, mapping, alt ->
                listState.commitEdit(index, PunctuationMapEntry(key, mapping, alt), ::save)
            },
            onDismiss = { listState.clearEdit() },
        )
    }
}
