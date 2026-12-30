package com.callguardai.client

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.telecom.Connection
import android.telecom.ConnectionRequest
import android.telecom.ConnectionService
import android.telecom.PhoneAccountHandle
import android.util.Log
import kotlin.concurrent.thread

class CallGuardConnectionService : ConnectionService() {
    override fun onCreateIncomingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?,
    ): Connection {
        return CallGuardConnection(applicationContext)
    }

    override fun onCreateOutgoingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?,
    ): Connection {
        return CallGuardConnection(applicationContext)
    }
}

class CallGuardConnection(private val appContext: Context) : Connection() {
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var recordingThread: Thread? = null

    override fun onStateChanged(state: Int) {
        super.onStateChanged(state)
        if (state == STATE_ACTIVE && !isRecording) {
            startCallAudioCapture()
        }
    }

    override fun onDisconnect() {
        super.onDisconnect()
        stopCallAudioCapture()
        destroy()
    }

    private fun startCallAudioCapture() {
        try {
            val sampleRate = 8000
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat) * 2

            @SuppressLint("MissingPermission")
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_CALL,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize,
            )

            if (record.state == AudioRecord.STATE_INITIALIZED) {
                audioRecord = record
                record.startRecording()
                isRecording = true

                CallGuardAnalyticsStore.incrementMonitoredCalls(appContext)

                recordingThread = thread(start = true) {
                    val buffer = ByteArray(bufferSize)
                    while (isRecording) {
                        val read = record.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            // Raw call audio stream (VOICE_CALL) captured successfully at OS level
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("CallGuardConnection", "Failed to capture call audio from VOICE_CALL", e)
        }
    }

    private fun stopCallAudioCapture() {
        isRecording = false
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
        recordingThread = null
    }
}
