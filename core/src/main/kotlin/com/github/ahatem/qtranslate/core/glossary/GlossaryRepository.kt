package com.github.ahatem.qtranslate.core.glossary

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.github.ahatem.qtranslate.api.core.Logger
import com.github.ahatem.qtranslate.core.shared.AppConstants
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Persists the pinned terms of the personal glossary, as one JSON array in its own DataStore file
 * beside the history. [terms] holds the current list for translation to read without suspending.
 *
 * Failures are logged and never surface to translation: an unreadable glossary is an empty one.
 */
class GlossaryRepository(
    appDataDirectory: File,
    private val logger: Logger,
    private val json: Json,
    dataStore: DataStore<Preferences>? = null,
    private val storageScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    persistenceDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val dataStore: DataStore<Preferences> = dataStore ?: PreferenceDataStoreFactory.create(
        scope = CoroutineScope(storageScope.coroutineContext + persistenceDispatcher),
        produceFile = { File(appDataDirectory, "datastore/${AppConstants.DATASTORE_GLOSSARY_FILE}") }
    )

    private val key = stringPreferencesKey("glossary_terms_json")

    private val _terms = MutableStateFlow<List<GlossaryTerm>>(emptyList())
    val terms: StateFlow<List<GlossaryTerm>> = _terms.asStateFlow()

    /** Reads the stored terms into [terms]. */
    suspend fun load() {
        _terms.value = try {
            val stored = dataStore.data.first()[key]
            if (stored.isNullOrBlank()) emptyList() else json.decodeFromString<List<GlossaryTerm>>(stored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.error("Failed to read the glossary, starting empty", e)
            emptyList()
        }
        logger.info("Loaded ${_terms.value.size} glossary terms")
    }

    /** Replaces every term: applied to translation at once, written to disk in the background. */
    fun update(newTerms: List<GlossaryTerm>): Job {
        val cleaned = newTerms
            .map { it.copy(source = it.source.trim(), target = it.target.trim(), targetLanguage = it.targetLanguage.trim()) }
            .filter { it.source.isNotEmpty() && it.target.isNotEmpty() }
        _terms.value = cleaned
        return storageScope.launch {
            try {
                dataStore.edit { it[key] = json.encodeToString(cleaned) }
                logger.info("Saved ${cleaned.size} glossary terms")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.error("Failed to save the glossary", e)
            }
        }
    }
}
