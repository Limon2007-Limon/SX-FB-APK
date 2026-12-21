package com.example

/**
 * Canonical In-Code Specification for Desktop & Mobile Facebook Automation Flows.
 *
 * Read alongside `/AUTOMATION_FLOW_GUIDE.md` at the repository root and `AutomationManager.kt`.
 * This file exists inside `package com.example` so any AI coding model or engineer inspecting
 * the Android Kotlin source package immediately understands:
 * 1. Exact URLs and User-Agent modes (`FB`, `Ltd`, `www.FB`, `identify`).
 * 2. Step-by-step Mobile vs. Desktop Create Account and Find My Account flows.
 * 3. Non-negotiable invariants (URL decoupling, Windows PC Shift/Tab typing vs Mobile typing,
 *    manual WebView scroll/touch priority, Bloks dialog/gender handling, and safe result parsing).
 */
object AutomationFlowSpec {

  data class FlowStepSpec(
    val stepOrder: Int,
    val title: String,
    val pageIndicators: List<String>,
    val expectedAction: String,
    val recoveryOrGuard: String
  )

  data class PlatformFlowSpec(
    val id: String,
    val displayName: String,
    val targetUrls: List<String>,
    val userAgentMode: UserAgentMode,
    val typingStrategy: String,
    val steps: List<FlowStepSpec>
  )

  const val GUIDE_FILE_PATH = "AUTOMATION_FLOW_GUIDE.md"
  const val MANUAL_TOUCH_YIELD_MS = 5000L
  const val JS_SCROLL_YIELD_MS = 3500L

  val INVARIANTS: List<String> = listOf(
    "Select Mode in SettingsDialog only sets AutomationMode; it must never overwrite activeUrl or UserAgentMode.",
    "WebsiteUrlDialog (opened from lite_button right after START) controls activeUrl and UserAgentMode for all 10 WebViews.",
    "Desktop mode (UserAgentMode.DESKTOP) uses Windows Chrome UA and simulates Windows PC ShiftLeft/Tab keyboard input.",
    "Mobile mode (UserAgentMode.ANDROID / IPHONE) types character-by-character at human mobile cadence (55-99ms/char).",
    "Real user touches pause slot automation for 5000ms (slotUserTouchUntilMs); JS scroll guards yield for 3500ms.",
    "Synthetic MotionEvent taps from AutomationManager must check isDispatchingSyntheticTouch so they do not pause automation."
  )

  val MOBILE_CREATE_ACCOUNT = PlatformFlowSpec(
    id = "mobile_create_account",
    displayName = "Mobile Create Account (m.facebook.com / limited.facebook.com)",
    targetUrls = listOf(URL_FB, URL_LTD),
    userAgentMode = UserAgentMode.ANDROID,
    typingStrategy = "Mobile char-by-char typing (55-99ms/char, 220ms between fields), React _valueTracker + InputEvent",
    steps = listOf(
      FlowStepSpec(
        stepOrder = 1,
        title = "Name Screen",
        pageIndicators = listOf("What's your name?", "First name", "Last name"),
        expectedAction = "Type country-matched First Name and Last Name char-by-char, then click Next.",
        recoveryOrGuard = "Keep typing sequential so both fields finish before Next is tapped."
      ),
      FlowStepSpec(
        stepOrder = 2,
        title = "Age / Birthday Screen",
        pageIndicators = listOf("How old are you?", "Age", "Date of birth"),
        expectedAction = "Type random adult age (30..50) or fill DOB fields, then click Next.",
        recoveryOrGuard = "On 'Enter your real age.', recover once using data-sxfb-age-tried to prevent loops."
      ),
      FlowStepSpec(
        stepOrder = 3,
        title = "Birthday Confirmation Popup",
        pageIndicators = listOf("You're setting your birthday to", "Cancel", "OK"),
        expectedAction = "Detect modal via findActiveDialogs() and click OK (escalate to MotionEvent tap if needed).",
        recoveryOrGuard = "Strictly never click Cancel; works even when Bloks uses z-index: auto without role=dialog."
      ),
      FlowStepSpec(
        stepOrder = 4,
        title = "Gender Selection Screen",
        pageIndicators = listOf("What's your gender?", "Female", "Male", "More options", "Please choose a gender option."),
        expectedAction = "Randomly pick 50/50 Female or Male (via radio, role=radio, or Bloks row + tap escalation), then click Next.",
        recoveryOrGuard = "Never tap More options, Custom, or Find my account; wait for Next until Female/Male is selected."
      ),
      FlowStepSpec(
        stepOrder = 5,
        title = "Mobile Number / Email Screen",
        pageIndicators = listOf("Mobile number", "What's your mobile number?", "Email"),
        expectedAction = "Type the slot's assigned queue number char-by-char, then click Next.",
        recoveryOrGuard = "Detect 'already an account' / 'another account is using' messages cleanly."
      ),
      FlowStepSpec(
        stepOrder = 6,
        title = "Create Password Screen",
        pageIndicators = listOf("Create a password", "Password"),
        expectedAction = "Type configuredPassword char-by-char, then click Next / Sign Up.",
        recoveryOrGuard = "Respect missingRequiredField checks before submitting."
      ),
      FlowStepSpec(
        stepOrder = 7,
        title = "OTP / Verification Gate",
        pageIndicators = listOf("Enter the confirmation code", "Confirm your account", "Captcha"),
        expectedAction = "Stop cleanly with 'Waiting for verification' for manual review/completion.",
        recoveryOrGuard = "Never auto-guess OTP codes."
      )
    )
  )

  val DESKTOP_CREATE_ACCOUNT = PlatformFlowSpec(
    id = "desktop_create_account",
    displayName = "Desktop Create Account (www.facebook.com/reg/)",
    targetUrls = listOf(URL_DESKTOP_FB),
    userAgentMode = UserAgentMode.DESKTOP,
    typingStrategy = "Windows PC keyboard simulation (ShiftLeft for uppercase/symbols, Tab between fields, 60-115ms/key)",
    steps = listOf(
      FlowStepSpec(
        stepOrder = 1,
        title = "Name Inputs",
        pageIndicators = listOf("First name", "Surname", "Last name", "Create a new account"),
        expectedAction = "Type First Name and Surname using Windows Shift/Tab keystroke simulation.",
        recoveryOrGuard = "On 'we require everyone to use the name', retry once (__sxfbNameRetried) with fallback natural name."
      ),
      FlowStepSpec(
        stepOrder = 2,
        title = "Desktop Birthday & Gender Controls",
        pageIndicators = listOf("Month", "Day", "Year", "Select your gender", "role=combobox"),
        expectedAction = "Select adult DOB and Female/Male via native <select>/<input type=radio> or React [role=combobox]/[role=listbox] + tap escalation.",
        recoveryOrGuard = "Do not confuse [role=combobox] Female item with Mobile Bloks radio rows."
      ),
      FlowStepSpec(
        stepOrder = 3,
        title = "Contact & Password + Sign Up",
        pageIndicators = listOf("Mobile number or email", "New password", "Sign Up", "websubmit"),
        expectedAction = "Type assigned queue number and configuredPassword with Windows keys, then click Sign Up.",
        recoveryOrGuard = "Allow user manual scroll/click at any time via 5s touch yield."
      )
    )
  )

  val FIND_MY_ACCOUNT_FLOW = PlatformFlowSpec(
    id = "find_my_account_both_modes",
    displayName = "Find My Account (Mobile & Desktop login/identify)",
    targetUrls = listOf("https://m.facebook.com/login/identify/", "https://www.facebook.com/login/identify/"),
    userAgentMode = UserAgentMode.ANDROID,
    typingStrategy = "Uses active UserAgentMode typing (Windows PC keyboard in Desktop, char-by-char in Mobile)",
    steps = listOf(
      FlowStepSpec(
        stepOrder = 1,
        title = "Identify Input & Search",
        pageIndicators = listOf("Find Your Account", "identify_email", "Search", "did_submit"),
        expectedAction = "Type assigned phone number into identify input and click Search.",
        recoveryOrGuard = "Ignore top header Log In button, header password field, Cancel, and Create new account."
      ),
      FlowStepSpec(
        stepOrder = 2,
        title = "Result Classification & Queue Cycle",
        pageIndicators = listOf(
          "Account found: reset your password / how do you want to receive / this is my account / not you? / send code",
          "No account: no search results / did not return any results / try again with other information / couldn't find"
        ),
        expectedAction = "Classify Found vs No Account, record to NumberListManager, consume number, reload configuredStartUrl.",
        recoveryOrGuard = "Preserve configuredStartUrl so next queue number starts cleanly on the user's chosen page."
      )
    )
  )
}
