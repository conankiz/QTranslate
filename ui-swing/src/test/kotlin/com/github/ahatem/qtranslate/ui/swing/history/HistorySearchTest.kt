package com.github.ahatem.qtranslate.ui.swing.history

import com.github.ahatem.qtranslate.core.history.HistorySnapshot
import kotlin.test.Test
import kotlin.test.assertEquals

class HistorySearchTest {
    private fun entry(input: String, output: String) = HistoryEntryState(
        date = "", sourceText = input.take(5), translatedText = output.take(5),
        languages = "", service = "", snapshot = HistorySnapshot(input, output, "en", "vi", "t")
    )

    private val greeting = entry("Good morning everyone", "Chào buổi sáng mọi người")
    private val weather = entry("The weather is nice", "Thời tiết đẹp")
    private val entries = listOf(greeting, weather)

    @Test fun `blank query keeps every entry`() {
        assertEquals(entries, filterHistoryEntries(entries, "   "))
    }

    @Test fun `matches source or translation ignoring case, beyond the shortened cell`() {
        assertEquals(listOf(greeting), filterHistoryEntries(entries, "EVERYONE"))
        assertEquals(listOf(weather), filterHistoryEntries(entries, "thời tiết"))
    }

    @Test fun `every word must match`() {
        assertEquals(listOf(greeting), filterHistoryEntries(entries, "good sáng"))
        assertEquals(emptyList(), filterHistoryEntries(entries, "good weather"))
    }
}
