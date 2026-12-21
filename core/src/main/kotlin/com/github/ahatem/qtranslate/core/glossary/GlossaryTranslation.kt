package com.github.ahatem.qtranslate.core.glossary

import com.github.ahatem.qtranslate.api.plugin.ServiceError
import com.github.ahatem.qtranslate.api.translator.TranslationRequest
import com.github.ahatem.qtranslate.api.translator.TranslationResponse
import com.github.ahatem.qtranslate.api.translator.Translator
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse

/**
 * Translates [request], keeping every pinned term in [terms] as its pinned target.
 *
 * Terms are swapped for placeholders before the call and restored after it. When the translator
 * does not keep the placeholders intact, the text is translated again without the glossary, so a
 * mangled placeholder never reaches the user. Alternatives and transliteration describe the
 * placeholder text rather than the restored one, so they are dropped when the glossary applied.
 */
suspend fun Translator.translateWithGlossary(
    request: TranslationRequest,
    terms: List<GlossaryTerm>
): Result<TranslationResponse, ServiceError> {
    val protected = protectGlossaryTerms(request.text, terms, request.targetLanguage.tag)
        ?: return translate(request)

    val result = translate(request.copy(text = protected.text))
    val response = result.getOrElse { return result }
    val restored = restoreGlossaryTerms(response.translatedText, protected)
        ?: return translate(request)
    return Ok(response.copy(translatedText = restored, alternatives = emptyList(), transliteration = null))
}
