/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2025 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.settings

import android.content.Context
import android.os.Parcelable
import androidx.annotation.StringRes
import androidx.annotation.DrawableRes
import kotlinx.parcelize.Parcelize
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceCategory
import org.fcitx.fcitx5.android.data.prefs.titleString

@Parcelize
data class SearchResult(
    val title: String,
    val path: List<String>,
    val route: SettingsRoute,
    val highlightKey: String? = null,
    /** 从二级设置页内部进入详情页时的父路由标识；null 表示从首页直接打开 [route]。 */
    val parentRoute: SettingsRoute? = null,
) : Parcelable

object SettingsSearchManager {

    private data class SearchIndex(
        val title: String,
        val key: String,
        val categoryTitle: String,
        val route: SettingsRoute,
        val parentRoute: SettingsRoute? = null,
    )

    private lateinit var searchIndex: List<SearchIndex>

    fun initialize(context: Context) {
        if (::searchIndex.isInitialized) return
        val appPrefs = AppPrefs.getInstance()
        val indices = mutableListOf<SearchIndex>()

        fun addCategory(
            category: ManagedPreferenceCategory,
            route: SettingsRoute,
            categoryTitleRes: Int,
            parentRoute: SettingsRoute? = null,
            onlyKey: String? = null,
            skipKeys: Set<String> = emptySet(),
        ) {
            val categoryTitle = context.getString(categoryTitleRes)
            category.managedPreferencesUi.forEach { ui ->
                if (onlyKey != null && ui.key != onlyKey) return@forEach
                if (ui.key in skipKeys) return@forEach
                val title = ui.titleString(context)
                if (title.isNotEmpty()) {
                    indices.add(SearchIndex(title, ui.key, categoryTitle, route, parentRoute))
                }
            }
        }

        addCategory(
            appPrefs.keyboard,
            SettingsRoute.Theme,
            R.string.virtual_keyboard,
            parentRoute = SettingsRoute.VirtualKeyboard,
            onlyKey = AppPrefs.THEME_SCREEN_KEY,
        )
        addCategory(
            appPrefs.keyboard,
            SettingsRoute.VirtualKeyboard,
            R.string.virtual_keyboard,
            skipKeys = setOf(AppPrefs.THEME_SCREEN_KEY),
        )
        addCategory(appPrefs.candidates, SettingsRoute.CandidatesWindow, R.string.candidates_window)
        addCategory(
            appPrefs.clipboard,
            SettingsRoute.Broadcast,
            R.string.clipboard,
            parentRoute = SettingsRoute.Clipboard,
            onlyKey = AppPrefs.BROADCAST_SCREEN_KEY,
        )
        addCategory(
            appPrefs.clipboard,
            SettingsRoute.Clipboard,
            R.string.clipboard,
            skipKeys = setOf(AppPrefs.BROADCAST_SCREEN_KEY),
        )
        addCategory(appPrefs.broadcast, SettingsRoute.Broadcast, R.string.broadcast_settings)
        addCategory(appPrefs.symbols, SettingsRoute.Symbol, R.string.emoji_and_symbols)
        addCategory(appPrefs.advanced, SettingsRoute.Advanced, R.string.advanced)

        val dataTitle = context.getString(R.string.data_management)
        listOf(
            Triple(R.string.browse_user_data_dir, "data_browse", SettingsRoute.Data),
            Triple(R.string.export_user_data, "data_export", SettingsRoute.Data),
            Triple(R.string.import_user_data, "data_import", SettingsRoute.Data),
            Triple(R.string.webdav_settings_title, "data_webdav", SettingsRoute.DataWebDav),
        ).forEach { (titleRes, key, route) ->
            indices.add(SearchIndex(context.getString(titleRes), key, dataTitle, route, SettingsRoute.Data))
        }

        searchIndex = indices
    }

    fun search(context: Context, query: String): List<SearchResult> {
        initialize(context)
        val lowerQuery = query.lowercase()
        val results = mutableListOf<SearchResult>()

        results.addAll(getIndexResults(context, lowerQuery))
        results.addAll(getDynamicResults(context, lowerQuery))
        results.addAll(getAboutResults(context, lowerQuery))

        return results.sortedBy { it.title }
    }

    private fun getIndexResults(context: Context, query: String): List<SearchResult> {
        val results = mutableListOf<SearchResult>()
        val indexItems = listOf(
            IndexItem(R.string.global_options, R.drawable.ic_baseline_tune_24, SettingsRoute.GlobalConfig),
            IndexItem(R.string.input_methods, R.drawable.ic_baseline_language_24, SettingsRoute.InputMethodList),
            IndexItem(R.string.addons, R.drawable.ic_baseline_extension_24, SettingsRoute.AddonList),
            IndexItem(R.string.virtual_keyboard, R.drawable.ic_baseline_keyboard_24, SettingsRoute.VirtualKeyboard),
            IndexItem(R.string.candidates_window, R.drawable.ic_baseline_list_alt_24, SettingsRoute.CandidatesWindow),
            IndexItem(R.string.clipboard, R.drawable.ic_clipboard, SettingsRoute.Clipboard),
            IndexItem(R.string.emoji_and_symbols, R.drawable.ic_baseline_emoji_symbols_24, SettingsRoute.Symbol),
            IndexItem(R.string.plugins, R.drawable.ic_baseline_android_24, SettingsRoute.Plugin),
            IndexItem(R.string.advanced, R.drawable.ic_baseline_more_horiz_24, SettingsRoute.Advanced),
            IndexItem(R.string.data_management, R.drawable.ic_baseline_save_24, SettingsRoute.Data),
            IndexItem(R.string.developer, R.drawable.ic_baseline_code_24, SettingsRoute.Developer),
            IndexItem(R.string.about, R.drawable.ic_baseline_info_24, SettingsRoute.About),
        )

        indexItems.forEach { item ->
            val title = context.getString(item.title)
            if (title.lowercase().contains(query)) {
                results.add(SearchResult(title, listOf(title), item.route))
            }
        }

        return results
    }

    private fun getDynamicResults(context: Context, query: String): List<SearchResult> {
        val results = mutableListOf<SearchResult>()

        searchIndex.forEach { index ->
            if (index.title.lowercase().contains(query) || index.categoryTitle.lowercase().contains(query)) {
                val nested = index.parentRoute != null
                results.add(SearchResult(
                    title = index.title,
                    path = listOf(index.categoryTitle, index.title),
                    route = index.route,
                    highlightKey = index.title.takeIf { !nested },
                    parentRoute = index.parentRoute,
                ))
            }
        }

        return results
    }

    private fun getAboutResults(context: Context, query: String): List<SearchResult> {
        val results = mutableListOf<SearchResult>()

        val developer = context.getString(R.string.developer)
        if (developer.lowercase().contains(query)) {
            results.add(SearchResult(developer, listOf(developer), SettingsRoute.Developer))
        }

        val license = context.getString(R.string.license)
        if (license.lowercase().contains(query)) {
            results.add(SearchResult(license, listOf(developer, license), SettingsRoute.License))
        }

        val about = context.getString(R.string.about)
        if (about.lowercase().contains(query)) {
            results.add(SearchResult(about, listOf(about), SettingsRoute.About))
        }

        return results
    }

    private data class IndexItem(
        @StringRes val title: Int,
        @DrawableRes val icon: Int,
        val route: SettingsRoute
    )
}
