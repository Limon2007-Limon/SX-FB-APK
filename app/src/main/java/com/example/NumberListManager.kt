package com.example

import android.content.Context
import android.net.Uri
import java.io.BufferedReader
import java.io.InputStreamReader

private const val PREFS_NUMBERS = "sxfb_numbers_prefs"
private const val KEY_NUMBERS = "serial_numbers"

object NumberListManager {
  fun loadNumbers(context: Context): List<String> {
    val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_NUMBERS, "") ?: ""
    return parseSerialNumbers(raw)
  }

  fun saveNumbers(context: Context, numbers: List<String>) {
    val cleaned = numbers.map { it.trim() }.filter { it.isNotEmpty() }
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .putString(KEY_NUMBERS, cleaned.joinToString("\n"))
      .apply()
  }

  fun clearNumbers(context: Context) {
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .remove(KEY_NUMBERS)
      .apply()
  }

  fun parseSerialNumbers(rawText: String): List<String> {
    if (rawText.isBlank()) return emptyList()
    return rawText
      .lineSequence()
      .flatMap { line -> line.split(',', ';').asSequence() }
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .toList()
  }

  fun readNumbersFromUri(context: Context, uri: Uri): Result<List<String>> {
    return runCatching {
      val inputStream = context.contentResolver.openInputStream(uri)
        ?: error("Could not open selected file")
      inputStream.use { stream ->
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
          parseSerialNumbers(reader.readText())
        }
      }
    }
  }
}
