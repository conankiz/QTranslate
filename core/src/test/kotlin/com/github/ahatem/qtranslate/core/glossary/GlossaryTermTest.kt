package com.github.ahatem.qtranslate.core.glossary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GlossaryTermTest {

    @Test fun `terms become placeholders and come back as their targets`() {
        val terms = listOf(GlossaryTerm("pull request", "PR"), GlossaryTerm("merge", "hợp nhất"))
        val protected = protectGlossaryTerms("Please Merge the pull request today", terms, "vi")!!

        assertEquals("Please QTG0Z the QTG1Z today", protected.text)
        assertEquals(listOf("hợp nhất", "PR"), protected.replacements)
        assertEquals("Vui lòng hợp nhất PR hôm nay", restoreGlossaryTerms("Vui lòng QTG0Z QTG1Z hôm nay", protected))
    }

    @Test fun `longest term wins and words are not matched inside longer words`() {
        val terms = listOf(GlossaryTerm("cat", "mèo"), GlossaryTerm("cat food", "thức ăn cho mèo"))

        assertEquals("QTG0Z and concatenate", protectGlossaryTerms("cat food and concatenate", terms, "vi")!!.text)
        assertNull(protectGlossaryTerms("concatenate", terms, "vi"))
    }

    @Test fun `scripts without spaces still match inside a sentence`() {
        val protected = protectGlossaryTerms("我喜欢猫咪", listOf(GlossaryTerm("猫咪", "mèo con")), "vi")!!
        assertEquals("我喜欢QTG0Z", protected.text)
    }

    @Test fun `case is ignored beyond ASCII`() {
        val protected = protectGlossaryTerms("ĐÀ NẴNG", listOf(GlossaryTerm("đà nẵng", "Da Nang")), "en")
        assertEquals("QTG0Z", protected!!.text)
    }

    @Test fun `language filter applies and a specific term beats a general one`() {
        val terms = listOf(
            GlossaryTerm("cloud", "cloud"),
            GlossaryTerm("cloud", "đám mây", targetLanguage = "vi"),
            GlossaryTerm("server", "máy chủ", targetLanguage = "vi"),
        )

        assertEquals(listOf("đám mây", "máy chủ"), protectGlossaryTerms("cloud server", terms, "VI")!!.replacements)
        assertEquals(listOf("cloud"), protectGlossaryTerms("cloud server", terms, "fr")!!.replacements)
    }

    @Test fun `blank terms are ignored`() {
        assertNull(protectGlossaryTerms("hello", listOf(GlossaryTerm(" ", "x"), GlossaryTerm("hello", "")), "vi"))
    }

    @Test fun `restore tolerates case and spacing changes`() {
        val protected = ProtectedText("QTG0Z", listOf("PR"))
        assertEquals("a PR b", restoreGlossaryTerms("a qtg 0 z b", protected))
    }

    @Test fun `a lost or invented placeholder fails the restore`() {
        val protected = ProtectedText("QTG0Z QTG1Z", listOf("A", "B"))
        assertNull(restoreGlossaryTerms("only QTG0Z", protected))
        assertNull(restoreGlossaryTerms("QTG0Z QTG1Z QTG7Z", protected))
    }
}
