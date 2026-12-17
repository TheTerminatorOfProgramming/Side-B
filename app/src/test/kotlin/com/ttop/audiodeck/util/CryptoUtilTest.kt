package com.ttop.audiodeck.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CryptoUtilTest {

    @Test
    fun `encrypt and decrypt round-trip with randomized IV`() {
        val secret = "sk-test-token-12345-unicode-🎵"
        val first = CryptoUtil.encrypt(secret)
        val second = CryptoUtil.encrypt(secret)

        assertTrue(first.startsWith("v2:") || first.startsWith("v2f:"))
        assertNotEquals("Random IV must produce distinct ciphertexts", first, second)
        assertEquals(secret, CryptoUtil.decrypt(first))
        assertEquals(secret, CryptoUtil.decrypt(second))
    }

    @Test
    fun `decrypt transparently handles legacy AES-CBC payloads`() {
        val secret = "legacy_lastfm_session_key_abcdef"
        val legacyCiphertext = CryptoUtil.encryptLegacyForTest(secret)

        assertEquals(secret, CryptoUtil.decrypt(legacyCiphertext))
    }
}
