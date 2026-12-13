/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2024-2025 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input

import android.view.View
import android.view.WindowInsets
import android.widget.PopupMenu
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.CandidateWord
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.data.InputFeedbacks
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.data.theme.ThemePrefs
import org.fcitx.fcitx5.android.utils.item
import org.fcitx.fcitx5.android.utils.navbarFrameHeight
import org.fcitx.fcitx5.android.utils.styledColorOrDefault
import splitties.views.dsl.core.withTheme
import kotlin.math.max

abstract class BaseInputView(
    val service: FcitxInputMethodService,
    val fcitx: FcitxConnection,
    val theme: Theme
) : ConstraintLayout(service) {

    /**
     * Update UI (from cached events in FcitxAPI) to match fcitx's state, before ready to receive real events
     */
    protected abstract fun onStartHandleFcitxEvent()

    protected abstract fun handleFcitxEvent(it: FcitxEvent<*>)

    private var eventHandlerJob: Job? = null

    private fun setupFcitxEventHandler() {
        eventHandlerJob = service.lifecycleScope.launch {
            fcitx.runImmediately { eventFlow }.collect {
                handleFcitxEvent(it)
            }
        }
    }

    var handleEvents = false
        set(value) {
            field = value
            if (field) {
                onStartHandleFcitxEvent()
                if (eventHandlerJob == null) {
                    setupFcitxEventHandler()
                }
            } else {
                eventHandlerJob?.cancel()
                eventHandlerJob = null
            }
        }

    private fun triggerCandidateAction(idx: Int, candidate: CandidateWord, actionIdx: Int) {
        service.postFcitxJob {
            // The menu can outlive the candidate list it was opened for.
            // Revalidate and trigger in the same serialized Fcitx job.
            if (candidate.matchesCandidateSnapshot(getCandidates(idx, 1).firstOrNull())) {
                triggerCandidateAction(idx, actionIdx)
            }
        }
    }

    private var candidateActionMenu: PopupMenu? = null
    private var candidateActionMenuJob: Job? = null
    private var candidateActionMenuRequestId = 0L

    val themedContext = context.withTheme(R.style.Theme_InputViewTheme)

    fun showCandidateActionMenu(idx: Int, candidate: CandidateWord, view: View) {
        val requestId = ++candidateActionMenuRequestId
        candidateActionMenuJob?.cancel()
        candidateActionMenu?.dismiss()
        candidateActionMenu = null
        candidateActionMenuJob = service.lifecycleScope.launch {
            val actions = fcitx.runOnReady {
                val current = getCandidates(idx, 1).firstOrNull()
                if (candidate.matchesCandidateSnapshot(current)) getCandidateActions(idx)
                else emptyArray()
            }
            // Ignore stale requests and views recycled/detached while the native query ran.
            if (requestId != candidateActionMenuRequestId || !view.isAttachedToWindow || actions.isEmpty()) {
                return@launch
            }
            InputFeedbacks.hapticFeedback(view, longPress = true)
            val menu = PopupMenu(themedContext, view)
            menu.menu.add(buildSpannedString {
                bold {
                    color(
                        context.styledColorOrDefault(
                            android.R.attr.colorAccent,
                            theme.genericActiveForegroundColor
                        )
                    ) {
                        append(candidate.text)
                    }
                }
            }).apply {
                isEnabled = false
            }
            actions.forEach { action ->
                menu.menu.item(action.text) {
                    triggerCandidateAction(idx, candidate, action.id)
                }
            }
            menu.setOnDismissListener {
                if (candidateActionMenu === menu) candidateActionMenu = null
            }
            candidateActionMenu = menu
            menu.show()
        }
    }

    private val navbarBackground by ThemeManager.prefs.navbarBackground

    protected fun getNavBarBottomInset(windowInsets: WindowInsets): Int {
        if (navbarBackground != ThemePrefs.NavbarBackground.Full) {
            return 0
        }
        val insets = WindowInsetsCompat.toWindowInsetsCompat(windowInsets)
        // use navigation bar insets when available
        val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
        // in case navigation bar insets goes wrong (eg. on LineageOS 21+ with gesture navigation)
        // use mandatory system gesture insets
        val mandatory = insets.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures())
        var insetsBottom = max(navBars.bottom, mandatory.bottom)
        if (insetsBottom <= 0) {
            // check system gesture insets and fallback to navigation_bar_frame_height just in case
            val gesturesBottom = insets.getInsets(WindowInsetsCompat.Type.systemGestures()).bottom
            if (gesturesBottom > 0) {
                insetsBottom = max(gesturesBottom, context.navbarFrameHeight())
            }
        }
        return insetsBottom
    }

    private val ignoreSystemWindowInsets by AppPrefs.getInstance().advanced.ignoreSystemWindowInsets

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (ignoreSystemWindowInsets) {
            // suppress view's own onApplyWindowInsets
            setOnApplyWindowInsetsListener { _, insets -> insets }
        } else {
            // on API 35+, we must call requestApplyInsets() manually after replacing views,
            // otherwise View#onApplyWindowInsets won't be called. ¯\_(ツ)_/¯
            requestApplyInsets()
        }
    }

    override fun onDetachedFromWindow() {
        candidateActionMenuRequestId++
        candidateActionMenuJob?.cancel()
        candidateActionMenuJob = null
        candidateActionMenu?.dismiss()
        candidateActionMenu = null
        handleEvents = false
        super.onDetachedFromWindow()
    }
}
