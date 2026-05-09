package com.company.ussdenroller

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LogRepository {

    private const val LOG_FILE_NAME = "ussd_log.csv"

    private val dateFormat =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    /**
     * Ensure log file exists and has headers
     */
    private fun getLogFile(context: Context): File {
        val file = File(context.filesDir, LOG_FILE_NAME)

        if (!file.exists()) {
            file.createNewFile()
            file.appendText("phone,ussd,timestamp,status,message\n")
        }

        return file
    }

    /**
     * Write a log entry
     */
    fun log(
        context: Context,
        phone: String,
        ussd: String,
        status: String,
        message: String
    ) {
        val file = getLogFile(context)
        val timestamp = dateFormat.format(Date())

        val safeMessage = message.replace(",", " ")

        val row = "$phone,$ussd,$timestamp,$status,$safeMessage\n"
        file.appendText(row)
    }

    /**
     * Read all logs (for UI display or export)
     */
    fun readAll(context: Context): List<String> {
        val file = getLogFile(context)
        if (!file.exists()) return emptyList()
        return file.readLines().drop(1) // skip header
    }

    /**
     * Returns a set of unique phone numbers that have already been processed
     */
    fun getProcessedPhones(context: Context): Set<String> {
        val file = getLogFile(context)
        if (!file.exists()) return emptySet()
        
        return file.useLines { lines ->
            lines.drop(1) // Skip header
                .map { it.split(",").firstOrNull() ?: "" }
                .filter { it.isNotBlank() }
                .toSet()
        }
    }

    /**
     * Clear logs (optional, from settings)
     */
    fun clear(context: Context) {
        val file = File(context.filesDir, LOG_FILE_NAME)
        if (file.exists()) {
            file.delete()
        }
    }
}
