# Automation Flow Guide (Desktop & Mobile — Create Account & Find My Account)

> **Audience**: Future AI models and engineers editing this project.  
> **Companion Kotlin Spec**: `app/src/main/java/com/example/AutomationFlowSpec.kt` (`package com.example`)  
> **Core Engine**: `app/src/main/java/com/example/AutomationManager.kt`

---

## 1. Core Architectural Invariants (DO NOT BREAK)

1. **Strict Decoupling of URL / View Mode vs. Automation Mode**:
   - **Select Mode** inside `SettingsDialog.kt` (`AutomationMode`: `DEFAULT`, `FIND_MY_ACCOUNT`, `CREATE_ACCOUNT`) ONLY selects *how* `AutomationManager.buildSmartAutomationScript(...)` behaves on the loaded page. It **must never** change or override the active URL or `UserAgentMode`.
   - **Website & View Selection** happens in `WebsiteUrlDialog` (`MainActivity.kt`, opened via `testTag("lite_button")` right after `START`). It sets `activeUrl` + `userAgentMode` (`ANDROID`, `IPHONE`, or `DESKTOP`) across all 10 persistent `WebView` instances.
2. **10 Persistent WebView Windows**:
   - All 10 `WebView` slots remain alive in `MainActivity.kt`.
   - Pressing `START` runs a coroutine ticker across `activeWindowCount` windows using `automationDelaySeconds`.
3. **Human-Paced Visible Typing**:
   - Never inject values silently in a single instant assignment when typing into form fields.
   - Type character-by-character so each letter appears visually in order and triggers `KeyboardEvent`, `InputEvent` (`insertText`), React `_valueTracker`, and `HTMLInputElement.prototype.value` setter.
4. **User Scroll & Touch Priority**:
   - `SlotWebViewHelper.kt` walks the entire parent hierarchy with `requestDisallowInterceptTouchEvent(true)` so scrolling inside WebViews (especially Desktop pages) never gets stolen by Compose containers.
   - Real user touches pause automation on that slot for **5 seconds** (`slotUserTouchUntilMs`), while synthetic automation taps are guarded via `AutomationManager.isDispatchingSyntheticTouch(webView)`.
   - JS `smartScrollIntoView(el)` yields for **3.5 seconds** after any `touchstart`, `touchmove`, or `wheel` event.

---

## 2. Configured URLs & View Modes

| Preset | URL | Default View Mode | Primary Purpose |
| :--- | :--- | :--- | :--- |
| `FB` (`URL_FB`) | `https://m.facebook.com/reg/` | Mobile (`ANDROID` / `IPHONE`) | Mobile registration wizard & mobile navigation |
| `Ltd` (`URL_LTD`) | `https://limited.facebook.com/reg/?cid=103&wtsid=rdr_0P6bOVWb9jKaNlS27&refsrc=deprecated&_rdr` | Mobile (`ANDROID` / `IPHONE`) | Lightweight/Limited registration wizard |
| `www.FB` (`URL_DESKTOP_FB`) | `https://www.facebook.com/reg/` | Desktop (`UserAgentMode.DESKTOP`, Windows UA) | Desktop single/multi-field registration form |
| Find My Account (Mobile) | `https://m.facebook.com/login/identify/` (or navigated via `Find my account` / Custom URL) | Mobile | Phone/email account lookup |
| Find My Account (Desktop) | `https://www.facebook.com/login/identify/` (or Custom URL) | Desktop (`UserAgentMode.DESKTOP`) | Desktop phone/email account lookup |

---

## 3. Mobile Screen Mode — Step-by-Step Flows (`ANDROID` / `IPHONE`)

**Typing Cadence**: Mobile character-by-character typing (`55–99 ms` per character, `220 ms` gap between fields). Triggered when `isDesktopMode == false`.

### 3.1 Mobile Create Account (`AutomationMode.CREATE_ACCOUNT`)

Target pages: `m.facebook.com/reg/`, `limited.facebook.com/reg/...` (Bloks / React mobile wizard).

1. **Step 1 — Name (`"What's your name?"`)**:
   - Generates country-matched natural First Name & Last Name via `CountryNameEngine.generateNamesForNumber(assignedNumber)`.
   - Types First Name and Last Name character-by-character into their inputs.
   - Clicks `Next`.
2. **Step 2 — Age / Birthday (`"How old are you?"` / Birthday)**:
   - Detects Age field (`Age`, `Enter your age`, `How old are you?`) or Date of Birth `<select>` / inputs.
   - Types random adult age `30..50` (or fills DOB).
   - Clicks `Next`.
   - **Error Recovery (`"Enter your real age."`)**: Marked with `data-sxfb-age-tried` so the script recovers once with a valid age (`31..49`) without falling into an infinite re-typing loop.
3. **Step 3 — Birthday Confirmation Popup**:
   - Facebook mobile often opens `"You're setting your birthday to <Date>"` with `Cancel` and `OK` (frequently rendered in a Bloks overlay with `z-index: auto`, no `role="dialog"`, and plain `<span>OK</span>` buttons).
   - `findActiveDialogs()` detects this popup reliably, clicks **`OK`** (strictly avoiding `Cancel`), and returns `Dialog handled|tap:nx,ny` to escalate to a real Android `MotionEvent` tap if the JS click is ignored.
4. **Step 4 — Gender (`"What's your gender?"`)**:
   - Screen presents `Female`, `Male`, and `More options` (and shows `"Please choose a gender option."` if `Next` was clicked too early), plus a footer link `Find my account`.
   - `handleUncheckedRadioGroups()` randomly chooses **50/50 between `Female` and `Male`** (strictly excluding `More options`, `Custom`, and `Find my account`).
   - Supports native `<input type="radio">`, hidden radios inside `<label>`, `[role="radio"]`, and plain Bloks row containers. Returns `Gender|tap:nx,ny` to escalate to a real `MotionEvent` tap if JS click alone doesn't toggle selection.
   - Only clicks **`Next`** once `Female` or `Male` is selected.
5. **Step 5 — Contact (Mobile Number or Email)**:
   - Types the slot's assigned queue phone number from `NumberListManager` char-by-char.
   - Clicks `Next`.
   - *Already-exists handling*: If the page reports `"already an account"` / `"another account is using"`, logs result and moves cleanly.
6. **Step 6 — Password (`"Create a password"`)**:
   - Types `configuredPassword` (or secure fallback if empty) char-by-char.
   - Clicks `Next` / `Sign Up`.
7. **Step 7 — Verification Gate**:
   - If OTP / Confirmation Code / CAPTCHA / Checkpoint appears, automation stops cleanly (`Waiting for verification`) so the user can inspect or complete manually.

### 3.2 Mobile Find My Account (`AutomationMode.FIND_MY_ACCOUNT`)

Target pages: `m.facebook.com/login/identify/` (or starting on `/reg/` / clicking `Find my account` / entering via Custom URL).

1. **Pre-Action Guard**: Excludes header `Log In`, header `input[type="password"]`, `Cancel`, `Create new account`, and `Forgotten`.
2. **Input**: Types the slot's assigned queue phone number into the `email` / `mobile number` identify input.
3. **Submit**: Clicks `Search` (`did_submit` / primary action button).
4. **Result Classification**:
   - **Found (`statusResult = 'Account found'`)**:
     - Indicators: `enter password`, `enter your password`, `reset your password`, `how do you want to receive`, `choose your account`, `is this your account`, `this is my account`, `not you?`, `send code`, `try another way`, `log in as`, `we found 1 account`, `we found an account`, `/recover/`, `/select_account/`, or `identify` + visible password field.
     - Action: Records number via `NumberListManager.addAccountFound`, consumes number from queue, reloads `configuredStartUrl`.
   - **Not Found (`statusResult = 'No account'`)**:
     - Indicators: `no search results`, `did not return any results`, `try again with other information`, `couldn't find`, `could not find`, `no account found`, `no account matches`, `no accounts match`, `we couldn't find an account`, `not match any account`.
     - Action: Records number via `NumberListManager.addNoAccount`, consumes number from queue, reloads `configuredStartUrl`.

---

## 4. Desktop / Windows Mode — Step-by-Step Flows (`UserAgentMode.DESKTOP`)

**User-Agent**: Windows 10 Chrome Desktop (`DESKTOP_USER_AGENT` in `SlotWebViewHelper.kt`).  
**Typing Cadence**: Windows PC keyboard simulation (`windowsKeyboard = isDesktopMode == true`, `60–115 ms` per key). Dispatches `ShiftLeft` `keydown`/`keyup` with shifted key codes (`Digit0..9`, `KeyA..Z`, `Shift` symbols) and `Tab` navigation between Desktop fields via `dispatchSpecialKey`.

### 4.1 Desktop Create Account (`AutomationMode.CREATE_ACCOUNT`)

Target page: `https://www.facebook.com/reg/` (`URL_DESKTOP_FB`).

1. **Name Fields (`First name`, `Surname` / `Last name`)**:
   - Typed with Windows PC key events (`ShiftLeft` for capitals).
   - **Name-Policy Recovery**: If Desktop shows `"we require everyone to use the name"`, sets `__sxfbNameRetried` and swaps once to a natural everyday fallback name from `CountryNameEngine`.
2. **Birthday & Gender Dropdowns**:
   - Classic Desktop uses `<select>` (`Month`, `Day`, `Year`) and `<input type="radio">` (`Female` / `Male` / `Custom`).
   - Modern React/Comet Desktop (`www.facebook.com/reg/`) uses custom `[role="combobox"]` buttons (`Month`, `Day`, `Year`, `Select your gender`) opening `[role="listbox"]` options (`[role="option"]`).
   - `AutomationManager.kt` explicitly supports **both** native `<select>` and React `[role="combobox"]` -> `[role="listbox"]`, with real WebView `MotionEvent` tap escalation (`Dropdown|tap:nx,ny`).
   - **Important Guard**: `handleUncheckedRadioGroups()` checks `!document.querySelector('[role="combobox"]')` and excludes `[role="combobox"]`/`[role="listbox"]` ancestors so Desktop combobox options like `Female` are never misidentified as Mobile Bloks radio rows.
3. **Mobile Number / Email & New Password**:
   - Typed sequentially using Windows keyboard simulation + `Tab` between inputs.
4. **Submit (`Sign Up` / `websubmit`)**:
   - Clicks `Sign Up` only after required fields and dropdowns are filled (`missingRequiredField` checks).
   - Stops cleanly if OTP/CAPTCHA verification appears.

### 4.2 Desktop Find My Account (`AutomationMode.FIND_MY_ACCOUNT`)

Target page: `https://www.facebook.com/login/identify/` (or Custom URL in Desktop View).

1. Ignores the top Desktop navigation login bar (`email` + `pass` in header `<form>` / `Log In` button).
2. Targets `#identify_email` / the center `"Find Your Account"` card input, types the assigned phone number using Windows PC keyboard simulation, and clicks `Search` (`#did_submit` / `button[name="did_submit"]`).
3. Evaluates the exact same Found / Not Found rules (covering Desktop copy such as `"Reset Your Password"`, `"How do you want to receive the code to reset your password?"`, `"This Is My Account"`, `"Not you?"`, `"Your search did not return any results"`, `"Please try again with other information"`), logs the result, removes the processed number from the active list, and returns to `configuredStartUrl`.

---

## 5. Key Files Map

| File | Responsibility |
| :--- | :--- |
| `AUTOMATION_FLOW_GUIDE.md` | Top-level architecture & step-by-step Desktop/Mobile automation specification (this file). |
| `app/src/main/java/com/example/AutomationFlowSpec.kt` | In-package Kotlin specification constants & KDoc for Desktop/Mobile flows. |
| `app/src/main/java/com/example/AutomationManager.kt` | JS automation builder (`buildSmartAutomationScript`), Windows PC key dispatch, Desktop combobox + Mobile Bloks dialog/radio handling, real `MotionEvent` tap escalation. |
| `app/src/main/java/com/example/SlotWebViewHelper.kt` | WebView configuration, `UserAgentMode` (`ANDROID`, `IPHONE`, `DESKTOP`), Chrome/JS dialog handling, touch & scroll parent-yield logic. |
| `app/src/main/java/com/example/MainActivity.kt` | 10-slot WebView lifecycle, `WebsiteUrlDialog`, `ExpandedSlotOverlay`, `slotUserTouchUntilMs` (5s yield), `START` automation ticker loop. |
| `app/src/main/java/com/example/CountryNameEngine.kt` | Country-matched natural First/Last name generation. |
| `app/src/main/java/com/example/NumberListManager.kt` | `AutomationMode` enum, queue persistence, `Account found` / `No account` lists. |
| `app/src/main/java/com/example/SettingsDialog.kt` | Mode selector, queue editor, delay/window controls, exports (kept 100% decoupled from URL selection). |

---

## 6. Verification Checklist for Future Edits

Whenever modifying `AutomationManager.kt`, `SlotWebViewHelper.kt`, or `MainActivity.kt`:
1. Keep all `AppFeaturesRobolectricTest.kt` script invariants intact (`simulateKeystrokeType`, `insertText`, `KeyboardEvent`, `setNativeValue`, `_valueTracker`, `missingRequiredField`, `findBestActionButton`, `Waiting for fields`, `isElementVisible`, `did_submit`, `HTMLInputElement.prototype`, `handleActiveDialogOrPopup`, `findActiveDialogs`, `Dialog handled`, `handleUncheckedRadioGroups`, `appUpsellPatterns`, `retryErrorPatterns`, `use date of birth`).
2. Run a Node.js DOM mock simulation covering Mobile Name/Age/Birthday OK Popup/Gender Female-Male/Contact/Password, Desktop `www.facebook.com/reg/` Comboboxes + Windows Keyboard, and Mobile & Desktop Find My Account Found/Not-Found states.
3. Run `compile_applet` and `./gradlew :app:testDebugUnitTest`.
