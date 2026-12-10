/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.widget.Toast
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.transition.Slide
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.CapabilityFlag
import org.fcitx.fcitx5.android.core.CapabilityFlags
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.bar.KawaiiBarComponent
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcastReceiver
import org.fcitx.fcitx5.android.input.broadcast.ReturnKeyDrawableComponent
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.picker.PickerWindow
import org.fcitx.fcitx5.android.input.handwriting.HandwritingWindow
import org.fcitx.fcitx5.android.input.popup.PopupActionListener
import org.fcitx.fcitx5.android.input.popup.PopupComponent
import org.fcitx.fcitx5.android.input.wm.EssentialWindow
import org.fcitx.fcitx5.android.input.wm.InputWindow
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.mechdancer.dependency.manager.must
import splitties.views.dsl.core.add
import splitties.views.dsl.core.frameLayout
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent

class KeyboardWindow(
    private val onT9LayoutChanged: (Boolean) -> Unit = {},
) : InputWindow.SimpleInputWindow<KeyboardWindow>(), EssentialWindow,
    InputBroadcastReceiver {

    private val service by manager.inputMethodService()
    private val fcitx by manager.fcitx()
    private val theme by manager.theme()
    private val commonKeyActionListener: CommonKeyActionListener by manager.must()
    private val windowManager: InputWindowManager by manager.must()
    private val popup: PopupComponent by manager.must()
    private val bar: KawaiiBarComponent by manager.must()
    private val returnKeyDrawable: ReturnKeyDrawableComponent by manager.must()

    companion object : EssentialWindow.Key

    override val key: EssentialWindow.Key
        get() = KeyboardWindow

    override fun enterAnimation(lastWindow: InputWindow) = Slide().apply {
        slideEdge = Gravity.BOTTOM
    }.takeIf {
        // disable animation switching between picker
        lastWindow !is PickerWindow
    }

    override fun exitAnimation(nextWindow: InputWindow) =
        super.exitAnimation(nextWindow).takeIf {
            // disable animation switching between picker
            nextWindow !is PickerWindow
        }

    private lateinit var keyboardView: FrameLayout

    private val keyboards: HashMap<String, BaseKeyboard> by lazy {
        hashMapOf(
            TextKeyboard.Name to TextKeyboard(context, theme),
            T9Keyboard.Name to T9Keyboard(context, theme),
            T9NumberKeyboard.Name to T9NumberKeyboard(context, theme),
            NumberKeyboard.Name to NumberKeyboard(context, theme)
        )
    }
    private var currentKeyboardName = ""
    private var lastSymbolType: String by AppPrefs.getInstance().internal.lastSymbolLayout
    private var chinesePinyinNineKey: Boolean by AppPrefs.getInstance().internal.chinesePinyinNineKey
    private var inputRequiresNumericLayout = false
    private var isPasswordInput = false
    private val showVoiceInputButton = AppPrefs.getInstance().keyboard.showVoiceInputButton
    private var lastInputMethodUniqueName = ""
    private var voiceListeningJob: Job? = null

    private val currentKeyboard: BaseKeyboard? get() = keyboards[currentKeyboardName]

    private val keyActionListener = KeyActionListener { action, source ->
        when (action) {
            is KeyAction.LayoutSwitchAction -> switchLayout(action.act)
            KeyAction.ResetCompositionAction -> service.postFcitxJob { reset() }
            KeyAction.VoiceInputAction -> service.toggleMarmaladeVoiceInput()
            KeyAction.VoiceInputSettingsAction -> service.openMarmaladeVoiceSettings()
            KeyAction.LangSwitchAction -> togglePrimaryLanguage(source)
            else -> commonKeyActionListener.listener.onKeyAction(action, source)
        }
    }

    private val popupActionListener: PopupActionListener by lazy {
        popup.listener
    }

    // This will be called EXACTLY ONCE
    override fun onCreateView(): View {
        keyboardView = context.frameLayout(R.id.keyboard_view)
        attachLayout(TextKeyboard.Name)
        return keyboardView
    }

    private fun detachCurrentLayout() {
        currentKeyboard?.also {
            it.onDetach()
            keyboardView.removeView(it)
            it.keyActionListener = null
            it.popupActionListener = null
        }
    }

    private fun attachLayout(target: String) {
        currentKeyboardName = target
        onT9LayoutChanged(target == T9Keyboard.Name || target == T9NumberKeyboard.Name)
        currentKeyboard?.let {
            it.keyActionListener = keyActionListener
            it.popupActionListener = popupActionListener
            keyboardView.apply { add(it, lParams(matchParent, matchParent)) }
            it.onAttach()
            it.onReturnDrawableUpdate(returnKeyDrawable.resourceId)
            it.onInputMethodUpdate(fcitx.runImmediately { inputMethodEntryCached })
            configureSpaceVoiceHold(it)
            if (it is T9Keyboard) {
                it.setVoiceInputVisible(showVoiceInputButton.getValue() && !isPasswordInput)
                it.setVoiceListening(service.marmaladeVoiceListening.value)
                it.updatePinyinRail(fcitx.runImmediately { inputPanelCached.auxDown.toString() })
            }
        }
    }

    fun switchLayout(to: String, remember: Boolean = true) {
        val target = if (to == T9NumberKeyboard.ReturnToText) {
            textLayoutForInputMethod(fcitx.runImmediately { inputMethodEntryCached }) ?: TextKeyboard.Name
        } else to.ifEmpty { lastSymbolType }
        ContextCompat.getMainExecutor(service).execute {
            if (keyboards.containsKey(target)) {
                if (remember && target != TextKeyboard.Name && target != T9Keyboard.Name && target != T9NumberKeyboard.Name) {
                    lastSymbolType = target
                }
                if (target == currentKeyboardName) return@execute
                if (target == T9NumberKeyboard.Name) {
                    // Do not carry an unfinished pinyin composition into direct numeric mode.
                    service.postFcitxJob { reset() }
                }
                detachCurrentLayout()
                attachLayout(target)
                // Keep toolbar actions in sync even when the IME switches layout
                // during the initial input-view attachment sequence.
                notifyBarLayoutChanged()
            } else {
                if (remember) {
                    lastSymbolType = PickerWindow.Key.Symbol.name
                }
                windowManager.attachWindow(PickerWindow.Key.Symbol)
            }
        }
    }

    private fun textLayoutForInputMethod(ime: InputMethodEntry): String? =
        KeyboardLayoutPolicy.textLayout(ime.uniqueName, ime.languageCode, chinesePinyinNineKey)

    private fun togglePrimaryLanguage(source: KeyActionListener.Source) {
        val engine = fcitx.runImmediately { inputMethodEntryCached.uniqueName }
        val opposite = KeyboardLayoutPolicy.oppositeEngine(engine)
        if (opposite == null) {
            commonKeyActionListener.listener.onKeyAction(KeyAction.LangSwitchAction, source)
        } else {
            selectTextLanguage(opposite)
        }
    }

    private fun selectTextLanguage(engine: String, nineKey: Boolean? = null) {
        if (inputRequiresNumericLayout || isPasswordInput) return
        service.postFcitxJob {
            val enabled = enabledIme().map { it.uniqueName }
            if (engine !in enabled) {
                if (availableIme().none { it.uniqueName == engine }) {
                    service.lifecycleScope.launch {
                        Toast.makeText(context, R.string.layout_engine_unavailable, Toast.LENGTH_SHORT).show()
                    }
                    return@postFcitxJob
                }
                setEnabledIme((enabled + engine).distinct().toTypedArray())
            }
            // A T9 composition cannot be carried into a letter keyboard or another engine.
            if (nineKey != null && nineKey != chinesePinyinNineKey) {
                reset()
                chinesePinyinNineKey = nineKey
            }
            if (currentIme().uniqueName != engine) activateIme(engine)
            service.lifecycleScope.launch {
                if (!inputRequiresNumericLayout && !isPasswordInput) {
                    if (!windowManager.isAttached(this@KeyboardWindow)) windowManager.attachWindow(KeyboardWindow)
                    val target = KeyboardLayoutPolicy.textLayout(engine, "", chinesePinyinNineKey)
                        ?: TextKeyboard.Name
                    switchLayout(target, remember = false)
                }
            }
        }
    }

    /** The layout grid replaces only the keyboard area. */
    fun showLayoutPicker() {
        if (inputRequiresNumericLayout || isPasswordInput) return
        val engine = fcitx.runImmediately { inputMethodEntryCached.uniqueName }
        val selected = when {
            windowManager.isAttached(windowManager.getEssentialWindow(HandwritingWindow)) -> 4
            currentKeyboardName == T9NumberKeyboard.Name -> 3
            engine == KeyboardLayoutPolicy.PINYIN -> if (chinesePinyinNineKey) 0 else 1
            engine == KeyboardLayoutPolicy.ENGLISH -> 2
            else -> -1
        }
        windowManager.attachWindow(LayoutPickerWindow(selected) { which ->
            if (inputRequiresNumericLayout || isPasswordInput) {
                windowManager.attachWindow(KeyboardWindow)
            } else when (which) {
                0 -> selectTextLanguage(KeyboardLayoutPolicy.PINYIN, true)
                1 -> selectTextLanguage(KeyboardLayoutPolicy.PINYIN, false)
                2 -> selectTextLanguage(KeyboardLayoutPolicy.ENGLISH)
                3 -> {
                    windowManager.attachWindow(KeyboardWindow)
                    switchLayout(T9NumberKeyboard.Name, remember = false)
                }
                4 -> {
                    service.postFcitxJob {
                        reset()
                        service.lifecycleScope.launch {
                            if (!isPasswordInput && !inputRequiresNumericLayout)
                                windowManager.attachWindow(HandwritingWindow)
                        }
                    }
                }
                5 -> {
                    windowManager.attachWindow(KeyboardWindow)
                    commonKeyActionListener.listener.onKeyAction(
                        KeyAction.ShowInputMethodPickerAction, KeyActionListener.Source.Keyboard
                    )
                }
            }
        })
    }

    private fun configureSpaceVoiceHold(keyboard: BaseKeyboard) {
        val enabled = showVoiceInputButton.getValue() && !isPasswordInput &&
            !inputRequiresNumericLayout && (keyboard is T9Keyboard || keyboard is TextKeyboard)
        keyboard.configureSpaceVoiceHold(
            if (enabled) service::beginHeldMarmaladeVoiceInput else null,
            if (enabled) service::finishHeldMarmaladeVoiceInput else null
        )
    }

    override fun onStartInput(info: EditorInfo, capFlags: CapabilityFlags) {
        isPasswordInput = capFlags.has(CapabilityFlag.Password)
        val inputClass = info.inputType and InputType.TYPE_MASK_CLASS
        inputRequiresNumericLayout = inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE
        val ime = fcitx.runImmediately { inputMethodEntryCached }
        lastInputMethodUniqueName = ime.uniqueName
        val targetLayout = if (inputRequiresNumericLayout) {
            NumberKeyboard.Name
        } else {
            textLayoutForInputMethod(ime) ?: TextKeyboard.Name
        }
        switchLayout(targetLayout, remember = false)
        ContextCompat.getMainExecutor(service).execute {
            currentKeyboard?.let(::configureSpaceVoiceHold)
            (currentKeyboard as? T9Keyboard)?.setVoiceInputVisible(
                showVoiceInputButton.getValue() && !isPasswordInput
            )
        }
    }

    override fun onImeUpdate(ime: InputMethodEntry) {
        val inputMethodChanged = ime.uniqueName != lastInputMethodUniqueName
        lastInputMethodUniqueName = ime.uniqueName
        if (!inputRequiresNumericLayout && inputMethodChanged) {
            val targetLayout = textLayoutForInputMethod(ime)
            if (targetLayout != null && targetLayout != currentKeyboardName) {
                switchLayout(targetLayout, remember = false)
            }
        }
        currentKeyboard?.onInputMethodUpdate(ime)
    }

    override fun onInputPanelUpdate(data: FcitxEvent.InputPanelEvent.Data) {
        (currentKeyboard as? T9Keyboard)?.updatePinyinRail(data.auxDown.toString())
    }

    override fun onPunctuationUpdate(mapping: Map<String, String>) {
        currentKeyboard?.onPunctuationUpdate(mapping)
    }

    override fun onReturnKeyDrawableUpdate(resourceId: Int) {
        currentKeyboard?.onReturnDrawableUpdate(resourceId)
    }

    override fun onAttached() {
        currentKeyboard?.let {
            it.keyActionListener = keyActionListener
            it.popupActionListener = popupActionListener
            it.onAttach()
            configureSpaceVoiceHold(it)
            if (it is T9Keyboard) {
                it.updatePinyinRail(fcitx.runImmediately { inputPanelCached.auxDown.toString() })
            }
        }
        notifyBarLayoutChanged()
        observeVoiceListening()
    }

    private fun observeVoiceListening() {
        voiceListeningJob?.cancel()
        voiceListeningJob = service.lifecycleScope.launch {
            service.marmaladeVoiceListening.collect { listening ->
                (keyboards[T9Keyboard.Name] as? T9Keyboard)?.setVoiceListening(listening)
            }
        }
    }

    override fun onDetached() {
        voiceListeningJob?.cancel()
        voiceListeningJob = null
        currentKeyboard?.let {
            it.onDetach()
            it.keyActionListener = null
            it.popupActionListener = null
        }
        popup.dismissAll()
    }

    // Call this when
    // 1) the keyboard window was newly attached
    // 2) currently keyboard window is attached and switchLayout was used
    private fun notifyBarLayoutChanged() {
        bar.onKeyboardLayoutSwitched(
            isNumber = currentKeyboardName == NumberKeyboard.Name ||
                currentKeyboardName == T9NumberKeyboard.Name
        )
    }
}