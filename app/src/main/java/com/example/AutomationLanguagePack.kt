package com.example

/**
 * Multi-language keyword pack covering the exact 91 user-requested Facebook language variants
 * (core 30 + regional bundles from LangPackAsiaMiddleEast, LangPackEurope, LangPackAfricaAmericas)
 * for Find My Account, Create Account, and PC CLONE automations.
 */
object AutomationLanguagePack {

  val REGIONAL_BUNDLES: Map<String, LangBundle> = buildMap {
    putAll(LangPackAsiaMiddleEast.BUNDLES)
    putAll(LangPackEurope.BUNDLES)
    putAll(LangPackAfricaAmericas.BUNDLES)
  }

  private fun mergeUnique(base: List<String>, selector: (LangBundle) -> List<String>): List<String> {
    val result = LinkedHashSet<String>(base.size + 64)
    base.forEach { result.add(it.lowercase().trim()) }
    REGIONAL_BUNDLES.values.forEach { bundle ->
      selector(bundle).forEach { result.add(it.lowercase().trim()) }
    }
    return result.toList()
  }

  private fun mergeWithActive(
    base: List<String>,
    activeBundles: List<LangBundle>,
    selector: (LangBundle) -> List<String>
  ): List<String> {
    val result = LinkedHashSet<String>(base.size + 16)
    base.forEach { result.add(it.lowercase().trim()) }
    activeBundles.forEach { bundle ->
      selector(bundle).forEach { result.add(it.lowercase().trim()) }
    }
    return result.toList()
  }

  private fun jsEscape(value: String): String {
    return value
      .replace("\\", "\\\\")
      .replace("'", "\\'")
      .replace("\n", " ")
      .replace("\r", " ")
  }

  fun toJsArray(items: List<String>): String {
    return items.distinct().joinToString(prefix = "[", postfix = "]", separator = ",") {
      "'${jsEscape(it.lowercase().trim())}'"
    }
  }

  val AGE_STEP_INDICATORS: List<String> = listOf(
    // EN, BN, HI, AR, UR
    "how old are you", "enter your real age", "enter your age", "your real age",
    "what is your age", "what's your age", "too young", "valid age", "real birthday", "wrong age",
    "কত বছর", "বয়স লিখুন", "বয়স লিখুন", "বয়স", "বয়স", "আসল বয়স", "আসল বয়স",
    "आपकी उम्र", "उम्र दर्ज करें", "असली उम्र", "आप कितने साल के हैं",
    "كم عمرك", "أدخل عمرك", "عمرك الحقيقي",
    "آپ کی عمر", "اپنی عمر درج کریں", "حقیقی عمر",
    // ES, FR, DE, PT, IT
    "cuántos años tienes", "ingresa tu edad", "tu edad real", "qué edad tienes",
    "quel âge avez-vous", "quel âge as-tu", "entrez votre âge", "votre âge réel",
    "wie alt bist du", "alter eingeben", "echtes alter",
    "quantos anos você tem", "digite sua idade", "idade real",
    "quanti anni hai", "inserisci la tua età", "età reale",
    // ID, MS, TL, TR, RU, UK, PL, NL
    "berapa usia anda", "berapa umurmu", "masukkan usia", "usia sebenarnya",
    "berapa umur anda", "masukkan umur", "umur sebenar",
    "ilang taon ka na", "ilagay ang iyong edad", "totoong edad",
    "kaç yaşındasın", "yaşını gir", "gerçek yaş",
    "сколько вам лет", "введите возраст", "настоящий возраст",
    "скільки вам років", "введіть вік", "справжній вік",
    "ile masz lat", "podaj swój wiek", "prawdziwy wiek",
    "hoe oud ben je", "voer je leeftijd in", "echte leeftijd",
    // VI, TH, ZH, JA, KO, NE, FA, TA, TE, PA, MR, GU
    "bạn bao nhiêu tuổi", "nhập tuổi", "tuổi thật",
    "คุณอายุเท่าไร", "ใส่อายุ", "อายุจริง",
    "你多大了", "输入年龄", "真实年龄",
    "何歳ですか", "年齢を入力", "実際の年齢",
    "몇 살인가요", "나이 입력", "실제 나이",
    "तपाईं कति वर्ष", "उमेर लेख्नुहोस्", "वास्तविक उमेर",
    "چند سال دارید", "سن خود را وارد کنید", "سن واقعی",
    "உங்கள் வயது", "வயதை உள்ளிடவும்", "உண்மையான வயது",
    "మీ వయస్సు ఎంత", "వయస్సు నమోదు", "అసలు వయస్సు",
    "ਤੁਹਾਡੀ ਉਮਰ", "ਉਮਰ ਦਰਜ ਕਰੋ",
    "तुमचे वय", "वय टाका",
    "તમારી ઉંમર", "ઉંમર દાખલ કરો"
  )

  val ALREADY_EXISTS_INDICATORS: List<String> = listOf(
    "already an account", "account already exists", "already associated with an account",
    "already registered", "another account is using", "this number is already",
    "ইতিমধ্যে একটি অ্যাকাউন্ট", "আগে থেকেই অ্যাকাউন্ট", "অন্য অ্যাকাউন্টে ব্যবহৃত",
    "पहले से एक खाता", "अकाउंट पहले से मौजूद",
    "يوجد حساب بالفعل", "الحساب موجود بالفعل", "مرتبط بحساب آخر",
    "پہلے سے ایک اکاؤنٹ", "اکاؤنٹ پہلے سے موجود",
    "ya existe una cuenta", "otra cuenta está usando", "ya está registrado",
    "un compte existe déjà", "déjà utilisé par un autre compte", "déjà associé",
    "es gibt bereits ein konto", "bereits ein konto", "bereits registriert",
    "já existe uma conta", "outra conta está usando", "já cadastrado",
    "esiste già un account", "già associato a un account",
    "sudah ada akun", "akun sudah ada", "sudah terdaftar", "digunakan akun lain",
    "akaun sudah wujud", "sudah mempunyai akaun",
    "may account na", "mayroon nang account", "ginagamit ng ibang account",
    "zaten bir hesap var", "hesap zaten mevcut", "başka bir hesap kullanıyor",
    "уже есть аккаунт", "аккаунт уже существует", "уже зарегистрирован",
    "вже є обліковий запис", "акаунт вже існує",
    "masz już konto", "konto już istnieje",
    "al een account", "account bestaat al",
    "đã có tài khoản", "tài khoản đã tồn tại",
    "มีบัญชีอยู่แล้ว", "บัญชีนี้มีอยู่แล้ว",
    "已有账户", "该账号已存在", "已被注册",
    "すでにアカウントがあります", "既に登録されています",
    "이미 계정이 있습니다", "이미 등록된 계정",
    "पहिले नै खाता छ", "حساب از قبل وجود دارد", "ஏற்கனவே கணக்கு", "ఇప్పటికే ఖాతా ఉంది",
    "ਪਹਿਲਾਂ ਹੀ ਖਾਤਾ ਹੈ", "आधीच खाते आहे", "પહેલેથી ખાતું છે"
  )

  val ACCOUNT_FOUND_INDICATORS: List<String> = listOf(
    // English + common
    "enter password", "enter your password", "reset your password", "how do you want to receive",
    "choose your account", "is this your account", "this is my account", "not you?",
    "send code", "try another way", "log in as", "we found 1 account", "we found an account",
    "account found", "get a code", "via sms", "via whatsapp",
    // BN, HI, AR, UR, FA, NE
    "কোড পাঠান", "পাসওয়ার্ড দিন", "পাসওয়ার্ড", "আপনার অ্যাকাউন্ট", "এটা কি আপনার অ্যাকাউন্ট", "পাসওয়ার্ড রিসেট",
    "कोड भेजें", "पासवर्ड दर्ज करें", "क्या यह आपका खाता है", "अपना पासवर्ड रीसेट करें", "दूसरा तरीका आज़माएं",
    "إرسال الرمز", "إدخال كلمة المرور", "إعادة تعيين كلمة المرور", "هل هذا حسابك", "ليس أنت؟", "جرب طريقة أخرى",
    "کوڈ بھیجیں", "پاس ورڈ درج کریں", "کیا یہ آپ کا اکاؤنٹ ہے", "پاس ورڈ ری سیٹ",
    "ارسال کد", "رمز عبور را وارد کنید", "آیا این حساب شماست", "بازیابی رمز عبور",
    "कोड पठाउनुहोस्", "पासवर्ड हाल्नुहोस्", "के यो तपाईंको खाता हो",
    // ES, FR, DE, PT, IT
    "enviar código", "restablecer tu contraseña", "ingresa tu contraseña", "¿es esta tu cuenta?", "¿no eres tú?", "probar otra forma",
    "envoyer le code", "réinitialiser votre mot de passe", "entrez votre mot de passe", "est-ce votre compte", "pas vous",
    "code senden", "passwort zurücksetzen", "passwort eingeben", "ist das dein konto", "nicht du?",
    "enviar código", "redefinir sua senha", "digite sua senha", "esta é sua conta", "não é você?",
    "invia codice", "reimposta la password", "inserisci la password", "è questo il tuo account", "non sei tu?",
    // ID, MS, TL, TR, PL, NL
    "kirim kode", "atur ulang kata sandi", "masukkan kata sandi", "apakah ini akun anda", "bukan anda?", "coba cara lain",
    "hantar kod", "tetapkan semula kata laluan", "adakah ini akaun anda",
    "magpadala ng code", "i-reset ang iyong password", "ikaw ba ito", "hindi ikaw?",
    "kod gönder", "şifreni yenile", "şifreyi gir", "bu senin hesabın mı", "sen değil misin?",
    "wyślij kod", "zresetuj hasło", "czy to twoje konto", "to nie ty?",
    "code verzenden", "wachtwoord opnieuw instellen", "is dit jouw account", "ben jij dit niet?",
    // RU, UK, VI, TH, ZH, JA, KO
    "отправить код", "сбросить пароль", "введите пароль", "это ваш аккаунт", "не вы?", "попробовать другой способ",
    "надіслати код", "скинути пароль", "це ваш обліковий запис",
    "gửi mã", "đặt lại mật khẩu", "nhập mật khẩu", "đây có phải tài khoản của bạn", "không phải bạn?",
    "ส่งรหัส", "รีเซ็ตรหัสผ่าน", "ป้อนรหัสผ่าน", "นี่คือบัญชีของคุณใช่หรือไม่", "ไม่ใช่คุณ?",
    "发送验证码", "重置密码", "输入密码", "这是你的账户吗", "不是你？",
    "コードを送信", "パスワードをリセット", "パスワードを入力", "あなたのアカウントですか",
    "코드 보내기", "비밀번호 재설정", "비밀번호 입력", "내 계정이 맞나요",
    // TA, TE, PA, MR, GU
    "குறியீட்டை அனுப்பு", "கடவுச்சொல்", "இது உங்கள் கணக்கா",
    "కోడ్ పంపండి", "పాస్‌వర్డ్", "ఇది మీ ఖాతాయేనా",
    "ਕੋਡ ਭੇਜੋ", "ਪਾਸਵਰਡ", "कोड पाठवा", "કોડ મોકલો"
  )

  val NO_ACCOUNT_INDICATORS: List<String> = listOf(
    "no search results", "did not return any results", "try again with other information",
    "couldn't find", "could not find", "no account found", "no account matches",
    "no accounts match", "we couldn't find an account", "not match any account",
    "কোনো অ্যাকাউন্ট পাওয়া যায়নি", "কোনো অ্যাকাউন্ট পাওয়া যায়নি", "খুঁজে পাওয়া যায়নি", "খুঁজে পাওয়া যায়নি", "কোনো অনুসন্ধান ফলাফল নেই",
    "कोई खोज परिणाम नहीं", "कोई खाता नहीं मिला", "खोज से कोई परिणाम नहीं",
    "لا توجد نتائج بحث", "لم يتم العثور على حساب", "تعذر العثور على حساب", "حاول مرة أخرى بمعلومات أخرى",
    "کوئی تلاش کا نتیجہ نہیں", "کوئی اکاؤنٹ نہیں ملا", "اکاؤنٹ نہیں مل سکا",
    "نتیجه‌ای یافت نشد", "حسابی پیدا نشد",
    "कुनै खाता फेला परेन", "नतिजा भेटिएन",
    "no hay resultados de búsqueda", "no se encontró ninguna cuenta", "tu búsqueda no arrojó resultados",
    "aucun résultat de recherche", "aucun compte trouvé", "impossible de trouver un compte",
    "keine suchergebnisse", "kein konto gefunden", "deine suche ergab keine ergebnisse",
    "nenhum resultado de pesquisa", "nenhuma conta encontrada", "sua pesquisa não retornou resultados",
    "nessun risultato di ricerca", "nessun account trovato",
    "tidak ada hasil pencarian", "akun tidak ditemukan", "pencarian anda tidak memberikan hasil",
    "tiada hasil carian", "akaun tidak ditemui",
    "walang nahanap na account", "walang resulta ng paghahanap", "hindi mahanap ang account",
    "arama sonucu yok", "hesap bulunamadı", "aramanızla eşleşen sonuç bulunamadı",
    "нет результатов поиска", "аккаунт не найден", "по вашему запросу ничего не найдено",
    "немає результатів пошуку", "обліковий запис не знайдено",
    "brak wyników wyszukiwania", "nie znaleziono konta",
    "geen zoekresultaten", "geen account gevonden",
    "không có kết quả tìm kiếm", "không tìm thấy tài khoản",
    "ไม่พบผลการค้นหา", "ไม่พบบัญชี",
    "没有搜索结果", "找不到账户", "未找到任何账户", "查无此账号",
    "検索結果がありません", "アカウントが見つかりません",
    "검색 결과가 없습니다", "계정을 찾을 수 없습니다",
    "தேடல் முடிவுகள் இல்லை", "கணக்கு இல்லை",
    "శోధన ఫలితాలు లేవు", "ఖాతా కనుగొనబడలేదు",
    "ਕੋਈ ਖੋਜ ਨਤੀਜਾ ਨਹੀਂ", "कोणताही शोध परिणाम नाही", "કોઈ શોધ પરિણામ નથી"
  )

  val PASSWORD_HINT_ON_IDENTIFY: List<String> = listOf(
    "password", "পাসওয়ার্ড", "পাসওয়ার্ড", "पासवर्ड", "كلمة المرور", "كلمة السر", "پاس ورڈ", "رمز عبور",
    "contraseña", "mot de passe", "passwort", "senha", "kata sandi", "kata laluan",
    "şifre", "parola", "пароль", "hasło", "wachtwoord", "mật khẩu", "รหัสผ่าน",
    "密码", "密碼", "パスワード", "비밀번호", "கடவுச்சொல்", "పాస్‌వర్డ్", "ਪਾਸਵਰਡ"
  )

  val OTP_WAIT_INDICATORS: List<String> = listOf(
    "enter the confirmation code", "confirmation code", "confirm your account", "verification code",
    "enter the code", "captcha", "security check", "checkpoint", "we sent a code", "whatsapp code",
    "নিশ্চিতকরণ কোড", "ভেরিফিকেশন কোড", "কোডটি লিখুন", "কোড লিখুন",
    "पुष्टिकरण कोड", "सत्यापन कोड", "कोड दर्ज करें",
    "رمز التأكيد", "رمز التحقق", "أدخل الرمز",
    "تصدیقی کوڈ", "کد تایید", "पुष्टिकरण कोड",
    "código de confirmación", "código de verificación", "code de confirmation",
    "bestätigungscode", "código de confirmação", "codice di conferma",
    "kode konfirmasi", "kode verifikasi", "kod pengesahan", "onay kodu", "doğrulama kodu",
    "код подтверждения", "код підтвердження", "kod potwierdzający", "bevestigingscode",
    "mã xác nhận", "รหัสยืนยัน", "验证码", "確認コード", "인증 코드"
  )

  val DIALOG_CUES: List<String> = listOf(
    "ok", "okay", "confirm", "cancel", "yes", "agree", "accept", "allow", "try again", "not now",
    "got it", "continue", "setting your birthday", "captcha", "verification",
    "ঠিক আছে", "বাতিল", "হ্যাঁ", "সম্মত", "চালিয়ে যান",
    "ठीक है", "रद्द", "हाँ", "सहमत", "जारी रखें",
    "موافق", "حسناً", "إلغاء", "نعم", "متابعة", "تأكيد",
    "ٹھیک ہے", "منسوخ", "تایید", "لغو", "ठीक छ", "रद्द गर्नुहोस्",
    "aceptar", "cancelar", "confirmar", "continuar", "oui", "annuler", "confirmer", "d'accord",
    "bestätigen", "abbrechen", "zustimmen", "sim", "não", "conferma", "annulla",
    "setuju", "batal", "lanjut", "tidak sekarang", "ya", "tidak",
    "tamam", "iptal", "onayla", "devam", "evet",
    "да", "отмена", "продолжить", "подтвердить", "так", "скасувати",
    "ok", "anuluj", "potwierdź", "annuleren", "bevestigen",
    "đồng ý", "hủy", "tiếp tục", "ตกลง", "ยกเลิก", "ดำเนินการต่อ",
    "确定", "取消", "确认", "继续", "同意", "はい", "いいえ", "確認", "キャンセル", "続行",
    "확인", "취소", "계속", "동의", "ஆம்", "రద్దు", "సరే", "ਠੀਕ ਹੈ", "होय", "હા"
  )

  val APP_UPSELL_PATTERNS: List<String> = listOf(
    "open in app", "open app", "get the app", "use the app", "download the app",
    "install app", "install the app", "turn on notifications", "enable notifications",
    "add to home screen", "save login info", "save your login info", "save password",
    "remember password", "switch to the app", "get facebook app", "use facebook app",
    "অ্যাপে খুলুন", "অ্যাপ ডাউনলোড", "লগইন তথ্য সংরক্ষণ", "পাসওয়ার্ড সংরক্ষণ",
    "ऐप में खोलें", "लॉगिन जानकारी सहेजें", "فتح في التطبيق", "حفظ معلومات تسجيل الدخول",
    "abrir en la app", "guardar tu información de inicio", "ouvrir dans l'application",
    "enregistrer vos identifiants", "in der app öffnen", "anmeldedaten speichern",
    "abrir no aplicativo", "salvar informações de login", "apri nell'app",
    "buka di aplikasi", "simpan info login", "buka dalam aplikasi",
    "uygulamada aç", "giriş bilgilerini kaydet", "открыть в приложении", "сохранить данные входа",
    "відкрити в додатку", "otwórz w aplikacji", "openen in app",
    "mở trong ứng dụng", "เปิดในแอป", "在应用中打开", "アプリで開く", "앱에서 열기"
  )

  val RETRY_ERROR_PATTERNS: List<String> = listOf(
    "something went wrong", "try again", "error occurred", "please try again",
    "network error", "connection lost", "session expired", "couldn't connect",
    "could not connect", "unable to load", "reload page",
    "আবার চেষ্টা করুন", "কোনো সমস্যা হয়েছে", "কিছু ভুল হয়েছে",
    "कुछ गलत हो गया", "पुनः प्रयास करें", "حدث خطأ ما", "حاول مرة أخرى",
    "کچھ غلط ہو گیا", "دوبارہ کوشش کریں", "خطایی رخ داد", "دوباره تلاش کنید",
    "algo salió mal", "inténtalo de nuevo", "une erreur s'est produite", "réessayer",
    "etwas ist schiefgelaufen", "erneut versuchen", "algo deu errado", "tente novamente",
    "qualcosa è andato storto", "riprova", "terjadi kesalahan", "coba lagi",
    "bir sorun oluştu", "tekrar dene", "что-то пошло не так", "повторите попытку",
    "щось пішло не так", "coś poszło nie tak", "er is iets misgegaan",
    "đã xảy ra lỗi", "thử lại", "เกิดข้อผิดพลาด", "ลองอีกครั้ง",
    "出错了", "重试", "エラーが発生しました", "もう一度", "오류가 발생했습니다", "다시 시도"
  )

  val DISMISS_KEYWORDS: List<String> = listOf(
    "not now", "continue in browser", "continue on web", "stay on web",
    "no thanks", "maybe later", "skip", "later", "no", "dismiss", "cancel", "close",
    "এখন নয়", "এখন নয়", "পরে", "না", "বাতিল", "বন্ধ করুন",
    "अभी नहीं", "बाद में", "नहीं", "रद्द करें", "छोड़ें",
    "ليس الآن", "لاحقاً", "لا", "إلغاء", "تخطي", "المتابعة على الويب",
    "ابھی نہیں", "نہیں", "الان نه", "بعدا", "अहिले होइन",
    "ahora no", "más tarde", "omitir", "cancelar", "pas maintenant", "plus tard", "ignorer", "annuler",
    "jetzt nicht", "später", "abbrechen", "agora não", "mais tarde", "non ora", "più tardi", "annulla",
    "nanti saja", "jangan sekarang", "lewati", "batal", "bukan sekarang", "langkau", "hindi ngayon", "laktawan",
    "şimdi değil", "daha sonra", "atla", "iptal", "не сейчас", "позже", "отмена", "пропустить",
    "не зараз", "пізніше", "скасувати", "nie teraz", "później", "anuluj", "niet nu", "later", "annuleren",
    "để sau", "không phải bây giờ", "bỏ qua", "hủy", "ไม่ใช่ตอนนี้", "ภายหลัง", "ข้าม", "ยกเลิก",
    "以后再说", "暂不", "跳过", "取消", "今はしない", "後で", "スキップ", "キャンセル",
    "나중에", "건너뛰기", "취소", "இப்போது வேண்டாம்", "ఇప్పుడు కాదు", "ਹੁਣ ਨਹੀਂ", "आता नको", "હમણાં નહીં"
  )

  val RETRY_KEYWORDS: List<String> = listOf(
    "try again", "retry", "reload", "refresh", "ok", "continue",
    "আবার চেষ্টা করুন", "ঠিক আছে", "চালিয়ে যান", "পুনরায় চেষ্টা করুন",
    "पुनः प्रयास करें", "ठीक है", "إعادة المحاولة", "موافق", "دوبارہ کوشش کریں", "تلاش مجدد", "फेरि प्रयास गर्नुहोस्",
    "reintentar", "inténtalo de nuevo", "réessayer", "erneut versuchen", "tentar novamente", "riprova",
    "coba lagi", "cuba lagi", "subukan muli", "tekrar dene", "повторить", "спробувати ще",
    "spróbuj ponownie", "opnieuw proberen", "thử lại", "ลองอีกครั้ง", "重试", "再試行", "다시 시도"
  )

  val CONFIRM_KEYWORDS: List<String> = listOf(
    "ok", "okay", "confirm", "yes", "i agree", "agree", "accept all", "accept",
    "allow all", "allow", "got it", "continue", "next", "save", "proceed",
    "submit", "done", "keep going", "yes, continue", "use this",
    "ঠিক আছে", "হ্যাঁ", "সম্মত", "নিশ্চিত", "চালিয়ে যান", "পরবর্তী", "এগিয়ে যান", "এগিয়ে যান", "সব অনুমতি দিন",
    "ठीक है", "हाँ", "सहमत", "आगे", "पुष्टि करें", "जारी रखें", "अनुमति दें",
    "موافق", "حسناً", "نعم", "متابعة", "التالي", "تأكيد", "أوافق", "السماح للكل",
    "ٹھیک ہے", "ہاں", "جاری رکھیں", "متفق", "تایید", "موافقم", "ادامه", "بله", "ठीक छ", "अगाडि",
    "aceptar", "aceptar todo", "confirmar", "sí", "continuar", "siguiente", "acepto",
    "d'accord", "oui", "continuer", "suivant", "accepter", "j'accepte", "tout autoriser",
    "bestätigen", "ja", "weiter", "zustimmen", "alle akzeptieren",
    "sim", "continuar", "avançar", "concordo", "aceitar tudo",
    "conferma", "sì", "continua", "avanti", "accetta tutto", "accetto",
    "setuju", "ya", "lanjut", "lanjutkan", "berikutnya", "izinkan semua", "terima semua",
    "teruskan", "seterusnya", "oo", "magpatuloy", "susunod", "sumasang-ayon",
    "tamam", "evet", "onayla", "devam", "ileri", "kabul ediyorum", "tümüne izin ver",
    "да", "продолжить", "далее", "подтвердить", "согласен", "принять все", "разрешить все",
    "так", "продовжити", "далі", "підтвердити",
    "ok", "tak", "potwierdź", "dalej", "kontynuuj", "zgadzam się",
    "ja", "doorgaan", "volgende", "bevestigen", "akkoord", "alles accepteren",
    "đồng ý", "tiếp tục", "tiếp", "xác nhận", "có", "cho phép tất cả",
    "ตกลง", "ใช่", "ยืนยัน", "ดำเนินการต่อ", "ถัดไป", "ยอมรับ", "อนุญาตทั้งหมด",
    "确定", "确认", "继续", "下一步", "同意", "允许全部", "好",
    "はい", "確認", "続行", "次へ", "同意する", "すべて許可",
    "확인", "예", "계속", "다음", "동의", "모두 허용",
    "சரி", "ஆம்", "தொடரவும்", "அடுத்தது", "సరే", "అవును", "కొనసాగించు", "తదుపరి",
    "ਠੀਕ ਹੈ", "ਹਾਂ", "ਅੱਗੇ", "होय", "पुढे", "ચાલુ રાખો", "આગળ", "હા"
  )

  val NEGATIVE_KEYWORDS: List<String> = listOf(
    "cancel", "no", "back", "previous", "close", "dismiss", "decline",
    "reject", "deny", "don't allow", "dont allow", "never", "learn more",
    "বাতিল", "না", "পিছনে", "আগের", "বন্ধ", "প্রত্যাখ্যান", "আরও জানুন",
    "रद्द करें", "नहीं", "पीछे", "अस्वीकार", "अधिक जानें",
    "إلغاء", "لا", "رجوع", "السابق", "رفض", "عدم السماح", "معرفة المزيد",
    "منسوخ", "نہیں", "لغو", "بازگشت", "رد", "रद्द गर्नुहोस्", "पछाडि",
    "cancelar", "atrás", "anterior", "rechazar", "más información",
    "annuler", "non", "retour", "précédent", "refuser", "en savoir plus",
    "abbrechen", "nein", "zurück", "ablehnen", "mehr erfahren",
    "voltar", "recusar", "saiba mais", "annulla", "indietro", "rifiuta", "scopri di più",
    "batal", "tidak", "kembali", "tolak", "pelajari lebih lanjut",
    "hindi", "bumalik", "tanggihan", "iptal", "hayır", "geri", "reddet", "daha fazla bilgi",
    "отмена", "нет", "назад", "отклонить", "подробнее", "скасувати", "ні", "назад",
    "anuluj", "nie", "wstecz", "odrzuć", "annuleren", "nee", "terug", "weigeren",
    "hủy", "không", "quay lại", "từ chối", "tìm hiểu thêm",
    "ยกเลิก", "ไม่", "ย้อนกลับ", "ปฏิเสธ", "เรียนรู้เพิ่มเติม",
    "取消", "不", "返回", "上一步", "拒绝", "了解更多",
    "キャンセル", "いいえ", "戻る", "拒否", "詳細",
    "취소", "아니요", "뒤로", "거부", "자세히 알아보기",
    "ரத்து", "பின்னால்", "రద్దు", "వెనుకకు", "ਰੱਦ ਕਰੋ", "मागे", "રદ કરો"
  )

  val EXCLUDED_ACTION_KEYWORDS: List<String> = listOf(
    "cancel", "back", "previous", "close", "dismiss", "not now", "skip",
    "help", "learn more", "privacy", "terms", "cookie", "forgot", "forgotten",
    "switch account", "change", "edit", "show password", "hide password",
    "clear", "remove", "delete", "menu", "language", "log out", "logout",
    "use date of birth", "use email", "already have a profile", "already have an account",
    "বাতিল", "পিছনে", "সাহায্য", "ভুলে গেছেন", "জন্ম তারিখ ব্যবহার করুন", "ইমেইল ব্যবহার করুন", "ইতিমধ্যেই একটি অ্যাকাউন্ট",
    "रद्द", "पीछे", "मदद", "भूल गए", "ईमेल का उपयोग करें", "पहले से खाता है",
    "إلغاء", "رجوع", "مساعدة", "هل نسيت", "استخدام البريد", "لديك حساب بالفعل",
    "منسوخ", "لغو", "کمک", "فراموش", "मद्दत", "बिर्सनुभयो",
    "cancelar", "atrás", "ayuda", "¿olvidaste", "usar correo", "ya tienes una cuenta",
    "annuler", "retour", "aide", "mot de passe oublié", "utiliser une adresse e-mail", "vous avez déjà un compte",
    "abbrechen", "zurück", "hilfe", "passwort vergessen", "e-mail verwenden", "du hast bereits ein konto",
    "voltar", "ajuda", "esqueceu", "usar email", "já tem uma conta",
    "annulla", "indietro", "aiuto", "password dimenticata", "usa l'email", "hai già un account",
    "batal", "kembali", "bantuan", "lupa kata sandi", "gunakan email", "sudah punya akun",
    "bantuan", "lupa kata laluan", "tulong", "nakalimutan",
    "iptal", "geri", "yardım", "şifreni mi unuttun", "e-posta kullan", "zaten hesabın var mı",
    "отмена", "назад", "помощь", "забыли пароль", "использовать эл. почту", "уже есть аккаунт",
    "скасувати", "назад", "допомога", "забули пароль",
    "anuluj", "wstecz", "pomoc", "nie pamiętasz hasła", "masz już konto",
    "annuleren", "terug", "help", "wachtwoord vergeten", "heb je al een account",
    "hủy", "quay lại", "trợ giúp", "quên mật khẩu", "dùng email", "đã có tài khoản",
    "ยกเลิก", "ย้อนกลับ", "ช่วยเหลือ", "ลืมรหัสผ่าน", "ใช้อีเมล", "มีบัญชีอยู่แล้ว",
    "取消", "返回", "帮助", "忘记密码", "使用邮箱", "已有帐户",
    "キャンセル", "戻る", "ヘルプ", "パスワードを忘れた", "メールアドレスを使用", "すでにアカウントをお持ちですか",
    "취소", "뒤로", "도움말", "비밀번호를 잊으셨나요", "이메일 사용", "이미 계정이 있으신가요",
    "ரத்து", "பின்னால்", "உதவி", "கடவுச்சொல்லை மறந்துவிட்டீர்களா",
    "రద్దు", "వెనుకకు", "సహాయం", "పాస్‌వర్డ్ మర్చిపోయారా",
    "ਰੱਦ ਕਰੋ", "ਪਿੱਛੇ", "ਮਦਦ", "ਪਾਸਵਰਡ ਭੁੱਲ ਗਏ",
    "रद्द करा", "मागे", "मदत", "पासवर्ड विसरलात", "ईमेल वापरा",
    "રદ કરો", "પાછળ", "મદદ", "પાસવર્ડ ભૂલી ગયા"
  )

  val CREATE_EXCLUDE_EXTRA: List<String> = listOf(
    "log in", "login", "sign in", "find your account", "find my account",
    "লগ ইন", "সাইন ইন", "अकाउंट खोजें", "लॉग इन करें", "تسجيل الدخول", "البحث عن حسابك",
    "iniciar sesión", "se connecter", "anmelden", "entrar", "accedi", "masuk", "log masuk",
    "giriş yap", "войти", "увійти", "zaloguj się", "inloggen", "đăng nhập", "เข้าสู่ระบบ",
    "登录", "登入", "ログイン", "로그인", "لاگ ان", "ورود",
    "लॉग इन", "साइन इन", "खाता खोजें", "उள்நுழை", "உள்நுழைக", "లాగిన్", "ਲੌਗ ਇਨ", "लॉगिन", "લૉગ ઇન"
  )

  val FIND_EXCLUDE_EXTRA: List<String> = listOf(
    "log in", "login", "sign in", "create new account", "create account", "sign up", "register",
    "লগ ইন", "নতুন অ্যাকাউন্ট তৈরি", "অ্যাকাউন্ট তৈরি", "নিবন্ধন", "खाता बनाएं", "नया खाता",
    "إنشاء حساب", "انضم إلى", "crear cuenta", "créer un compte", "neues konto erstellen",
    "criar nova conta", "crea nuovo account", "buat akun baru", "cipta akaun baharu",
    "gumawa ng bagong account", "yeni hesap oluştur", "создать аккаунт", "створити обліковий запис",
    "utwórz nowe konto", "nieuw account maken", "tạo tài khoản mới", "สร้างบัญชีใหม่",
    "创建新帐户", "新しいアカウントを作成", "새 계정 만들기",
    "नयाँ खाता खोल्नुहोस्", "உள்நுழைக", "புதிய கணக்கை உருவாக்கவும்", "లాగిన్", "కొత్త ఖాతాను సృష్టించండి",
    "ਲੌਗ ਇਨ", "ਨਵਾਂ ਖਾਤਾ ਬਣਾਓ", "नवीन खाते तयार करा", "નવું ખાતું બનાવો"
  )

  val CREATE_PRIMARY_KEYWORDS: List<String> = listOf(
    "next", "continue", "sign up", "submit", "create account", "create new account", "register",
    "ok", "okay", "confirm", "yes", "i agree", "agree", "accept all", "accept", "allow all", "allow",
    "got it", "get started", "save", "proceed", "try again", "retry", "done", "create",
    "use mobile number", "use phone number", "sign up with mobile number",
    // BN, HI, AR, UR, FA, NE
    "নিবন্ধন", "পরবর্তী", "এগিয়ে যান", "এগিয়ে যান", "চালিয়ে যান", "ঠিক আছে", "সম্মত", "হ্যাঁ", "সাইন আপ", "মোবাইল নম্বর ব্যবহার করুন",
    "आगे", "जारी रखें", "साइन अप", "रजिस्टर करें", "ठीक है", "सहमत", "हाँ", "मोबाइल नंबर का उपयोग करें",
    "إنشاء", "تسجيل", "التالي", "متابعة", "موافق", "حسناً", "نعم", "أوافق", "استخدام رقم الهاتف",
    "اگلا", "جاری رکھیں", "سائن اپ", "ٹھیک ہے", "ادامه", "بعدی", "ثبت نام", "अर्को", "जारी राख्नुहोस्", "साइन अप",
    // ES, FR, DE, PT, IT
    "siguiente", "continuar", "registrarte", "registrarse", "aceptar", "sí", "usar número de celular",
    "suivant", "continuer", "s'inscrire", "inscription", "j'accepte", "oui", "utiliser un numéro de mobile",
    "weiter", "registrieren", "fortfahren", "zustimmen", "ja", "handynummer verwenden",
    "avançar", "continuar", "cadastre-se", "cadastrar", "concordo", "sim", "usar número de celular",
    "avanti", "continua", "iscriviti", "accetto", "sì", "usa numero di cellulare",
    // ID, MS, TL, TR, PL, NL
    "berikutnya", "lanjut", "lanjutkan", "daftar", "setuju", "ya", "gunakan nomor ponsel",
    "seterusnya", "teruskan", "daftar", "susunod", "magpatuloy", "mag-sign up", "gamitin ang mobile number",
    "ileri", "devam", "kaydol", "kabul ediyorum", "evet", "cep telefonu numarası kullan",
    "dalej", "kontynuuj", "zarejestruj się", "zgadzam się", "tak", "użyj numeru telefonu",
    "volgende", "doorgaan", "registreren", "akkoord", "ja", "mobiel nummer gebruiken",
    // RU, UK, VI, TH, ZH, JA, KO
    "далее", "продолжить", "регистрация", "зарегистрироваться", "согласен", "да", "использовать номер телефона",
    "далі", "продовжити", "зареєструватися", "так",
    "tiếp", "tiếp tục", "đăng ký", "đồng ý", "có", "dùng số di động",
    "ถัดไป", "ดำเนินการต่อ", "สมัคร", "ยอมรับ", "ใช่", "ใช้หมายเลขโทรศัพท์มือถือ",
    "下一步", "继续", "注册", "同意", "确定", "使用手机号",
    "次へ", "続行", "登録", "アカウント登録", "同意する", "はい", "携帯電話番号を使用",
    "다음", "계속", "가입하기", "동의", "예", "휴대폰 번호 사용",
    // TA, TE, PA, MR, GU
    "அடுத்தது", "தொடரவும்", "பதிவு செய்க", "తదుపరి", "కొనసాగించు", "నమోదు",
    "ਅੱਗੇ", "ਜਾਰੀ ਰੱਖੋ", "पुढे", "पुष्टी करा", "આગળ", "ચાલુ રાખો"
  )

  val FIND_PRIMARY_KEYWORDS: List<String> = listOf(
    "search", "find my account", "find account", "find your account", "did_submit",
    "continue", "next", "ok", "okay", "confirm", "yes", "try again", "retry", "submit",
    "allow all", "accept all", "got it",
    // BN, HI, AR, UR, FA, NE
    "খুঁজুন", "অনুসন্ধান", "অ্যাকাউন্ট খুঁজুন", "ঠিক আছে", "চালিয়ে যান", "আবার চেষ্টা করুন",
    "खोजें", "ढूंढें", "जारी रखें", "ठीक है", "पुनः प्रयास करें",
    "بحث", "بحث عن حسابك", "متابعة", "التالي", "موافق", "إعادة المحاولة",
    "تلاش کریں", "جاری رکھیں", "جستجو", "ادامه", "खोज्नुहोस्", "अर्को",
    // ES, FR, DE, PT, IT
    "buscar", "encontrar cuenta", "continuar", "siguiente", "aceptar",
    "rechercher", "trouver votre compte", "continuer", "suivant",
    "suchen", "konto finden", "weiter", "fortfahren",
    "pesquisar", "encontrar conta", "continuar", "avançar",
    "cerca", "trova il tuo account", "continua", "avanti",
    // ID, MS, TL, TR, PL, NL
    "cari", "temukan akun", "lanjut", "lanjutkan", "berikutnya",
    "cari", "teruskan", "seterusnya", "hanapin", "maghanap", "magpatuloy",
    "ara", "hesabını bul", "devam", "ileri",
    "szukaj", "wyszukaj", "znajdź konto", "dalej", "kontynuuj",
    "zoeken", "account zoeken", "doorgaan", "volgende",
    // RU, UK, VI, TH, ZH, JA, KO
    "поиск", "найти", "найти аккаунт", "продолжить", "далее",
    "пошук", "знайти", "знайти обліковий запис", "продовжити",
    "tìm kiếm", "tìm tài khoản", "tiếp tục", "tiếp",
    "ค้นหา", "ค้นหาบัญชี", "ดำเนินการต่อ", "ถัดไป",
    "搜索", "查找帐户", "继续", "下一步",
    "検索", "アカウントを検索", "続行", "次へ",
    "검색", "계정 찾기", "계속", "다음",
    // TA, TE, PA, MR, GU
    "தேடு", "తదుపరి", "వెతుకు", "ਖੋਜੋ", "शोधा", "શોધો"
  )

  val SWITCH_MOBILE_CTA_KEYWORDS: List<String> = listOf(
    "sign up with mobile number", "use mobile number", "use phone number", "sign up with phone",
    "মোবাইল নম্বর ব্যবহার করুন", "মোবাইল দিয়ে সাইন আপ", "मोबाइल नंबर का उपयोग करें", "फ़ोन नंबर से साइन अप",
    "التسجيل برقم الهاتف", "استخدام رقم الهاتف", "موبائل نمبر استعمال کریں", "ثبت‌نام با شماره موبایل",
    "মোবাইল", "regístrate con tu número de celular", "usar número de teléfono",
    "s'inscrire avec un numéro de mobile", "mit handynummer registrieren",
    "cadastre-se com número de celular", "iscriviti con il numero di cellulare",
    "daftar dengan nomor ponsel", "daftar dengan nombor telefon", "mag-sign up gamit ang mobile",
    "cep telefonu numarasıyla kaydol", "зарегистрироваться с номером телефона",
    "зареєструватися за номером телефону", "zarejestruj się, używając numeru telefonu",
    "registreren met mobiel nummer", "đăng ký bằng số di động", "สมัครด้วยหมายเลขโทรศัพท์มือถือ",
    "使用手机号注册", "携帯電話番号で登録", "휴대폰 번호로 가입",
    "मोबाइल नम्बर प्रयोग गर्नुहोस्", "मोबाइल नम्बरबाट साइन अप",
    "மொபைல் எண்ணைப் பயன்படுத்தவும்", "మొబైల్ నంబర్‌ను ఉపయోగించండి",
    "ਮੋਬਾਈਲ ਨੰਬਰ ਵਰਤੋ", "मोबाईल नंबर वापरा", "મોબાઇલ નંબરનો ઉપયોગ કરો"
  )

  val FIND_ACCOUNT_ENTRY_KEYWORDS: List<String> = listOf(
    "forgotten password", "forgot password", "find your account", "find my account", "forgot account",
    "পাসওয়ার্ড ভুলে গেছেন", "ভুলে যাওয়া পাসওয়ার্ড", "অ্যাকাউন্ট খুঁজুন", "আপনার অ্যাকাউন্ট খুঁজুন",
    "पासवर्ड भूल गए", "खाता ढूंढें", "अपना खाता ढूंढें", "هل نسيت كلمة السر", "البحث عن حسابك",
    "پاس ورڈ بھول گئے", "فراموشی رمز عبور", "आफ्नो खाता खोज्नुहोस्",
    "¿olvidaste tu contraseña?", "buscar tu cuenta", "mot de passe oublié", "trouver votre compte",
    "passwort vergessen", "konto finden", "esqueceu a senha", "encontrar sua conta",
    "password dimenticata", "trova il tuo account", "lupa kata sandi", "cari akun anda",
    "lupa kata laluan", "nakalimutan ang password", "şifreni mi unuttun", "hesabını bul",
    "не помните пароль", "найти аккаунт", "забули пароль", "nie pamiętasz hasła",
    "wachtwoord vergeten", "quên mật khẩu", "tìm tài khoản", "ลืมรหัสผ่าน", "ค้นหาบัญชี",
    "忘记密码", "查找你的帐户", "パスワードをお忘れですか", "アカウントを検索", "비밀번호를 잊으셨나요", "계정 찾기",
    "கடவுச்சொல்லை மறந்துவிட்டீர்களா", "పాస్‌వర్డ్ మర్చిపోయారా", "ਪਾਸਵਰਡ ਭੁੱਲ ਗਏ", "પાસવર્ડ ભૂલી ગયા છો",
    "पासवर्ड विसरलात का", "तुमचे खाते शोधा"
  )

  val TRY_ANOTHER_WAY_KEYWORDS: List<String> = listOf(
    "try another way", "try another method", "try another option", "other options", "log in another way",
    "অন্য উপায়ে চেষ্টা করুন", "আরেকটি উপায় ব্যবহার করুন", "অন্য উপায়", "অন্য উপায়ে",
    "दूसरा तरीका आज़माएं", "अन्य विकल्प", "दूसरे तरीके से",
    "جرب طريقة أخرى", "طريقة أخرى", "خيارات أخرى",
    "دوسرا طریقہ آزمائیں", "دیگر طریقے", "روش دیگر را امتحان کنید", "अर्को तरिका प्रयास गर्नुहोस्",
    "probar otra forma", "probar de otra manera", "otras opciones",
    "essayer une autre méthode", "essayer autrement", "autres options",
    "andere option ausprobieren", "anderen weg probieren", "weitere optionen",
    "tentar de outra forma", "outras opções",
    "prova un altro metodo", "altre opzioni",
    "coba cara lain", "pilihan lain", "opsi lain",
    "cuba cara lain", "subukan ang ibang paraan",
    "başka bir yol dene", "diğer seçenekler",
    "попробовать другой способ", "другие способы",
    "спробувати інший спосіб", "інші варіанти",
    "spróbuj w inny sposób", "inne opcje",
    "probeer het op een andere manier", "andere opties",
    "thử cách khác", "tùy chọn khác",
    "ลองวิธีอื่น", "ตัวเลือกอื่น",
    "尝试其他方法", "其他选项", "试用其他方式",
    "別の方法を試す", "他の方法",
    "다른 방법 시도", "다른 방법으로",
    "வேறு வழியை முயற்சிக்கவும்", "మరొక మార్గాన్ని ప్రయత్నించండి", "ਦੂਜਾ ਤਰੀਕਾ ਅਜ਼ਮਾਓ", "બીજી રીત અજમાવો",
    "दुसरा मार्ग वापरून पहा", "इतर पर्याय"
  )

  val CHOOSE_ACCOUNT_KEYWORDS: List<String> = listOf(
    "choose your account", "choose account", "which account is yours", "is this your account", "select your account",
    "আপনার অ্যাকাউন্ট বেছে নিন", "আপনার অ্যাকাউন্ট নির্বাচন করুন", "এটা কি আপনার অ্যাকাউন্ট",
    "अपना खाता चुनें", "क्या यह आपका खाता है",
    "اختر حسابك", "هل هذا حسابك",
    "اپنا اکاؤنٹ منتخب کریں", "حساب خود را انتخاب کنید", "आफ्नो खाता छान्नुहोस्",
    "elige tu cuenta", "¿es esta tu cuenta?", "choisissez votre compte", "est-ce votre compte",
    "wähle dein konto", "ist das dein konto", "escolha sua conta", "esta é sua conta",
    "scegli il tuo account", "è questo il tuo account", "pilih akun anda", "apakah ini akun anda",
    "pilih akaun anda", "piliin ang iyong account", "hesabını seç", "bu senin hesabın mı",
    "выберите свой аккаунт", "это ваш аккаунт", "оберіть свій обліковий запис",
    "wybierz swoje konto", "czy to twoje konto", "kies je account", "is dit jouw account",
    "chọn tài khoản của bạn", "đây có phải tài khoản của bạn", "เลือกบัญชีของคุณ", "นี่คือบัญชีของคุณ",
    "选择你的帐户", "这是你的账户吗", "アカウントを選択", "あなたのアカウントですか", "계정을 선택하세요", "내 계정이 맞나요",
    "உங்கள் கணக்கைத் தேர்ந்தெடுக்கவும்", "మీ ఖాతాను ఎంచుకోండి", "ਆਪਣਾ ਖਾਤਾ ਚੁਣੋ", "તમારું ખાતું પસંદ કરો",
    "तुमचे खाते निवडा", "हे तुमचे खाते आहे का"
  )

  val GENDER_SCREEN_KEYWORDS: List<String> = listOf(
    "what's your gender", "choose a gender", "your gender", "gender",
    "লিঙ্গ নির্বাচন", "আপনার লিঙ্গ", "লিঙ্গ", "आपका लिंग", "लिंग चुनें", "माहिती लिंग",
    "ما جنسك", "الجنس", "آپ کی جنس", "جنسیت", "तपाईंको लिङ्ग",
    "cuál es tu género", "sexo", "género", "quel est votre genre", "genre", "sexe",
    "was ist dein geschlecht", "geschlecht", "qual é o seu gênero", "gênero", "genere", "sesso",
    "apa jenis kelamin anda", "jenis kelamin", "jantina", "ano ang iyong kasarian", "kasarian",
    "cinsiyetin nedir", "cinsiyet", "укажите ваш пол", "ваш пол", "пол", "ваша стать",
    "płeć", "wybierz płeć", "wat is je geslacht", "geslacht", "giới tính", "เพศของคุณ", "เพศ",
    "你的性别", "性别", "性別", "성별", "பாலினம்", "లింగం", "ਲਿੰਗ", "લિંગ"
  )

  val FEMALE_LABELS: List<String> = listOf(
    "female", "woman", "মহিলা", "নারী", "स्त्री", "महिला", "أنثى", "خاتون", "عورت", "زن", "महिला",
    "mujer", "femenino", "femme", "féminin", "weiblich", "frau", "feminino", "mulher", "donna", "femmina",
    "perempuan", "wanita", "babae", "kadın", "женский", "женщина", "жіноча", "жінка",
    "kobieta", "żeńska", "vrouw", "nữ", "ผู้หญิง", "หญิง", "女", "女性", "여성",
    "பெண்", "స్త్రీ", "ਮਹਿਲਾ", "स्त्री", "સ્ત્રી"
  )

  val MALE_LABELS: List<String> = listOf(
    "male", "man", "পুরুষ", "पुरुष", "ذكر", "مرد", "पुरुष",
    "hombre", "masculino", "homme", "masculin", "männlich", "mann", "masculino", "homem", "uomo", "maschio",
    "laki-laki", "pria", "lelaki", "lalaki", "erkek", "мужской", "мужчина", "чоловіча", "чоловік",
    "mężczyzna", "męska", "man", "nam", "ผู้ชาย", "ชาย", "男", "男性", "남성",
    "ஆண்", "పురుషుడు", "ਪੁਰਸ਼", "पुरुष", "પુરુષ"
  )

  val GENDER_SKIP_CUSTOM: List<String> = listOf(
    "custom", "more options", "select", "prefer not", "কাস্টম", "অন্যান্য", "अन्य", "कस्टम",
    "مخصص", "خيارات أخرى", "تخصيص", "personalizado", "personnalisé", "benutzerdefiniert",
    "khusus", "lainnya", "özel", "другое", "інше", "niestandardowe", "aangepast",
    "tùy chỉnh", "กำหนดเอง", "自定义", "その他", "직접 지정"
  )

  val FIRST_NAME_KEYWORDS: List<String> = listOf(
    "first name", "firstname", "given-name", "given name", "fname", "f_name",
    "প্রথম নাম", "নামের প্রথম অংশ", "पहला नाम", "الاسم الأول", "پہلا نام", "نام", "पहिलो नाम",
    "nombre", "prénom", "vorname", "nome", "nama depan", "nama pertama", "unang pangalan",
    "adın", "adınız", "имя", "ім'я", "imię", "voornaam", "tên", "ชื่อ", "名", "이름",
    "முதல் பெயர்", "మొదటి పేరు", "ਪਹਿਲਾ ਨਾਮ", "पहिले नाव", "પ્રથમ નામ"
  )

  val LAST_NAME_KEYWORDS: List<String> = listOf(
    "last name", "lastname", "family-name", "family name", "surname", "lname", "l_name",
    "পদবি", "শেষ নাম", "উপাখ্যা", "उपनाम", "अंतिम नाम", "اسم العائلة", "اسم الشهرة", "آخری نام", "نام خانوادگی", "थर",
    "apellido", "apellidos", "nom de famille", "nachname", "sobrenome", "cognome",
    "nama belakang", "nama akhir", "apelyido", "soyadı", "soyad", "фамилия", "прізвище",
    "nazwisko", "achternaam", "họ", "นามสกุล", "姓", "성",
    "கடைசி பெயர்", "ఇంటి పేరు", "ਆਖਰੀ ਨਾਮ", "आडनाव", "અટક"
  )

  val PASSWORD_KEYWORDS: List<String> = listOf(
    "password", "new password", "পাসওয়ার্ড", "পাসওয়ার্ড", "নতুন পাসওয়ার্ড", "पासवर्ड", "नया पासवर्ड",
    "كلمة المرور", "كلمة السر", "پاس ورڈ", "نیا پاس ورڈ", "رمز عبور", "पासवर्ड",
    "contraseña", "nueva contraseña", "mot de passe", "nouveau mot de passe", "passwort", "neues passwort",
    "senha", "nova senha", "password", "nuova password", "kata sandi", "kata laluan",
    "şifre", "yeni şifre", "пароль", "новый пароль", "hasło", "wachtwoord", "mật khẩu", "รหัสผ่าน",
    "密码", "新密码", "パスワード", "비밀번호", "கடவுச்சொல்", "పాస్‌వర్డ్", "ਪਾਸਵਰਡ", "पासवर्ड", "પાસવર્ડ"
  )

  val PHONE_KEYWORDS: List<String> = listOf(
    "phone", "mobile", "whatsapp", "মোবাইল", "ফোন", "ফোন নম্বর", "मोबाइल", "फ़ोन",
    "رقم الهاتف", "المحمول", "الجوال", "موبائل", "فون", "شماره موبایل", "फोन", "मोबाइल",
    "teléfono", "celular", "móvil", "téléphone", "numéro de mobile", "telefon", "handynummer",
    "telefone", "celular", "numero di cellulare", "telepon", "ponsel", "nombor telefon", "telepono",
    "telefon", "cep telefonu", "телефон", "номер телефона", "numer telefonu", "telefoonnummer",
    "số điện thoại", "di động", "หมายเลขโทรศัพท์", "มือถือ", "手机号", "电话", "電話番号", "携帯", "휴대폰", "전화번호",
    "தொலைபேசி", "ఫోన్", "ਮੋਬਾਈਲ", "मोबाईल", "મોબાઇલ"
  )

  val EMAIL_KEYWORDS: List<String> = listOf(
    "email", "e-mail", "ইমেইল", "ই-মেইল", "ईमेल", "البريد الإلكتروني", "بريد إلكتروني", "ای میل", "ایمیل",
    "correo", "courriel", "e-mail-adresse", "e-mail", "surat elektronik", "emel", "e-posta",
    "эл. почта", "почта", "електронна пошта", "adres e-mail", "thư điện tử", "อีเมล",
    "邮箱", "电子邮件", "メール", "이메일"
  )

  val DROPDOWN_MONTH_HINTS: List<String> = listOf(
    "month", "birth month", "mm", "select month", "মাস", "महीना", "माह", "الشهر", "مہینہ", "ماه", "महिना",
    "mes", "mois", "monat", "mês", "mese", "bulan", "buwan", "ay", "месяц", "місяць", "miesiąc", "maand",
    "tháng", "เดือน", "月", "월", "மாதம்", "నెల", "ਮਹੀਨਾ", "महिना", "મહિનો"
  )

  val DROPDOWN_DAY_HINTS: List<String> = listOf(
    "day", "birth day", "dd", "select day", "দিন", "তারিখ", "दिन", "اليوم", "دن", "روز", "गते",
    "día", "jour", "tag", "dia", "giorno", "hari", "araw", "gün", "день", "dzień", "dag",
    "ngày", "วัน", "日", "일", "நாள்", "రోజు", "ਦਿਨ", "दिवस", "દિવસ"
  )

  val DROPDOWN_YEAR_HINTS: List<String> = listOf(
    "year", "birth year", "yyyy", "select year", "বছর", "সাল", "साल", "वर्ष", "السنة", "عام", "سال", "वर्ष",
    "año", "année", "jahr", "ano", "anno", "tahun", "taon", "yıl", "год", "рік", "rok", "jaar",
    "năm", "ปี", "年", "년", "ஆண்டு", "సంవత్సరం", "ਸਾਲ", "वर्ष", "વર્ષ"
  )

  val LOCALIZED_MONTH_SAMPLES: List<String> = listOf(
    // English + short
    "january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december",
    "jan", "feb", "mar", "apr", "jun", "jul", "aug", "sep", "oct", "nov", "dec",
    // BN
    "জানুয়ারি", "জানুয়ারি", "ফেব্রুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
    // HI / AR / UR / FA / NE
    "जनवरी", "फरवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर",
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    "جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون", "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر",
    // ES / FR / DE / PT / IT
    "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
    "janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre",
    "januar", "februar", "märz", "juni", "juli", "oktober", "dezember",
    "janeiro", "fevereiro", "março", "maio", "junho", "julho", "setembro", "outubro", "novembro", "dezembro",
    "gennaio", "febbraio", "aprile", "maggio", "giugno", "luglio", "settembre", "ottobre", "dicembre",
    // ID / MS / TR / RU / UK / PL / NL
    "januari", "februari", "maret", "mei", "juni", "juli", "agustus", "oktober", "desember",
    "ocak", "şubat", "mart", "nisan", "mayıs", "haziran", "temmuz", "ağustos", "eylül", "ekim", "kasım", "aralık",
    "январь", "февраль", "март", "апрель", "май", "июнь", "июль", "август", "сентябрь", "октябрь", "ноябрь", "декабрь",
    "січень", "лютий", "березень", "квітень", "травень", "червень", "липень", "серпень", "вересень", "жовтень", "листопад", "грудень",
    "styczeń", "luty", "marzec", "kwiecień", "maj", "czerwiec", "lipiec", "sierpień", "wrzesień", "październik", "listopad", "grudzień",
    // VI / TH / ZH / JA / KO
    "tháng 1", "tháng 2", "tháng 3", "tháng 4", "tháng 5", "tháng 6", "tháng 7", "tháng 8", "tháng 9", "tháng 10", "tháng 11", "tháng 12",
    "มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน", "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม",
    "1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月",
    "一月", "二月", "三月", "四月", "五月", "六月", "1월", "2월", "3월", "4월", "5월", "6월", "7월", "8월", "9월", "10월", "11월", "12월",
    // CS / RO / HU / DA / SV / NB / FI / EL / BG
    "leden", "únor", "březen", "duben", "květen", "červen", "červenec", "srpen", "září", "říjen", "listopad", "prosinec",
    "ianuarie", "februarie", "martie", "aprilie", "mai", "iunie", "iulie", "august", "septembrie", "octombrie", "noiembrie", "decembrie",
    "január", "február", "március", "április", "május", "június", "július", "augusztus", "szeptember", "október", "november", "december",
    "tammikuu", "helmikuu", "maaliskuu", "huhtikuu", "toukokuu", "kesäkuu", "heinäkuu", "elokuu", "syyskuu", "lokakuu", "marraskuu", "joulukuu",
    "ιανουάριος", "φεβρουάριος", "μάρτιος", "απρίλιος", "μάιος", "ιούνιος", "ιούλιος", "αύγουστος", "σεπτέμβριος", "οκτώβριος", "νοέμβριος", "δεκέμβριος",
    "януари", "февруари", "март", "април", "май", "юни", "юли", "август", "септември", "октомври", "ноември", "декември",
    // TA / TE / MR / GU / PA
    "ஜனவரி", "பிப்ரவரி", "மார்ச்", "ஏப்ரல்", "மே", "ஜூன்", "ஜூலை", "ஆகஸ்ட்", "செப்டம்பர்", "அக்டோபர்", "நவம்பர்", "டிசம்பர்",
    "జనవరి", "ఫిబ్రవరి", "మార్చి", "ఏప్రిల్", "మే", "జూన్", "జూలై", "ఆగస్టు", "సెప్టెంబర్", "అక్టోబర్", "నవంబర్", "డిసెంబర్",
    "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून", "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर",
    "જાન્યુઆરી", "ફેબ્રુઆરી", "માર્ચ", "એપ્રિલ", "મે", "જૂન", "જુલાઈ", "ઓગસ્ટ", "સપ્ટેમ્બર", "ઓક્ટોબર", "નવેમ્બર", "ડિસેમ્બર",
    "ਜਨਵਰੀ", "ਫ਼ਰਵਰੀ", "ਮਾਰਚ", "ਅਪ੍ਰੈਲ", "ਮਈ", "ਜੂਨ", "ਜੁਲਾਈ", "ਅਗਸਤ", "ਸਤੰਬਰ", "ਅਕਤੂਬਰ", "ਨਵੰਬਰ", "ਦਸੰਬਰ"
  )

  val NAME_POLICY_ERROR_INDICATORS: List<String> = listOf(
    "we require everyone to use the name", "name policies", "enter your real name",
    "আসল নাম ব্যবহার", "নামের নীতিমালা", "असली नाम", "الاسم الحقيقي",
    "nombre real", "vrai nom", "echten namen", "nome real", "nama asli",
    "gerçek adınız", "настоящее имя", "tên thật", "ชื่อจริง", "真实姓名", "実名", "실명"
  )

  val SMS_DELIVERY_KEYWORDS: List<String> = listOf(
    "send code via sms", "via sms", "text message", "send sms", "get a text", "sms",
    "এসএমএসের মাধ্যমে কোড পাঠান", "এসএমএসের মাধ্যমে", "এসএমএস", "টেক্সট মেসেজ", "মেসেজের মাধ্যমে",
    "एसएमएस द्वारा कोड भेजें", "एसएमएस के ज़रिए", "एसएमएस", "टेक्स्ट संदेश",
    "إرسال الرمز عبر رسالة نصية", "عبر رسالة نصية", "عبر sms", "رسالة نصية",
    "ایس ایم ایس کے ذریعے کوڈ بھیجیں", "ایس ایم ایس", "ارسال کد از طریق پیامک", "پیامک",
    "एसएमएस मार्फत कोड पठाउनुहोस्", "एसएमएस",
    "enviar código por sms", "por sms", "mensaje de texto",
    "envoyer le code par sms", "par sms", "texto",
    "code per sms senden", "per sms", "sms-nachricht",
    "enviar código por sms", "por sms", "mensagem de texto",
    "invia codice tramite sms", "tramite sms", "messaggio di testo",
    "kirim kode melalui sms", "melalui sms", "pesan teks",
    "hantar kod melalui sms", "melalui sms", "mesej teks",
    "ipadala ang code sa pamamagitan ng sms", "sa pamamagitan ng sms",
    "kodu sms ile gönder", "sms ile", "kısa mesaj",
    "отправить код по sms", "отправить код в sms", "по sms", "смс",
    "надіслати код через sms", "через sms",
    "wyślij kod przez sms", "przez sms", "wiadomość tekstowa",
    "code verzenden via sms", "via sms", "sms-bericht",
    "gửi mã qua sms", "qua sms", "tin nhắn văn bản",
    "ส่งรหัสทาง sms", "ทาง sms", "ข้อความ",
    "通过短信发送验证码", "通过短信", "短信", "簡訊",
    "smsでコードを送信", "smsで", "ショートメッセージ",
    "sms로 코드 보내기", "문자 메시지",
    "எஸ்எம்எஸ்", "sms ద్వారా", "ਐਸਐਮਐਸ", "એસએમએસ",
    "sms द्वारे कोड पाठवा", "एसएमएसद्वारे", "मजकूर संदेश"
  )

  val WHATSAPP_DELIVERY_KEYWORDS: List<String> = listOf(
    "whatsapp", "হোয়াটসঅ্যাপ", "হোয়াটসঅ্যাপ", "व्हाट्सएप", "واتساب", "واٹس ایپ", "واتساپ",
    "ватсап", "ওয়াটসঅ্যাপ", "וואטסאפ", "واټساپ", "হ୍ୱାଟ୍ସଆପ୍", "ವಾಟ್ಸಾಪ್", "വാട്ട്‌സ്ആപ്പ്"
  )

  val REG_PAGE_CUES: List<String> = listOf(
    "join facebook", "what's your name", "create a password", "create new account",
    "ফেসবুকে যোগ দিন", "আপনার নাম কি", "একটি পাসওয়ার্ড তৈরি করুন",
    "फेसबुक से जुड़ें", "आपका नाम क्या है", "पासवर्ड बनाएं",
    "انضم إلى فيسبوك", "ما اسمك", "إنشاء كلمة مرور",
    "únete a facebook", "cómo te llamas", "rejoindre facebook", "quel est votre nom",
    "facebook beitreten", "wie heißt du", "entrar no facebook", "qual é o seu nome",
    "bergabung dengan facebook", "siapa nama anda", "присоединиться к facebook"
  )

  val BIRTHDAY_CONFIRM_CUES: List<String> = listOf(
    "setting your birthday", "confirm your birthday", "you're setting", "are you sure",
    "জন্ম তারিখ নিশ্চিত", "আপনি কি নিশ্চিত", "जन्मदिन की पुष्टि", "क्या आप सुनिश्चित",
    "تأكيد تاريخ ميلادك", "هل أنت متأكد",
    "confirma tu fecha de nacimiento", "¿estás seguro?", "confirmer votre date de naissance",
    "êtes-vous sûr", "geburtsdatum bestätigen", "confirmar sua data de nascimento"
  )

  val GENDER_ERROR_CUES: List<String> = listOf(
    "please choose a gender", "choose a gender option",
    "একটি লিঙ্গ নির্বাচন করুন", "অনুগ্রহ করে লিঙ্গ নির্বাচন করুন",
    "कृपया एक लिंग चुनें", "الرجاء اختيار الجنس", "elige una opción de género",
    "veuillez sélectionner un genre", "wähle ein geschlecht aus", "escolha uma opção de gênero"
  )

  fun hasRegionalBundle(language: AppLanguage?): Boolean {
    if (language == null) return false
    return REGIONAL_BUNDLES.containsKey(language.shortCode.uppercase())
  }

  /**
   * Returns a compact keyword pack for a given slot language:
   * - If [language] is null: merges core 30 + all regional bundles (91 total variants).
   * - If [language] maps to a regional bundle: merges core 30 + ONLY that slot's active regional bundle.
   * - If [language] is in the core 30: returns core 30 directly (zero extra regional bloat).
   */
  fun resolvePack(language: AppLanguage? = null): ResolvedKeywordPack {
    val activeBundle = language?.shortCode?.uppercase()?.let { REGIONAL_BUNDLES[it] }
    val activeBundles = if (activeBundle != null) listOf(activeBundle) else emptyList()

    fun pick(base: List<String>, selector: (LangBundle) -> List<String>): List<String> {
      return when {
        language == null -> mergeUnique(base, selector)
        activeBundles.isNotEmpty() -> mergeWithActive(base, activeBundles, selector)
        else -> base
      }
    }

    return ResolvedKeywordPack(
      ageStep = pick(AGE_STEP_INDICATORS) { it.ageStep },
      alreadyExists = pick(ALREADY_EXISTS_INDICATORS) { it.alreadyExists },
      accountFound = pick(ACCOUNT_FOUND_INDICATORS) { it.accountFound },
      noAccount = pick(NO_ACCOUNT_INDICATORS) { it.noAccount },
      passwordOnIdentify = pick(PASSWORD_HINT_ON_IDENTIFY) { it.passwordOnIdentify },
      otpWait = pick(OTP_WAIT_INDICATORS) { it.otpWait },
      dialogCues = pick(DIALOG_CUES) { it.dialogCues },
      appUpsell = pick(APP_UPSELL_PATTERNS) { it.appUpsell },
      retryErrors = pick(RETRY_ERROR_PATTERNS) { it.retryErrors },
      dismiss = pick(DISMISS_KEYWORDS) { it.dismiss },
      retry = pick(RETRY_KEYWORDS) { it.retry },
      confirm = pick(CONFIRM_KEYWORDS) { it.confirm },
      negative = pick(NEGATIVE_KEYWORDS) { it.negative },
      excludedActions = pick(EXCLUDED_ACTION_KEYWORDS) { it.excludedActions },
      createExcludeExtra = pick(CREATE_EXCLUDE_EXTRA) { it.createExcludeExtra },
      findExcludeExtra = pick(FIND_EXCLUDE_EXTRA) { it.findExcludeExtra },
      createPrimary = pick(CREATE_PRIMARY_KEYWORDS) { it.createPrimary },
      findPrimary = pick(FIND_PRIMARY_KEYWORDS) { it.findPrimary },
      switchMobile = pick(SWITCH_MOBILE_CTA_KEYWORDS) { it.switchMobile },
      findEntry = pick(FIND_ACCOUNT_ENTRY_KEYWORDS) { it.findEntry },
      tryAnotherWay = pick(TRY_ANOTHER_WAY_KEYWORDS) { it.tryAnotherWay },
      chooseAccount = pick(CHOOSE_ACCOUNT_KEYWORDS) { it.chooseAccount },
      genderScreen = pick(GENDER_SCREEN_KEYWORDS) { it.genderScreen },
      female = pick(FEMALE_LABELS) { it.female },
      male = pick(MALE_LABELS) { it.male },
      genderSkipCustom = pick(GENDER_SKIP_CUSTOM) { it.genderSkipCustom },
      firstName = pick(FIRST_NAME_KEYWORDS) { it.firstName },
      lastName = pick(LAST_NAME_KEYWORDS) { it.lastName },
      password = pick(PASSWORD_KEYWORDS) { it.password },
      phone = pick(PHONE_KEYWORDS) { it.phone },
      email = pick(EMAIL_KEYWORDS) { it.email },
      monthHint = pick(DROPDOWN_MONTH_HINTS) { it.monthHint },
      dayHint = pick(DROPDOWN_DAY_HINTS) { it.dayHint },
      yearHint = pick(DROPDOWN_YEAR_HINTS) { it.yearHint },
      monthSamples = pick(LOCALIZED_MONTH_SAMPLES) { it.monthSamples },
      namePolicyErrors = pick(NAME_POLICY_ERROR_INDICATORS) { it.namePolicyErrors },
      smsDelivery = pick(SMS_DELIVERY_KEYWORDS) { it.smsDelivery },
      whatsappDelivery = pick(WHATSAPP_DELIVERY_KEYWORDS) { it.whatsappDelivery },
      regPageCues = pick(REG_PAGE_CUES) { it.regPageCues },
      birthdayConfirmCues = pick(BIRTHDAY_CONFIRM_CUES) { it.birthdayConfirmCues },
      genderErrorCues = pick(GENDER_ERROR_CUES) { it.genderErrorCues }
    )
  }
}
