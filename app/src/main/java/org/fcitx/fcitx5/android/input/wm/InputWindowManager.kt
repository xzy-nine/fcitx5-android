/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.wm

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcastReceiver
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcaster
import org.mechdancer.dependency.DynamicScope
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler
import org.mechdancer.dependency.manager.must
import org.mechdancer.dependency.minusAssign
import org.mechdancer.dependency.plusAssign
import timber.log.Timber

class InputWindowManager :
    UniqueComponent<InputWindowManager>(),
    Dependent,
    ManagedHandler by managedHandler(),
    InputBroadcastReceiver {

    private val broadcaster: InputBroadcaster by manager.must()
    private lateinit var scope: DynamicScope

    private val essentialWindows = mutableMapOf<EssentialWindow.Key, InputWindow>()

    private val currentWindowState = mutableStateOf<InputWindow?>(null)

    val currentWindow: InputWindow?
        get() = currentWindowState.value

    private val disableAnimation = AppPrefs.getInstance().advanced.disableAnimation

    /**
     * 关联 essential 窗口与其 key，并加入作用域。
     */
    fun <R> addEssentialWindow(window: R) where R : InputWindow, R : EssentialWindow {
        if (window.key in essentialWindows) {
            if (essentialWindows[window.key] === window)
                Timber.d("Skip adding essential window $window")
            else
                throw IllegalStateException("${window.key} is already occupied")
        }
        scope += window
        essentialWindows[window.key] = window
    }

    fun getEssentialWindow(windowKey: EssentialWindow.Key) =
        essentialWindows[windowKey]
            ?: throw IllegalArgumentException("Unable to find essential window associated with $windowKey")

    /**
     * Attach an essential window by key.
     * IMPORTANT: the window key must be known,
     * i.e. the essential window should be added first via [addEssentialWindow].
     */
    fun attachWindow(windowKey: EssentialWindow.Key) {
        essentialWindows[windowKey]?.let { attachWindow(it) }
            ?: throw IllegalStateException("$windowKey is not a known essential window key")
    }

    fun removeEssentialWindow(windowKey: EssentialWindow.Key) {
        val window = essentialWindows[windowKey]
            ?: throw IllegalStateException("$windowKey is not a known essential window key")
        if (currentWindow === window)
            throw IllegalStateException("$windowKey cannot be removed when it's active")
        scope -= window
        essentialWindows.remove(windowKey)
    }

    /**
     * Attach a new window, removing the old one.
     */
    fun attachWindow(window: InputWindow) {
        if (window === currentWindow)
            Timber.d("Skip attaching $window")
        if (currentWindow != null) {
            val oldWindow = currentWindow!!
            oldWindow.onDetached()
            broadcaster.onWindowDetached(oldWindow)
            Timber.d("Detach $oldWindow")
            if (oldWindow !is EssentialWindow)
                scope -= oldWindow
        }
        if (window !is EssentialWindow)
            scope += window
        if (window is EssentialWindow)
            window.beforeAttached()
        window.onAttached()
        currentWindowState.value = window
        broadcaster.onWindowAttached(window)
        Timber.d("Attach $window")
    }

    /**
     * 当前窗口的 Compose 内容，窗口切换由窗口自身的 enter/exit 动画驱动。
     */
    @Composable
    fun InputWindowContent(modifier: Modifier = Modifier) {
        val window = currentWindow
        AnimatedContent(
            targetState = window,
            modifier = modifier,
            transitionSpec = {
                if (disableAnimation.getValue()) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val target = targetState
                    val initial = initialState
                    val enter = if (target != null) {
                        target.enterAnimation(initial ?: target)
                    } else {
                        EnterTransition.None
                    }
                    val exit = if (initial != null) {
                        initial.exitAnimation(target ?: initial)
                    } else {
                        ExitTransition.None
                    }
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                }
            },
            contentKey = { it },
            label = "InputWindow",
        ) { current ->
            current?.Content()
        }
    }

    override fun onScopeSetupFinished(scope: DynamicScope) {
        this.scope = scope
    }

    fun isAttached(window: InputWindow) = currentWindow === window
}
