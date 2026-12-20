package com.example

import android.content.Context
import android.net.Uri
import kotlin.random.Random

data class AppLanguage(
  val shortCode: String,
  val name: String,
  val acceptLanguage: String,
  val fbLocale: String
)

object LanguageManager {
  private const val PREFS_NAME = "sxfb_language_prefs"
  private const val KEY_SHORT_CODE = "selected_short_code"
  private const val KEY_SLOT_PREFIX = "slot_lang_"
  const val TOTAL_WINDOWS = 10

  val DEFAULT_LANGUAGE = AppLanguage(
    shortCode = "EN",
    name = "English",
    acceptLanguage = "en-US,en;q=0.9",
    fbLocale = "en_US"
  )

  val SUPPORTED_LANGUAGES: List<AppLanguage> = listOf(
    DEFAULT_LANGUAGE,
    AppLanguage("BN", "বাংলা", "bn-BD,bn;q=0.9,en;q=0.5", "bn_IN"),
    AppLanguage("HI", "हिन्दी", "hi-IN,hi;q=0.9,en;q=0.5", "hi_IN"),
    AppLanguage("AR", "العربية", "ar-SA,ar;q=0.9,en;q=0.5", "ar_AR"),
    AppLanguage("ES", "Español", "es-ES,es;q=0.9,en;q=0.5", "es_ES"),
    AppLanguage("FR", "Français", "fr-FR,fr;q=0.9,en;q=0.5", "fr_FR"),
    AppLanguage("DE", "Deutsch", "de-DE,de;q=0.9,en;q=0.5", "de_DE"),
    AppLanguage("PT", "Português", "pt-BR,pt;q=0.9,en;q=0.5", "pt_BR"),
    AppLanguage("ID", "Bahasa Indonesia", "id-ID,id;q=0.9,en;q=0.5", "id_ID"),
    AppLanguage("TR", "Türkçe", "tr-TR,tr;q=0.9,en;q=0.5", "tr_TR"),
    AppLanguage("RU", "Русский", "ru-RU,ru;q=0.9,en;q=0.5", "ru_RU"),
    AppLanguage("VI", "Tiếng Việt", "vi-VN,vi;q=0.9,en;q=0.5", "vi_VN"),
    AppLanguage("TH", "ไทย", "th-TH,th;q=0.9,en;q=0.5", "th_TH"),
    AppLanguage("UR", "اردو", "ur-PK,ur;q=0.9,en;q=0.5", "ur_PK"),
    AppLanguage("ZH", "中文", "zh-CN,zh;q=0.9,en;q=0.5", "zh_CN"),
    AppLanguage("JA", "日本語", "ja-JP,ja;q=0.9,en;q=0.5", "ja_JP"),
    AppLanguage("KO", "한국어", "ko-KR,ko;q=0.9,en;q=0.5", "ko_KR"),
    AppLanguage("IT", "Italiano", "it-IT,it;q=0.9,en;q=0.5", "it_IT")
  )

  private val EXTRA_ALIASES: Map<String, String> = mapOf(
    "english" to "EN",
    "eng" to "EN",
    "bengali" to "BN",
    "bangla" to "BN",
    "বাংলা" to "BN",
    "hindi" to "HI",
    "arabic" to "AR",
    "spanish" to "ES",
    "french" to "FR",
    "german" to "DE",
    "portuguese" to "PT",
    "indonesian" to "ID",
    "turkish" to "TR",
    "russian" to "RU",
    "vietnamese" to "VI",
    "thai" to "TH",
    "urdu" to "UR",
    "chinese" to "ZH",
    "japanese" to "JA",
    "korean" to "KO",
    "italian" to "IT"
  )

  private val EXTRA_NAMED_LANGUAGES: Map<String, AppLanguage> = mapOf(
    "malay" to AppLanguage("MS", "Bahasa Melayu", "ms-MY,ms;q=0.9,en;q=0.5", "ms_MY"),
    "nepali" to AppLanguage("NE", "नेपाली", "ne-NP,ne;q=0.9,en;q=0.5", "ne_NP"),
    "persian" to AppLanguage("FA", "فارسی", "fa-IR,fa;q=0.9,en;q=0.5", "fa_IR"),
    "farsi" to AppLanguage("FA", "فارسی", "fa-IR,fa;q=0.9,en;q=0.5", "fa_IR"),
    "tamil" to AppLanguage("TA", "தமிழ்", "ta-IN,ta;q=0.9,en;q=0.5", "ta_IN"),
    "telugu" to AppLanguage("TE", "తెలుగు", "te-IN,te;q=0.9,en;q=0.5", "te_IN"),
    "filipino" to AppLanguage("TL", "Filipino", "fil-PH,tl-PH;q=0.9,en;q=0.5", "tl_PH"),
    "tagalog" to AppLanguage("TL", "Filipino", "tl-PH,fil-PH;q=0.9,en;q=0.5", "tl_PH"),
    "polish" to AppLanguage("PL", "Polski", "pl-PL,pl;q=0.9,en;q=0.5", "pl_PL"),
    "dutch" to AppLanguage("NL", "Nederlands", "nl-NL,nl;q=0.9,en;q=0.5", "nl_NL"),
    "ukrainian" to AppLanguage("UK", "Українська", "uk-UA,uk;q=0.9,en;q=0.5", "uk_UA"),
    "punjabi" to AppLanguage("PA", "ਪੰਜਾਬੀ", "pa-IN,pa;q=0.9,en;q=0.5", "pa_IN"),
    "marathi" to AppLanguage("MR", "मराठी", "mr-IN,mr;q=0.9,en;q=0.5", "mr_IN"),
    "gujarati" to AppLanguage("GU", "ગુજરાતી", "gu-IN,gu;q=0.9,en;q=0.5", "gu_IN")
  )

  fun findByCode(code: String?): AppLanguage {
    if (code.isNullOrBlank()) return DEFAULT_LANGUAGE
    return SUPPORTED_LANGUAGES.firstOrNull {
      it.shortCode.equals(code.trim(), ignoreCase = true)
    } ?: EXTRA_NAMED_LANGUAGES.values.firstOrNull {
      it.shortCode.equals(code.trim(), ignoreCase = true)
    } ?: DEFAULT_LANGUAGE
  }

  fun resolveUserInputLanguage(rawInput: String): AppLanguage? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()

    EXTRA_ALIASES[lower]?.let { return findByCode(it) }
    EXTRA_NAMED_LANGUAGES[lower]?.let { return it }

    SUPPORTED_LANGUAGES.firstOrNull {
      it.shortCode.equals(trimmed, ignoreCase = true) ||
        it.name.equals(trimmed, ignoreCase = true) ||
        it.fbLocale.equals(trimmed.replace('-', '_'), ignoreCase = true)
    }?.let { return it }

    EXTRA_NAMED_LANGUAGES.values.firstOrNull {
      it.shortCode.equals(trimmed, ignoreCase = true) ||
        it.name.equals(trimmed, ignoreCase = true) ||
        it.fbLocale.equals(trimmed.replace('-', '_'), ignoreCase = true)
    }?.let { return it }

    // Accept valid ISO language tag or locale code like "ms", "en_GB", "pt-PT"
    val localeMatch = Regex("^([a-zA-Z]{2,3})(?:[-_]([a-zA-Z]{2}))?$").matchEntire(trimmed)
      ?: return null
    val lang = localeMatch.groupValues[1].lowercase()
    val region = localeMatch.groupValues[2].uppercase()
    val shortCode = lang.uppercase()
    if (region.isEmpty()) {
      SUPPORTED_LANGUAGES.firstOrNull { it.shortCode == shortCode }?.let { return it }
      EXTRA_NAMED_LANGUAGES.values.firstOrNull { it.shortCode == shortCode }?.let { return it }
    }
    val fbLocale = if (region.isNotEmpty()) "${lang}_$region" else lang
    val acceptTag = if (region.isNotEmpty()) "$lang-$region,$lang;q=0.9,en;q=0.5" else "$lang,en;q=0.5"
    val label = if (region.isNotEmpty()) "$shortCode-$region" else shortCode
    return AppLanguage(
      shortCode = shortCode,
      name = label,
      acceptLanguage = acceptTag,
      fbLocale = fbLocale
    )
  }

  fun pickRandomNext(
    current: AppLanguage,
    random: Random = Random.Default
  ): AppLanguage {
    val candidates = SUPPORTED_LANGUAGES.filter { it.shortCode != current.shortCode }
    if (candidates.isEmpty()) return current
    return candidates[random.nextInt(candidates.size)]
  }

  fun headersForLanguage(language: AppLanguage): Map<String, String> {
    return mapOf("Accept-Language" to language.acceptLanguage)
  }

  fun applyLanguageToUrl(rawUrl: String, language: AppLanguage): String {
    val uri = Uri.parse(rawUrl)
    val host = uri.host?.lowercase() ?: return rawUrl
    val isFacebook = host == "facebook.com" || host.endsWith(".facebook.com")
    if (!isFacebook) return rawUrl

    val builder = uri.buildUpon().clearQuery()
    for (name in uri.queryParameterNames) {
      if (!name.equals("locale", ignoreCase = true)) {
        for (value in uri.getQueryParameters(name)) {
          builder.appendQueryParameter(name, value)
        }
      }
    }
    builder.appendQueryParameter("locale", language.fbLocale)
    return builder.build().toString()
  }

  private fun serialize(language: AppLanguage): String {
    return listOf(
      language.shortCode,
      language.name,
      language.acceptLanguage,
      language.fbLocale
    ).joinToString("|")
  }

  private fun deserialize(raw: String?, fallback: AppLanguage): AppLanguage {
    if (raw.isNullOrBlank()) return fallback
    if (!raw.contains("|")) return findByCode(raw)
    val parts = raw.split("|")
    if (parts.size != 4) return fallback
    val shortCode = parts[0].trim().ifEmpty { return fallback }
    val name = parts[1].trim().ifEmpty { shortCode }
    val accept = parts[2].trim().ifEmpty { return fallback }
    val fbLocale = parts[3].trim().ifEmpty { return fallback }
    return AppLanguage(shortCode, name, accept, fbLocale)
  }

  fun loadSavedLanguage(context: Context): AppLanguage {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_SHORT_CODE, DEFAULT_LANGUAGE.shortCode)
    return deserialize(raw, DEFAULT_LANGUAGE)
  }

  fun saveLanguage(context: Context, language: AppLanguage) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_SHORT_CODE, serialize(language))
      .apply()
  }

  fun loadSlotLanguages(context: Context, defaultLanguage: AppLanguage = loadSavedLanguage(context)): Map<Int, AppLanguage> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return (1..TOTAL_WINDOWS).associateWith { slotId ->
      val raw = prefs.getString("$KEY_SLOT_PREFIX$slotId", null)
      deserialize(raw, defaultLanguage)
    }
  }

  fun saveSlotLanguage(context: Context, slotId: Int, language: AppLanguage) {
    if (slotId !in 1..TOTAL_WINDOWS) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString("$KEY_SLOT_PREFIX$slotId", serialize(language))
      .apply()
  }

  fun saveAllSlotLanguages(context: Context, language: AppLanguage) {
    val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
    editor.putString(KEY_SHORT_CODE, serialize(language))
    for (slotId in 1..TOTAL_WINDOWS) {
      editor.putString("$KEY_SLOT_PREFIX$slotId", serialize(language))
    }
    editor.apply()
  }

  fun clearSlotLanguages(context: Context) {
    val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
    editor.remove(KEY_SHORT_CODE)
    for (slotId in 1..TOTAL_WINDOWS) {
      editor.remove("$KEY_SLOT_PREFIX$slotId")
    }
    editor.apply()
  }
}
