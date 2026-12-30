package com.callguardai.client

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.net.toUri
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

enum class CallBridgeState {
    CONNECTED,
    RECONNECTING,
    DISCONNECTED
}

interface CallSocketClient {
    fun connect(url: String, listener: Listener)
    fun send(text: String): Boolean
    fun close()

    interface Listener {
        fun onOpen(client: CallSocketClient)
        fun onMessage(client: CallSocketClient, text: String)
        fun onFailure(client: CallSocketClient, error: Throwable)
        fun onClosed(client: CallSocketClient, reason: String)
    }
}

class OkHttpCallSocketClient : CallSocketClient {
    @Volatile
    private var webSocket: WebSocket? = null

    override fun connect(url: String, listener: CallSocketClient.Listener) {
        close()
        val request = Request.Builder().url(url).build()
        val newWebSocket = sharedClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    this@OkHttpCallSocketClient.webSocket = webSocket
                    listener.onOpen(this@OkHttpCallSocketClient)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    listener.onMessage(this@OkHttpCallSocketClient, text)
                }

                override fun onClosing(
                    webSocket: WebSocket,
                    code: Int,
                    reason: String,
                ) {
                    if (this@OkHttpCallSocketClient.webSocket === webSocket) {
                        this@OkHttpCallSocketClient.webSocket = null
                    }
                    try {
                        webSocket.close(1000, reason)
                    } catch (_: Exception) {
                        webSocket.cancel()
                    }
                    listener.onClosed(
                        this@OkHttpCallSocketClient,
                        reason.ifBlank { "closed with code $code" },
                    )
                }

                override fun onFailure(
                    webSocket: WebSocket,
                    t: Throwable,
                    response: Response?,
                ) {
                    if (this@OkHttpCallSocketClient.webSocket === webSocket) {
                        this@OkHttpCallSocketClient.webSocket = null
                    }
                    listener.onFailure(this@OkHttpCallSocketClient, t)
                }
            },
        )
        webSocket = newWebSocket
    }

    override fun send(text: String): Boolean {
        return webSocket?.send(text) ?: false
    }

    override fun close() {
        val activeWebSocket = webSocket
        webSocket = null
        try {
            activeWebSocket?.close(1000, "Client closing")
        } catch (_: Exception) {
            activeWebSocket?.cancel()
        }
    }

    companion object {
        private val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(20, TimeUnit.SECONDS)
                .build()
        }
    }
}

class CallBridgeService : Service() {
    private val reconnectHandler = Handler(Looper.getMainLooper())
    private val socketClient: CallSocketClient = OkHttpCallSocketClient()
    private var currentUrl: String = ""
    private var manualShutdown = false
    private var serviceDestroyed = false
    private var reconnectScheduled = false
    private var reconnectAttempt = 0

    private val socketListener = object : CallSocketClient.Listener {
        override fun onOpen(client: CallSocketClient) {
            reconnectAttempt = 0
            reconnectScheduled = false
            emitState(CallBridgeState.CONNECTED, "Connected to CallGuard backend")
        }

        override fun onMessage(client: CallSocketClient, text: String) {
            val event = AlertParser.fromJson(text) ?: return
            AlertDispatcher.dispatch(applicationContext, event)
            val uiIntent = Intent(ACTION_ALERT_UI_UPDATED)
                .setPackage(packageName)
                .putExtra(AlertReceiver.EXTRA_ALERT_JSON, event.toJson().toString())
            sendBroadcast(uiIntent)
        }

        override fun onFailure(client: CallSocketClient, error: Throwable) {
            if (manualShutdown || serviceDestroyed) {
                emitState(CallBridgeState.DISCONNECTED, "Disconnected")
                return
            }
            emitState(CallBridgeState.RECONNECTING, "Connection failed; reconnecting")
            scheduleReconnect()
        }

        override fun onClosed(client: CallSocketClient, reason: String) {
            if (manualShutdown || serviceDestroyed) {
                emitState(CallBridgeState.DISCONNECTED, "Disconnected")
                return
            }
            emitState(CallBridgeState.RECONNECTING, "Connection closed; reconnecting")
            scheduleReconnect()
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            manualShutdown = true
            reconnectHandler.removeCallbacksAndMessages(null)
            socketClient.close()
            emitState(CallBridgeState.DISCONNECTED, "Disconnected")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val backendUrl = intent?.getStringExtra(EXTRA_BACKEND_URL).orEmpty()
        val callId = intent?.getStringExtra(EXTRA_CALL_ID).orEmpty()
        if (backendUrl.isBlank() || callId.isBlank()) {
            manualShutdown = true
            emitState(CallBridgeState.DISCONNECTED, "Backend URL and call_id are required")
            stopSelf()
            return START_NOT_STICKY
        }
        manualShutdown = false
        serviceDestroyed = false
        currentUrl = buildWebSocketUrl(backendUrl, callId)
        startForegroundCompat(buildNotification("Connecting to CallGuard backend"))
        emitState(CallBridgeState.RECONNECTING, "Connecting to CallGuard backend")
        connectSocket()
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        serviceDestroyed = true
        manualShutdown = true
        reconnectHandler.removeCallbacksAndMessages(null)
        socketClient.close()
        latestState = CallBridgeState.DISCONNECTED
        val stateIntent = Intent(ACTION_STATE_CHANGED)
            .setPackage(packageName)
            .putExtra(EXTRA_STATE, CallBridgeState.DISCONNECTED.name)
            .putExtra(EXTRA_MESSAGE, "Disconnected")
        sendBroadcast(stateIntent)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun connectSocket() {
        if (manualShutdown || serviceDestroyed || currentUrl.isBlank()) {
            return
        }
        reconnectScheduled = false
        try {
            socketClient.connect(currentUrl, socketListener)
        } catch (_: IllegalArgumentException) {
            manualShutdown = true
            emitState(CallBridgeState.DISCONNECTED, "Invalid backend URL")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        } catch (_: Exception) {
            emitState(CallBridgeState.RECONNECTING, "Reconnecting")
            scheduleReconnect()
        }
    }

    private fun scheduleReconnect() {
        if (manualShutdown || serviceDestroyed || currentUrl.isBlank() || reconnectScheduled) {
            return
        }
        reconnectScheduled = true
        val exponentialDelay = 1000L shl reconnectAttempt.coerceAtMost(5)
        val delayMs = minOf(exponentialDelay, MAX_RECONNECT_DELAY_MS)
        reconnectAttempt++
        reconnectHandler.postDelayed(
            {
                reconnectScheduled = false
                if (!manualShutdown && !serviceDestroyed) {
                    emitState(CallBridgeState.RECONNECTING, "Reconnecting")
                    connectSocket()
                }
            },
            delayMs,
        )
    }

    private fun emitState(state: CallBridgeState, message: String) {
        latestState = state
        val stateIntent = Intent(ACTION_STATE_CHANGED)
            .setPackage(packageName)
            .putExtra(EXTRA_STATE, state.name)
            .putExtra(EXTRA_MESSAGE, message)
        sendBroadcast(stateIntent)
        if (!serviceDestroyed) {
            updateForegroundNotification(message)
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(FOREGROUND_NOTIFICATION_ID, notification)
        }
    }

    private fun updateForegroundNotification(message: String) {
        val notificationManager =
            (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager) ?: return
        try {
            notificationManager.notify(FOREGROUND_NOTIFICATION_ID, buildNotification(message))
        } catch (_: SecurityException) {
            return
        }
    }

    private fun buildNotification(message: String): Notification {
        ensureChannel()
        return NotificationCompat.Builder(this, FOREGROUND_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("CallGuard forwarding")
            .setContentText(message)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun ensureChannel() {
        val notificationManager =
            (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager) ?: return
        val channel = NotificationChannel(
            FOREGROUND_CHANNEL_ID,
            "CallGuard connection",
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.description = "Shows the opt-in CallGuard backend connection state"
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_STATE_CHANGED = "com.callguardai.client.CALL_BRIDGE_STATE"
        const val ACTION_ALERT_UI_UPDATED = "com.callguardai.client.ALERT_UI_UPDATED"
        const val ACTION_DISCONNECT = "com.callguardai.client.DISCONNECT"
        const val EXTRA_BACKEND_URL = "backend_url"
        const val EXTRA_CALL_ID = "call_id"
        const val EXTRA_STATE = "bridge_state"
        const val EXTRA_MESSAGE = "bridge_message"
        private const val FOREGROUND_CHANNEL_ID = "callguard_bridge"
        private const val FOREGROUND_NOTIFICATION_ID = 4101
        private const val MAX_RECONNECT_DELAY_MS = 30000L

        @Volatile
        var latestState: CallBridgeState = CallBridgeState.DISCONNECTED

        fun createConnectIntent(context: Context, backendUrl: String, callId: String): Intent {
            return Intent(context, CallBridgeService::class.java)
                .putExtra(EXTRA_BACKEND_URL, backendUrl)
                .putExtra(EXTRA_CALL_ID, callId)
        }

        fun buildWebSocketUrl(rawBackendUrl: String, callId: String): String {
            val normalizedUri = normalizeBackendUri(rawBackendUrl, "ws")
            val socketScheme = when (normalizedUri.scheme?.lowercase()) {
                "http" -> "ws"
                "https" -> "wss"
                else -> normalizedUri.scheme?.lowercase() ?: "ws"
            }
            return normalizedUri.buildUpon()
                .scheme(socketScheme)
                .path("")
                .appendPath("ws")
                .appendPath("alerts")
                .appendEncodedPath(Uri.encode(callId))
                .build()
                .toString()
        }

        fun buildFeedbackUrl(rawBackendUrl: String): String {
            return buildApiUrl(rawBackendUrl, "feedback")
        }

        fun buildTranscriptUrl(rawBackendUrl: String): String {
            return buildApiUrl(rawBackendUrl, "transcript")
        }

        private fun buildApiUrl(rawBackendUrl: String, endpoint: String): String {
            val normalizedUri = normalizeBackendUri(rawBackendUrl, "http")
            val httpScheme = when (normalizedUri.scheme?.lowercase()) {
                "ws" -> "http"
                "wss" -> "https"
                else -> normalizedUri.scheme?.lowercase() ?: "http"
            }
            return normalizedUri.buildUpon()
                .scheme(httpScheme)
                .path("")
                .appendPath("api")
                .appendPath(endpoint)
                .build()
                .toString()
        }

        private fun normalizeBackendUri(rawBackendUrl: String, defaultScheme: String): Uri {
            val trimmedUrl = rawBackendUrl.trim().trimEnd('/')
            val parsedUri = trimmedUrl.toUri()
            val knownSchemes = setOf("ws", "wss", "http", "https")
            if (parsedUri.scheme?.lowercase() in knownSchemes) {
                return parsedUri
            }
            val authority = trimmedUrl.substringBefore("/").trim()
            return Uri.Builder()
                .scheme(defaultScheme)
                .authority(authority)
                .build()
        }
    }
}
