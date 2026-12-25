/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.ui.main.compose.nav.AppNavDisplay
import org.fcitx.fcitx5.android.ui.main.compose.nav.Navigator
import org.fcitx.fcitx5.android.ui.main.compose.nav.navBackIfCanPop
import org.fcitx.fcitx5.android.ui.main.compose.nav.rememberNavigator
import org.fcitx.fcitx5.android.BuildConfig
import org.fcitx.fcitx5.android.ui.main.MainActivity
import org.fcitx.fcitx5.android.ui.main.compose.dialog.DictImportDialog
import org.fcitx.fcitx5.android.ui.main.compose.dialog.NotificationPermissionFlow
import org.fcitx.fcitx5.android.ui.main.compose.screens.AboutScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.AddonListScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.BroadcastScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.DeveloperScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.DataScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.HomeScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.InputMethodListScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.LicensesScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.PinyinCustomPhraseScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.PinyinDictionaryScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.PluginListScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.PunctuationScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.QuickPhraseEditScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.QuickPhraseListScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.RawConfigHostScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.SettingsSearchDialog
import org.fcitx.fcitx5.android.ui.main.compose.screens.TableInputMethodsScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.ThemeScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.WebDavSyncScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.VoiceInputSettingsScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.ModelMarketHomeScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.ModelMarketScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.HandwritingGestureDemoScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.HandwritingSettingsScreen
import org.fcitx.fcitx5.android.data.market.MarketCategories
import org.fcitx.fcitx5.android.ui.main.compose.screens.VoiceProviderConfigScreen
import org.fcitx.fcitx5.android.ui.main.compose.screens.VoicePreprocessDebugScreen
import org.fcitx.fcitx5.android.ui.main.compose.settings.ManagedPrefsScreen
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.HapticAdvancedPreferences
import org.fcitx.fcitx5.android.utils.parcelable
import org.fcitx.fcitx5.android.ui.main.settings.SettingsRoute
import org.fcitx.fcitx5.android.utils.parcelable
import org.fcitx.fcitx5.android.utils.startActivity
import org.fcitx.fcitx5.android.ui.app.AppErrorDialogHost
import org.fcitx.fcitx5.android.ui.app.AppRootScaffold
import org.fcitx.fcitx5.android.ui.app.AppSnackbarHost
import org.fcitx.fcitx5.android.ui.app.LocalAppSnackbarHost
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import org.fcitx.fcitx5.android.ui.app.AppVerticalDivider
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Composable
fun FcitxComposeApp(activity: MainActivity, shell: ComposeMainShell) {
    val themeController = remember { ThemeController(ColorSchemeMode.System) }
    MiuixTheme(controller = themeController) {
        val appSnackbarHost = remember { SnackbarHostState() }
        CompositionLocalProvider(LocalAppSnackbarHost provides appSnackbarHost) {
        AppRootScaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { AppSnackbarHost(state = appSnackbarHost) },
        ) {
            AppErrorDialogHost()
            val navigator = rememberNavigator()
            var importDictUri by remember { mutableStateOf<String?>(null) }

            val openBranch: (AppRoute) -> Unit = { appRoute -> navigator.openBranch(appRoute) }
            val pushDetail: (AppRoute) -> Unit = { appRoute -> navigator.pushDetail(appRoute) }

            LaunchedEffect(Unit) {
                shell.intents.collect { intent ->
                    when (intent.action) {
                        // onboarding is triggered from ComposeMainShell.onResume instead of here,
                        // so a fresh cold start and returning to the foreground both re-check it
                        Intent.ACTION_MAIN -> Unit
                        Intent.ACTION_VIEW -> {
                            importDictUri = intent.data?.toString()
                        }
                        Intent.ACTION_RUN -> {
                            // custom: IME 内语音面板跳应用内语音页面（独立 extra，避免改动 SettingsRoute）
                            when (intent.getStringExtra(
                                org.fcitx.fcitx5.android.data.voice.VoiceRoutes.EXTRA
                            )) {
                                org.fcitx.fcitx5.android.data.voice.VoiceRoutes.SETTINGS -> {
                                    openBranch(AppRoute.VoiceInputSettings)
                                    return@collect
                                }

                                org.fcitx.fcitx5.android.data.voice.VoiceRoutes.MODELS -> {
                                    openBranch(AppRoute.ModelMarket(MarketCategories.ASR))
                                    return@collect
                                }

                                org.fcitx.fcitx5.android.data.voice.VoiceRoutes.PROVIDER_CONFIG -> {
                                    intent.getStringExtra(
                                        org.fcitx.fcitx5.android.data.voice.VoiceRoutes.EXTRA_PROVIDER_ID
                                    )?.let { openBranch(AppRoute.VoiceProviderConfig(it)) }
                                    return@collect
                                }
                            }
                            val route = intent.parcelable<SettingsRoute>(MainActivity.EXTRA_SETTINGS_ROUTE)
                                ?: return@collect
                            openBranch(route.toAppRoute())
                        }
                    }
                }
            }

            NotificationPermissionFlow()
            DictImportDialog(
                uri = importDictUri,
                onConfirm = { uri ->
                    importDictUri = null
                    openBranch(AppRoute.PinyinDictionary(uri))
                },
                onDismiss = { importDictUri = null },
            )
            MainNavHost(
                navigator = navigator,
                activity = activity,
            ) {
                entry<AppRoute.Index> {
                    var showSearch by remember { mutableStateOf(false) }
                    HomeScreen(
                        onNavigate = openBranch,
                        onOpenUrl = { url ->
                            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        },
                        onSearch = { showSearch = true },
                    )
                    if (showSearch) {
                        SettingsSearchDialog(
                            onNavigate = openBranch,
                            onOpenDetail = pushDetail,
                            onDismiss = { showSearch = false },
                        )
                    }
                }
                entry<AppRoute.About> {
                    AboutScreen(
                        onBack = navBackIfCanPop(),
                        onNavigate = pushDetail,
                        onOpenUrl = { url ->
                            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        },
                    )
                }
                entry<AppRoute.Licenses> {
                    LicensesScreen(
                        onBack = navBackIfCanPop(),
                        onOpenUrl = { url ->
                            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        },
                    )
                }
                entry<AppRoute.Developer> {
                    DeveloperScreen(onBack = navBackIfCanPop())
                }
                entry<AppRoute.InputMethodList> {
                    InputMethodListScreen(
                        onOpenConfig = { name, uniqueName ->
                            pushDetail(AppRoute.InputMethodConfig(name, uniqueName))
                        },
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.InputMethodConfig> { route ->
                    RawConfigHostScreen(
                        route = AppRoute.RawConfigHost(
                            kind = RawConfigHostType.InputMethodConfig,
                            name = route.name,
                            uniqueName = route.uniqueName,
                        ),
                        onNavigate = pushDetail,
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.AddonList> {
                    AddonListScreen(
                        onOpenConfig = { name, uniqueName ->
                            pushDetail(AppRoute.AddonConfig(name, uniqueName))
                        },
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.AddonConfig> { route ->
                    RawConfigHostScreen(
                        route = AppRoute.RawConfigHost(
                            kind = RawConfigHostType.AddonConfig,
                            name = route.name,
                            uniqueName = route.uniqueName,
                        ),
                        onNavigate = pushDetail,
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.PluginList> {
                    PluginListScreen(onBack = navBackIfCanPop())
                }
                entry<AppRoute.QuickPhraseList> {
                    QuickPhraseListScreen(
                        onEdit = { fileName ->
                            pushDetail(AppRoute.QuickPhraseEdit(fileName))
                        },
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.QuickPhraseEdit> { route ->
                    QuickPhraseEditScreen(
                        fileName = route.fileName,
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.TableInputMethods> {
                    TableInputMethodsScreen(onBack = navBackIfCanPop())
                }
                entry<AppRoute.PinyinCustomPhrase> {
                    PinyinCustomPhraseScreen(onBack = navBackIfCanPop())
                }
                entry<AppRoute.PinyinDictionary> { route ->
                    PinyinDictionaryScreen(
                        initialUri = route.uri,
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.Punctuation> { route ->
                    PunctuationScreen(
                        title = route.title,
                        lang = route.lang,
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.Theme> {
                    ThemeScreen(onBack = navBackIfCanPop())
                }
                entry<AppRoute.Prefs> { route ->
                    ManagedPrefsScreen(
                        category = route.category.provider(),
                        onBack = navBackIfCanPop(),
                        highlightKey = route.highlightKey,
                        onOpenSubpage = { key ->
                            when (key) {
                                AppPrefs.THEME_SCREEN_KEY -> pushDetail(AppRoute.Theme)
                                AppPrefs.BROADCAST_SCREEN_KEY -> pushDetail(AppRoute.Broadcast)
                                HapticAdvancedPreferences.SCREEN_KEY -> pushDetail(AppRoute.HapticAdvanced)
                            }
                        },
                    )
                }
                entry<AppRoute.Broadcast> {
                    BroadcastScreen(onBack = navBackIfCanPop())
                }
                entry<AppRoute.Data> {
                    DataScreen(
                        onBack = navBackIfCanPop(),
                        onOpenWebDavSync = { pushDetail(AppRoute.WebDavSync) },
                    )
                }
                // custom: 高级触感配置子页，独立路由以保留正确的返回栈
                entry<AppRoute.HapticAdvanced> {
                    ManagedPrefsScreen(
                        category = AppPrefs.getInstance().hapticAdvanced,
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.WebDavSync> {
                    WebDavSyncScreen(onBack = navBackIfCanPop())
                }
                // custom: 语音输入设置页
                entry<AppRoute.VoiceInputSettings> {
                    VoiceInputSettingsScreen(
                        onBack = navBackIfCanPop(),
                        onOpenModels = {
                            pushDetail(AppRoute.ModelMarket(MarketCategories.ASR))
                        },
                        onOpenPreprocessDebug = {
                            pushDetail(AppRoute.VoicePreprocessDebug)
                        },
                        onOpenProviderConfig = { providerId ->
                            pushDetail(AppRoute.VoiceProviderConfig(providerId))
                        },
                    )
                }
                // custom: 整段语音预处理测试页（仅 debug 构建注册；入口同理只在 debug 显示）
                if (BuildConfig.DEBUG) {
                    entry<AppRoute.VoicePreprocessDebug> {
                        VoicePreprocessDebugScreen(onBack = navBackIfCanPop())
                    }
                }
                // custom: 模型市场父页（各分类入口）
                entry<AppRoute.ModelMarketHome> {
                    ModelMarketHomeScreen(
                        onBack = navBackIfCanPop(),
                        onOpenCategory = {
                            pushDetail(AppRoute.ModelMarket(MarketCategories.routeOf(it)))
                        },
                    )
                }
                // custom: 模型市场分类子页（语音 asr / 数字墨水 digitalink）
                entry<AppRoute.ModelMarket> { route ->
                    ModelMarketScreen(
                        category = MarketCategories.of(route.category),
                        onBack = navBackIfCanPop(),
                    )
                }
                entry<AppRoute.VoiceProviderConfig> { route ->
                    VoiceProviderConfigScreen(
                        providerId = route.providerId,
                        onBack = navBackIfCanPop(),
                    )
                }
                // custom: 手写输入设置页（引擎下拉 + 识别语言入口（模型市场）+ 手势演示）
                entry<AppRoute.HandwritingSettings> {
                    HandwritingSettingsScreen(
                        onBack = navBackIfCanPop(),
                        onOpenModels = {
                            pushDetail(
                                AppRoute.ModelMarket(MarketCategories.DIGITAL_INK)
                            )
                        },
                        onOpenGestureDemo = { pushDetail(AppRoute.HandwritingGestureDemo) },
                    )
                }
                entry<AppRoute.HandwritingGestureDemo> {
                    HandwritingGestureDemoScreen(onBack = navBackIfCanPop())
                }
                entry<AppRoute.RawConfigHost> { route ->
                    RawConfigHostScreen(
                        route = route,
                        onNavigate = pushDetail,
                        onBack = navBackIfCanPop(),
                    )
                }
            }

        }
        }
    }
}

/**
 * 设置主窗口的导航宿主：按窗口宽度在单栏与双栏之间切换。
 *
 * 单栏渲染 [Navigator.backStack]，根是首页。双栏时左栏固定占三分之一并渲染
 * [Navigator.homeStack]（恒为首页），右栏渲染 [Navigator.detailStack]，根是关于页。
 * 右栏是唯一随跳转变化的栏，因此左栏始终停在首页。两栏的返回都走 [Navigator.pop]，
 * 栈只剩根项时按返回键把任务退到后台。
 *
 * @param navigator 当前导航器。
 * @param activity 宿主 Activity，根路由上的返回在这里结束任务。
 * @param content 各路由的 `entry<T> { ... }` 注册，两栏共用。
 */
@Composable
private fun MainNavHost(
    navigator: Navigator,
    activity: MainActivity,
    content: NavEntryBuilder.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth < TabletMinWidth) {
            AppNavDisplay(
                navigator = navigator,
                backStack = navigator.backStack,
                onBack = { activity.moveTaskToBack(false) },
                content = content,
            )
        } else {
            Row(Modifier.fillMaxSize()) {
                AppNavDisplay(
                    navigator = navigator,
                    backStack = navigator.homeStack,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    cornerClipRadius = 0.dp,
                    onBack = { activity.moveTaskToBack(false) },
                    content = content,
                )
                AppVerticalDivider()
                AppNavDisplay(
                    navigator = navigator,
                    backStack = navigator.detailStack,
                    modifier = Modifier
                        .weight(2f)
                        .fillMaxSize(),
                    cornerClipRadius = 0.dp,
                    onBack = { activity.moveTaskToBack(false) },
                    content = content,
                )
            }
        }
    }
}

/** 双栏布局的最小窗口宽度。 */
private val TabletMinWidth = 600.dp