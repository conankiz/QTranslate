package com.github.ahatem.qtranslate.core.glossary

import kotlinx.serialization.Serializable
import java.util.Locale
import java.util.regex.Pattern

/**
 * A pinned term: [source] is always rendered as [target] in a translation.
 *
 * @param targetLanguage the language tag the term applies to, or blank for every target language.
 *                       A language-specific term wins over a blank one with the same source.
 */
@Serializable
data class GlossaryTerm(
    val source: String,
    val target: String,
    val targetLanguage: String = ""
)

/** [text] with each pinned term replaced by a placeholder, and the target text of each placeholder by index. */
internal data class ProtectedText(val text: String, val replacements: List<String>)

/**
 * Replaces every pinned term in [text] with a placeholder the translator should pass through, so
 * that [restoreGlossaryTerms] can put the pinned target back. Matching ignores case, prefers the
 * longest term, and does not match inside a longer word for scripts that separate words.
 *
 * Null when no term applies to [targetLanguage] or none occurs in [text]: translate as usual.
 */
internal fun protectGlossaryTerms(text: String, terms: List<GlossaryTerm>, targetLanguage: String): ProtectedText? {
    val applicable = terms
        .map { it.copy(source = it.source.trim(), target = it.target.trim(), targetLanguage = it.targetLanguage.trim()) }
        .filter { it.source.isNotEmpty() && it.target.isNotEmpty() }
        .filter { it.targetLanguage.isEmpty() || it.targetLanguage.equals(targetLanguage, ignoreCase = true) }
    if (applicable.isEmpty()) return null

    // Specific terms last, so associateBy keeps them over a blank-language term with the same source.
    val bySource = applicable
        .sortedBy { it.targetLanguage.isNotEmpty() }
        .associateBy { it.source.lowercase(Locale.ROOT) }
    val alternation = bySource.values
        .sortedByDescending { it.source.length }
        .joinToString("|") { termPattern(it.source) }
    val pattern = Pattern.compile(alternation, Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE).toRegex()

    val replacements = mutableListOf<String>()
    val protected = pattern.replace(text) { match ->
        val term = bySource[match.value.lowercase(Locale.ROOT)]
        if (term == null) {
            match.value
        } else {
            replacements += term.target
            glossaryPlaceholder(replacements.size - 1)
        }
    }
    return if (replacements.isEmpty()) null else ProtectedText(protected, replacements)
}

/**
 * Puts the pinned targets back in place of the placeholders in [translated].
 *
 * Null when the translator lost, invented or mangled a placeholder beyond recognition: the caller
 * then falls back to an ordinary translation rather than showing a broken one.
 */
internal fun restoreGlossaryTerms(translated: String, protected: ProtectedText): String? {
    val seen = BooleanArray(protected.replacements.size)
    var broken = false
    val restored = PLACEHOLDER.replace(translated) { match ->
        val index = match.groupValues[1].toIntOrNull()
        val target = index?.let { protected.replacements.getOrNull(it) }
        if (index == null || target == null) {
            broken = true
            match.value
        } else {
            seen[index] = true
            target
        }
    }
    return if (broken || !seen.all { it }) null else restored
}

/** Letters and digits only, so engines treat it as a name to keep rather than words to translate. */
internal fun glossaryPlaceholder(index: Int): String = "QTG${index}Z"

/** Tolerates the case changes and inserted spaces some engines apply to unknown tokens. */
private val PLACEHOLDER = Regex("""Q\s*T\s*G\s*(\d+)\s*Z""", RegexOption.IGNORE_CASE)

private fun termPattern(source: String): String {
    val start = if (needsWordBoundary(source.first())) "(?<![\\p{L}\\p{N}])" else ""
    val end = if (needsWordBoundary(source.last())) "(?![\\p{L}\\p{N}])" else ""
    return start + Pattern.quote(source) + end
}

/** Scripts from CJK onwards do not separate words with spaces, so a boundary would never match there. */
private fun needsWordBoundary(edge: Char): Boolean = edge.isLetterOrDigit() && edge.code < 0x2E80
