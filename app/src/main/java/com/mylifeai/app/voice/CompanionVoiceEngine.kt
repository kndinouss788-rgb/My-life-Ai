package com.mylifeai.app.voice

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

/**
 * Plays speech rendered by MY LIFE AI's own voice service.
 *
 * The Android system TTS engine is deliberately not used. The server must
 * return audio bytes (audio/mpeg or audio/wav) for the MYLIFE_COMPANION_V1
 * voice profile. No API secret is stored in the APK.
 */
class CompanionVoiceEngine(
    context: Context,
    private val endpoint: String
) {
    enum class Failure { NOT_CONFIGURED, NETWORK, SERVER, EMPTY_AUDIO, PLAYBACK }

    private val appContext = context.applicationContext
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val activePlayer = AtomicReference<MediaPlayer?>(null)
    @Volatile private var activeFile: File? = null

    fun isConfigured(): Boolean = endpoint.startsWith("https://")

    fun speak(
        text: String,
        onStarted: () -> Unit = {},
        onCompleted: () -> Unit = {},
        onFailure: (Failure) -> Unit = {}
    ) {
        val phrase = text.trim()
        if (phrase.isEmpty()) return
        if (!isConfigured()) {
            main.post { onFailure(Failure.NOT_CONFIGURED) }
            return
        }

        stop()
        worker.execute {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 35_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "audio/mpeg, audio/wav")
                    setRequestProperty("X-Voice-Profile", VOICE_PROFILE)
                }
                val request = JSONObject()
                    .put("text", phrase)
                    .put("locale", "fr-FR")
                    .put("voice_profile", VOICE_PROFILE)
                    .put("delivery", "playful_conversational")
                connection.outputStream.use { it.write(request.toString().toByteArray(Charsets.UTF_8)) }

                val status = connection.responseCode
                if (status !in 200..299) throw VoiceHttpException(status)
                val audio = connection.inputStream.use { it.readBytes() }
                if (audio.isEmpty()) throw EmptyVoiceAudioException()

                val file = File(appContext.cacheDir, "companion_voice_${System.nanoTime()}.audio")
                file.writeBytes(audio)
                activeFile = file

                main.post {
                    try {
                        val player = MediaPlayer()
                        activePlayer.set(player)
                        player.setDataSource(file.absolutePath)
                        player.setOnPreparedListener {
                            it.start()
                            onStarted()
                        }
                        player.setOnCompletionListener {
                            activePlayer.compareAndSet(it, null)
                            it.release()
                            file.delete()
                            if (activeFile == file) activeFile = null
                            onCompleted()
                        }
                        player.setOnErrorListener { failed, _, _ ->
                            activePlayer.compareAndSet(failed, null)
                            failed.release()
                            file.delete()
                            if (activeFile == file) activeFile = null
                            onFailure(Failure.PLAYBACK)
                            true
                        }
                        player.prepareAsync()
                    } catch (_: Exception) {
                        activePlayer.getAndSet(null)?.release()
                        file.delete()
                        if (activeFile == file) activeFile = null
                        onFailure(Failure.PLAYBACK)
                    }
                }
            } catch (error: VoiceHttpException) {
                main.post { onFailure(Failure.SERVER) }
            } catch (error: EmptyVoiceAudioException) {
                main.post { onFailure(Failure.EMPTY_AUDIO) }
            } catch (_: Exception) {
                main.post { onFailure(Failure.NETWORK) }
            } finally {
                connection?.disconnect()
            }
        }
    }

    fun stop() {
        main.post {
            activePlayer.getAndSet(null)?.let {
                try { if (it.isPlaying) it.stop() } catch (_: IllegalStateException) { }
                it.release()
            }
            activeFile?.delete()
            activeFile = null
        }
    }

    fun close() {
        stop()
        worker.shutdownNow()
    }

    private class VoiceHttpException(val status: Int) : Exception()
    private class EmptyVoiceAudioException : Exception()

    companion object {
        const val VOICE_PROFILE = "MYLIFE_COMPANION_V1"
    }
}
