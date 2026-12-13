/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.core

data class CandidateWord @JvmOverloads constructor(
    val label: String,
    val text: String,
    val comment: String,
    val spaceBetweenComment: Boolean = true
) {
    /**
     * Compares the visible candidate identity with a fresh native snapshot.
     * Bulk candidate adapters omit labels, so a missing label on either side
     * is treated as unspecified while text/comment formatting must still match.
     */
    internal fun matchesCandidateSnapshot(other: CandidateWord?): Boolean {
        if (other == null) return false
        return text == other.text &&
            comment == other.comment &&
            spaceBetweenComment == other.spaceBetweenComment &&
            (label.isBlank() || other.label.isBlank() || label == other.label)
    }

    fun textWithComment(): String {
        return buildString {
            append(text)
            if (comment.isNotBlank()) {
                if (spaceBetweenComment) {
                    append(" ")
                }
                append(comment)
            }
        }
    }

    companion object {
        val Empty = CandidateWord("", "", "", false)
    }
}
