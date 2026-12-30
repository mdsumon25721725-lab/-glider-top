package com.example.data.model

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object DevTokenCrypto {
  private val random = SecureRandom()

  private fun randomHex(byteCount: Int): String {
    val bytes = ByteArray(byteCount)
    random.nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun generateAppId(): String = "app_${randomHex(4)}"

  fun generateRawToken(): String = "gld_live_${randomHex(16)}"

  fun prefixOf(rawToken: String): String =
    if (rawToken.length > 15) rawToken.take(15) + "…" else rawToken

  fun hashToken(rawToken: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = digest.digest(rawToken.trim().toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }
}
