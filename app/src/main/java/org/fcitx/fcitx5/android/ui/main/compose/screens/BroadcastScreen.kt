/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.app.rememberAppSnackbarLauncher
import org.fcitx.fcitx5.android.data.broadcast.BroadcastSecurityManager
import org.fcitx.fcitx5.android.data.broadcast.db.PairedAppEntity
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.ui.main.compose.dialog.SimpleConfirmDialog
import org.fcitx.fcitx5.android.ui.main.compose.settings.SettingsCard
import org.fcitx.fcitx5.android.utils.toast
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppSmallTitle
import org.fcitx.fcitx5.android.ui.app.AppText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Lock
import org.fcitx.fcitx5.android.ui.app.AppArrowPreference
import org.fcitx.fcitx5.android.ui.app.AppSwitchPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Compose renderer for the clipboard broadcast / pairing settings (replaces the View-based
 * BroadcastSettingsFragment). Custom custom-branch UI that generic ManagedPrefsScreen lacks.
 */
@Composable
fun BroadcastScreen(onBack: (() -> Unit)?) {
    val (context, scope) = rememberPageScope()
    val snackbar = rememberAppSnackbarLauncher()
    val prefs = AppPrefs.getInstance().broadcast
    var enabled by remember { mutableStateOf(prefs.enabled.getValue()) }
    var pairingCode by remember { mutableStateOf("") }
    var pairedApps by remember { mutableStateOf<List<PairedAppEntity>>(emptyList()) }
    var revokeTarget by remember { mutableStateOf<PairedAppEntity?>(null) }

    fun reloadApps() {
        scope.launch {
            pairedApps = withContext(Dispatchers.IO) {
                BroadcastSecurityManager.getAllPairedApps()
            }
        }
    }

    LaunchedEffect(Unit) { reloadApps() }

    LaunchedEffect(enabled) {
        if (enabled) {
            pairingCode = withContext(Dispatchers.IO) {
                BroadcastSecurityManager.getPairingCode()
                    ?: BroadcastSecurityManager.generatePairingCode()
            }
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        prefs.enabled.setValue(value)
        if (value) BroadcastSecurityManager.startListening()
        else BroadcastSecurityManager.stopListening()
    }

    fun copyPairingCode() {
        val code = pairingCode.ifBlank {
            BroadcastSecurityManager.getPairingCode()
                ?: BroadcastSecurityManager.generatePairingCode()
        }
        pairingCode = code
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("pairing_code", code)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
        snackbar.show(R.string.pairing_code_copied)
    }

    PageScaffold(
        title = stringResource(R.string.broadcast_settings),
        onBack = onBack,
    ) {
        item {
            SettingsCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                AppSwitchPreference(
                    title = stringResource(R.string.broadcast_enable),
                    summary = stringResource(R.string.broadcast_enable_summary),
                    checked = enabled,
                    onCheckedChange = { setEnabled(it) },
                )
                if (enabled) {
                    AppArrowPreference(
                        title = stringResource(R.string.pairing_code),
                        summary = pairingCode,
                        onClick = { copyPairingCode() },
                        startAction = {
                            AppIcon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Lock),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                    )
                }
            }
        }
        if (enabled) {
            item {
                AppSmallTitle(text = stringResource(R.string.paired_apps))
            }
        }
        if (enabled && pairedApps.isEmpty()) {
            item {
                SettingsCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    AppText(
                        text = stringResource(R.string.no_paired_apps),
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else if (enabled) {
            items(pairedApps, key = { it.packageName }) { app ->
                SettingsCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                ) {
                    AppArrowPreference(
                        title = app.appName.ifEmpty { app.packageName },
                        summary = app.packageName,
                        onClick = { revokeTarget = app },
                    )
                }
            }
        }
    }

    revokeTarget?.let { app ->
        SimpleConfirmDialog(
            title = stringResource(R.string.revoke_pairing),
            message = stringResource(R.string.revoke_pairing_confirm, app.packageName),
            onConfirm = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        BroadcastSecurityManager.revokePairing(app.packageName)
                    }
                    snackbar.show(context.getString(R.string.app_revoked, app.packageName))
                    revokeTarget = null
                    reloadApps()
                }
            },
            onDismiss = { revokeTarget = null },
        
)
    }
}