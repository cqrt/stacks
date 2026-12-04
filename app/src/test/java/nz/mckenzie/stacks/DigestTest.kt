package nz.mckenzie.stacks

import nz.mckenzie.stacks.data.calibre.Digest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The digest example from RFC 2617, section 3.5. */
class DigestTest {

    @Test
    fun `rfc 2617 example produces the documented response`() {
        val challenge = """
            Digest realm="testrealm@host.com",
                   qop="auth,auth-int",
                   nonce="dcd98b7102dd2f0e8b11d0f600bfb0c093",
                   opaque="5ccc069c403ebaf9f0171e9517f40e41"
        """.trimIndent()

        val header = Digest.authorization(
            challenge = challenge,
            method = "GET",
            uri = "/dir/index.html",
            username = "Mufasa",
            password = "Circle Of Life",
            cnonce = "0a4f113b",
        )

        assertNotNull(header)
        val params = Digest.parse(header!!.removePrefix("Digest"))
        assertEquals("6629fae49393a05397450978507c4ef1", params["response"])
        assertEquals("auth", params["qop"])
        assertEquals("00000001", params["nc"])
        assertEquals("Mufasa", params["username"])
    }

    @Test
    fun `quoted values may contain commas`() {
        val params = Digest.parse("Digest realm=\"a, b\", nonce=\"x\", qop=\"auth\"")
        assertEquals("a, b", params["realm"])
        assertEquals("auth", params["qop"])
    }

    @Test
    fun `a challenge without a nonce cannot be answered`() {
        val header = Digest.authorization(
            challenge = "Digest realm=\"realm only\"",
            method = "GET",
            uri = "/",
            username = "user",
            password = "pass",
        )
        assertNull(header)
    }
}


