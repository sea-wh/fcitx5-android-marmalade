package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.T9LockProtocol
import org.junit.Assert.*
import org.junit.Test

class T9LockProtocolTest {
    @Test fun parsesStableChoicesAndUndo() {
        val choices = T9LockProtocol.parse("T9LOCK1;15=ni;42=mi;1023=undo;")!!
        assertEquals(listOf(15, 42, 1023), choices.map { it.id })
        assertEquals(listOf("ni", "mi", "撤销"), choices.map { it.label })
    }

    @Test fun invalidMetadataCannotProduceKeyActions() {
        assertNull(T9LockProtocol.parse("normal preedit"))
        assertEquals(emptyList<T9LockProtocol.Choice>(), T9LockProtocol.parse("T9LOCK1;"))
        assertEquals(listOf(8), T9LockProtocol.parse(
            "T9LOCK1;-1=ni;1024=hao;1023=ni;7=123;8=hao;8=gan;"
        )!!.map { it.id })
    }
}
