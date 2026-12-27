package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-latency PCM audio synthesizer inspired by both the attached HTML5
 * oscilloscope sine beeps (620/540/410/310/240 Hz) and the authentic 1958
 * Donner Model 30 electromechanical relay clicks of Tennis for Two.
 */
class OscilloscopeAudioEngine {
  private val sampleRate = 44100

  @Volatile
  var enabled: Boolean = true

  private val hitP1Track: AudioTrack?
  private val hitP2Track: AudioTrack?
  private val bounceTrack: AudioTrack?
  private val netTrack: AudioTrack?
  private val scoreTrack: AudioTrack?
  private val dialTickTrack: AudioTrack?
  private val buttonTrack: AudioTrack?

  init {
    hitP1Track = buildStaticTrack(
      synthesizeToneWithRelay(
        freqHz = 620.0,
        durationSec = 0.056,
        volume = 0.24,
        relayStrength = 0.14,
        harmonicRatio = 0.08,
      ),
    )
    hitP2Track = buildStaticTrack(
      synthesizeToneWithRelay(
        freqHz = 540.0,
        durationSec = 0.056,
        volume = 0.23,
        relayStrength = 0.13,
        harmonicRatio = 0.08,
      ),
    )
    bounceTrack = buildStaticTrack(
      synthesizeBounceTone(
        freqHz = 410.0,
        durationSec = 0.042,
        volume = 0.19,
      ),
    )
    netTrack = buildStaticTrack(
      synthesizeToneWithRelay(
        freqHz = 310.0,
        durationSec = 0.052,
        volume = 0.18,
        relayStrength = 0.16,
        harmonicRatio = 0.18,
      ),
    )
    scoreTrack = buildStaticTrack(
      synthesizeScoreTone(
        freqHz = 240.0,
        durationSec = 0.185,
        volume = 0.26,
      ),
    )
    dialTickTrack = buildStaticTrack(
      synthesizeClick(durationSec = 0.012, centerFreqHz = 1150.0, volume = 0.08),
    )
    buttonTrack = buildStaticTrack(
      synthesizeClick(durationSec = 0.018, centerFreqHz = 760.0, volume = 0.12),
    )
  }

  fun playHitP1() = trigger(hitP1Track)

  fun playHitP2() = trigger(hitP2Track)

  fun playBounce() = trigger(bounceTrack)

  fun playNet() = trigger(netTrack)

  fun playScore() = trigger(scoreTrack)

  fun playDialTick() = trigger(dialTickTrack)

  fun playButtonClick() = trigger(buttonTrack)

  private fun trigger(track: AudioTrack?) {
    if (!enabled || track == null) return
    try {
      if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
        track.stop()
      }
      track.reloadStaticData()
      track.play()
    } catch (_: Throwable) {
      // Safe fallback if audio hardware is unavailable
    }
  }

  fun release() {
    listOf(
      hitP1Track,
      hitP2Track,
      bounceTrack,
      netTrack,
      scoreTrack,
      dialTickTrack,
      buttonTrack,
    ).forEach { track ->
      try {
        track?.stop()
        track?.release()
      } catch (_: Throwable) {
      }
    }
  }

  private fun buildStaticTrack(samples: ShortArray): AudioTrack? {
    return try {
      val byteCount = samples.size * 2
      val track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build(),
        )
        .setBufferSizeInBytes(byteCount)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
      track.write(samples, 0, samples.size)
      track
    } catch (_: Throwable) {
      null
    }
  }

  private fun synthesizeToneWithRelay(
    freqHz: Double,
    durationSec: Double,
    volume: Double,
    relayStrength: Double,
    harmonicRatio: Double,
  ): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val rng = Random(freqHz.toInt())
    val attackSamples = (sampleRate * 0.0025).toInt().coerceAtLeast(1)
    val releaseSamples = (sampleRate * 0.008).toInt().coerceAtLeast(1)

    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env = when {
        i < attackSamples -> i.toDouble() / attackSamples
        i > count - releaseSamples -> ((count - i).toDouble() / releaseSamples).coerceAtLeast(0.0)
        else -> 1.0
      } * exp(-t * 14.0)

      val sine = sin(2.0 * PI * freqHz * t)
      val harmonic = sin(2.0 * PI * (freqHz * 2.0) * t) * harmonicRatio
      // Brief electromechanical relay click transient at start
      val relayEnv = if (t < 0.0055) exp(-t * 950.0) else 0.0
      val noise = (rng.nextDouble() * 2.0 - 1.0) * relayEnv * relayStrength
      val relayThump = sin(2.0 * PI * 190.0 * t) * relayEnv * (relayStrength * 0.9)

      val sample = ((sine + harmonic) * env * volume + noise + relayThump).coerceIn(-0.98, 0.98)
      out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun synthesizeBounceTone(
    freqHz: Double,
    durationSec: Double,
    volume: Double,
  ): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val rng = Random(410)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val instantFreq = freqHz - 85.0 * (t / durationSec)
      phase += 2.0 * PI * instantFreq / sampleRate
      val env = exp(-t * 48.0) * (i.toDouble() / (sampleRate * 0.002).coerceAtLeast(1.0)).coerceAtMost(1.0)
      val body = sin(phase) * 0.78 + sin(2.0 * PI * 135.0 * t) * 0.35
      val relay = (rng.nextDouble() * 2.0 - 1.0) * (if (t < 0.004) exp(-t * 1200.0) * 0.2 else 0.0)
      val sample = (body * env * volume + relay).coerceIn(-0.98, 0.98)
      out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun synthesizeScoreTone(
    freqHz: Double,
    durationSec: Double,
    volume: Double,
  ): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val rng = Random(240)
    val attackSamples = (sampleRate * 0.004).toInt().coerceAtLeast(1)
    val releaseSamples = (sampleRate * 0.028).toInt().coerceAtLeast(1)

    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env = when {
        i < attackSamples -> i.toDouble() / attackSamples
        i > count - releaseSamples -> ((count - i).toDouble() / releaseSamples).coerceAtLeast(0.0)
        else -> 1.0
      } * exp(-t * 5.2)

      val fundamental = sin(2.0 * PI * freqHz * t)
      val overtone = sin(2.0 * PI * (freqHz * 1.5) * t) * 0.14
      val latch1 = if (t < 0.005) (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 900.0) * 0.15 else 0.0
      val latch2 = if (t in 0.075..0.081) {
        (rng.nextDouble() * 2.0 - 1.0) * exp(-(t - 0.075) * 900.0) * 0.10
      } else {
        0.0
      }
      val sample = ((fundamental + overtone) * env * volume + latch1 + latch2).coerceIn(-0.98, 0.98)
      out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun synthesizeClick(
    durationSec: Double,
    centerFreqHz: Double,
    volume: Double,
  ): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val rng = Random(centerFreqHz.toInt())
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env = exp(-t * 280.0)
      val ping = sin(2.0 * PI * centerFreqHz * t)
      val noise = (rng.nextDouble() * 2.0 - 1.0) * 0.35
      val sample = ((ping + noise) * env * volume).coerceIn(-0.98, 0.98)
      out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }
}
