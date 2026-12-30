package com.callguardai.client

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Date

class CallGuardCrashHandler private constructor(
    private val context: Context,
    private val defaultHandler: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val stackTrace = sw.toString()

            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: context.filesDir
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val file = File(dir, "CallGuard_Crash_Log.txt")
            file.writeText("CRASH TIMESTAMP: ${Date()}\n\n$stackTrace")
        } catch (_: Exception) {
        }

        defaultHandler?.uncaughtException(thread, throwable)
    }

    companion object {
        fun init(context: Context) {
            val currentHandler = Thread.getDefaultUncaughtExceptionHandler()
            if (currentHandler !is CallGuardCrashHandler) {
                Thread.setDefaultUncaughtExceptionHandler(
                    CallGuardCrashHandler(
                        context,
                        currentHandler,
                    ),
                )
            }
        }
    }
}
