package com.github.ahatem.qtranslate.core.glossary

import com.github.ahatem.qtranslate.api.language.LanguageCode
import com.github.ahatem.qtranslate.api.plugin.ServiceError
import com.github.ahatem.qtranslate.api.plugin.SupportedLanguages
import com.github.ahatem.qtranslate.api.translator.TranslationRequest
import com.github.ahatem.qtranslate.api.translator.TranslationResponse
import com.github.ahatem.qtranslate.api.translator.Translator
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.get
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GlossaryTranslationTest {

    private val request = TranslationRequest("open the cloud console", LanguageCode("en"), LanguageCode("vi"))
    private val terms = listOf(GlossaryTerm("cloud", "đám mây"))

    @Test fun `pinned term replaces whatever the translator would have said`() = runTest {
        val translator = FakeTranslator { text -> text.replace("open the", "mở").replace("console", "bảng điều khiển") }

        val result = translator.translateWithGlossary(request, terms)

        assertEquals("mở đám mây bảng điều khiển", result.get()!!.translatedText)
        assertEquals(listOf("open the QTG0Z console"), translator.received)
    }

    @Test fun `a mangled placeholder falls back to an ordinary translation`() = runTest {
        val translator = FakeTranslator { text -> text.replace("QTG0Z", "something") }

        val result = translator.translateWithGlossary(request, terms)

        assertEquals("open the cloud console", result.get()!!.translatedText)
        assertEquals(listOf("open the QTG0Z console", "open the cloud console"), translator.received)
    }

    @Test fun `no matching term sends the text unchanged`() = runTest {
        val translator = FakeTranslator { it }

        translator.translateWithGlossary(request, listOf(GlossaryTerm("server", "máy chủ")))

        assertEquals(listOf("open the cloud console"), translator.received)
    }

    private class FakeTranslator(private val render: (String) -> String) : Translator {
        val received = mutableListOf<String>()
        override val key = "fake"
        override val name = key
        override val version = "test"
        override val supportedLanguages = SupportedLanguages.All

        override suspend fun translate(request: TranslationRequest): Result<TranslationResponse, ServiceError> {
            received += request.text
            return Ok(TranslationResponse(render(request.text), alternatives = listOf("alt")))
        }
    }
}
