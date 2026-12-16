package com.lagradost.quicknovel

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.StatFs
import com.google.mediapipe.tasks.audio.texttospeech.SynthesisOptions
import com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech as MediaPipeTextToSpeech
import com.google.mediapipe.tasks.audio.texttospeech.TextToSpeechOptions
import com.google.mediapipe.tasks.audio.texttospeech.VoiceInfo
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.math.max

/**
 * Embedded offline Kokoro engine. On first use, the model is copied from the uncompressed APK
 * asset into app-private storage; it is never downloaded by the installed application.
 */
class KokoroTtsEngine private constructor(
    private val engine: MediaPipeTextToSpeech,
    val voices: List<VoiceInfo>,
    val delegateName: String
) : AutoCloseable {
    private val trackLock = Any()
    @Volatile private var activeTrack: AudioTrack? = null

    suspend fun speak(
        text: String,
        voiceId: String,
        playbackRate: Float,
        shouldStop: () -> Boolean
    ) = withContext(Dispatchers.IO) {
        var track: AudioTrack? = null
        var samplesWritten = 0L
        try {
            engine.synthesizeStream(text, SynthesisOptions(voiceId = voiceId)).collect { chunk ->
                currentCoroutineContext().ensureActive()
                check(!shouldStop()) { "Kokoro speech interrupted." }

                if (track == null) {
                    track = createTrack(chunk.sampleRateHz, playbackRate)
                    synchronized(trackLock) { activeTrack = track }
                    track!!.play()
                } else {
                    check(track!!.sampleRate == chunk.sampleRateHz) {
                        "Kokoro changed sample rate during one utterance."
                    }
                }

                var offset = 0
                while (offset < chunk.samples.size) {
                    currentCoroutineContext().ensureActive()
                    check(!shouldStop()) { "Kokoro speech interrupted." }
                    val written = track!!.write(
                        chunk.samples, offset, chunk.samples.size - offset, AudioTrack.WRITE_BLOCKING
                    )
                    check(written > 0) { "AudioTrack write failed ($written)." }
                    offset += written
                    samplesWritten += written
                }
            }

            val playback = track
            if (playback != null) {
                while (playback.playbackHeadPosition.toLong() < samplesWritten) {
                    currentCoroutineContext().ensureActive()
                    check(!shouldStop()) { "Kokoro speech interrupted." }
                    delay(20)
                }
            }
        } finally {
            track?.let(::releaseTrackIfOwned)
        }
    }

    fun cancel() {
        engine.cancel()
        val track = synchronized(trackLock) {
            val current = activeTrack
            activeTrack = null
            current
        }
        track?.let(::releaseTrack)
    }

    override fun close() {
        cancel()
        engine.close()
    }

    private fun createTrack(sampleRateHz: Int, playbackRate: Float): AudioTrack {
        val minimum = AudioTrack.getMinBufferSize(
            sampleRateHz, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT
        )
        check(minimum > 0) { "This device cannot create Kokoro PCM audio output." }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(sampleRateHz)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(max(minimum, sampleRateHz * Float.SIZE_BYTES / 2))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            error("Android could not initialize Kokoro audio output.")
        }

        track.playbackParams = PlaybackParams()
            .setSpeed(playbackRate.coerceIn(1.3f, 4.0f))
            .setPitch(1.0f)
        return track
    }

    private fun releaseTrackIfOwned(track: AudioTrack) {
        val owned = synchronized(trackLock) {
            if (activeTrack === track) {
                activeTrack = null
                true
            } else false
        }
        if (owned) releaseTrack(track)
    }

    private fun releaseTrack(track: AudioTrack) {
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
            track.flush()
        } catch (_: IllegalStateException) {
        } finally {
            try { track.release() } catch (_: IllegalStateException) {}
        }
    }

    companion object {
        const val MODEL_ASSET_NAME = "kokoro_int8_gpu_fp16.litertlm"
        const val DEFAULT_VOICE_ID = "af_heart"

        suspend fun create(context: Context): KokoroTtsEngine = withContext(Dispatchers.IO) {
            val model = resolveBundledModel(context)
            fun options(delegate: Delegate) = TextToSpeechOptions(
                baseOptions = BaseOptions.builder()
                    .setModelAssetPath(model.absolutePath)
                    .setDelegate(delegate)
                    .build(),
                defaultVoiceId = DEFAULT_VOICE_ID,
                speakingRate = 1.0f,
                targetBucket = 64,
                cacheDir = context.cacheDir.absolutePath
            )

            val (created, delegateLabel) = try {
                MediaPipeTextToSpeech.create(options(Delegate.GPU)) to "GPU"
            } catch (gpuError: Throwable) {
                try {
                    MediaPipeTextToSpeech.create(options(Delegate.CPU)) to "CPU"
                } catch (cpuError: Throwable) {
                    cpuError.addSuppressed(gpuError)
                    throw cpuError
                }
            }

            try {
                val availableVoices = created.listVoices()
                check(availableVoices.isNotEmpty()) { "Kokoro returned no voices." }
                KokoroTtsEngine(created, availableVoices, delegateLabel)
            } catch (error: Throwable) {
                created.close()
                throw error
            }
        }

        private fun resolveBundledModel(context: Context): File {
            val assetSize = context.assets.openFd(MODEL_ASSET_NAME).use { it.length }
            check(assetSize > 0L) { "Bundled Kokoro asset is empty." }
            val directory = File(context.filesDir, "kokoro_tts").apply { mkdirs() }
            val model = File(directory, MODEL_ASSET_NAME)
            if (model.isFile && model.length() == assetSize) return model

            check(StatFs(directory.absolutePath).availableBytes >= assetSize + 32L * 1024 * 1024) {
                "Not enough free storage to prepare the embedded Kokoro model."
            }

            val temporary = File(directory, "$MODEL_ASSET_NAME.copying")
            try {
                context.assets.open(MODEL_ASSET_NAME).use { input ->
                    temporary.outputStream().use { output ->
                        val buffer = ByteArray(1024 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (count > 0) output.write(buffer, 0, count)
                        }
                    }
                }
                check(temporary.length() == assetSize) { "Kokoro model copy was incomplete." }
                Files.move(temporary.toPath(), model.toPath(), StandardCopyOption.REPLACE_EXISTING)
            } finally {
                if (temporary.exists()) temporary.delete()
            }
            return model
        }
    }
}
