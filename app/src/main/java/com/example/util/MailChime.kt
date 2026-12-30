package com.example.util

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

/** Plays a subtle, permission-free chime when a new 6-digit OTP email arrives in Glider Mail. */
object MailChime {
  fun playIncomingOtpTone() {
    runCatching {
      val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
      toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 180)
      Handler(Looper.getMainLooper()).postDelayed({ runCatching { toneGen.release() } }, 350)
    }
  }
}
