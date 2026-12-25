/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.settings

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.PrefIcon
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceCategory
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceProvider
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceUi
import org.fcitx.fcitx5.android.data.prefs.titleString
import org.fcitx.fcitx5.android.ui.main.compose.dialog.EditValueDialog
import org.fcitx.fcitx5.android.ui.main.compose.screens.PageScaffold
import org.fcitx.fcitx5.android.ui.main.compose.screens.rememberPageScope
import org.fcitx.fcitx5.android.ui.main.compose.screens.rememberPreferenceVersion
import org.fcitx.fcitx5.android.data.prefs.EditTextFloatUi
import org.fcitx.fcitx5.android.ui.app.AppArrowPreference
import org.fcitx.fcitx5.android.ui.app.AppBasicComponent
import org.fcitx.fcitx5.android.ui.app.AppCard
import org.fcitx.fcitx5.android.ui.app.AppSliderPreference
import org.fcitx.fcitx5.android.ui.app.AppSmallTitle
import org.fcitx.fcitx5.android.ui.app.AppSwitchPreference
import org.fcitx.fcitx5.android.ui.app.AppText
import org.fcitx.fcitx5.android.ui.app.AppIcon
import org.fcitx.fcitx5.android.ui.app.AppDropdownPreference
import androidx.compose.ui.Alignment
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.time.Duration.Companion.milliseconds

/** 展开/收起的减速曲线：起步快、收尾慢，进出同一速度曲线。 */
private val ExpandEasing = CubicBezierEasing(0f, 0f, 0.2f, 1f)

/**
 * Compose renderer for a [ManagedPreferenceCategory]. Consumes the shared preference metadata
 * (defined in AppPrefs) and renders it with Miuix preference components.
 *
 * The category itself stays untouched (upstream file): values are read/written through
 * [ManagedPreferenceProvider.managedPreferences] and change events are observed via the
 * provider's [ManagedPreferenceProvider.OnChangeListener], restoring the old
 * ["fireChange" flow][ManagedPreferenceProvider.fireChange].
 */
@Composable
fun ManagedPrefsScreen(
    category: ManagedPreferenceCategory,
    onBack: (() -> Unit)?,
    highlightKey: String? = null,
    showTopBar: Boolean = true,
    onOpenSubpage: (String) -> Unit = {},
) {
    val context = rememberPageScope().context
    val version = rememberPreferenceVersion(category)

    val highlightColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.15f)
    val listState = rememberLazyListState()
    var currentHighlight by remember { mutableStateOf(highlightKey) }

    // Auto-scroll to the highlighted item and clear highlight after delay
    LaunchedEffect(highlightKey) {
        if (highlightKey != null) {
            currentHighlight = highlightKey
            delay(300.milliseconds) // Wait for layout to complete
            val index = findHighlightIndex(context, category, highlightKey)
            if (index >= 0) {
                listState.animateScrollToItem(index)
            }
            // Clear highlight after 2 seconds
            delay(2000.milliseconds)
            currentHighlight = null
        }
    }

    // Shared LazyColumn/PageScaffold content so the showTopBar branches stay in sync
    val uiMap = category.managedPreferencesUi.associateBy { it.key }
    val settingsContent: LazyListScope.() -> Unit = {
        renderSettingsContent(
            category = category,
            uiMap = uiMap,
            prefs = category.managedPreferences,
            version = version,
            fireChange = category::fireChange,
            currentHighlight = currentHighlight,
            highlightColor = highlightColor,
            onOpenSubpage = onOpenSubpage,
        )
    }

    if (showTopBar) {
        PageScaffold(
            title = stringResource(category.title),
            onBack = onBack,
            listState = listState,
            content = settingsContent,
        )
    } else {
        Box(
            Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical(),
                overscrollEffect = null,
                content = settingsContent,
            )
        }
    }

}

/**
 * One grouped setting block: a [Card] that stacks the preference rows of a single group
 * (or the whole flattened list when the category has no explicit groups), with no separator
 * between rows. Matches KernelSU's "one Card per group" organization.
 */
@Composable
private fun ManagedGroupCard(
    items: List<ManagedPreferenceUi<*>>,
    prefs: Map<String, ManagedPreference<*>>,
    version: Int,
    fireChange: (String) -> Unit,
    currentHighlight: String?,
    highlightColor: Color,
    onOpenSubpage: (String) -> Unit,
) {
    val context = LocalContext.current
    AppCard(
        modifier = Modifier.padding(horizontal = 12.dp),
    ) {
        items.forEach { ui ->
            ManagedHighlightRow(
                ui = ui,
                prefs = prefs,
                version = version,
                fireChange = fireChange,
                isHighlight = ui.titleString(context) == currentHighlight,
                highlightColor = highlightColor,
                onOpenSubpage = onOpenSubpage,
            )
        }
    }
}

/**
 * Wraps a single preference row with the search-highlight background.
 */
@Composable
private fun ManagedHighlightRow(
    ui: ManagedPreferenceUi<*>,
    prefs: Map<String, ManagedPreference<*>>,
    version: Int,
    fireChange: (String) -> Unit,
    isHighlight: Boolean,
    highlightColor: Color,
    onOpenSubpage: (String) -> Unit,
) {
    Box(Modifier.background(if (isHighlight) highlightColor else Color.Transparent)) {
        ManagedPrefRow(
            ui = ui,
            prefs = prefs,
            version = version,
            fireChange = fireChange,
            onOpenSubpage = onOpenSubpage,
        )
    }
}

/**
 * Builds the [LazyListScope] content shared by [ManagedPrefsScreen]'s two render paths:
 * grouped [SmallTitle] + [ManagedGroupCard] pairs, or the flattened card when no groups exist.
 */
private fun LazyListScope.renderSettingsContent(
    category: ManagedPreferenceCategory,
    uiMap: Map<String, ManagedPreferenceUi<*>>,
    prefs: Map<String, ManagedPreference<*>>,
    version: Int,
    fireChange: (String) -> Unit,
    currentHighlight: String?,
    highlightColor: Color,
    onOpenSubpage: (String) -> Unit,
) {
    if (category.groups.isEmpty()) {
        item {
            ManagedGroupCard(
                items = category.managedPreferencesUi,
                prefs = prefs,
                version = version,
                fireChange = fireChange,
                currentHighlight = currentHighlight,
                highlightColor = highlightColor,
                onOpenSubpage = onOpenSubpage,
            )
        }
    } else {
        category.groups.forEach { group ->
            item {
                AppSmallTitle(text = stringResource(group.title))
            }
            item {
                ManagedGroupCard(
                    items = group.keys.filter { uiMap.containsKey(it) }.map { uiMap.getValue(it) },
                    prefs = prefs,
                    version = version,
                    fireChange = fireChange,
                    currentHighlight = currentHighlight,
                    highlightColor = highlightColor,
                    onOpenSubpage = onOpenSubpage,
                )
            }
        }
    }
}

/** 按描述符里显式声明的图标渲染行首图标。 */
@Composable
private fun PrefIconRow(icon: PrefIcon) {
    when (icon) {
        is PrefIcon.Drawable -> AppIcon(
            painter = painterResource(icon.res),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(end = 12.dp)
                .size(22.dp),
        )

        is PrefIcon.Vector -> AppIcon(
            painter = rememberSymbolPainter(icon.symbol),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(end = 12.dp)
                .size(22.dp),
        )
    }
}

@Composable
private fun ManagedPrefRow(
    ui: ManagedPreferenceUi<*>,
    prefs: Map<String, ManagedPreference<*>>,
    version: Int,
    fireChange: (String) -> Unit,
    onOpenSubpage: (String) -> Unit,
) {
    val context = LocalContext.current
    when (ui) {
        is ManagedPreferenceUi.Navigation -> {
            AppArrowPreference(
                title = stringResource(ui.title),
                summary = ui.summary?.let { stringResource(it) },
                enabled = ui.isEnabled(),
                onClick = { onOpenSubpage(ui.key) },
                startAction = { PrefIconRow(ui.icon) },
            )
        }

        is ManagedPreferenceUi.Switch -> {
            val pref = prefs[ui.key] as? ManagedPreference.PBool ?: return
            var checked by remember(version) { mutableStateOf(pref.getValue()) }
            AppSwitchPreference(
                title = stringResource(ui.title),
                summary = ui.summary?.let { stringResource(it) },
                checked = checked,
                onCheckedChange = { newValue ->
                    checked = newValue
                    pref.setValue(newValue)
                    fireChange(ui.key)
                },
                enabled = ui.isEnabled(),
                startAction = { PrefIconRow(ui.icon) },
            )
        }

        is ManagedPreferenceUi.StringList<*> -> {
            val pref = prefs[ui.key] as? ManagedPreference.PStringLike<*> ?: return
            val currentValue = pref.getValue()
            val currentIndex = ui.entryValues.indexOf(currentValue).coerceAtLeast(0)
            AppDropdownPreference(
                items = ui.entryValues.mapIndexed { index, _ ->
                    stringResource(ui.entryLabels[index])
                },
                selectedIndex = currentIndex,
                title = stringResource(ui.title),
                enabled = ui.isEnabled(),
                startAction = { PrefIconRow(ui.icon) },
                onSelectedIndexChange = { index ->
                    @Suppress("UNCHECKED_CAST")
                    (pref as ManagedPreference.PStringLike<Any>)
                        .setValue(ui.entryValues[index])
                    fireChange(ui.key)
                },
            )
        }

        is ManagedPreferenceUi.EditTextInt -> {
            val pref = prefs[ui.key] as? ManagedPreference.PInt ?: return
            var showDialog by remember { mutableStateOf(false) }
            // 只有能落到滑块刻度上的范围才渲染为滑块；跨度超出可表达刻度或步长为非正时回退文本输入。
            val sliderSteps = sliderStepsOrNull(
                span = ui.max.toLong() - ui.min.toLong(),
                step = 1L,
            )
            if (sliderSteps != null) {
                val range = ui.min.toFloat()..ui.max.toFloat()
                AppSliderPreference(
                    title = stringResource(ui.title),
                    value = pref.getValue().toFloat(),
                    onValueChange = { newValue ->
                        pref.setValue(newValue.roundToInt().coerceIn(ui.min, ui.max))
                        fireChange(ui.key)
                    },
                    valueText = "${pref.getValue()}${ui.unit}",
                    valueRange = range,
                    steps = sliderSteps,
                    enabled = ui.isEnabled(),
                    startAction = { PrefIconRow(ui.icon) },
                )
            } else {
                AppArrowPreference(
                    title = stringResource(ui.title),
                    summary = "${pref.getValue()}${ui.unit}",
                    onClick = { showDialog = true },
                    holdDownState = showDialog,
                    enabled = ui.isEnabled(),
                    startAction = { PrefIconRow(ui.icon) },
                )
            }
            if (showDialog) {
                EditValueDialog(
                    title = stringResource(ui.title),
                    initialText = pref.getValue().toString(),
                    onConfirm = { text ->
                        val parsed = text.toIntOrNull() ?: return@EditValueDialog false
                        if (parsed !in ui.min..ui.max) return@EditValueDialog false
                        pref.setValue(parsed)
                        fireChange(ui.key)
                        true
                    },
                    onDismiss = { showDialog = false },
                )
            }
        }

        is ManagedPreferenceUi.TwinSeekBarInt -> {
            val entries = ui.entries.mapNotNull { (key, labelRes, _) ->
                val pref = prefs[key] as? ManagedPreference.PInt ?: return@mapNotNull null
                Triple(key, stringResource(labelRes), pref)
            }
            if (entries.isEmpty()) return
            // 默认折叠；只做高度展开/收起，动画曲线减速（起步快、收尾慢）。
            val expandedState = remember(ui.key) { MutableTransitionState(false) }
            val summary = entries.joinToString(" / ") { (_, title, pref) ->
                "$title ${pref.getValue()}${ui.unit}"
            }
            // 行宿主是 Box，展开后的多行必须纵向排布，否则会与标题行叠在一起。
            Column(Modifier.fillMaxWidth()) {
                val toggle = { expandedState.targetState = !expandedState.targetState }
                val title = stringResource(ui.title)
                if (expandedState.targetState) {
                    // 展开时不显示箭头，仅保留可点击的标题行。
                    AppBasicComponent(
                        title = title,
                        summary = summary,
                        onClick = toggle,
                        enabled = ui.isEnabled(),
                        startAction = { PrefIconRow(ui.icon) },
                    )
                } else {
                    AppArrowPreference(
                        title = title,
                        summary = summary,
                        onClick = toggle,
                        enabled = ui.isEnabled(),
                        startAction = { PrefIconRow(ui.icon) },
                    )
                }
                AnimatedVisibility(
                    visibleState = expandedState,
                    enter = expandVertically(
                        animationSpec = tween(durationMillis = 220, easing = ExpandEasing),
                        expandFrom = Alignment.Top,
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 180, easing = ExpandEasing),
                        shrinkTowards = Alignment.Top,
                    ),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        entries.forEach { (key, title, pref) ->
                            ManagedIntSlider(
                                title = title,
                                pref = pref,
                                min = ui.min,
                                max = ui.max,
                                unit = ui.unit,
                                step = ui.step,
                                changeKey = key,
                                fireChange = fireChange,
                                enabled = ui.isEnabled(),
                            )
                        }
                    }
                }
            }
        }

        is ManagedPreferenceUi.SeekBarInt -> {
            val pref = prefs[ui.key] as? ManagedPreference.PInt ?: return
            ManagedIntSlider(
                title = stringResource(ui.title),
                pref = pref,
                min = ui.min,
                max = ui.max,
                unit = ui.unit,
                step = ui.step,
                changeKey = ui.key,
                fireChange = fireChange,
                enabled = ui.isEnabled(),
                startAction = { PrefIconRow(ui.icon) },
            )
        }

        is EditTextFloatUi -> {
            val pref = prefs[ui.key] as? ManagedPreference.PFloat ?: return
            // 只有能落到滑块刻度上的范围才渲染为滑块；无界或跨度超出可表达刻度时回退文本输入。
            val sliderSteps = sliderStepsOrNull(ui.min, ui.max, ui.step)
            if (sliderSteps != null) {
                AppSliderPreference(
                    title = stringResource(ui.title),
                    value = pref.getValue(),
                    onValueChange = { newValue ->
                        pref.setValue(snapSliderValue(newValue, ui.min, ui.max, ui.step, ui.decimals))
                        fireChange(ui.key)
                    },
                    valueText = "${formatNumber(pref.getValue(), ui.decimals)}${ui.unit}",
                    valueRange = ui.min..ui.max,
                    steps = sliderSteps,
                    enabled = ui.isEnabled(),
                    startAction = { PrefIconRow(ui.icon) },
                )
            } else {
                var showDialog by remember { mutableStateOf(false) }
                AppArrowPreference(
                    title = stringResource(ui.title),
                    summary = pref.getValue().toString() + ui.unit,
                    onClick = { showDialog = true },
                    holdDownState = showDialog,
                    enabled = ui.isEnabled(),
                    startAction = { PrefIconRow(ui.icon) },
                )
                if (showDialog) {
                    EditValueDialog(
                        title = stringResource(ui.title),
                        initialText = pref.getValue().toString(),
                        onConfirm = { text ->
                            val parsed = text.toFloatOrNull() ?: return@EditValueDialog false
                            if (parsed < ui.min || parsed > ui.max) return@EditValueDialog false
                            pref.setValue(parsed)
                            fireChange(ui.key)
                            true
                        },
                        onDismiss = { showDialog = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagedIntSlider(
    title: String,
    pref: ManagedPreference.PInt,
    min: Int,
    max: Int,
    unit: String,
    step: Int = 1,
    changeKey: String,
    fireChange: (String) -> Unit,
    enabled: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
) {
    val safeStep = step.coerceAtLeast(1)
    val sliderSteps = sliderStepsOrNull(
        span = max.toLong() - min.toLong(),
        step = safeStep.toLong(),
    )
    if (sliderSteps != null) {
        AppSliderPreference(
            title = title,
            value = pref.getValue().toFloat(),
            onValueChange = { newValue ->
                val stepped = min + ((newValue.roundToInt() - min) / safeStep).toLong() * safeStep
                pref.setValue(stepped.coerceIn(min.toLong(), max.toLong()).toInt())
                fireChange(changeKey)
            },
            valueText = "${pref.getValue()}$unit",
            valueRange = min.toFloat()..max.toFloat(),
            steps = sliderSteps,
            enabled = enabled,
            startAction = startAction,
        )
    } else {
        var showDialog by remember { mutableStateOf(false) }
        AppArrowPreference(
            title = title,
            summary = "${pref.getValue()}$unit",
            onClick = { showDialog = true },
            holdDownState = showDialog,
            enabled = enabled,
            startAction = startAction,
        )
        if (showDialog) {
            EditValueDialog(
                title = title,
                initialText = pref.getValue().toString(),
                onConfirm = { text ->
                    val parsed = text.toIntOrNull() ?: return@EditValueDialog false
                    if (parsed < min || parsed > max) return@EditValueDialog false
                    pref.setValue(parsed)
                    fireChange(changeKey)
                    true
                },
                onDismiss = { showDialog = false },
            )
        }
    }
}

/**
 * Find the LazyColumn item index that contains the highlighted preference.
 * Returns the index to scroll to, or -1 if not found.
 *
 * LazyColumn structure:
 * - For each group: 1 item for SmallTitle + 1 item for Card
 * - For ungrouped: 1 item for Card
 * - For advanced: 1 item for SmallTitle + 1 item for Card
 */
private fun findHighlightIndex(
    context: Context,
    category: ManagedPreferenceCategory,
    highlightKey: String
): Int {
    var index = 0
    if (category.groups.isEmpty()) {
        // Ungrouped: single Card item at index 0
        val hasHighlight = category.managedPreferencesUi.any {
            it.titleString(context) == highlightKey
        }
        return if (hasHighlight) 0 else -1
    } else {
        // Grouped: SmallTitle (index 0) + Card (index 1), then next group...
        val uiMap = category.managedPreferencesUi.associateBy { it.key }
        category.groups.forEach { group ->
            index += 1 // SmallTitle item
            val cardIndex = index
            index += 1 // Card item
            val keys = group.keys.filter { uiMap.containsKey(it) }
            val hasHighlight = keys.any { key ->
                val ui = uiMap.getValue(key)
                ui.titleString(context) == highlightKey
            }
            if (hasHighlight) return cardIndex
        }
    }
    return -1
}
