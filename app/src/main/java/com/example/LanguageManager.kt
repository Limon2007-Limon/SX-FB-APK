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
    name = "English (US)",
    acceptLanguage = "en-US,en;q=0.9",
    fbLocale = "en_US"
  )

  /**
   * Exact language list requested by the user (all extra unrequested languages removed).
   * Regional variants covered: English (US & UK), Chinese (Simplified, Taiwan, Hong Kong),
   * Español (General & España), Portuguese (Brazil & Portugal).
   */
  val SUPPORTED_LANGUAGES: List<AppLanguage> = listOf(
    DEFAULT_LANGUAGE,
    AppLanguage("EN-GB", "English (UK)", "en-GB,en;q=0.9", "en_GB"),
    AppLanguage("BN", "বাংলা", "bn-BD,bn;q=0.9,en;q=0.5", "bn_IN"),
    AppLanguage("AS", "অসমীয়া", "as-IN,as;q=0.9,en;q=0.5", "as_IN"),
    AppLanguage("HI", "हिन्दी", "hi-IN,hi;q=0.9,en;q=0.5", "hi_IN"),
    AppLanguage("NE", "नेपाली", "ne-NP,ne;q=0.9,en;q=0.5", "ne_NP"),
    AppLanguage("ID", "Bahasa Indonesia", "id-ID,id;q=0.9,en;q=0.5", "id_ID"),
    AppLanguage("AR", "العربية", "ar-SA,ar;q=0.9,en;q=0.5", "ar_AR"),
    AppLanguage("ZH-CN", "中文(简体)", "zh-CN,zh;q=0.9,en;q=0.5", "zh_CN"),
    AppLanguage("ZH-TW", "中文(台灣)", "zh-TW,zh;q=0.9,en;q=0.5", "zh_TW"),
    AppLanguage("ZH-HK", "中文(香港)", "zh-HK,zh;q=0.9,en;q=0.5", "zh_HK"),
    AppLanguage("MS", "Bahasa Melayu", "ms-MY,ms;q=0.9,en;q=0.5", "ms_MY"),
    AppLanguage("SO", "Af-Soomaali", "so-SO,so;q=0.9,en;q=0.5", "so_SO"),
    AppLanguage("OM", "Afaan Oromoo", "om-ET,om;q=0.9,en;q=0.5", "om_ET"),
    AppLanguage("AF", "Afrikaans", "af-ZA,af;q=0.9,en;q=0.5", "af_ZA"),
    AppLanguage("AZ", "Azərbaycan dili", "az-AZ,az;q=0.9,en;q=0.5", "az_AZ"),
    AppLanguage("JV", "Basa Jawa", "jv-ID,jv;q=0.9,en;q=0.5", "jv_ID"),
    AppLanguage("CEB", "Bisaya", "ceb-PH,ceb;q=0.9,en;q=0.5", "cx_PH"),
    AppLanguage("BS", "Bosanski", "bs-BA,bs;q=0.9,en;q=0.5", "bs_BA"),
    AppLanguage("CA", "Català", "ca-ES,ca;q=0.9,en;q=0.5", "ca_ES"),
    AppLanguage("DA", "Dansk", "da-DK,da;q=0.9,en;q=0.5", "da_DK"),
    AppLanguage("DE", "Deutsch", "de-DE,de;q=0.9,en;q=0.5", "de_DE"),
    AppLanguage("ET", "Eesti", "et-EE,et;q=0.9,en;q=0.5", "et_EE"),
    AppLanguage("ES", "Español", "es-419,es;q=0.9,en;q=0.5", "es_LA"),
    AppLanguage("ES-ES", "Español (España)", "es-ES,es;q=0.9,en;q=0.5", "es_ES"),
    AppLanguage("TL", "Filipino", "fil-PH,tl-PH;q=0.9,en;q=0.5", "tl_PH"),
    AppLanguage("FR", "Français (France)", "fr-FR,fr;q=0.9,en;q=0.5", "fr_FR"),
    AppLanguage("GN", "Guarani", "gn-PY,gn;q=0.9,es;q=0.5,en;q=0.3", "gn_PY"),
    AppLanguage("HA", "Hausa", "ha-NG,ha;q=0.9,en;q=0.5", "ha_NG"),
    AppLanguage("HR", "Hrvatski", "hr-HR,hr;q=0.9,en;q=0.5", "hr_HR"),
    AppLanguage("RW", "Ikinyarwanda", "rw-RW,rw;q=0.9,en;q=0.5", "rw_RW"),
    AppLanguage("RN", "Ikirundi", "rn-BI,rn;q=0.9,fr;q=0.5,en;q=0.3", "rn_BI"),
    AppLanguage("IT", "Italiano", "it-IT,it;q=0.9,en;q=0.5", "it_IT"),
    AppLanguage("SW", "Kiswahili", "sw-KE,sw;q=0.9,en;q=0.5", "sw_KE"),
    AppLanguage("HT", "Kreyòl Ayisyen", "ht-HT,ht;q=0.9,fr;q=0.5,en;q=0.3", "ht_HT"),
    AppLanguage("LV", "Latviešu", "lv-LV,lv;q=0.9,en;q=0.5", "lv_LV"),
    AppLanguage("LT", "Lietuvių", "lt-LT,lt;q=0.9,en;q=0.5", "lt_LT"),
    AppLanguage("LN", "Lingála", "ln-CD,ln;q=0.9,fr;q=0.5,en;q=0.3", "ln_CD"),
    AppLanguage("HU", "Magyar", "hu-HU,hu;q=0.9,en;q=0.5", "hu_HU"),
    AppLanguage("MG", "Malagasy", "mg-MG,mg;q=0.9,fr;q=0.5,en;q=0.3", "mg_MG"),
    AppLanguage("NL", "Nederlands", "nl-NL,nl;q=0.9,en;q=0.5", "nl_NL"),
    AppLanguage("NB", "Norsk (bokmål)", "nb-NO,no;q=0.9,en;q=0.5", "nb_NO"),
    AppLanguage("UZ", "O'zbek", "uz-UZ,uz;q=0.9,en;q=0.5", "uz_UZ"),
    AppLanguage("PL", "Polski", "pl-PL,pl;q=0.9,en;q=0.5", "pl_PL"),
    AppLanguage("PT-BR", "Português (Brasil)", "pt-BR,pt;q=0.9,en;q=0.5", "pt_BR"),
    AppLanguage("PT-PT", "Português (Portugal)", "pt-PT,pt;q=0.9,en;q=0.5", "pt_PT"),
    AppLanguage("RO", "Română", "ro-RO,ro;q=0.9,en;q=0.5", "ro_RO"),
    AppLanguage("ST", "Sesotho", "st-ZA,st;q=0.9,en;q=0.5", "st_ZA"),
    AppLanguage("TN", "Setswana", "tn-BW,tn;q=0.9,en;q=0.5", "tn_BW"),
    AppLanguage("SN", "Shona", "sn-ZW,sn;q=0.9,en;q=0.5", "sn_ZW"),
    AppLanguage("SQ", "Shqip", "sq-AL,sq;q=0.9,en;q=0.5", "sq_AL"),
    AppLanguage("SS", "SiSwati", "ss-SZ,ss;q=0.9,en;q=0.5", "ss_SZ"),
    AppLanguage("SK", "Slovenčina", "sk-SK,sk;q=0.9,en;q=0.5", "sk_SK"),
    AppLanguage("SL", "Slovenščina", "sl-SI,sl;q=0.9,en;q=0.5", "sl_SI"),
    AppLanguage("FI", "Suomi", "fi-FI,fi;q=0.9,en;q=0.5", "fi_FI"),
    AppLanguage("SV", "Svenska", "sv-SE,sv;q=0.9,en;q=0.5", "sv_SE"),
    AppLanguage("VI", "Tiếng Việt", "vi-VN,vi;q=0.9,en;q=0.5", "vi_VN"),
    AppLanguage("TR", "Türkçe", "tr-TR,tr;q=0.9,en;q=0.5", "tr_TR"),
    AppLanguage("XH", "isiXhosa", "xh-ZA,xh;q=0.9,en;q=0.5", "xh_ZA"),
    AppLanguage("ZU", "isiZulu", "zu-ZA,zu;q=0.9,en;q=0.5", "zu_ZA"),
    AppLanguage("CS", "Čeština", "cs-CZ,cs;q=0.9,en;q=0.5", "cs_CZ"),
    AppLanguage("EL", "Ελληνικά", "el-GR,el;q=0.9,en;q=0.5", "el_GR"),
    AppLanguage("BG", "Български", "bg-BG,bg;q=0.9,en;q=0.5", "bg_BG"),
    AppLanguage("MK", "Македонски", "mk-MK,mk;q=0.9,en;q=0.5", "mk_MK"),
    AppLanguage("MN", "Монгол", "mn-MN,mn;q=0.9,en;q=0.5", "mn_MN"),
    AppLanguage("RU", "Русский", "ru-RU,ru;q=0.9,en;q=0.5", "ru_RU"),
    AppLanguage("SR", "Српски", "sr-RS,sr;q=0.9,en;q=0.5", "sr_RS"),
    AppLanguage("UK", "Українська", "uk-UA,uk;q=0.9,en;q=0.5", "uk_UA"),
    AppLanguage("KY", "кыргызча", "ky-KG,ky;q=0.9,ru;q=0.5,en;q=0.3", "ky_KG"),
    AppLanguage("KK", "Қазақша", "kk-KZ,kk;q=0.9,ru;q=0.5,en;q=0.3", "kk_KZ"),
    AppLanguage("HY", "Հայերեն", "hy-AM,hy;q=0.9,en;q=0.5", "hy_AM"),
    AppLanguage("HE", "עברית", "he-IL,he;q=0.9,en;q=0.5", "he_IL"),
    AppLanguage("UR", "اردو", "ur-PK,ur;q=0.9,en;q=0.5", "ur_PK"),
    AppLanguage("FA", "فارسی", "fa-IR,fa;q=0.9,en;q=0.5", "fa_IR"),
    AppLanguage("PS", "پښتو", "ps-AF,ps;q=0.9,en;q=0.5", "ps_AF"),
    AppLanguage("MR", "मराठी", "mr-IN,mr;q=0.9,en;q=0.5", "mr_IN"),
    AppLanguage("PA", "ਪੰਜਾਬੀ", "pa-IN,pa;q=0.9,en;q=0.5", "pa_IN"),
    AppLanguage("GU", "ગુજરાતી", "gu-IN,gu;q=0.9,en;q=0.5", "gu_IN"),
    AppLanguage("OR", "ଓଡ଼ିଆ", "or-IN,or;q=0.9,en;q=0.5", "or_IN"),
    AppLanguage("TA", "தமிழ்", "ta-IN,ta;q=0.9,en;q=0.5", "ta_IN"),
    AppLanguage("TE", "తెలుగు", "te-IN,te;q=0.9,en;q=0.5", "te_IN"),
    AppLanguage("KN", "ಕನ್ನಡ", "kn-IN,kn;q=0.9,en;q=0.5", "kn_IN"),
    AppLanguage("ML", "മലയാളം", "ml-IN,ml;q=0.9,en;q=0.5", "ml_IN"),
    AppLanguage("SI", "සිංහල", "si-LK,si;q=0.9,en;q=0.5", "si_LK"),
    AppLanguage("TH", "ภาษาไทย", "th-TH,th;q=0.9,en;q=0.5", "th_TH"),
    AppLanguage("MY", "မြန်မာဘာသာ", "my-MM,my;q=0.9,en;q=0.5", "my_MM"),
    AppLanguage("KA", "ქართული", "ka-GE,ka;q=0.9,en;q=0.5", "ka_GE"),
    AppLanguage("AM", "አማርኛ", "am-ET,am;q=0.9,en;q=0.5", "am_ET"),
    AppLanguage("KM", "ភាសាខ្មែរ", "km-KH,km;q=0.9,en;q=0.5", "km_KH"),
    AppLanguage("JA", "日本語", "ja-JP,ja;q=0.9,en;q=0.5", "ja_JP"),
    AppLanguage("KO", "한국어", "ko-KR,ko;q=0.9,en;q=0.5", "ko_KR")
  )

  private val LANGUAGE_ALIASES: Map<String, String> = mapOf(
    "english" to "EN",
    "eng" to "EN",
    "en-us" to "EN",
    "en_us" to "EN",
    "english (us)" to "EN",
    "english (uk)" to "EN-GB",
    "en-uk" to "EN-GB",
    "en_uk" to "EN-GB",
    "en_gb" to "EN-GB",
    "bengali" to "BN",
    "bangla" to "BN",
    "বাংলা" to "BN",
    "assamese" to "AS",
    "as_in" to "AS",
    "hindi" to "HI",
    "nepali" to "NE",
    "indonesian" to "ID",
    "arabic" to "AR",
    "chinese" to "ZH-CN",
    "zh" to "ZH-CN",
    "zh_cn" to "ZH-CN",
    "chinese (simplified)" to "ZH-CN",
    "zh_tw" to "ZH-TW",
    "chinese (traditional/taiwan)" to "ZH-TW",
    "taiwan" to "ZH-TW",
    "zh_hk" to "ZH-HK",
    "chinese (traditional/hong kong)" to "ZH-HK",
    "hong kong" to "ZH-HK",
    "malay" to "MS",
    "somali" to "SO",
    "oromo" to "OM",
    "afrikaans" to "AF",
    "azerbaijani" to "AZ",
    "javanese" to "JV",
    "cebuano" to "CEB",
    "bisaya" to "CEB",
    "cx_ph" to "CEB",
    "bosnian" to "BS",
    "catalan" to "CA",
    "danish" to "DA",
    "german" to "DE",
    "estonian" to "ET",
    "spanish" to "ES",
    "es_la" to "ES",
    "es_es" to "ES-ES",
    "spain" to "ES-ES",
    "filipino" to "TL",
    "tagalog" to "TL",
    "fil" to "TL",
    "french" to "FR",
    "french (france)" to "FR",
    "guarani" to "GN",
    "hausa" to "HA",
    "croatian" to "HR",
    "kinyarwanda" to "RW",
    "kirundi" to "RN",
    "italian" to "IT",
    "swahili" to "SW",
    "haitian creole" to "HT",
    "latvian" to "LV",
    "lithuanian" to "LT",
    "lingala" to "LN",
    "hungarian" to "HU",
    "malagasy" to "MG",
    "dutch" to "NL",
    "norwegian" to "NB",
    "no" to "NB",
    "bokmal" to "NB",
    "uzbek" to "UZ",
    "polish" to "PL",
    "pt" to "PT-BR",
    "portuguese" to "PT-BR",
    "portuguese (brazil)" to "PT-BR",
    "portuguese (portugal)" to "PT-PT",
    "pt_pt" to "PT-PT",
    "pt_br" to "PT-BR",
    "romanian" to "RO",
    "sesotho" to "ST",
    "setswana" to "TN",
    "shona" to "SN",
    "albanian" to "SQ",
    "siswati" to "SS",
    "slovak" to "SK",
    "slovenian" to "SL",
    "finnish" to "FI",
    "swedish" to "SV",
    "vietnamese" to "VI",
    "turkish" to "TR",
    "xhosa" to "XH",
    "zulu" to "ZU",
    "czech" to "CS",
    "greek" to "EL",
    "bulgarian" to "BG",
    "macedonian" to "MK",
    "mongolian" to "MN",
    "russian" to "RU",
    "serbian" to "SR",
    "ukrainian" to "UK",
    "kyrgyz" to "KY",
    "kazakh" to "KK",
    "armenian" to "HY",
    "hebrew" to "HE",
    "iw" to "HE",
    "urdu" to "UR",
    "persian" to "FA",
    "farsi" to "FA",
    "pashto" to "PS",
    "marathi" to "MR",
    "punjabi" to "PA",
    "gujarati" to "GU",
    "odia" to "OR",
    "oriya" to "OR",
    "tamil" to "TA",
    "telugu" to "TE",
    "kannada" to "KN",
    "malayalam" to "ML",
    "sinhala" to "SI",
    "thai" to "TH",
    "burmese" to "MY",
    "myanmar" to "MY",
    "georgian" to "KA",
    "amharic" to "AM",
    "khmer" to "KM",
    "japanese" to "JA",
    "korean" to "KO"
  )

  fun findByCode(code: String?): AppLanguage {
    if (code.isNullOrBlank()) return DEFAULT_LANGUAGE
    val trimmed = code.trim()
    val lower = trimmed.lowercase().replace('-', '_')
    SUPPORTED_LANGUAGES.firstOrNull {
      it.shortCode.equals(trimmed, ignoreCase = true) ||
        it.fbLocale.equals(lower, ignoreCase = true)
    }?.let { return it }
    val aliasTarget = LANGUAGE_ALIASES[trimmed.lowercase()] ?: LANGUAGE_ALIASES[lower]
    if (aliasTarget != null) {
      SUPPORTED_LANGUAGES.firstOrNull { it.shortCode.equals(aliasTarget, ignoreCase = true) }?.let { return it }
    }
    return DEFAULT_LANGUAGE
  }

  /**
   * Resolves only languages present in the user-requested SUPPORTED_LANGUAGES list.
   * Extra/unrequested ISO codes are intentionally rejected (returns null).
   */
  fun resolveUserInputLanguage(rawInput: String): AppLanguage? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()
    val normalizedLocale = lower.replace('-', '_')

    LANGUAGE_ALIASES[lower]?.let { code ->
      return SUPPORTED_LANGUAGES.firstOrNull { it.shortCode.equals(code, ignoreCase = true) }
    }
    LANGUAGE_ALIASES[normalizedLocale]?.let { code ->
      return SUPPORTED_LANGUAGES.firstOrNull { it.shortCode.equals(code, ignoreCase = true) }
    }

    SUPPORTED_LANGUAGES.firstOrNull {
      it.shortCode.equals(trimmed, ignoreCase = true) ||
        it.shortCode.replace('-', '_').equals(normalizedLocale, ignoreCase = true) ||
        it.name.equals(trimmed, ignoreCase = true) ||
        it.fbLocale.equals(normalizedLocale, ignoreCase = true)
    }?.let { return it }

    return null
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
    // Ensure obsolete/removed languages safely fall back to a supported requested language
    return if (SUPPORTED_LANGUAGES.any { it.shortCode.equals(shortCode, ignoreCase = true) }) {
      AppLanguage(shortCode, name, accept, fbLocale)
    } else {
      findByCode(shortCode)
    }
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
