/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.screens

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.app.rememberAppSnackbarLauncher
import org.fcitx.fcitx5.android.ui.app.AppConfirmButtons
import org.fcitx.fcitx5.android.ui.app.AppFloatingActionButton
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppConfirmDialog
import org.fcitx.fcitx5.android.ui.app.AppDialog
import org.fcitx.fcitx5.android.ui.app.AppTextButton
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeFilesManager
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.ui.main.compose.settings.ManagedPrefsScreen
import org.fcitx.fcitx5.android.input.keyboard.KeyboardMetrics
import org.fcitx.fcitx5.android.input.keyboard.preferenceState
import org.fcitx.fcitx5.android.ui.main.settings.theme.CustomThemeActivity
import org.fcitx.fcitx5.android.ui.main.settings.theme.NewThemeEntry
import org.fcitx.fcitx5.android.ui.main.settings.theme.ThemePreviewContent
import org.fcitx.fcitx5.android.ui.main.settings.theme.ThemeThumbnail
import org.fcitx.fcitx5.android.ui.main.settings.theme.ThemeThumbnailState
import org.fcitx.fcitx5.android.utils.importErrorDialog
import org.fcitx.fcitx5.android.utils.queryFileName
import org.fcitx.fcitx5.android.utils.toast
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import org.fcitx.fcitx5.android.ui.app.AppTabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.UUID

/**
 * 主题页的 Compose 实现：主题预览、主题列表与配置区均由 Compose 渲染。
 */
@Composable
fun ThemeScreen(onBack: (() -> Unit)?) {
    val (context, scope) = rememberPageScope()
    val snackbar = rememberAppSnackbarLauncher()
    var selectedTab by remember { mutableIntStateOf(0) }
    val pagerState = rememberPagerState { 2 }
    var themes by remember { mutableStateOf(ThemeManager.getAllThemes()) }
    var activeTheme by remember { mutableStateOf(ThemeManager.activeTheme) }
    var followSystem by remember {
        mutableStateOf(ThemeManager.prefs.followSystemDayNightTheme.getValue())
    }
    var showNewDialog by remember { mutableStateOf(false) }
    var duplicateDialog by remember { mutableStateOf(false) }

    fun reload() {
        ThemeManager.refreshThemes()
        themes = ThemeManager.getAllThemes()
        activeTheme = ThemeManager.activeTheme
        followSystem = ThemeManager.prefs.followSystemDayNightTheme.getValue()
    }

    val themeListener = remember {
        ThemeManager.OnThemeChangeListener { active ->
            themes = ThemeManager.getAllThemes()
            activeTheme = active
            // keep local follow-system flag in sync with the pref (changed in the config tab
            // or via the disable button) so the confirm dialog is not shown again on the
            // same visit
            followSystem = ThemeManager.prefs.followSystemDayNightTheme.getValue()
        }
    }

    DisposableEffect(Unit) {
        ThemeManager.addOnChangedListener(themeListener)
        onDispose { ThemeManager.removeOnChangedListener(themeListener) }
    }

    // keep the pager and the tab row in sync when the user swipes
    LaunchedEffect(pagerState.currentPage) {
        selectedTab = pagerState.currentPage
    }

    val editLauncher = rememberLauncherForActivityResult(
        CustomThemeActivity.Contract()
    ) { result ->
        if (result == null) return@rememberLauncherForActivityResult
        when (result) {
            is CustomThemeActivity.BackgroundResult.Created -> {
                ThemeManager.saveTheme(result.theme)
                reload()
            }
            is CustomThemeActivity.BackgroundResult.Deleted -> {
                ThemeManager.deleteTheme(result.name)
                reload()
            }
            is CustomThemeActivity.BackgroundResult.Updated -> {
                ThemeManager.saveTheme(result.theme)
                reload()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = context.contentResolver.queryFileName(uri) ?: return@launch
            val ext = name.substringAfterLast('.')
            if (ext != "zip") {
                org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(context.getString(R.string.exception_theme_filename, ext))
                return@launch
            }
            try {
                val (newCreated, _, migrated) = withContext(Dispatchers.IO) {
                    ThemeFilesManager.importTheme(context.contentResolver.openInputStream(uri)!!)
                        .getOrThrow()
                }
                reload()
                if (migrated) snackbar.show(R.string.theme_migrated)
            } catch (e: Exception) {
                org.fcitx.fcitx5.android.ui.app.AppErrorDialogState.show(e.localizedMessage ?: e.stackTraceToString())
            }
        }
    }

    var exportTarget by remember { mutableStateOf<Theme.Custom?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val exported = exportTarget ?: return@rememberLauncherForActivityResult
        exportTarget = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    ThemeFilesManager.exportTheme(
                        exported, context.contentResolver.openOutputStream(uri)!!
                    ).getOrThrow()
                }
            } catch (e: Exception) {
                snackbar.show(e)
            }
        }
    }

    var pendingSelect by remember { mutableStateOf<Theme?>(null) }

    fun selectTheme(theme: Theme) {
        if (followSystem) {
            pendingSelect = theme
        } else {
            ThemeManager.setNormalModeTheme(theme)
        }
    }

    PageScaffold(
        title = stringResource(R.string.theme),
        onBack = onBack,
        floatingActionButton = {
            if (selectedTab == 0) {
                AppFloatingActionButton(
                    onClick = { showNewDialog = true },
                    modifier = Modifier.padding(16.dp),
                ) {
                    AppIcon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Add), stringResource(R.string.add))
                }
            }
        },
    ) {
        item {
            Column(Modifier.fillParentMaxSize()) {
                val keyboardPrefs = remember { AppPrefs.getInstance().keyboard }
                val advancedPrefs = remember { AppPrefs.getInstance().advanced }
                val configuration = LocalConfiguration.current
                val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                val density = LocalDensity.current
                val keyboardHeightPercent = (
                    if (landscape) keyboardPrefs.keyboardHeightPercentLandscape
                    else keyboardPrefs.keyboardHeightPercent
                ).preferenceState()
                val toolbarHeightPercent = (
                    if (landscape) keyboardPrefs.toolbarHeightLandscape
                    else keyboardPrefs.toolbarHeight
                ).preferenceState()
                val heightBase = advancedPrefs.keyboardHeightPercentBase.preferenceState()
                val previewHeightPx = remember(
                    context,
                    configuration,
                    keyboardHeightPercent,
                    toolbarHeightPercent,
                    heightBase,
                ) {
                    val keyboardHeightPx = KeyboardMetrics.keyboardHeightPx(
                        KeyboardMetrics.baseHeightPx(context, heightBase),
                        keyboardHeightPercent,
                    )
                    KeyboardMetrics.totalHeightPx(keyboardHeightPx, toolbarHeightPercent)
                }
                val previewHeight = with(density) { previewHeightPx.toDp() }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHighest)
                ) {
                    ThemePreviewContent(
                        theme = activeTheme,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                AppTabRow(
                    tabs = listOf(
                        stringResource(R.string.theme),
                        stringResource(R.string.configure),
                    ),
                    selectedTabIndex = selectedTab,
                    onTabSelected = { scope.launch { pagerState.animateScrollToPage(it) } },
                    colors = TabRowDefaults.tabRowColors(
                        backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                        contentColor = MiuixTheme.colorScheme.onSurface,
                        selectedBackgroundColor = MiuixTheme.colorScheme.primary,
                        selectedContentColor = MiuixTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                ) { page ->
                    when (page) {
                        0 -> {
                            val lightName =
                                if (followSystem) ThemeManager.prefs.lightModeTheme.getValue().name else null
                            val darkName =
                                if (followSystem) ThemeManager.prefs.darkModeTheme.getValue().name else null
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(144.dp),
                                contentPadding = PaddingValues(12.dp, 0.dp, 12.dp, 88.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                item {
                                    NewThemeEntry(onClick = { showNewDialog = true })
                                }
                                items(themes, key = { it.name }) { theme ->
                                    val state = when {
                                        theme.name == activeTheme.name -> ThemeThumbnailState.Selected
                                        lightName == theme.name -> ThemeThumbnailState.LightMode
                                        darkName == theme.name -> ThemeThumbnailState.DarkMode
                                        else -> ThemeThumbnailState.Normal
                                    }
                                    ThemeThumbnail(
                                        theme = theme,
                                        state = state,
                                        onClick = { selectTheme(theme) },
                                        onLongClick = {
                                            val exportable = when (theme) {
                                                is Theme.Custom -> theme
                                                is Theme.Monet -> theme.toCustom()
                                                else -> null
                                            }
                                            if (exportable != null) {
                                                exportTarget = exportable
                                                exportLauncher.launch(exportable.name + ".zip")
                                            }
                                        },
                                        onEdit = {
                                            if (theme is Theme.Custom) editLauncher.launch(
                                                theme
                                            )
                                        },
                                    )
                                }
                            }
                        }
                        1 -> ManagedPrefsScreen(
                            category = ThemeManager.prefs,
                            onBack = onBack,
                            showTopBar = false,
                        )
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        ThemeNewDialog(
            onChooseImage = {
                showNewDialog = false
                editLauncher.launch(null)
            },
            onImport = {
                showNewDialog = false
                importLauncher.launch("application/zip")
            },
            onDuplicate = {
                showNewDialog = false
                duplicateDialog = true
            },
            onDismiss = { showNewDialog = false },
        )
    }

    if (duplicateDialog) {
        ThemeDuplicateDialog(
            onPick = { builtin ->
                duplicateDialog = false
                val newTheme = builtin.deriveCustomNoBackground(UUID.randomUUID().toString())
                ThemeManager.saveTheme(newTheme)
                reload()
            },
            onDismiss = { duplicateDialog = false },
        )
    }

    pendingSelect?.let { theme ->
        FollowSystemThemeConfirmDialog(
            message = stringResource(R.string.theme_message_follow_system_day_night_mode_enabled),
            onDisable = {
                ThemeManager.prefs.followSystemDayNightTheme.setValue(false)
                scope.launch { ThemeManager.setNormalModeTheme(theme) }
                pendingSelect = null
            },
            onDismiss = { pendingSelect = null },
        )
    }
}

@Composable
private fun ThemeNewDialog(
    onChooseImage: () -> Unit,
    onImport: () -> Unit,
    onDuplicate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(true) }
    val options = listOf(
        stringResource(R.string.choose_image) to onChooseImage,
        stringResource(R.string.import_from_file) to onImport,
        stringResource(R.string.duplicate_builtin_theme) to onDuplicate,
    )
    AppDialog(
        show = show,
        title = stringResource(R.string.new_theme),
        onDismissRequest = {
            show = false
            onDismiss()
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            options.forEach { (text, action) ->
                AppTextButton(
                    text = text,
                    onClick = {
                        show = false
                        action()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemeDuplicateDialog(
    onPick: (Theme.Builtin) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(true) }
    AppDialog(
        show = show,
        title = stringResource(R.string.duplicate_builtin_theme),
        onDismissRequest = {
            show = false
            onDismiss()
        },
    ) {
        // scrollable list of builtin themes
        LazyColumn(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .heightIn(max = 320.dp),
        ) {
            ThemeManager.BuiltinThemes.forEach { builtin ->
                item(key = builtin.name) {
                    AppTextButton(
                        text = builtin.name,
                        onClick = {
                            show = false
                            onPick(builtin)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowSystemThemeConfirmDialog(
    message: String,
    onDisable: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(true) }
    AppDialog(
        show = show,
        title = stringResource(R.string.configure),
        summary = message,
        onDismissRequest = {
            show = false
            onDismiss()
        },
    ) {
        AppConfirmButtons(
            onCancel = {
                show = false
                onDismiss()
            },
            cancelText = stringResource(android.R.string.ok),
            confirmText = stringResource(R.string.disable_it),
            onConfirm = {
                show = false
                onDisable()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}