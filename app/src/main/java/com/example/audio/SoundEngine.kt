package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import com.example.model.WeaponCategory
import com.example.model.WeaponSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural PCM Sound & 3D Spatial Audio Engine + Optional LAN Voice Chat.
 * Synthesizes gunshots, reloads, footsteps, explosions, hit confirms, and fanfares in memory.
 */
class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    var masterVolume = 0.85f
    var sfxVolume = 0.90f
    var musicVolume = 0.45f
    var voiceVolume = 0.80f

    private var voiceJob: Job? = null
    private var voicePlayer: AudioTrack? = null

    fun playGunshot(weapon: WeaponSpec, distance: Float) {
        val atten = (1f / (1f + distance * 0.045f)).coerceIn(0.05f, 1f)
        val vol = masterVolume * sfxVolume * atten
        if (vol < 0.02f) return

        val durMs = when (weapon.category) {
            WeaponCategory.SNIPER -> 260
            WeaponCategory.SHOTGUN -> 210
            WeaponCategory.ASSAULT_RIFLE -> 130
            WeaponCategory.SMG -> 90
            else -> 110
        }
        val pitch = when (weapon.category) {
            WeaponCategory.SNIPER -> 85f
            WeaponCategory.SHOTGUN -> 75f
            WeaponCategory.SMG -> 185f
            WeaponCategory.PISTOL -> 155f
            else -> 125f
        }
        playSynthesized(durMs, vol) { t ->
            val env = exp(-t * (14f / (durMs / 120f)))
            val punch = sin(2.0 * PI * pitch * exp(-t * 12f) * t).toFloat()
            val crack = (Random.nextFloat() * 2f - 1f) * 0.85f
            (punch * 0.6f + crack * 0.6f) * env
        }
    }

    fun playReload() {
        val vol = masterVolume * sfxVolume * 0.7f
        playSynthesized(160, vol) { t ->
            val env = if (t < 0.04f || (t in 0.09f..0.14f)) 1f else 0.1f
            sin(2.0 * PI * 980.0 * t).toFloat() * env * 0.45f
        }
    }

    fun playFootstep(inWater: Boolean) {
        val vol = masterVolume * sfxVolume * 0.32f
        playSynthesized(90, vol) { t ->
            val env = exp(-t * 32f)
            if (inWater) {
                (Random.nextFloat() * 2f - 1f) * env * 0.55f
            } else {
                sin(2.0 * PI * 110.0 * t).toFloat() * env * 0.5f + (Random.nextFloat() * 2f - 1f) * env * 0.25f
            }
        }
    }

    fun playExplosion(distance: Float) {
        val atten = (1f / (1f + distance * 0.025f)).coerceIn(0.08f, 1f)
        val vol = masterVolume * sfxVolume * atten
        playSynthesized(480, vol) { t ->
            val env = exp(-t * 5.5f)
            val rumble = sin(2.0 * PI * 52.0 * t).toFloat()
            val blast = (Random.nextFloat() * 2f - 1f) * 0.75f
            (rumble * 0.7f + blast * 0.6f) * env
        }
    }

    fun playHitConfirm(headshot: Boolean) {
        val vol = masterVolume * sfxVolume * 0.75f
        val freq = if (headshot) 1680.0 else 1120.0
        playSynthesized(75, vol) { t ->
            sin(2.0 * PI * freq * t).toFloat() * exp(-t * 36f)
        }
    }

    fun playMatchResultFanfare(victory: Boolean) {
        val vol = masterVolume * musicVolume
        val notes = if (victory) listOf(523.25, 659.25, 783.99, 1046.5) else listOf(392.0, 349.23, 311.13)
        playSynthesized(600, vol) { t ->
            val idx = ((t / 0.15f).toInt()).coerceIn(0, notes.lastIndex)
            val f = notes[idx]
            sin(2.0 * PI * f * t).toFloat() * exp(-((t % 0.15f) * 8f)) * 0.45f
        }
    }

    private fun playSynthesized(durationMs: Int, volume: Float, generator: (Float) -> Float) {
        if (volume <= 0.01f) return
        scope.launch {
            runCatching {
                val count = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toFloat() / sampleRate
                    val s = (generator(t) * volume * 26000f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[i] = s.toShort()
                }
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay(durationMs.toLong() + 60L)
                track.stop()
                track.release()
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startPushToTalk(onPcmFrame: (ByteArray, Int) -> Unit) {
        stopPushToTalk()
        voiceJob = scope.launch(Dispatchers.IO) {
            val rate = 8000
            val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(1024)
            val recorder = runCatching {
                AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf)
            }.getOrNull() ?: return@launch

            runCatching {
                recorder.startRecording()
                val buf = ByteArray(640)
                while (isActive) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) onPcmFrame(buf, read)
                }
            }
            runCatching {
                recorder.stop()
                recorder.release()
            }
        }
    }

    fun stopPushToTalk() {
        voiceJob?.cancel()
        voiceJob = null
    }

    fun playRemoteVoicePacket(packet: ByteArray, length: Int) {
        if (length <= 3 || masterVolume * voiceVolume < 0.02f) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                if (voicePlayer == null) {
                    val minBuf = AudioTrack.getMinBufferSize(8000, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(1024)
                    voicePlayer = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build(),
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(8000)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build(),
                        )
                        .setBufferSizeInBytes(minBuf)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()
                        .also { it.play() }
                }
                voicePlayer?.setVolume(masterVolume * voiceVolume)
                voicePlayer?.write(packet, 3, length - 3)
            }
        }
    }
}
