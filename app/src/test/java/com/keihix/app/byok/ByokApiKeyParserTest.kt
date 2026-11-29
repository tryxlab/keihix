package com.keihix.app.byok

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ByokApiKeyParserTest {

    private val sampleLegacyKey = "AIzaSyD-9xYzAbCdEfGhIjKlMnOpQrStUvWxYz12"
    private val sampleAuthKey = "AQ.Ab8RN6L9xYzAbCdEfGhIjKlMnOpQrStUvWxYz123456"

    @Test
    fun sanitize_removesWhitespaceNewlinesAndQuotes() {
        val raw = "  \"'$sampleAuthKey'\" \n\r\t "
        assertEquals(sampleAuthKey, ByokApiKeyParser.sanitize(raw))
    }

    @Test
    fun extractCandidateFromClipboard_extractsLegacyAndAqKeys() {
        assertNull(ByokApiKeyParser.extractCandidateFromClipboard(null))
        assertNull(ByokApiKeyParser.extractCandidateFromClipboard("   "))
        assertNull(ByokApiKeyParser.extractCandidateFromClipboard("https://aistudio.google.com/apikey"))

        assertEquals(
            sampleLegacyKey,
            ByokApiKeyParser.extractCandidateFromClipboard("  $sampleLegacyKey\n")
        )
        assertEquals(
            sampleLegacyKey,
            ByokApiKeyParser.extractCandidateFromClipboard("Your API key is: $sampleLegacyKey (keep it secret)")
        )
        assertEquals(
            sampleAuthKey,
            ByokApiKeyParser.extractCandidateFromClipboard("  $sampleAuthKey\n")
        )
        assertEquals(
            sampleAuthKey,
            ByokApiKeyParser.extractCandidateFromClipboard("Key: $sampleAuthKey.")
        )
    }

    @Test
    fun maskKey_masksProperly() {
        assertEquals("AIzaSy...Yz12", ByokApiKeyParser.maskKey(sampleLegacyKey))
        assertEquals("AQ.Ab8...3456", ByokApiKeyParser.maskKey(sampleAuthKey))
        assertEquals("••••••••", ByokApiKeyParser.maskKey("short"))
    }

    @Test
    fun diagnoseInput_handlesLegacyAndAqKeysWithWhitespace() {
        val legacyResult = ByokApiKeyParser.diagnoseInput("  $sampleLegacyKey\n ")
        assertTrue(legacyResult is ByokApiKeyParser.KeyInputDiagnosis.ValidCandidate)
        assertEquals(sampleLegacyKey, (legacyResult as ByokApiKeyParser.KeyInputDiagnosis.ValidCandidate).sanitizedKey)

        val authResult = ByokApiKeyParser.diagnoseInput("  $sampleAuthKey\n ")
        assertTrue(authResult is ByokApiKeyParser.KeyInputDiagnosis.ValidCandidate)
        assertEquals(sampleAuthKey, (authResult as ByokApiKeyParser.KeyInputDiagnosis.ValidCandidate).sanitizedKey)
    }

    @Test
    fun diagnoseInput_rejectsEmptyUrlSentenceAndShortInput() {
        assertTrue(ByokApiKeyParser.diagnoseInput("   ") is ByokApiKeyParser.KeyInputDiagnosis.Invalid)

        val urlDiag = ByokApiKeyParser.diagnoseInput("https://aistudio.google.com/apikey")
        assertTrue(urlDiag is ByokApiKeyParser.KeyInputDiagnosis.Invalid)
        assertTrue((urlDiag as ByokApiKeyParser.KeyInputDiagnosis.Invalid).message.contains("URL"))

        val sentenceDiag = ByokApiKeyParser.diagnoseInput("これは テスト の 文章 です")
        assertTrue(sentenceDiag is ByokApiKeyParser.KeyInputDiagnosis.Invalid)

        val shortDiag = ByokApiKeyParser.diagnoseInput("AQ.ShortKey")
        assertTrue(shortDiag is ByokApiKeyParser.KeyInputDiagnosis.Invalid)
    }

    @Test
    fun diagnoseInput_allowsUnknownLongSingleTokenAsWarning() {
        val futureFormatKey = "sk-future-key-format-1234567890abcdef"
        val result = ByokApiKeyParser.diagnoseInput(" $futureFormatKey ")
        assertTrue(result is ByokApiKeyParser.KeyInputDiagnosis.Warning)
        val warning = result as ByokApiKeyParser.KeyInputDiagnosis.Warning
        assertEquals(futureFormatKey, warning.sanitizedKey)
    }
}
