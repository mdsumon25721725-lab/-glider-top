package com.example.data.local

import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

object PasswordHasher {
  private val secureRandom = SecureRandom()

  fun generateSalt(): String {
    val bytes = ByteArray(16)
    secureRandom.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hash(password: String, saltBase64: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(Base64.decode(saltBase64, Base64.NO_WRAP))
    val hashed = digest.digest(password.toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(hashed, Base64.NO_WRAP)
  }

  fun verify(password: String, saltBase64: String, expectedHash: String): Boolean {
    val actual = hash(password, saltBase64)
    return MessageDigest.isEqual(
      actual.toByteArray(Charsets.UTF_8),
      expectedHash.toByteArray(Charsets.UTF_8),
    )
  }
}
