/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.wm

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import org.fcitx.fcitx5.android.input.dependency.context
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.IUniqueComponent
import org.mechdancer.dependency.ScopeEvent
import org.mechdancer.dependency.manager.DependencyManager
import kotlin.reflect.KClass

sealed class InputWindow : Dependent {

    protected val manager: DependencyManager = DependencyManager()

    protected val context by manager.context()

    /** 窗口加入组合时的进场动画。 */
    open fun enterAnimation(lastWindow: InputWindow): EnterTransition =
        slideInVertically(animationSpec = tween(100), initialOffsetY = { -it })

    /** 窗口离开组合时的退场动画。 */
    open fun exitAnimation(nextWindow: InputWindow): ExitTransition =
        fadeOut(animationSpec = tween(100))

    /** 窗口的 Compose 内容。 */
    @Composable
    abstract fun Content()

    /** 窗口成为当前窗口之前调用；此时窗口管理器的当前窗口仍是旧窗口。 */
    abstract fun onAttached()

    /** 窗口不再作为当前窗口之前调用。 */
    abstract fun onDetached()

    final override fun handle(scopeEvent: ScopeEvent) = manager.handle(scopeEvent)

    /** 窗口的唯一组件身份实现；两个窗口基类共用，避免各自的默认方法重复。 */
    abstract class UniqueWindow<T : UniqueWindow<T>> : IUniqueComponent<T>, InputWindow() {
        override val type: KClass<out IUniqueComponent<*>> by lazy { defaultType() }

        override fun equals(other: Any?): Boolean = defaultEquals(other)

        override fun hashCode(): Int = defaultHashCode()

        override fun toString(): String = javaClass.name
    }

    abstract class SimpleInputWindow<T : SimpleInputWindow<T>> : UniqueWindow<T>()

    abstract class ExtendedInputWindow<T : ExtendedInputWindow<T>> : UniqueWindow<T>() {

        open val showTitle: Boolean = true

        open val title: String = ""

        /**
         * 顶栏扩展内容：Title 态渲染在返回按钮与标题之后的右侧槽位。
         *
         * 返回 null 表示该窗口没有扩展。返回的组合函数由工具栏在自己的组合里调用，
         * 扩展件因此与工具栏共用同一套色源与高度。
         */
        open fun barExtension(): (@Composable () -> Unit)? = null
    }
}
