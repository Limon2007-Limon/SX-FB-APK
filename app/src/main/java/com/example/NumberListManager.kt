package com.example

import android.content.Context
import android.net.Uri
import java.io.BufferedReader
import java.io.InputStreamReader

private const val PREFS_NUMBERS = "sxfb_numbers_prefs"
private const val KEY_NUMBERS = "serial_numbers"
private const val KEY_AUTOMATION_MODE = "automation_mode"
private const val KEY_AUTOMATION_PASSWORD = "automation_password"
private const val KEY_ACCOUNTS_FOUND = "accounts_found"
private const val KEY_NO_ACCOUNTS = "no_accounts"
private const val KEY_AUTOMATION_DELAY_SECONDS = "automation_delay_seconds"
private const val KEY_ACTIVE_WINDOW_COUNT = "active_window_count"

const val DEFAULT_AUTOMATION_DELAY_SECONDS = 2
const val DEFAULT_ACTIVE_WINDOW_COUNT = 10
val AUTOMATION_DELAY_OPTIONS = listOf(1, 2, 3, 5)
val ACTIVE_WINDOW_OPTIONS = listOf(2, 4, 6, 10)

const val FILE_ACCOUNTS_FOUND = "facebook_accounts_found.txt"
const val FILE_NO_ACCOUNTS = "facebook_no_accounts.txt"

enum class AutomationMode(val id: String, val label: String, val description: String) {
  DEFAULT("default", "Default", "Runs automation on the page selected via top action bar (Lite, FB, Ltd)"),
  FIND_MY_ACCOUNT("find_my_account", "Find My Account", "Searches if phone number has an existing account"),
  CREATE_ACCOUNT("create_account", "Create Account", "Creates a new account if none exists");

  companion object {
    fun fromId(id: String?): AutomationMode {
      return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
  }
}

object NumberListManager {
  fun loadNumbers(context: Context): List<String> {
    val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_NUMBERS, "") ?: ""
    return parseSerialNumbers(raw)
  }

  fun saveNumbers(context: Context, numbers: List<String>) {
    val cleaned = numbers.map { cleanNumberItem(it) }.filter { it.isNotEmpty() }
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .putString(KEY_NUMBERS, cleaned.joinToString("\n"))
      .apply()
  }

  fun clearNumbers(context: Context) {
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .remove(KEY_NUMBERS)
      .apply()
  }

  fun loadAutomationMode(context: Context): AutomationMode {
    val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
    val id = prefs.getString(KEY_AUTOMATION_MODE, AutomationMode.DEFAULT.id)
    return AutomationMode.fromId(id)
  }

  fun saveAutomationMode(context: Context, mode: AutomationMode) {
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .putString(KEY_AUTOMATION_MODE, mode.id)
      .apply()
  }

  fun loadAutomationPassword(context: Context): String {
    val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
    return prefs.getString(KEY_AUTOMATION_PASSWORD, "") ?: ""
  }

  fun saveAutomationPassword(context: Context, password: String) {
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .putString(KEY_AUTOMATION_PASSWORD, password)
      .apply()
  }

  fun loadAutomationDelaySeconds(context: Context): Int {
    val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
    val saved = prefs.getInt(KEY_AUTOMATION_DELAY_SECONDS, DEFAULT_AUTOMATION_DELAY_SECONDS)
    return if (saved in AUTOMATION_DELAY_OPTIONS) saved else DEFAULT_AUTOMATION_DELAY_SECONDS
  }

  fun saveAutomationDelaySeconds(context: Context, seconds: Int) {
    val sanitized = if (seconds in AUTOMATION_DELAY_OPTIONS) seconds else DEFAULT_AUTOMATION_DELAY_SECONDS
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .putInt(KEY_AUTOMATION_DELAY_SECONDS, sanitized)
      .apply()
  }

  fun loadActiveWindowCount(context: Context): Int {
    val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
    val saved = prefs.getInt(KEY_ACTIVE_WINDOW_COUNT, DEFAULT_ACTIVE_WINDOW_COUNT)
    return if (saved in ACTIVE_WINDOW_OPTIONS) saved else DEFAULT_ACTIVE_WINDOW_COUNT
  }

  fun saveActiveWindowCount(context: Context, count: Int) {
    val sanitized = if (count in ACTIVE_WINDOW_OPTIONS) count else DEFAULT_ACTIVE_WINDOW_COUNT
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .putInt(KEY_ACTIVE_WINDOW_COUNT, sanitized)
      .apply()
  }

  fun loadAccountsFound(context: Context): List<String> {
    val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_ACCOUNTS_FOUND, "") ?: ""
    return parseSerialNumbers(raw)
  }

  fun saveAccountsFound(context: Context, numbers: List<String>) {
    val cleaned = numbers.map { cleanNumberItem(it) }.filter { it.isNotEmpty() }
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .putString(KEY_ACCOUNTS_FOUND, cleaned.joinToString("\n"))
      .apply()
  }

  fun addAccountFound(context: Context, number: String) {
    val trimmed = cleanNumberItem(number)
    if (trimmed.isEmpty()) return
    val current = loadAccountsFound(context).toMutableList()
    if (!current.contains(trimmed)) {
      current.add(trimmed)
      saveAccountsFound(context, current)
    }
  }

  fun loadNoAccounts(context: Context): List<String> {
    val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_NO_ACCOUNTS, "") ?: ""
    return parseSerialNumbers(raw)
  }

  fun saveNoAccounts(context: Context, numbers: List<String>) {
    val cleaned = numbers.map { cleanNumberItem(it) }.filter { it.isNotEmpty() }
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .putString(KEY_NO_ACCOUNTS, cleaned.joinToString("\n"))
      .apply()
  }

  fun addNoAccount(context: Context, number: String) {
    val trimmed = cleanNumberItem(number)
    if (trimmed.isEmpty()) return
    val current = loadNoAccounts(context).toMutableList()
    if (!current.contains(trimmed)) {
      current.add(trimmed)
      saveNoAccounts(context, current)
    }
  }

  fun clearResults(context: Context) {
    context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE).edit()
      .remove(KEY_ACCOUNTS_FOUND)
      .remove(KEY_NO_ACCOUNTS)
      .apply()
  }

  fun cleanNumberItem(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    // Strip numbering prefixes like "1.", "1)", "#1 ", "#1: ", "1 - ", "No. 4 - ", "Slot 5: "
    val prefixRegex = Regex("^(?:(?:no\\.?\\s*|slot\\s*|num\\.?\\s*)\\d{1,6}\\s*[:.)\\-\\]]?\\s*|#\\d{1,6}\\s*[:.)\\-\\]]?\\s*|\\d{1,6}\\s*[:.)\\-\\]]\\s*)", RegexOption.IGNORE_CASE)
    val candidate = trimmed.replaceFirst(prefixRegex, "")
    val hasPlus = candidate.startsWith("+")
    val digits = candidate.filter { it.isDigit() }
    if (digits.length < 5) return "" // Ignore noise shorter than 5 digits
    return if (hasPlus) "+$digits" else digits
  }

  fun parseSerialNumbers(rawText: String): List<String> {
    if (rawText.isBlank()) return emptyList()
    return rawText
      .lineSequence()
      .flatMap { line -> line.split(',', ';', '\t', '|').asSequence() }
      .map { cleanNumberItem(it) }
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

  fun writeNumbersToUri(context: Context, uri: Uri, numbers: List<String>): Result<Unit> {
    return runCatching {
      context.contentResolver.openOutputStream(uri)?.use { outputStream ->
        outputStream.write(numbers.joinToString("\n").toByteArray(Charsets.UTF_8))
      } ?: error("Could not open output file")
    }
  }
}
