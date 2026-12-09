package org.fcitx.fcitx5.android

import androidx.test.platform.app.InstrumentationRegistry
import org.fcitx.fcitx5.android.input.handwriting.HandwritingRecognizer
import org.junit.Assert.*
import org.junit.Test

class HandwritingRecognizerTest {
    @Test fun recognizesRealChineseStrokeDataOffline() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val middle = intArrayOf(
            0, 250, 300, 0, 250, 700,
            1, 250, 300, 1, 750, 300, 1, 750, 700,
            2, 250, 700, 2, 750, 700,
            3, 500, 100, 3, 500, 900
        )
        val result = HandwritingRecognizer.recognize(context, middle)
        assertTrue("中 expected in actual candidates: " + result, result.contains("中"))
    }
}
