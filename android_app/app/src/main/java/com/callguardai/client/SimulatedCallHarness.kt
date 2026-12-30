package com.callguardai.client

import android.content.Context
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SimulatedCallRecord(
    val fileName: String,
    val category: String,
    val triggerPhrase: String,
    val speakerGender: String,
    val distanceMeters: Double,
    val noiseEnvironment: String,
    val deviceModel: String,
    val timestamp: String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()),
)

object SimulatedCallHarness {
    fun logSimulatedClip(context: Context, record: SimulatedCallRecord): String {
        return try {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: context.filesDir
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val file = File(dir, "Simulated_Call_Dataset_Log.csv")
            if (!file.exists()) {
                file.writeText("file_name,category,trigger_phrase,speaker_gender,distance_meters,noise_environment,device_model,timestamp\n")
            }
            val csvLine =
                "${record.fileName},${record.category},\"${record.triggerPhrase}\",${record.speakerGender},${record.distanceMeters},${record.noiseEnvironment},${record.deviceModel},${record.timestamp}\n"
            file.appendText(csvLine)
            file.absolutePath
        } catch (_: Exception) {
            ""
        }
    }
}
