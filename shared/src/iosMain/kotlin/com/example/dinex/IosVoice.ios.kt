@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.example.dinex

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.get
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioApplication
import platform.AVFAudio.AVAudioApplicationRecordPermissionDenied
import platform.AVFAudio.AVAudioApplicationRecordPermissionGranted
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryRecord
import platform.AVFAudio.AVAudioSessionModeMeasurement
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSLocale
import platform.Foundation.base64EncodedStringWithOptions
import platform.Foundation.create
import platform.Foundation.timeIntervalSince1970
import platform.Speech.SFSpeechAudioBufferRecognitionRequest
import platform.Speech.SFSpeechRecognitionTask
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Dictado en iPhone.
 * 1. Usa el reconocimiento de voz de Apple (rápido y en vivo).
 * 2. Plan B: si Apple falla (sin internet, sin modelo de voz o en el simulador), Dinex sigue
 *    grabando, detecta cuándo dejaste de hablar y le pide a Gemini que pase el audio a texto.
 */
internal class IosVoice {
    private val recognizer: SFSpeechRecognizer? = listOf("es-PE", "es-419", "es-ES")
        .firstNotNullOfOrNull { SFSpeechRecognizer(locale = NSLocale(localeIdentifier = it)).takeIf { r -> r.isAvailable() } }
    private val geminiKey = readIosGeminiApiKey()
    private val scope = MainScope()

    private var engine: AVAudioEngine? = null
    private var request: SFSpeechAudioBufferRecognitionRequest? = null
    private var task: SFSpeechRecognitionTask? = null
    // Cada escucha tiene su número: un aviso tardío de una escucha vieja no hace nada.
    private var session = 0

    // Estado de la escucha actual (solo se toca en el hilo principal).
    private var appleText = ""
    private var appleTextAt = 0.0
    private var appleFailed = false
    private var startedAt = 0.0
    private var heardVoice = false
    private var lastVoiceAt = 0.0
    private var noiseFloor = -1.0
    private var loudest = 0.0
    private val chunks = ArrayList<ShortArray>()
    private var savedSamples = 0
    private var savedRate = 16_000

    /** Hay voz si funciona Apple o si hay clave de Gemini para el plan B. */
    val available: Boolean
        get() = recognizer?.isAvailable() == true || geminiKey.isNotBlank()

    fun start(onResult: (String) -> Unit, onError: (String) -> Unit) {
        stop()
        val current = ++session
        if (!available) return onError("El reconocimiento de voz no está disponible ahora. Revisa tu internet.")
        // Primero el permiso de voz (si se usará Apple), luego el del micrófono; al aceptar empieza solo.
        withSpeechPermission(current, onError) {
            withMicrophonePermission(current, onError) { listen(current, onResult, onError) }
        }
    }

    private fun withSpeechPermission(current: Int, onError: (String) -> Unit, next: () -> Unit) {
        if (recognizer == null) return next()
        when (SFSpeechRecognizer.authorizationStatus()) {
            SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized -> next()
            SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusNotDetermined ->
                SFSpeechRecognizer.requestAuthorization { status: SFSpeechRecognizerAuthorizationStatus ->
                    onMain {
                        if (current != session) return@onMain
                        if (status == SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized || geminiKey.isNotBlank()) next()
                        else onError("Permite el reconocimiento de voz en Ajustes > Dinex para dictar.")
                    }
                }
            // Sin permiso de Apple todavía se puede usar el plan B con Gemini.
            else -> if (geminiKey.isNotBlank()) next() else onError("Permite el reconocimiento de voz en Ajustes > Dinex para dictar.")
        }
    }

    private fun withMicrophonePermission(current: Int, onError: (String) -> Unit, next: () -> Unit) {
        when (AVAudioApplication.sharedInstance.recordPermission) {
            AVAudioApplicationRecordPermissionGranted -> next()
            AVAudioApplicationRecordPermissionDenied -> onError("Permite el micrófono en Ajustes > Dinex para dictar.")
            else -> AVAudioApplication.requestRecordPermissionWithCompletionHandler { granted ->
                onMain {
                    if (current != session) return@onMain
                    if (granted) next() else onError("Permite el micrófono en Ajustes > Dinex para dictar.")
                }
            }
        }
    }

    private fun listen(current: Int, onResult: (String) -> Unit, onError: (String) -> Unit) {
        val audio = AVAudioSession.sharedInstance()
        audio.setCategory(AVAudioSessionCategoryRecord, mode = AVAudioSessionModeMeasurement, options = AVAudioSessionCategoryOptionDuckOthers, error = null)
        audio.setActive(true, withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, error = null)

        val newEngine = AVAudioEngine()
        val input = newEngine.inputNode
        val format = input.outputFormatForBus(0u)
        if (format.sampleRate <= 0.0) {
            stop()
            return onError("No encontré un micrófono. Inténtalo otra vez.")
        }
        // El audio se guarda a unos 16 000 muestras por segundo, suficiente para la voz.
        val step = max(1, (format.sampleRate / 16_000.0).roundToInt())
        resetState(rate = (format.sampleRate / step).roundToInt())

        val speech = recognizer?.takeIf { it.isAvailable() && appleAuthorized() }
        val newRequest = speech?.let { SFSpeechAudioBufferRecognitionRequest().apply { shouldReportPartialResults = true } }
        if (speech == null) appleFailed = true

        input.installTapOnBus(0u, bufferSize = 1024u, format = format) { buffer, _ ->
            if (buffer == null) return@installTapOnBus
            newRequest?.appendAudioPCMBuffer(buffer)
            val channel = buffer.floatChannelData?.get(0) ?: return@installTapOnBus
            val frames = buffer.frameLength.toInt()
            if (frames <= 0) return@installTapOnBus
            var sum = 0.0
            val samples = ShortArray(frames / step)
            for (i in 0 until frames) {
                val value = channel[i]
                sum += value * value
                if (i % step == 0 && i / step < samples.size) {
                    samples[i / step] = (value.coerceIn(-1f, 1f) * 32_767f).toInt().toShort()
                }
            }
            val level = sqrt(sum / frames)
            onMain { if (current == session) keepAudio(samples, level) }
        }
        newEngine.prepare()
        if (!newEngine.startAndReturnError(null)) {
            stop()
            return onError("No pude usar el micrófono. Inténtalo otra vez.")
        }
        engine = newEngine
        request = newRequest

        if (speech != null && newRequest != null) {
            task = speech.recognitionTaskWithRequest(newRequest) { result, error: NSError? ->
                onMain {
                    if (current != session) return@onMain
                    val text = result?.bestTranscription?.formattedString.orEmpty()
                    if (text.isNotBlank()) { appleText = text; appleTextAt = now() }
                    when {
                        result?.isFinal() == true && appleText.isNotBlank() -> done(current, onResult)
                        // Apple falló: se sigue grabando y luego responde Gemini.
                        error != null && appleText.isBlank() -> appleFailed = true
                        error != null -> done(current, onResult)
                    }
                }
            }
        }
        watch(current, onResult, onError)
    }

    private fun appleAuthorized(): Boolean =
        SFSpeechRecognizer.authorizationStatus() == SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized

    private fun resetState(rate: Int) {
        appleText = ""
        appleTextAt = 0.0
        appleFailed = false
        startedAt = now()
        heardVoice = false
        lastVoiceAt = 0.0
        noiseFloor = -1.0
        loudest = 0.0
        chunks.clear()
        savedSamples = 0
        savedRate = rate
    }

    /** Guarda el audio y detecta si hay voz comparando con el ruido de fondo. */
    private fun keepAudio(samples: ShortArray, level: Double) {
        if (savedSamples < MAX_SECONDS * savedRate) {
            chunks += samples
            savedSamples += samples.size
        }
        noiseFloor = if (noiseFloor < 0) level else minOf(noiseFloor * 1.02 + 0.0001, max(noiseFloor * 0.98, level))
        if (level > loudest) loudest = level
        // Algunos micrófonos llegan muy bajos (simulador, iPhone lejos): basta con sonar
        // claramente más fuerte que el ruido de fondo.
        if (level > max(MIN_VOICE_LEVEL, noiseFloor * 2.0)) {
            heardVoice = true
            lastVoiceAt = now()
        }
    }

    /** Revisa cada 250 ms si ya terminaste de hablar. */
    private fun watch(current: Int, onResult: (String) -> Unit, onError: (String) -> Unit) {
        afterMillis(250) {
            if (current != session) return@afterMillis
            val time = now()
            val quietFor = if (heardVoice) time - lastVoiceAt else 0.0
            when {
                // Apple ya entendió y pasaron 1,5 s sin palabras nuevas.
                appleText.isNotBlank() && time - appleTextAt > 1.5 -> done(current, onResult)
                // Terminaste de hablar pero Apple no dio texto: responde Gemini.
                heardVoice && appleText.isBlank() && quietFor > (if (appleFailed) 1.2 else 2.2) -> transcribe(current, onResult, onError)
                // 7 segundos sin voz clara: si hubo algo de sonido, Gemini decide; si fue silencio total, se avisa.
                !heardVoice && time - startedAt > 7.0 ->
                    if (loudest > SILENCE_LEVEL && appleText.isBlank()) transcribe(current, onResult, onError)
                    else finishWithError(current, onError, "No te escuché. Acércate al micrófono e inténtalo otra vez.")
                // Tope de 12 segundos.
                time - startedAt > MAX_SECONDS -> if (appleText.isNotBlank()) done(current, onResult) else transcribe(current, onResult, onError)
                else -> watch(current, onResult, onError)
            }
        }
    }

    private fun done(current: Int, onResult: (String) -> Unit) {
        if (current != session) return
        val text = appleText.trim()
        stop()
        onResult(text)
    }

    private fun finishWithError(current: Int, onError: (String) -> Unit, message: String) {
        if (current != session) return
        stop()
        onError(message)
    }

    /** Plan B: Gemini convierte la grabación en texto. */
    private fun transcribe(current: Int, onResult: (String) -> Unit, onError: (String) -> Unit) {
        if (current != session) return
        val wav = wavBytes()
        releaseAudio()
        if (geminiKey.isBlank()) return finishWithError(current, onError, "No pude entender el audio. Inténtalo otra vez.")
        scope.launch {
            val text = runCatching {
                requestIosGemini(
                    apiKey = geminiKey,
                    prompt = "Transcribe exactamente lo que dice la persona en este audio en español de Perú. " +
                        "Es un comando de voz para una app de finanzas personales (gastos, ingresos, soles). " +
                        "Escribe solo las palabras que de verdad se escuchan: no inventes ni completes nada. " +
                        "Escribe los números como cifras. Responde solo con el texto, sin comillas ni explicaciones. " +
                        "Si no se entiende con claridad, responde exactamente: VACIO",
                    imageBase64 = wav.toBase64(),
                    inlineMimeType = "audio/wav",
                    maxOutputTokens = 120,
                    temperature = 0.0,
                )
            }.getOrNull()?.let(::cleanAiText)?.trim()?.trim('"', '“', '”')
            if (current != session) return@launch
            session++
            when {
                text == null -> onError("No pude escuchar el comando. Revisa tu internet e inténtalo otra vez.")
                text.isBlank() || text.contains("VACIO", ignoreCase = true) -> onError("No te escuché bien. Habla un poco más fuerte e inténtalo otra vez.")
                else -> onResult(text)
            }
        }
    }

    /** Arma un archivo WAV (PCM de 16 bits, un canal) con lo grabado. */
    private fun wavBytes(): ByteArray {
        val dataSize = savedSamples * 2
        val bytes = ByteArray(44 + dataSize)
        fun text(at: Int, value: String) = value.forEachIndexed { i, c -> bytes[at + i] = c.code.toByte() }
        fun int32(at: Int, value: Int) { for (i in 0..3) bytes[at + i] = (value shr (8 * i)).toByte() }
        fun int16(at: Int, value: Int) { bytes[at] = value.toByte(); bytes[at + 1] = (value shr 8).toByte() }
        text(0, "RIFF"); int32(4, 36 + dataSize); text(8, "WAVE")
        text(12, "fmt "); int32(16, 16); int16(20, 1); int16(22, 1)
        int32(24, savedRate); int32(28, savedRate * 2); int16(32, 2); int16(34, 16)
        text(36, "data"); int32(40, dataSize)
        // Sube el volumen si la grabación quedó baja, para que Gemini entienda mejor.
        var peak = 1
        for (chunk in chunks) for (sample in chunk) peak = max(peak, kotlin.math.abs(sample.toInt()))
        val gain = (29_000.0 / peak).coerceIn(1.0, 30.0)
        var at = 44
        for (chunk in chunks) for (sample in chunk) {
            if (at + 1 >= bytes.size) break
            int16(at, (sample * gain).roundToInt().coerceIn(-32_768, 32_767)); at += 2
        }
        return bytes
    }

    private fun ByteArray.toBase64(): String = usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = size.toULong()).base64EncodedStringWithOptions(0uL)
    }

    /** Apaga el micrófono sin cancelar la escucha (se usa mientras responde Gemini). */
    private fun releaseAudio() {
        engine?.let { running ->
            running.inputNode.removeTapOnBus(0u)
            running.stop()
        }
        request?.endAudio()
        task?.cancel()
        engine = null
        request = null
        task = null
        chunks.clear()
        AVAudioSession.sharedInstance().setActive(false, withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, error = null)
    }

    fun stop() {
        session++
        releaseAudio()
    }

    private fun now(): Double = NSDate().timeIntervalSince1970

    private companion object {
        const val MAX_SECONDS = 12
        const val MIN_VOICE_LEVEL = 0.002
        const val SILENCE_LEVEL = 0.0015
    }
}
