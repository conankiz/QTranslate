package com.github.ahatem.qtranslate.core.glossary

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.github.ahatem.qtranslate.core.shared.logging.CapturingLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class GlossaryRepositoryTest {

    @Test fun `saved terms are cleaned and read back`() = runTest {
        val store = InMemoryStore()
        val writer = GlossaryRepository(File("unused"), CapturingLogger(), Json, store, storageScope = this)

        writer.update(listOf(GlossaryTerm(" cloud ", " đám mây ", " vi "), GlossaryTerm("", "dropped")))
        advanceUntilIdle()

        val expected = listOf(GlossaryTerm("cloud", "đám mây", "vi"))
        assertEquals(expected, writer.terms.value)

        val reader = GlossaryRepository(File("unused"), CapturingLogger(), Json, store, storageScope = this)
        reader.load()
        assertEquals(expected, reader.terms.value)
    }

    private class InMemoryStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }
}
