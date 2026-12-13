package org.fcitx.fcitx5.android.input.keyboard

/**
 * Select the first candidate only while a real composition is active.
 * If selection fails, preserve the visible composition instead of dropping it on reset.
 */
internal suspend fun selectFirstCandidateOrPreserveComposition(
    hasComposition: Boolean,
    selectFirst: suspend () -> Boolean,
    preserveComposition: suspend () -> Unit
): Boolean {
    if (!hasComposition) return false
    if (selectFirst()) return true
    preserveComposition()
    return false
}

/** Space confirms a composing candidate; otherwise it inserts one literal space. */
internal suspend fun handleT9Space(
    hasComposition: Boolean,
    selectFirst: suspend () -> Boolean,
    preserveComposition: suspend () -> Unit,
    insertSpace: suspend () -> Unit
) {
    if (!selectFirstCandidateOrPreserveComposition(hasComposition, selectFirst, preserveComposition)) {
        insertSpace()
    }
}
