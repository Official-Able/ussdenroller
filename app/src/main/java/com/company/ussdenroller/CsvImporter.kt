package com.company.ussdenroller

import android.content.Context
import android.net.Uri
import java.io.BufferedReader
import java.io.InputStreamReader

object CsvImporter {

    /**
     * Reads a CSV file from storage and extracts phone numbers.
     *
     * Expected CSV format:
     * phone告
     * 08012345678
     * 8012345678
     *
     * Rules (same as your Python logic):
     * - Force text
     * - Trim spaces and hyphens
     * - If length == 10 and no leading 0, prepend 0
     */
    fun loadPhones(context: Context, uri: Uri): List<String> {
        val numbers = mutableListOf<String>()

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: return numbers

        BufferedReader(InputStreamReader(inputStream)).use { reader ->
            val lines = reader.readLines()

            if (lines.isEmpty()) return numbers

            // Skip header row (assumes first column is "phone")
            for (i in 1 until lines.size) {
                val line = lines[i].trim()
                if (line.isEmpty()) continue

                val raw = line.split(",")[0]

                var num = raw
                    .trim()
                    .replace(" ", "")
                    .replace("-", "")

                // If number is 10 digits and does not start with 0, add leading zero
                if (num.length == 10 && !num.startsWith("0")) {
                    num = "0$num"
                }

                // Basic sanity check
                if (num.length >= 10) {
                    numbers.add(num)
                }
            }
        }

        return numbers
    }
}
