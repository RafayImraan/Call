package com.callguardai.client

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONObject

enum class LiveGuardState {
    IDLE,
    LISTENING,
    ALERT,
    UNAVAILABLE,
}

/**
 * Foreground opt-in live microphone / speakerphone guard.
 * Uses Android's built-in SpeechRecognizer (zero paid APIs) to listen while the
 * user has Live Guard ON, classifies speech on-device immediately for instant
 * vibration, and optionally forwards redacted transcripts to the CallGuard backend.
 *
 * NOTE: Stock Android does not allow silent cellular/VoIP internal call-audio
 * capture; users place calls on speakerphone or use carrier call forwarding.
 */
class LiveGuardService : Service() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val evaluator = RollingLiveGuardEvaluator(cooldownMs = 9000L)
    private val seqCounter = AtomicInteger(0)

    private var speechRecognizer: SpeechRecognizer? = null
    private var running = false
    private var destroyed = false
    private var consecutiveErrors = 0
    private var callId: String = "live-guard"
    private var languageTag: String = ""
    private var backendUrl: String = ""
    private var apiKey: String = ""

    private val restartRunnable = Runnable {
        if (running && !destroyed) {
            startListeningOnce()
        }
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            consecutiveErrors = 0
            emitState(
                LiveGuardState.LISTENING,
                getString(R.string.live_state_listening),
                "",
            )
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            if (!running || destroyed) {
                return
            }
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                -> {
                    consecutiveErrors = 0
                    scheduleRestart(250L)
                }

                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    scheduleRestart(800L)
                }

                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    running = false
                    emitState(
                        LiveGuardState.UNAVAILABLE,
                        getString(R.string.live_error_permission),
                        "",
                    )
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }

                SpeechRecognizer.ERROR_AUDIO -> {
                    consecutiveErrors++
                    if (consecutiveErrors >= 3) {
                        running = false
                        emitState(
                            LiveGuardState.UNAVAILABLE,
                            getString(R.string.live_error_mic_busy),
                            "",
                        )
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        emitState(
                            LiveGuardState.UNAVAILABLE,
                            getString(R.string.live_error_mic_retrying),
                            "",
                        )
                        scheduleRestart(1200L)
                    }
                }

                else -> {
                    consecutiveErrors++
                    val delay = minOf(1000L * consecutiveErrors, 5000L)
                    emitState(
                        LiveGuardState.LISTENING,
                        getString(R.string.live_error_retrying_code, error),
                        "",
                    )
                    scheduleRestart(delay)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            handleSpeechBundle(results, isFinal = true)
            if (running && !destroyed) {
                scheduleRestart(200L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            handleSpeechBundle(partialResults, isFinal = false)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopLiveGuard()
            return START_NOT_STICKY
        }
        callId = intent?.getStringExtra(EXTRA_CALL_ID).orEmpty().ifBlank {
            "live-${System.currentTimeMillis() / 1000L}"
        }
        languageTag = intent?.getStringExtra(EXTRA_LANGUAGE_TAG).orEmpty()
        backendUrl = intent?.getStringExtra(EXTRA_BACKEND_URL).orEmpty().trim()
        apiKey = intent?.getStringExtra(EXTRA_API_KEY).orEmpty().trim()

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            emitState(
                LiveGuardState.UNAVAILABLE,
                getString(R.string.live_error_recognizer_missing),
                "",
            )
            stopSelf()
            return START_NOT_STICKY
        }

        evaluator.reset()
        seqCounter.set(0)
        running = true
        destroyed = false
        consecutiveErrors = 0
        startForegroundCompat(buildNotification(getString(R.string.live_state_listening)))
        emitState(LiveGuardState.LISTENING, getString(R.string.live_state_listening), "")
        mainHandler.post { startListeningOnce() }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        destroyed = true
        running = false
        mainHandler.removeCallbacksAndMessages(null)
        destroyRecognizer()
        latestState = LiveGuardState.IDLE
        emitBroadcastOnly(LiveGuardState.IDLE, getString(R.string.live_state_idle), "")
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopLiveGuard() {
        running = false
        mainHandler.removeCallbacksAndMessages(null)
        destroyRecognizer()
        emitState(LiveGuardState.IDLE, getString(R.string.live_state_idle), "")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startListeningOnce() {
        if (!running || destroyed) {
            return
        }
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(recognitionListener)
                }
            }
            val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                if (languageTag.isNotBlank()) {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                }
            }
            speechRecognizer?.startListening(recognizerIntent)
        } catch (_: SecurityException) {
            running = false
            emitState(
                LiveGuardState.UNAVAILABLE,
                getString(R.string.live_error_permission),
                "",
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        } catch (_: Exception) {
            scheduleRestart(1200L)
        }
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
            // Ignore teardown errors on OEM recognizers
        } finally {
            speechRecognizer = null
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun handleSpeechBundle(bundle: Bundle?, isFinal: Boolean) {
        val matches = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: return
        val spokenText = matches.firstOrNull()?.trim().orEmpty()
        if (spokenText.isBlank()) {
            return
        }
        val redacted = SensitiveTextRedactor.redact(spokenText)
        val startedNs = System.nanoTime()
        val (assessment, shouldAlert) = evaluator.evaluate(redacted, isFinal = isFinal)
        val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).toInt().coerceAtLeast(0)

        if (shouldAlert) {
            val seq = seqCounter.incrementAndGet()
            val event = AlertEvent(
                callId = callId,
                seq = seq,
                mode = "OPT_IN_GUARD",
                label = assessment.label,
                tier = assessment.tier,
                score = assessment.score,
                reasons = assessment.reasons,
                snippet = redacted.take(240),
                cooldownBypass = assessment.cooldownBypass,
                vibrate = assessment.label == "SCAM",
                sttDegraded = false,
                latencyMs = latencyMs,
            )
            AlertDispatcher.dispatch(applicationContext, event)
            val uiIntent = Intent(CallBridgeService.ACTION_ALERT_UI_UPDATED)
                .setPackage(packageName)
                .putExtra(AlertReceiver.EXTRA_ALERT_JSON, event.toJson().toString())
            sendBroadcast(uiIntent)
            emitState(
                LiveGuardState.ALERT,
                getString(R.string.live_state_alert, assessment.label),
                redacted,
            )
        } else {
            emitState(
                LiveGuardState.LISTENING,
                getString(R.string.live_state_listening),
                redacted,
            )
        }

        if (isFinal && backendUrl.isNotBlank()) {
            val seq = seqCounter.incrementAndGet()
            syncTranscriptToBackend(callId, seq, redacted)
        }
    }

    private fun syncTranscriptToBackend(callId: String, seq: Int, redactedText: String) {
        val endpoint = CallBridgeService.buildTranscriptUrl(backendUrl)
        Thread {
            try {
                val connection = URL(endpoint).openConnection() as HttpURLConnection
                try {
                    connection.requestMethod = "POST"
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    if (apiKey.isNotBlank()) {
                        connection.setRequestProperty("X-API-Key", apiKey)
                    }
                    val payload = JSONObject().apply {
                        put("call_id", callId)
                        put("seq", seq)
                        put("mode", "OPT_IN_GUARD")
                        put("text", redactedText)
                        put("stt_degraded", false)
                    }
                    connection.outputStream.use { out ->
                        out.write(payload.toString().toByteArray(StandardCharsets.UTF_8))
                    }
                    connection.responseCode
                } finally {
                    connection.disconnect()
                }
            } catch (_: Exception) {
                // On-device guard already alerted; backend sync is best-effort.
            }
        }.start()
    }

    private fun emitState(state: LiveGuardState, message: String, transcript: String) {
        latestState = state
        emitBroadcastOnly(state, message, transcript)
        if (!destroyed && running) {
            updateNotification(message)
        }
    }

    private fun emitBroadcastOnly(state: LiveGuardState, message: String, transcript: String) {
        val intent = Intent(ACTION_LIVE_STATE_CHANGED)
            .setPackage(packageName)
            .putExtra(EXTRA_LIVE_STATE, state.name)
            .putExtra(EXTRA_LIVE_MESSAGE, message)
            .putExtra(EXTRA_LIVE_TRANSCRIPT, transcript)
        sendBroadcast(intent)
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceCompat.startForeground(
                this,
                FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            )
        } else {
            startForeground(FOREGROUND_NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(message: String) {
        val manager = (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager) ?: return
        try {
            manager.notify(FOREGROUND_NOTIFICATION_ID, buildNotification(message))
        } catch (_: SecurityException) {
            return
        }
    }

    private fun buildNotification(message: String): Notification {
        ensureChannel()
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(getString(R.string.live_notif_title))
            .setContentText(message)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun ensureChannel() {
        val manager = (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.live_notif_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.description = getString(R.string.live_notif_channel_desc)
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_LIVE_STATE_CHANGED = "com.callguardai.client.LIVE_GUARD_STATE"
        const val ACTION_STOP = "com.callguardai.client.LIVE_GUARD_STOP"
        const val EXTRA_LIVE_STATE = "live_state"
        const val EXTRA_LIVE_MESSAGE = "live_message"
        const val EXTRA_LIVE_TRANSCRIPT = "live_transcript"
        const val EXTRA_CALL_ID = "call_id"
        const val EXTRA_LANGUAGE_TAG = "language_tag"
        const val EXTRA_BACKEND_URL = "backend_url"
        const val EXTRA_API_KEY = "api_key"
        private const val CHANNEL_ID = "callguard_live_mic"
        private const val FOREGROUND_NOTIFICATION_ID = 4201

        @Volatile
        var latestState: LiveGuardState = LiveGuardState.IDLE

        fun createStartIntent(
            context: Context,
            callId: String,
            languageTag: String,
            backendUrl: String,
            apiKey: String,
        ): Intent {
            return Intent(context, LiveGuardService::class.java)
                .putExtra(EXTRA_CALL_ID, callId)
                .putExtra(EXTRA_LANGUAGE_TAG, languageTag)
                .putExtra(EXTRA_BACKEND_URL, backendUrl)
                .putExtra(EXTRA_API_KEY, apiKey)
        }
    }
}
