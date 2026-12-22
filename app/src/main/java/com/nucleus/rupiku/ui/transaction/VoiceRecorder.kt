package com.nucleus.rupiku.ui.transaction

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

internal const val VOICE_NOT_HEARD = "Suara belum terdengar. Ketuk Ulangi lalu coba lagi."
private const val VOICE_NO_NETWORK = "Pengenalan suara butuh internet di HP ini. Coba lagi atau catat manual."
private const val VOICE_UNSUPPORTED = "HP ini tidak mendukung input suara. Catat manual dulu, ya."

/** Hanya dipakai di main thread, sesuai syarat SpeechRecognizer. */
class VoiceRecorder(
    private val context: Context,
    private val onPartial: (String) -> Unit,
    private val onFinished: (String) -> Unit,
    private val onFailed: (String) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null

    fun start() {
        release()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onFailed(VOICE_UNSUPPORTED)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(Listener(it))
            it.startListening(intent)
        }
    }

    /** Berhenti merekam; hasilnya tetap datang lewat callback. */
    fun stop() {
        recognizer?.stopListening()
    }

    /** Membatalkan tanpa memanggil callback apa pun. */
    fun release() {
        val old = recognizer ?: return
        recognizer = null
        old.cancel()
        old.destroy()
    }

    private inner class Listener(private val owner: SpeechRecognizer) : RecognitionListener {
        private var partial = ""

        override fun onPartialResults(partialResults: Bundle) {
            val text = partialResults.text()
            if (recognizer !== owner || text.isBlank()) return
            partial = text
            onPartial(text)
        }

        override fun onResults(results: Bundle) {
            if (recognizer !== owner) return
            release()
            onFinished(results.text().ifBlank { partial })
        }

        override fun onError(error: Int) {
            if (recognizer !== owner) return
            release()
            if (partial.isNotBlank()) onFinished(partial) else onFailed(messageFor(error))
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun Bundle.text() = getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

    // Konstanta API 31+ hanya dibandingkan sebagai angka, aman di HP lama.
    @Suppress("InlinedApi")
    private fun messageFor(error: Int) = when (error) {
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
            VOICE_NO_NETWORK
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
        -> VOICE_UNSUPPORTED
        else -> VOICE_NOT_HEARD
    }
}
