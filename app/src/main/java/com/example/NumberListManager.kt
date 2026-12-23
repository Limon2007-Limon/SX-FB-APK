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
  DEFAULT("default", "Default", "Runs smart automation on the currently loaded website"),
  FIND_MY_ACCOUNT("find_my_account", "Find My Account", "Searches if phone number has an existing account"),
  CREATE_ACCOUNT("create_account", "Create Account", "Creates a new account with generated profile details"),
  PC_CLONE("pc_clone", "PC CLONE", "Finds account, selects account, clicks Try another way, and sends code via SMS");

  companion object {
    fun fromId(id: String?): AutomationMode {
      return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FIND_MY_ACCOUNT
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
    val id = prefs.getString(KEY_AUTOMATION_MODE, AutomationMode.FIND_MY_ACCOUNT.id)
    val loaded = AutomationMode.fromId(id)
    return if (loaded == AutomationMode.DEFAULT) AutomationMode.FIND_MY_ACCOUNT else loaded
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
    saveFindAccountResult(context, number, hasAccount = true)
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
    saveFindAccountResult(context, number, hasAccount = false)
  }

  @Synchronized
  fun saveFindAccountResult(
    context: Context,
    number: String,
    hasAccount: Boolean
  ): Result<Boolean> {
    val trimmed = cleanNumberItem(number)
    if (trimmed.isEmpty()) {
      return Result.failure(IllegalArgumentException("Invalid number for result saving"))
    }
    return runCatching {
      val prefs = context.getSharedPreferences(PREFS_NUMBERS, Context.MODE_PRIVATE)
      val key = if (hasAccount) KEY_ACCOUNTS_FOUND else KEY_NO_ACCOUNTS
      val current = parseSerialNumbers(prefs.getString(key, "") ?: "").toMutableList()
      if (current.contains(trimmed)) {
        return@runCatching false
      }
      current.add(trimmed)
      val committed = prefs.edit()
        .putString(key, current.joinToString("\n"))
        .commit()
      if (!committed) {
        error("Failed to commit saved result for $trimmed")
      }
      true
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

enum class FindBatchOutcome {
  ACCOUNT_FOUND,
  NO_ACCOUNT,
  ACTION_EXECUTED,
  OTHER
}

enum class FindBatchUiState {
  IDLE,
  CHECKING,
  ALL_CHECKED,
  CLEARING,
  RELOADING,
  CLEARED,
  CLEAR_FAILED
}

data class FindBatchProgress(
  val completedCount: Int,
  val totalCount: Int,
  val shouldTriggerAutoClear: Boolean,
  val uiState: FindBatchUiState
)

/**
 * Tracks batch completion strictly for AutomationMode.FIND_MY_ACCOUNT.
 * Guarantees:
 * - Inactive for CREATE_ACCOUNT, DEFAULT, or empty number lists.
 * - Counts each submitted number at most once (deduplicating concurrent slot callbacks).
 * - Only advances on ACCOUNT_FOUND or NO_ACCOUNT when result persistence succeeded.
 * - Fires shouldTriggerAutoClear = true strictly once when the whole batch finishes.
 */
class FindMyAccountBatchCoordinator {
  private var activeMode: AutomationMode = AutomationMode.DEFAULT
  private var expectedNumbers: LinkedHashSet<String> = linkedSetOf()
  private val completedNumbers: LinkedHashSet<String> = linkedSetOf()
  private var batchActive: Boolean = false
  private var clearStarted: Boolean = false
  private var clearCompleted: Boolean = false
  private var cancelled: Boolean = false
  var uiState: FindBatchUiState = FindBatchUiState.IDLE
    private set

  @Synchronized
  fun startBatch(mode: AutomationMode, numbers: List<String>): FindBatchUiState {
    activeMode = mode
    completedNumbers.clear()
    clearStarted = false
    clearCompleted = false
    cancelled = false

    val normalized = numbers
      .map { NumberListManager.cleanNumberItem(it) }
      .filter { it.isNotEmpty() }
      .toCollection(linkedSetOf())

    expectedNumbers = normalized
    batchActive = (mode == AutomationMode.FIND_MY_ACCOUNT && normalized.isNotEmpty())
    uiState = if (batchActive) FindBatchUiState.CHECKING else FindBatchUiState.IDLE
    return uiState
  }

  @Synchronized
  fun recordAutomationOutcome(
    mode: AutomationMode,
    number: String,
    outcome: FindBatchOutcome,
    resultSaved: Boolean
  ): FindBatchProgress {
    if (!batchActive ||
      cancelled ||
      clearStarted ||
      clearCompleted ||
      mode != AutomationMode.FIND_MY_ACCOUNT ||
      activeMode != AutomationMode.FIND_MY_ACCOUNT
    ) {
      return snapshot(shouldTriggerAutoClear = false)
    }

    if (outcome != FindBatchOutcome.ACCOUNT_FOUND && outcome != FindBatchOutcome.NO_ACCOUNT) {
      return snapshot(shouldTriggerAutoClear = false)
    }

    if (!resultSaved) {
      return snapshot(shouldTriggerAutoClear = false)
    }

    val cleaned = NumberListManager.cleanNumberItem(number)
    if (cleaned.isEmpty() || !expectedNumbers.contains(cleaned)) {
      return snapshot(shouldTriggerAutoClear = false)
    }

    completedNumbers.add(cleaned)

    val allDone = expectedNumbers.isNotEmpty() && completedNumbers.size >= expectedNumbers.size
    if (allDone && !clearStarted) {
      clearStarted = true
      uiState = FindBatchUiState.ALL_CHECKED
      return snapshot(shouldTriggerAutoClear = true)
    }

    uiState = FindBatchUiState.CHECKING
    return snapshot(shouldTriggerAutoClear = false)
  }

  @Synchronized
  fun markClearingSessions(): FindBatchUiState {
    if (cancelled) return uiState
    clearStarted = true
    uiState = FindBatchUiState.CLEARING
    return uiState
  }

  @Synchronized
  fun markReloadingWindows(): FindBatchUiState {
    if (cancelled) return uiState
    uiState = FindBatchUiState.RELOADING
    return uiState
  }

  @Synchronized
  fun markClearSucceeded(): FindBatchUiState {
    if (cancelled) return uiState
    clearCompleted = true
    batchActive = false
    uiState = FindBatchUiState.CLEARED
    return uiState
  }

  @Synchronized
  fun markClearFailed(): FindBatchUiState {
    if (cancelled) return uiState
    batchActive = false
    uiState = FindBatchUiState.CLEAR_FAILED
    return uiState
  }

  @Synchronized
  fun cancelBatch(resetStatus: Boolean = true): FindBatchUiState {
    cancelled = true
    batchActive = false
    clearStarted = false
    completedNumbers.clear()
    expectedNumbers.clear()
    if (resetStatus) {
      uiState = FindBatchUiState.IDLE
    }
    return uiState
  }

  @Synchronized
  fun isClearInProgress(): Boolean = clearStarted && !clearCompleted && !cancelled

  @Synchronized
  fun completedCount(): Int = completedNumbers.size

  @Synchronized
  fun totalCount(): Int = expectedNumbers.size

  @Synchronized
  fun statusMessage(): String {
    return when (uiState) {
      FindBatchUiState.IDLE -> ""
      FindBatchUiState.CHECKING -> "Checking numbers (${completedNumbers.size}/${expectedNumbers.size})"
      FindBatchUiState.ALL_CHECKED -> "All numbers checked"
      FindBatchUiState.CLEARING -> "Clearing website sessions"
      FindBatchUiState.RELOADING -> "Reloading windows"
      FindBatchUiState.CLEARED -> "Website sessions cleared"
      FindBatchUiState.CLEAR_FAILED -> "Session clear failed"
    }
  }

  private fun snapshot(shouldTriggerAutoClear: Boolean): FindBatchProgress {
    return FindBatchProgress(
      completedCount = completedNumbers.size,
      totalCount = expectedNumbers.size,
      shouldTriggerAutoClear = shouldTriggerAutoClear,
      uiState = uiState
    )
  }
}
