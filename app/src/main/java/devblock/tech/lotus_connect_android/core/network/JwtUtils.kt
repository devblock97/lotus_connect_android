package devblock.tech.lotus_connect_android.core.network

import com.google.gson.JsonParser

object JwtUtils {

    /**
     * Checks whether a JWT access token's `exp` claim is expired.
     * Returns `false` for non-JWT or opaque tokens so server-side 401 handling decides instead.
     */
    fun isTokenExpired(
        token: String?,
        nowSeconds: Long = System.currentTimeMillis() / 1000L,
        leewaySeconds: Long = 15L
    ): Boolean {
        if (token.isNullOrBlank()) return true
        val parts = token.split('.')
        if (parts.size != 3) return false

        return try {
            val payloadBytes = decodeBase64Url(parts[1]) ?: return false
            val json = JsonParser.parseString(String(payloadBytes, Charsets.UTF_8))
            if (!json.isJsonObject) return false

            val expElement = json.asJsonObject.get("exp") ?: return false
            if (!expElement.isJsonPrimitive || !expElement.asJsonPrimitive.isNumber) return false

            val expSeconds = expElement.asLong
            nowSeconds >= (expSeconds - leewaySeconds)
        } catch (_: Exception) {
            false
        }
    }

    internal fun decodeBase64Url(input: String): ByteArray? {
        val clean = input.replace('-', '+').replace('_', '/').trimEnd('=')
        if (clean.isEmpty()) return null

        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var buffer = 0
        var bitsCollected = 0

        for (ch in clean) {
            val value = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '+' -> 62
                '/' -> 63
                else -> return null
            }
            buffer = (buffer shl 6) or value
            bitsCollected += 6
            if (bitsCollected >= 8) {
                bitsCollected -= 8
                out.add(((buffer shr bitsCollected) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
