package com.etenoz.bilek.link

import android.security.keystore.KeyProperties.*
import org.junit.Assert.*
import org.junit.Test

class IdentityPolicyTest {
    @Test fun conscryptCanSignPrehashedTlsTranscript() {
        assertTrue(DIGEST_NONE in tlsDigests())
        assertTrue(DIGEST_SHA256 in tlsDigests())
        assertNotEquals("bilek-v1", TLS_KEY_ALIAS)
    }
}
