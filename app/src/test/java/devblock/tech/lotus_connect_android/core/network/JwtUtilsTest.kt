package devblock.tech.lotus_connect_android.core.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JwtUtilsTest {

    private fun buildJwtWithPayload(payloadJson: String): String {
        val header = encodeBase64Url("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payload = encodeBase64Url(payloadJson.toByteArray())
        return "$header.$payload.signature"
    }

    private fun encodeBase64Url(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val result = StringBuilder()
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val hasB2 = i + 2 < bytes.size
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            result.append(alphabet[b0 shr 2])
            result.append(alphabet[((b0 and 0x03) shl 4) or (b1 shr 4)])
            if (hasB1) {
                result.append(alphabet[((b1 and 0x0F) shl 2) or (b2 shr 6)])
            }
            if (hasB2) {
                result.append(alphabet[b2 and 0x3F])
            }
            i += 3
        }
        return result.toString().replace('+', '-').replace('/', '_')
    }

    @Test
    fun `expired jwt returns true`() {
        val jwt = buildJwtWithPayload("""{"sub":"user-1","exp":1000}""")
        assertTrue(JwtUtils.isTokenExpired(jwt, nowSeconds = 1005L, leewaySeconds = 15L))
    }

    @Test
    fun `jwt within leeway returns true`() {
        val jwt = buildJwtWithPayload("""{"sub":"user-1","exp":1010}""")
        assertTrue(JwtUtils.isTokenExpired(jwt, nowSeconds = 1000L, leewaySeconds = 15L))
    }

    @Test
    fun `valid future jwt returns false`() {
        val jwt = buildJwtWithPayload("""{"sub":"user-1","exp":2000}""")
        assertFalse(JwtUtils.isTokenExpired(jwt, nowSeconds = 1000L, leewaySeconds = 15L))
    }

    @Test
    fun `opaque non-jwt token returns false`() {
        assertFalse(JwtUtils.isTokenExpired("opaque-access-token", nowSeconds = 1000L))
    }

    @Test
    fun `jwt without exp claim returns false`() {
        val jwt = buildJwtWithPayload("""{"sub":"user-1"}""")
        assertFalse(JwtUtils.isTokenExpired(jwt, nowSeconds = 1000L))
    }

    @Test
    fun `null or blank token returns true`() {
        assertTrue(JwtUtils.isTokenExpired(null))
        assertTrue(JwtUtils.isTokenExpired("   "))
    }
}
