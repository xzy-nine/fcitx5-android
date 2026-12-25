/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.app

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentColors
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** App 系列设置行，委托 Miuix `BasicComponent`。 */
@Composable
fun AppBasicComponent(
    title: String?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    holdDownState: Boolean = false,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues? = null,
    titleColor: BasicComponentColors? = null,
    summaryColor: BasicComponentColors? = null,
) {
    BasicComponent(
        modifier = modifier,
        title = title,
        summary = summary,
        enabled = enabled,
        onClick = onClick,
        holdDownState = holdDownState,
        startAction = startAction,
        endActions = endActions,
        bottomAction = bottomAction,
        insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
        titleColor = titleColor ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.titleColor(),
        summaryColor = summaryColor ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.summaryColor(),
    )
}

/** App 系列导航行，委托 Miuix `ArrowPreference`。 */
@Composable
fun AppArrowPreference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    holdDownState: Boolean = false,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues? = null,
) {
    ArrowPreference(
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        onClick = onClick,
        holdDownState = holdDownState,
        startAction = startAction,
        endActions = endActions ?: {},
        bottomAction = bottomAction,
        insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
    )
}

/** App 系列分节标题，委托 Miuix `SmallTitle`。 */
@Composable
fun AppSmallTitle(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = MiuixTheme.colorScheme.onBackgroundVariant,
    insideMargin: PaddingValues? = null,
) {
    SmallTitle(
        text = text,
        modifier = modifier,
        textColor = textColor,
        insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.SmallTitleDefaults.InsideMargin,
    )
}

/**
 * App 系列卡片，可选点击/长按与按压反馈。
 *
 * 默认形态委托 Miuix `Card`；[glass] 为 true 时走毛玻璃形态，委托 `GlassCard`，
 * 圆角、内边距与配色默认取 `GlassCardDefaults`。
 *
 * @param cornerRadius 圆角半径；null 时取当前形态默认值（`CardDefaults.CornerRadius` 或 `GlassCardDefaults.CornerRadius`）。
 * @param insideMargin 内边距；null 时取当前形态默认值。
 * @param colors 卡片配色；null 时取当前形态默认配色（`CardDefaults.defaultColors()` 或 `GlassCardDefaults.colors()`）。
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    insideMargin: PaddingValues? = null,
    colors: CardColors? = null,
    pressFeedbackType: PressFeedbackType = PressFeedbackType.None,
    showIndication: Boolean = false,
    holdDownState: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    glass: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (glass) {
        GlassCard(
            modifier = modifier,
            cornerRadius = cornerRadius ?: GlassCardDefaults.CornerRadius,
            insideMargin = insideMargin ?: GlassCardDefaults.InsideMargin,
            colors = colors ?: GlassCardDefaults.colors(),
            pressFeedbackType = pressFeedbackType,
            showIndication = showIndication,
            holdDownState = holdDownState,
            onClick = onClick,
            onLongPress = onLongPress,
            content = content,
        )
    } else {
        Card(
            modifier = modifier,
            cornerRadius = cornerRadius ?: CardDefaults.CornerRadius,
            insideMargin = insideMargin ?: CardDefaults.InsideMargin,
            colors = colors ?: CardDefaults.defaultColors(),
            pressFeedbackType = pressFeedbackType,
            showIndication = showIndication,
            holdDownState = holdDownState,
            onClick = onClick,
            onLongPress = onLongPress,
            content = content,
        )
    }
}

/**
 * App 系列表面容器（静态形态）。
 *
 * 默认形态委托 Miuix `Surface`；[glass] 为 true 时走毛玻璃形态，委托 `Modifier.glassPanel`，
 * 以 [backdrop] 采样页面背景、按 [cornerRadius] 生成玻璃形状，[shape]、[color]、[contentColor]、
 * [border]、[shadowElevation] 仅作用于默认形态。
 *
 * @param glass 是否使用毛玻璃形态。
 * @param backdrop 毛玻璃采样的页面背景；null 时回退为 glassPanel 的默认裁剪。
 * @param cornerRadius 毛玻璃形态的圆角半径。
 */
@Composable
fun AppSurface(
    modifier: Modifier = Modifier,
    shape: Shape = top.yukonga.miuix.kmp.basic.SurfaceDefaults.Shape,
    color: Color = MiuixTheme.colorScheme.surface,
    contentColor: Color = MiuixTheme.colorScheme.onSurface,
    border: androidx.compose.foundation.BorderStroke? = null,
    shadowElevation: Dp = top.yukonga.miuix.kmp.basic.SurfaceDefaults.ShadowElevation,
    glass: Boolean = false,
    backdrop: Backdrop? = null,
    cornerRadius: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    if (glass) {
        val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
        androidx.compose.foundation.layout.Box(
            modifier = modifier.glassPanel(
                backdrop = backdrop,
                shape = GlassShape(cornerRadius),
                style = GlassDefaults.style(isDark),
                material = GlassMaterials.puredThinGlass(isDark),
            ),
        ) { content() }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = color,
            contentColor = contentColor,
            border = border,
            shadowElevation = shadowElevation,
            content = content,
        )
    }
}

/** App 系列可点击表面容器，委托 Miuix `Surface(onClick=...)`。 */
@Composable
fun AppClickableSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = top.yukonga.miuix.kmp.basic.SurfaceDefaults.Shape,
    color: Color = MiuixTheme.colorScheme.surface,
    contentColor: Color = MiuixTheme.colorScheme.onSurface,
    border: androidx.compose.foundation.BorderStroke? = null,
    shadowElevation: Dp = top.yukonga.miuix.kmp.basic.SurfaceDefaults.ShadowElevation,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        color = color,
        contentColor = contentColor,
        border = border,
        shadowElevation = shadowElevation,
        content = content,
    )
}

/** App 系列开关偏好，委托 Miuix `SwitchPreference`。 */
@Composable
fun AppSwitchPreference(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    holdDownState: Boolean = false,
    startAction: (@Composable () -> Unit)? = null,
    endActions: @Composable RowScope.() -> Unit = {},
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues? = null,
) {
    SwitchPreference(
        checked = checked,
        onCheckedChange = onCheckedChange,
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        holdDownState = holdDownState,
        startAction = startAction,
        endActions = endActions,
        bottomAction = bottomAction,
        insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
    )
}

/** App 系列单选偏好，委托 Miuix `RadioButtonPreference`。 */
@Composable
fun AppRadioButtonPreference(
    title: String,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    holdDownState: Boolean = false,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues? = null,
) {
    RadioButtonPreference(
        title = title,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        holdDownState = holdDownState,
        startAction = startAction,
        endActions = endActions,
        bottomAction = bottomAction,
        insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
    )
}

/** App 系列复选偏好，委托 Miuix `CheckboxPreference`。 */
@Composable
fun AppCheckboxPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    holdDownState: Boolean = false,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues? = null,
) {
    CheckboxPreference(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        holdDownState = holdDownState,
        startAction = startAction,
        endActions = endActions,
        bottomAction = bottomAction,
        insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
    )
}

/**
 * App 系列滑块偏好，委托 Miuix `SliderPreference`。
 *
 * [steps] 是两主刻度之间的刻度数，传给 Miuix `Slider` 前钳制到 `0..[SLIDER_STEPS_LIMIT]`，
 * 避免刻度数组长度溢出为负；区间本身过大时调用方应回退文本输入而不是依赖钳制。
 */
@Composable
fun AppSliderPreference(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    valueText: String? = null,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues? = null,
) {
    SliderPreference(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        title = title,
        summary = summary,
        valueText = valueText,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps.coerceIn(0, SLIDER_STEPS_LIMIT),
        onValueChangeFinished = onValueChangeFinished,
        startAction = startAction,
        endActions = endActions,
        bottomAction = bottomAction,
        insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.InsideMargin,
    )
}

/** Miuix `Slider` 可安全绘制的最大刻度数；超出时调用方应回退文本输入。 */
const val SLIDER_STEPS_LIMIT = 10_000

/** App 系列独立开关，委托 Miuix `Switch`。 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}
