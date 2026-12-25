/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.ui.app.AppBasicComponent
import org.fcitx.fcitx5.android.ui.app.AppCard
import org.fcitx.fcitx5.android.ui.app.AppIconButton
import org.fcitx.fcitx5.android.ui.app.AppSmallTitle
import org.fcitx.fcitx5.android.ui.app.AppText
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import org.fcitx.fcitx5.android.ui.app.AppCircularProgressIndicator
import org.fcitx.fcitx5.android.ui.app.AppIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置页共享的版式与状态组件。
 *
 * 各设置页只声明数据，卡片、分节标题、行与状态占位都取自本文件，避免每页各写一套等价实现。
 * 依赖 [top.yukonga.miuix.kmp] 的主题与组件，不依赖 fcitx 主题桥。
 */

/** 分节卡片的水平外边距。 */
val SettingsCardHorizontalPadding: Dp = 12.dp

/** 分节卡片之间的垂直间距。 */
val SettingsCardVerticalSpacing: Dp = 12.dp

/** 页面滚动内容两侧统一留白。 */
val SettingsPageContentPadding: PaddingValues = PaddingValues(
    horizontal = SettingsCardHorizontalPadding,
)

/** 卡片在其所在分节里的默认颜色。 */
@Composable
fun settingsCardColors(): CardColors = CardDefaults.defaultColors(
    color = MiuixTheme.colorScheme.surfaceContainerHighest,
)

/**
 * 设置页通用卡片：水平留白与默认配色由 [settingsCardColors] 提供。
 */
@Composable
fun SettingsCard(
    modifier: Modifier = Modifier.padding(horizontal = SettingsCardHorizontalPadding),
    colors: CardColors = settingsCardColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    AppCard(modifier = modifier, colors = colors, content = content)
}

/**
 * 分节卡片：可选的节标题 + 一组设置行。
 *
 * 卡片自带外边距与圆角，行之间不额外加间距；[content] 里的行直接堆叠。
 */
@Composable
fun SettingsSection(
    title: String? = null,
    modifier: Modifier = Modifier,
    colors: CardColors = settingsCardColors(),
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            AppSmallTitle(text = title)
        }
        AppCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SettingsCardHorizontalPadding)
                .padding(bottom = SettingsCardVerticalSpacing),
            colors = colors,
        ) {
            content()
        }
    }
}

/**
 * 键入型设置行：标题 + 可选摘要，整行可点。
 *
 * @param leadingIcon 行首图标资源，null 时不占位
 * @param trailing 行尾附加内容，例如状态文字或开关
 */
@Composable
fun SettingsRow(
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    leadingIcon: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    AppBasicComponent(
        title = title,
        summary = summary,
        enabled = enabled,
        onClick = onClick,
        startAction = leadingIcon?.let {
            {
                AppIcon(
                    painter = painterResource(it),
                    contentDescription = null,
                    modifier = Modifier.padding(end = 16.dp),
                    tint = MiuixTheme.colorScheme.onBackground,
                )
            }
        },
        endActions = trailing?.let { t -> { t() } },
    )
}

/**
 * 列表项：行首图标 + 标题 + 可选摘要 + 行尾按钮。
 *
 * 用于第三方依赖列表、主题列表等「一列条目各有尾部操作」的页面；与 [SettingsRow] 的差别只在
 * 行首图标必填、行尾是一组图标按钮。
 */
@Composable
fun SettingsListItem(
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    painter: Painter? = null,
    onClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    AppBasicComponent(
        title = title,
        summary = summary,
        enabled = enabled,
        onClick = onClick,
        startAction = when {
            icon != null -> {
                {
                    AppIcon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 16.dp),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
            }

            painter != null -> {
                {
                    AppIcon(
                        painter = painter,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 16.dp),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
            }

            else -> null
        },
        endActions = { actions() },
    )
}

/** 列表项行尾的图标按钮，统一 20dp 尺寸。 */
@Composable
fun SettingsRowIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
) {
    AppIconButton(onClick = onClick) {
        AppIcon(icon, contentDescription, Modifier.size(20.dp))
    }
}

/** 页面加载态：整页居中进度指示。 */
@Composable
fun SettingsLoadingPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        AppCircularProgressIndicator()
    }
}

/**
 * 页面空态：整页居中的说明文字。
 *
 * @param title 主提示
 * @param summary 次要说明，null 时只显示 [title]
 */
@Composable
fun SettingsEmptyPlaceholder(
    title: String,
    summary: String? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(
                text = title,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            if (summary != null) {
                AppText(
                    text = summary,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            }
        }
    }
}

/** 行内小圆角容器：用于把一组标签或短文本并排展示。 */
@Composable
fun SettingsChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        AppText(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSecondaryContainer,
        )
    }
}