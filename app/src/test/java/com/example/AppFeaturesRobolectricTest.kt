package com.example

import android.content.Context
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppFeaturesRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Before
  fun initFirebaseForTest() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(
        context,
        FirebaseOptions.Builder()
          .setApplicationId("1:1234567890:android:test")
          .setApiKey("test-api-key")
          .setProjectId("demo-test-project")
          .build()
      )
    }
  }

  @Test
  fun `normalizeHttpUrl handles valid and unsafe URLs`() {
    assertEquals("https://m.facebook.com/reg/", normalizeHttpUrl("https://m.facebook.com/reg/"))
    assertEquals("https://example.com", normalizeHttpUrl("example.com"))
    assertEquals("http://localhost:8080/test", normalizeHttpUrl("http://localhost:8080/test"))
    assertNull(normalizeHttpUrl(""))
    assertNull(normalizeHttpUrl("   "))
    assertNull(normalizeHttpUrl("javascript:alert(1)"))
    assertNull(normalizeHttpUrl("data:text/html,hi"))
    assertNull(normalizeHttpUrl("file:///etc/passwd"))
    assertNull(normalizeHttpUrl("ftp://example.com/file"))
    assertNull(normalizeHttpUrl("not a url"))
    assertNull(normalizeHttpUrl("singleword"))
  }

  @Test
  fun `tryParseProxyString parses all supported formats and rejects invalid ones`() {
    val http = tryParseProxyString("http://1.2.3.4:8080", ProxyProtocol.HTTP)
    assertNotNull(http)
    assertEquals(ProxyProtocol.HTTP, http!!.protocol)
    assertEquals("1.2.3.4", http.host)
    assertEquals(8080, http.port)

    val socks = tryParseProxyString("socks5://5.6.7.8:1080", ProxyProtocol.HTTP)
    assertNotNull(socks)
    assertEquals(ProxyProtocol.SOCKS5, socks!!.protocol)
    assertEquals("5.6.7.8", socks.host)
    assertEquals(1080, socks.port)

    val withCreds = tryParseProxyString("10.0.0.1:3128:user1:pass:word", ProxyProtocol.HTTP)
    assertNotNull(withCreds)
    assertEquals("10.0.0.1", withCreds!!.host)
    assertEquals(3128, withCreds.port)
    assertEquals("user1", withCreds.username)
    assertEquals("pass:word", withCreds.password)

    val atSyntax = tryParseProxyString("https://alice:secret@proxy.example.com:8443/path", ProxyProtocol.HTTP)
    assertNotNull(atSyntax)
    assertEquals(ProxyProtocol.HTTPS, atSyntax!!.protocol)
    assertEquals("proxy.example.com", atSyntax.host)
    assertEquals(8443, atSyntax.port)
    assertEquals("alice", atSyntax.username)
    assertEquals("secret", atSyntax.password)

    assertNull(tryParseProxyString("1.2.3.4:99999", ProxyProtocol.HTTP))
    assertNull(tryParseProxyString("invalid", ProxyProtocol.HTTP))
  }

  @Test
  fun `ProxyManager saves loads and validates settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val saved = ProxySettings(
      enabled = true,
      protocol = ProxyProtocol.SOCKS5,
      host = "192.168.1.10",
      port = 1080,
      username = "u",
      password = "p"
    )
    assertTrue(saved.isValidEndpoint())
    assertEquals("socks5://192.168.1.10:1080", saved.formattedRule())
    assertEquals("SOCKS5 • 192.168.1.10:1080", saved.displaySummary())

    ProxyManager.saveSettings(context, saved)
    val loaded = ProxyManager.loadSavedSettings(context)
    assertEquals(saved, loaded)
  }

  @Test
  fun `NumberListManager parses saves and clears serial numbers`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val parsed = NumberListManager.parseSerialNumbers("01700000001\n01700000002, 01700000003; 01700000004\n  \n")
    assertEquals(
      listOf("01700000001", "01700000002", "01700000003", "01700000004"),
      parsed
    )

    NumberListManager.saveNumbers(context, parsed)
    assertEquals(parsed, NumberListManager.loadNumbers(context))

    NumberListManager.clearNumbers(context)
    assertTrue(NumberListManager.loadNumbers(context).isEmpty())
  }

  @Test
  fun `sanitizeAuthError removes backend provider names`() {
    val cleaned = sanitizeAuthError("FirebaseAuth error from Firebase / Firestore Identity Platform")
    assertFalse(cleaned.contains("firebase", ignoreCase = true))
    assertFalse(cleaned.contains("firestore", ignoreCase = true))
    assertFalse(cleaned.contains("identity platform", ignoreCase = true))
  }

  @Test
  fun `clearAllAppData removes app prefs and cache but protects Firebase files`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    NumberListManager.saveNumbers(context, listOf("01711111111"))
    ProxyManager.saveSettings(context, ProxySettings(enabled = true, host = "1.2.3.4", port = 8080))

    val protectedFile = File(context.filesDir, "com.google.firebase.test.dat").apply { writeText("keep") }
    val appFile = File(context.filesDir, "temp_session.dat").apply { writeText("delete") }

    clearAllAppData(context)

    assertTrue("App numbers should be cleared", NumberListManager.loadNumbers(context).isEmpty())
    assertFalse("App proxy should be cleared", ProxyManager.loadSavedSettings(context).enabled)
    assertTrue("Protected Firebase file must remain", protectedFile.exists())
    assertFalse("App temp file should be deleted", appFile.exists())
    protectedFile.delete()
  }

  @Test
  fun `WorkspaceSettings resolveUserAgentMode falls back safely`() {
    assertEquals(UserAgentMode.DESKTOP, WorkspaceSettings(userAgentMode = "DESKTOP").resolveUserAgentMode())
    assertEquals(UserAgentMode.IPHONE, WorkspaceSettings(userAgentMode = "IPHONE").resolveUserAgentMode())
    assertEquals(UserAgentMode.ANDROID, WorkspaceSettings(userAgentMode = "UNKNOWN_MODE").resolveUserAgentMode())
  }

  @Test
  fun `LanguageManager picks different random language and localizes Facebook URLs`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val initial = LanguageManager.DEFAULT_LANGUAGE
    val next = LanguageManager.pickRandomNext(initial, kotlin.random.Random(42))
    assertTrue("Random language should differ from current", next.shortCode != initial.shortCode)

    LanguageManager.saveLanguage(context, next)
    assertEquals(next.shortCode, LanguageManager.loadSavedLanguage(context).shortCode)

    val localized = LanguageManager.applyLanguageToUrl(
      "https://limited.facebook.com/reg/?cid=103&wtsid=abc",
      LanguageManager.findByCode("BN")
    )
    assertTrue(localized.contains("locale=bn_IN"))
    assertTrue(localized.contains("cid=103"))
    assertTrue(localized.contains("wtsid=abc"))

    val nonFb = "https://example.com/page"
    assertEquals(nonFb, LanguageManager.applyLanguageToUrl(nonFb, LanguageManager.findByCode("FR")))

    // Custom & named manual language resolution + per-window persistence
    assertEquals("BN", LanguageManager.resolveUserInputLanguage("Bengali")?.shortCode)
    assertEquals("AR", LanguageManager.resolveUserInputLanguage("arabic")?.shortCode)
    assertEquals("MS", LanguageManager.resolveUserInputLanguage("Malay")?.shortCode)
    assertEquals("pt_PT", LanguageManager.resolveUserInputLanguage("pt-PT")?.fbLocale)
    assertNull(LanguageManager.resolveUserInputLanguage("   "))

    LanguageManager.saveSlotLanguage(context, 4, LanguageManager.findByCode("FR"))
    val loadedSlots = LanguageManager.loadSlotLanguages(context, LanguageManager.DEFAULT_LANGUAGE)
    assertEquals("FR", loadedSlots[4]?.shortCode)
  }

  @Test
  fun `AutomationManager builds valid smart automation script for slots`() {
    val numbers = listOf("01700000001", "01700000002")
    val script0 = AutomationManager.buildSmartAutomationScript(0, numbers, AutomationMode.FIND_MY_ACCOUNT)
    assertTrue(script0.contains("01700000001"))

    val script1 = AutomationManager.buildSmartAutomationScript(1, numbers, AutomationMode.CREATE_ACCOUNT)
    assertTrue(script1.contains("01700000002"))
    assertTrue(script1.contains("simulateKeystrokeType"))
    assertTrue(script1.contains("insertText"))
    assertTrue(script1.contains("KeyboardEvent"))

    val emptyScript = AutomationManager.buildSmartAutomationScript(0, emptyList(), AutomationMode.FIND_MY_ACCOUNT)
    assertTrue(emptyScript.contains("none") || emptyScript.contains("user_"))
    assertTrue(script1.contains("setNativeValue"))
    assertTrue(script1.contains("_valueTracker"))
    assertTrue(script1.contains("missingRequiredField"))
    assertTrue(script1.contains("findBestActionButton"))
    assertTrue(script1.contains("Waiting for fields"))
    assertTrue(script1.contains("isElementVisible"))
    assertTrue(script0.contains("did_submit"))
    assertTrue(script0.contains("HTMLInputElement.prototype"))
    assertTrue(script1.contains("handleActiveDialogOrPopup"))
    assertTrue(script1.contains("findActiveDialogs"))
    assertTrue(script1.contains("Dialog handled"))
    assertTrue(script1.contains("handleUncheckedRadioGroups"))
    assertTrue(script1.contains("appUpsellPatterns"))
    assertTrue(script1.contains("retryErrorPatterns"))
    assertTrue(script1.contains("use date of birth"))
  }

  @Test
  fun `AutomationManager and NumberListManager handle modes and categorization`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    NumberListManager.saveAutomationMode(context, AutomationMode.CREATE_ACCOUNT)
    assertEquals(AutomationMode.CREATE_ACCOUNT, NumberListManager.loadAutomationMode(context))

    NumberListManager.addAccountFound(context, "01700000001")
    assertEquals(listOf("01700000001"), NumberListManager.loadAccountsFound(context))

    NumberListManager.addNoAccount(context, "01700000002")
    assertEquals(listOf("01700000002"), NumberListManager.loadNoAccounts(context))
  }

  @Test
  fun `Manual Window Language changes individual window and confirms Apply All`() {
    var updatedWindow: Pair<Int, String>? = null
    var appliedAllCode: String? = null

    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        SettingsDialog(
          userAgentMode = UserAgentMode.ANDROID,
          currentUrl = "https://m.facebook.com/reg/",
          proxySettings = ProxySettings(),
          isProxySupported = true,
          serialNumbers = emptyList(),
          onSelectUserAgent = {},
          onLoadCustomUrl = {},
          onApplyProxy = { _, _ -> },
          onDisableProxy = {},
          onSaveNumbers = {},
          onClearNumbers = {},
          activeLanguage = LanguageManager.DEFAULT_LANGUAGE,
          slotLanguages = (1..10).associateWith { LanguageManager.DEFAULT_LANGUAGE },
          onSetWindowLanguage = { windowId, lang ->
            updatedWindow = windowId to lang.shortCode
          },
          onApplyLanguageToAllWindows = { lang ->
            appliedAllCode = lang.shortCode
          },
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Expand manual Window Language panel
    composeTestRule.onNodeWithTag("manual_window_lang_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Window numbers #1..#10 are visible
    composeTestRule.onNodeWithTag("manual_window_select_1").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("manual_window_select_10").performScrollTo().assertIsDisplayed()

    // Select Window #3 and assign Arabic via chip
    composeTestRule.onNodeWithTag("manual_window_select_3").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("manual_lang_apply_window_button").performScrollTo()
    composeTestRule.onNodeWithTag("manual_lang_chip_ar").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("manual_lang_apply_window_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(3 to "AR", updatedWindow)

    // Tap small Apply All button -> opens confirmation dialog -> Cancel keeps appliedAllCode null
    composeTestRule.onNodeWithTag("manual_lang_apply_all_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manual_lang_confirm_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("manual_lang_confirm_cancel_button").performClick()
    composeTestRule.waitForIdle()
    assertNull(appliedAllCode)

    // Tap Apply All again -> Confirm applies to all 10 windows
    composeTestRule.onNodeWithTag("manual_lang_apply_all_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manual_lang_confirm_yes_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("AR", appliedAllCode)
  }

  @Test
  fun `SettingsDialog all buttons and admin visibility work correctly`() {
    var selectedUa: UserAgentMode? = null
    var loadedUrl: String? = null
    var savedNumbers: List<String>? = null
    var clearedNumbers = false
    var openedAdmin = false
    var signedOut = false
    var dismissed = false
    var randomizedLang = false

    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        SettingsDialog(
          userAgentMode = UserAgentMode.ANDROID,
          currentUrl = "https://m.facebook.com/reg/",
          proxySettings = ProxySettings(),
          isProxySupported = true,
          serialNumbers = listOf("01700000001"),
          onSelectUserAgent = { selectedUa = it },
          onLoadCustomUrl = { loadedUrl = it },
          onApplyProxy = { _, _ -> },
          onDisableProxy = {},
          onSaveNumbers = { savedNumbers = it },
          onClearNumbers = { clearedNumbers = true },
          userEmail = "limonff908070@gmail.com",
          numbersFeatureEnabled = true,
          proxyFeatureEnabled = true,
          customUrlFeatureEnabled = true,
          isAdmin = true,
          onOpenAdminControl = { openedAdmin = true },
          onSignOut = { signedOut = true },
          activeLanguage = LanguageManager.DEFAULT_LANGUAGE,
          onRandomizeLanguage = {
            randomizedLang = true
            LanguageManager.findByCode("BN")
          },
          onDismiss = { dismissed = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    // Ensure "User-Agent" text and old 3-button row are removed
    composeTestRule.onNodeWithText("User-Agent", substring = true, ignoreCase = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("user_agent_iphone_button").assertDoesNotExist()

    // Single Windows/Android Mobile toggle switches to Windows (DESKTOP)
    composeTestRule.onNodeWithTag("desktop_mode_button").performClick()
    assertEquals(UserAgentMode.DESKTOP, selectedUa)

    // LANG button randomizes language across all 10 windows
    composeTestRule.onNodeWithTag("language_random_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(randomizedLang)
    composeTestRule.onNodeWithText("All 10 windows switched to বাংলা (BN)").performScrollTo().assertIsDisplayed()

    // Numbers list toggle + save + clear
    composeTestRule.onNodeWithTag("numbers_settings_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("numbers_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("import_numbers_file_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_numbers_button").performScrollTo().performClick()
    assertEquals(listOf("01700000001"), savedNumbers)
    composeTestRule.onNodeWithTag("clear_numbers_button").performScrollTo().performClick()
    assertTrue(clearedNumbers)

    // Proxy panel toggle
    composeTestRule.onNodeWithTag("proxy_settings_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("proxy_host_input").performScrollTo().assertIsDisplayed()

    // Custom URL button
    composeTestRule.onNodeWithTag("load_custom_url_button").performScrollTo().performClick()
    assertEquals("https://m.facebook.com/reg/", loadedUrl)

    // Admin Control button visible for admin
    composeTestRule.onNodeWithTag("open_admin_control_button").performScrollTo().performClick()
    assertTrue(openedAdmin)

    // Sign Out button
    composeTestRule.onNodeWithTag("sign_out_button").performScrollTo().performClick()
    assertTrue(signedOut)

    // Close button
    composeTestRule.onNodeWithTag("settings_close_button").performClick()
    assertTrue(dismissed)
  }

  @Test
  fun `SettingsDialog hides Admin Control button for non-admin users`() {
    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        SettingsDialog(
          userAgentMode = UserAgentMode.ANDROID,
          currentUrl = "https://m.facebook.com/reg/",
          proxySettings = ProxySettings(),
          isProxySupported = true,
          serialNumbers = emptyList(),
          onSelectUserAgent = {},
          onLoadCustomUrl = {},
          onApplyProxy = { _, _ -> },
          onDisableProxy = {},
          onSaveNumbers = {},
          onClearNumbers = {},
          userEmail = "regular@example.com",
          numbersFeatureEnabled = false,
          proxyFeatureEnabled = false,
          customUrlFeatureEnabled = false,
          isAdmin = false,
          onOpenAdminControl = {},
          onSignOut = {},
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("open_admin_control_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("numbers_settings_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("proxy_settings_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("load_custom_url_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("sign_out_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `AuthScreen shows Email and Google login with zero Phone or Firebase text`() {
    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        AuthScreen(onAuthSuccess = {})
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("SX FB").assertIsDisplayed()
    composeTestRule.onNodeWithText("Firebase", substring = true, ignoreCase = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("auth_tab_phone").assertDoesNotExist()
    composeTestRule.onNodeWithTag("auth_send_otp_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("auth_email_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("auth_password_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("auth_email_submit_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("auth_forgot_password_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()

    // Toggle to Create Account mode shows Full Name input
    composeTestRule.onNodeWithTag("auth_toggle_mode_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("auth_name_input").performScrollTo().assertIsDisplayed()

    // Validation error when submitting invalid email
    composeTestRule.onNodeWithTag("auth_name_input").performTextInput("Test User")
    composeTestRule.onNodeWithTag("auth_email_input").performScrollTo().performTextInput("bad-email")
    composeTestRule.onNodeWithTag("auth_password_input").performScrollTo().performTextInput("123456")
    composeTestRule.onNodeWithTag("auth_email_submit_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Please enter a valid email address.").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `SettingsDialog shows Automation Modes and Find Account Result Files Dialog`() {
    var selectedMode: AutomationMode? = null
    var clearedResults = false

    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        SettingsDialog(
          userAgentMode = UserAgentMode.ANDROID,
          currentUrl = "https://m.facebook.com/reg/",
          proxySettings = ProxySettings(),
          isProxySupported = true,
          serialNumbers = listOf("01700000001"),
          onSelectUserAgent = {},
          onLoadCustomUrl = {},
          onApplyProxy = { _, _ -> },
          onDisableProxy = {},
          onSaveNumbers = {},
          onClearNumbers = {},
          automationMode = AutomationMode.FIND_MY_ACCOUNT,
          onSelectAutomationMode = { selectedMode = it },
          accountsFound = listOf("01711111111", "01722222222"),
          noAccounts = listOf("01733333333"),
          onExportAccountsFound = {},
          onExportNoAccounts = {},
          onClearResults = { clearedResults = true },
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Mode button opens Select Mode dialog
    composeTestRule.onNodeWithTag("select_automation_mode_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("select_mode_panel").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("automation_mode_find_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("automation_mode_create_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(AutomationMode.CREATE_ACCOUNT, selectedMode)

    // Result files button in settings
    composeTestRule.onNodeWithTag("find_account_results_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("download_accounts_found_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("download_no_accounts_button").performScrollTo().assertIsDisplayed()

    // Clicking find_account_results_button opens dialog
    composeTestRule.onNodeWithTag("find_account_results_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Dialog is displayed with file names and descriptions
    composeTestRule.onNodeWithTag("find_account_files_dialog").assertIsDisplayed()
    assertTrue(composeTestRule.onAllNodesWithText(FILE_ACCOUNTS_FOUND, substring = true).fetchSemanticsNodes().isNotEmpty())
    assertTrue(composeTestRule.onAllNodesWithText(FILE_NO_ACCOUNTS, substring = true).fetchSemanticsNodes().isNotEmpty())
    composeTestRule.onNodeWithTag("dialog_download_accounts_found_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("dialog_download_no_accounts_button").performScrollTo().assertIsDisplayed()

    // Clear results button
    composeTestRule.onNodeWithTag("dialog_clear_results_button").performClick()
    assertTrue(clearedResults)

    // Close button dismisses dialog
    composeTestRule.onNodeWithTag("dialog_close_files_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("find_account_files_dialog").assertDoesNotExist()
  }

  @Test
  fun `Automation password defaults to empty and persists user-configured password`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    // Clean state
    context.getSharedPreferences("sxfb_numbers_prefs", Context.MODE_PRIVATE).edit().remove("automation_password").apply()
    
    // Default is empty
    assertEquals("", NumberListManager.loadAutomationPassword(context))

    // User sets password
    NumberListManager.saveAutomationPassword(context, "SecretPass123!")
    assertEquals("SecretPass123!", NumberListManager.loadAutomationPassword(context))

    // Automation script with user password
    val scriptWithPass = AutomationManager.buildSmartAutomationScript(
      slotIndex = 0,
      serialNumbers = listOf("01700000001"),
      automationMode = AutomationMode.CREATE_ACCOUNT,
      configuredPassword = "SecretPass123!"
    )
    assertTrue(scriptWithPass.contains("SecretPass123!"))

    // Automation script without password
    val scriptWithoutPass = AutomationManager.buildSmartAutomationScript(
      slotIndex = 0,
      serialNumbers = listOf("01700000001"),
      automationMode = AutomationMode.CREATE_ACCOUNT,
      configuredPassword = ""
    )
    assertFalse(scriptWithoutPass.contains("Limon@2007!"))
    assertTrue(scriptWithoutPass.contains("sharedPassword = ''"))
  }

  @Test
  fun `CountryNameEngine detects countries from various calling codes and formats`() {
    // Bangladesh local & intl
    assertEquals("+880", CountryNameEngine.detectCountry("01700000001").dialCode)
    assertEquals("+880", CountryNameEngine.detectCountry("+8801811111111").dialCode)
    assertEquals("🇧🇩", CountryNameEngine.detectCountry("8801922222222").flagEmoji)

    // USA / Canada
    assertEquals("+1", CountryNameEngine.detectCountry("+14155552671").dialCode)
    assertEquals("🇺🇸", CountryNameEngine.detectCountry("18005551234").flagEmoji)

    // India
    assertEquals("+91", CountryNameEngine.detectCountry("+919876543210").dialCode)
    assertEquals("🇮🇳", CountryNameEngine.detectCountry("+919876543210").flagEmoji)

    // Pakistan
    assertEquals("+92", CountryNameEngine.detectCountry("+923001234567").dialCode)

    // Saudi Arabia & UAE
    assertEquals("+966", CountryNameEngine.detectCountry("+966501234567").dialCode)
    assertEquals("+971", CountryNameEngine.detectCountry("+971501234567").dialCode)

    // Nigeria
    assertEquals("+234", CountryNameEngine.detectCountry("+2348012345678").dialCode)

    // Turkey, Germany, France, Brazil, Russia
    assertEquals("+90", CountryNameEngine.detectCountry("+905321234567").dialCode)
    assertEquals("+49", CountryNameEngine.detectCountry("+4915112345678").dialCode)
    assertEquals("+33", CountryNameEngine.detectCountry("+33612345678").dialCode)
    assertEquals("+55", CountryNameEngine.detectCountry("+5511912345678").dialCode)
    assertEquals("+7", CountryNameEngine.detectCountry("+79161234567").dialCode)

    // Fallback
    val unknown = CountryNameEngine.detectCountry("")
    assertEquals("+", unknown.dialCode)
    assertEquals("🌐", unknown.flagEmoji)
  }

  @Test
  fun `CountryNameEngine generates realistic country-appropriate names`() {
    val bdNames = CountryNameEngine.generateNamesForNumber("01700000001")
    assertTrue("BD first name should not be blank", bdNames.first.isNotBlank())
    assertTrue("BD last name should not be blank", bdNames.second.isNotBlank())

    val usNames = CountryNameEngine.generateNamesForNumber("+14155552671")
    assertTrue("US first name should not be blank", usNames.first.isNotBlank())
    assertTrue("US last name should not be blank", usNames.second.isNotBlank())

    val inNames = CountryNameEngine.generateNamesForNumber("+919876543210")
    assertTrue("IN first name should not be blank", inNames.first.isNotBlank())
    assertTrue("IN last name should not be blank", inNames.second.isNotBlank())

    val saNames = CountryNameEngine.generateNamesForNumber("+966501234567")
    assertTrue("Arab first name should not be blank", saNames.first.isNotBlank())
    assertTrue("Arab last name should not be blank", saNames.second.isNotBlank())
  }

  @Test
  fun `NumberListManager cleanly parses messy pasted serial number inputs`() {
    val messyInput = """
      1. 01700000001
      2) +14155552671
      #3: 01800000003
      No. 4 - 01900000004
      Slot 5: +919876543210, +966501234567; #7 01600000007 | 01500000008
    """.trimIndent()

    val parsed = NumberListManager.parseSerialNumbers(messyInput)
    assertEquals(
      listOf(
        "01700000001",
        "+14155552671",
        "01800000003",
        "01900000004",
        "+919876543210",
        "+966501234567",
        "01600000007",
        "01500000008"
      ),
      parsed
    )
  }

  @Test
  fun `SettingsDialog Auto Serial button formats pasted numbers`() {
    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        SettingsDialog(
          userAgentMode = UserAgentMode.ANDROID,
          currentUrl = "https://m.facebook.com/reg/",
          proxySettings = ProxySettings(),
          isProxySupported = true,
          serialNumbers = listOf("01700000001", "+14155552671"),
          onSelectUserAgent = {},
          onLoadCustomUrl = {},
          onApplyProxy = { _, _ -> },
          onDisableProxy = {},
          onSaveNumbers = {},
          onClearNumbers = {},
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Expand numbers manager
    composeTestRule.onNodeWithTag("numbers_settings_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Check Auto Format button exists and click it
    composeTestRule.onNodeWithTag("auto_format_serial_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("auto_format_serial_button").performClick()
    composeTestRule.waitForIdle()

    // Status shows numbers formatted in serial order
    composeTestRule.onNodeWithText("Successfully arranged", substring = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `parseProxyPool parses valid pool entries removes duplicates and skips invalid lines`() {
    val raw = """
      1.2.3.4:8080
      1.2.3.4:8080
      socks5://5.6.7.8:1080
      10.0.0.1:3128:user1:pass1, https://alice:secret@proxy.example.com:8443; bad-line
    """.trimIndent()

    val pool = parseProxyPool(raw, ProxyProtocol.HTTP)
    assertEquals(4, pool.size)
    assertEquals("1.2.3.4", pool[0].host)
    assertEquals(8080, pool[0].port)
    assertEquals(ProxyProtocol.SOCKS5, pool[1].protocol)
    assertEquals("user1", pool[2].username)
    assertEquals("pass1", pool[2].password)
    assertEquals(ProxyProtocol.HTTPS, pool[3].protocol)
    assertEquals("alice", pool[3].username)
  }

  @Test
  fun `ProxyManager persists autoRotate pool and rotateApiUrl and handles device fallback summary`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settings = ProxySettings(
      enabled = false,
      protocol = ProxyProtocol.HTTP,
      host = "1.2.3.4",
      port = 8080,
      autoRotate = false,
      rotateApiUrl = "https://proxy.example.com/rotate?key=abc",
      proxyPoolRaw = "1.2.3.4:8080\n5.6.7.8:3128",
      poolIndex = 1
    )
    assertEquals("OFF (Phone Network)", settings.displaySummary())
    assertTrue(settings.hasRotateSource())

    ProxyManager.saveSettings(context, settings)
    val loaded = ProxyManager.loadSavedSettings(context)
    assertEquals(settings, loaded)

    val turnedOn = ProxyManager.setAutoRotate(context, true)
    assertTrue(turnedOn.autoRotate)
    assertEquals("OFF • Rotate Ready", turnedOn.displaySummary())

    val turnedOff = ProxyManager.setAutoRotate(context, false)
    assertFalse(turnedOff.autoRotate)

    // Verify ProxyNotifier creates channel and handles connect/fail/fallback safely
    ProxyNotifier.ensureChannel(context)
    ProxyNotifier.notifyConnected(context, "1.2.3.4:8080", rotated = false)
    ProxyNotifier.notifyFailed(context, "1.2.3.4:8080", "Connection timed out")
    ProxyNotifier.notifyFallbackToDevice(context, "Using phone network")
  }

  @Test
  fun `SettingsDialog Rotate button toggles ON and OFF and shows pool and Rotate API URL fields`() {
    val toggleHistory = mutableListOf<Boolean>()
    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        SettingsDialog(
          userAgentMode = UserAgentMode.ANDROID,
          currentUrl = "https://m.facebook.com/reg/",
          proxySettings = ProxySettings(autoRotate = false),
          isProxySupported = true,
          serialNumbers = emptyList(),
          onSelectUserAgent = {},
          onLoadCustomUrl = {},
          onApplyProxy = { _, _ -> },
          onDisableProxy = {},
          onToggleAutoRotate = { toggleHistory.add(it) },
          onSaveNumbers = {},
          onClearNumbers = {},
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Compact Rotate button toggles ON then OFF
    composeTestRule.onNodeWithTag("auto_rotate_proxy_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Rotate").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("auto_rotate_proxy_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Rotate ON").assertIsDisplayed()
    composeTestRule.onNodeWithTag("auto_rotate_proxy_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Rotate").assertIsDisplayed()
    assertEquals(listOf(true, false), toggleHistory)

    // Expand proxy panel and verify Proxy Pool List & Rotate API URL fields exist
    composeTestRule.onNodeWithTag("proxy_settings_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("proxy_pool_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("proxy_rotate_url_input").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `NumberListManager persists automation delay and active window count with safe fallbacks`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("sxfb_numbers_prefs", Context.MODE_PRIVATE).edit()
      .remove("automation_delay_seconds")
      .remove("active_window_count")
      .apply()

    assertEquals(DEFAULT_AUTOMATION_DELAY_SECONDS, NumberListManager.loadAutomationDelaySeconds(context))
    assertEquals(DEFAULT_ACTIVE_WINDOW_COUNT, NumberListManager.loadActiveWindowCount(context))

    NumberListManager.saveAutomationDelaySeconds(context, 5)
    NumberListManager.saveActiveWindowCount(context, 4)
    assertEquals(5, NumberListManager.loadAutomationDelaySeconds(context))
    assertEquals(4, NumberListManager.loadActiveWindowCount(context))

    // Invalid values fall back safely to defaults
    NumberListManager.saveAutomationDelaySeconds(context, 99)
    NumberListManager.saveActiveWindowCount(context, 99)
    assertEquals(DEFAULT_AUTOMATION_DELAY_SECONDS, NumberListManager.loadAutomationDelaySeconds(context))
    assertEquals(DEFAULT_ACTIVE_WINDOW_COUNT, NumberListManager.loadActiveWindowCount(context))
  }

  @Test
  fun `SettingsDialog Speed Delay and Active Windows buttons select and trigger callbacks`() {
    val selectedDelays = mutableListOf<Int>()
    val selectedCounts = mutableListOf<Int>()

    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        SettingsDialog(
          userAgentMode = UserAgentMode.ANDROID,
          currentUrl = "https://m.facebook.com/reg/",
          proxySettings = ProxySettings(),
          isProxySupported = true,
          serialNumbers = emptyList(),
          onSelectUserAgent = {},
          onLoadCustomUrl = {},
          onApplyProxy = { _, _ -> },
          onDisableProxy = {},
          onSaveNumbers = {},
          onClearNumbers = {},
          automationDelaySeconds = 2,
          onSelectAutomationDelay = { selectedDelays.add(it) },
          activeWindowCount = 10,
          onSelectActiveWindowCount = { selectedCounts.add(it) },
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("automation_delay_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("automation_delay_5s_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("automation_delay_1s_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(listOf(5, 1), selectedDelays)

    composeTestRule.onNodeWithTag("active_windows_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("active_windows_4_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("active_windows_6_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(listOf(4, 6), selectedCounts)
    composeTestRule.onNodeWithText("6 Slots").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `clearAllWindowsSessions invokes callback and preserves user app settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    NumberListManager.saveNumbers(context, listOf("01712345678"))
    NumberListManager.saveAutomationDelaySeconds(context, 3)
    NumberListManager.saveActiveWindowCount(context, 4)

    var callbackCalled = false
    clearAllWindowsSessions(emptyList()) {
      callbackCalled = true
    }
    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

    assertTrue("Callback should be invoked", callbackCalled)
    assertEquals(listOf("01712345678"), NumberListManager.loadNumbers(context))
    assertEquals(3, NumberListManager.loadAutomationDelaySeconds(context))
    assertEquals(4, NumberListManager.loadActiveWindowCount(context))
  }

  @Test
  fun `All 10 SlotCard windows render and Refresh Play Expand buttons trigger callbacks`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val refreshed = mutableListOf<Int>()
    val played = mutableListOf<Int>()
    val expanded = mutableListOf<Int>()

    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        androidx.compose.foundation.layout.Column(
          modifier = androidx.compose.ui.Modifier.verticalScroll(
            androidx.compose.foundation.rememberScrollState()
          )
        ) {
          for (slotId in 1..10) {
            SlotCard(
              slot = SlotState(id = slotId, status = "FB", isRunning = true),
              isExpanded = false,
              proxyReady = false, // Avoid spawning 10 real native WebViews in JVM test
              provideWebView = { android.webkit.WebView(context) },
              onRefresh = { refreshed.add(slotId) },
              onPlay = { played.add(slotId) },
              onExpand = { expanded.add(slotId) }
            )
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    for (slotId in 1..10) {
      composeTestRule.onNodeWithTag("slot_${slotId}_refresh").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("slot_${slotId}_play").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("slot_${slotId}_search").performScrollTo().performClick()
    }
    composeTestRule.waitForIdle()

    assertEquals((1..10).toList(), refreshed)
    assertEquals((1..10).toList(), played)
    assertEquals((1..10).toList(), expanded)
  }

  @Test
  fun `SettingsDialog Select Mode switches cleanly between Default Find and Create`() {
    val modes = mutableListOf<AutomationMode>()
    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        SettingsDialog(
          userAgentMode = UserAgentMode.ANDROID,
          currentUrl = "https://m.facebook.com/reg/",
          proxySettings = ProxySettings(),
          isProxySupported = true,
          serialNumbers = emptyList(),
          onSelectUserAgent = {},
          onLoadCustomUrl = {},
          onApplyProxy = { _, _ -> },
          onDisableProxy = {},
          onSaveNumbers = {},
          onClearNumbers = {},
          automationMode = AutomationMode.DEFAULT,
          onSelectAutomationMode = { modes.add(it) },
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("select_automation_mode_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("automation_mode_find_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("automation_mode_create_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("automation_mode_default_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertEquals(
      listOf(
        AutomationMode.FIND_MY_ACCOUNT,
        AutomationMode.CREATE_ACCOUNT,
        AutomationMode.DEFAULT
      ),
      modes
    )
    // Verify no hardcoded URLs are shown inside Select Mode option cards
    assertTrue(composeTestRule.onAllNodesWithText("m.facebook.com/login/identify", substring = true).fetchSemanticsNodes().isEmpty())
    assertTrue(composeTestRule.onAllNodesWithText("m.facebook.com/reg/#", substring = true).fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun `resolvePageModeForUrl maps FB Ltd and custom URLs accurately`() {
    assertEquals(PageMode.FB, resolvePageModeForUrl(URL_FB, URL_FB, URL_LTD))
    assertEquals(PageMode.LTD, resolvePageModeForUrl(URL_LTD, URL_FB, URL_LTD))
    assertEquals(PageMode.CUSTOM, resolvePageModeForUrl(URL_DESKTOP_FB, URL_FB, URL_LTD))
    assertEquals(PageMode.CUSTOM, resolvePageModeForUrl("https://example.com/signup", URL_FB, URL_LTD))
    assertEquals("Web", PageMode.CUSTOM.buttonLabel)
  }

  @Test
  fun `WebsiteUrlDialog switches Desktop Mobile and applies custom URLs and presets`() {
    val applied = mutableListOf<Pair<String, UserAgentMode>>()
    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        WebsiteUrlDialog(
          currentUrl = URL_FB,
          resolvedFbUrl = URL_FB,
          resolvedLtdUrl = URL_LTD,
          userAgentMode = UserAgentMode.ANDROID,
          onApplyUrl = { url, ua -> applied.add(url to ua) },
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Choose Desktop and apply a custom URL
    composeTestRule.onNodeWithTag("site_dialog_desktop_button").performClick()
    composeTestRule.onNodeWithTag("site_dialog_url_input").performTextClearance()
    composeTestRule.onNodeWithTag("site_dialog_url_input").performTextInput("example.com/login")
    composeTestRule.onNodeWithTag("site_dialog_apply_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("https://example.com/login" to UserAgentMode.DESKTOP, applied.last())

    // www.FB preset switches to desktop URL with DESKTOP mode
    composeTestRule.onNodeWithTag("site_preset_desktop_fb_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(URL_DESKTOP_FB to UserAgentMode.DESKTOP, applied.last())

    // Ltd preset respects currently selected mode
    composeTestRule.onNodeWithTag("site_preset_ltd_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(URL_LTD to UserAgentMode.DESKTOP, applied.last())
  }
}

