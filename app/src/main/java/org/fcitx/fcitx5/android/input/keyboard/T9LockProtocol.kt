/* SPDX-License-Identifier: LGPL-2.1-or-later */
package org.fcitx.fcitx5.android.input.keyboard

internal object T9LockProtocol {
    const val PREFIX = "T9LOCK1;"
    const val KEY_BASE = 0x0100e000
    const val UNDO = 1023

    data class Choice(val id: Int, val syllable: String) {
        val label get() = if (id == UNDO) "撤销" else syllable
    }

    fun parse(text: String): List<Choice>? {
        if (!text.startsWith(PREFIX)) return null
        return text.removePrefix(PREFIX).split(';').mapNotNull { token ->
            val pos = token.indexOf('=')
            if (pos <= 0) return@mapNotNull null
            val id = token.substring(0, pos).toIntOrNull() ?: return@mapNotNull null
            val syllable = token.substring(pos + 1)
            if ((id == UNDO && syllable == "undo") ||
                (id in 0 until UNDO && syllable.length in 1..6 &&
                    syllable.all { it in 'a'..'z' })) Choice(id, syllable)
            else null
        }.distinctBy { it.id }
    }
}
