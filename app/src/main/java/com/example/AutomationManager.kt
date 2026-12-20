package com.example

import android.webkit.WebView

object AutomationManager {
  /**
   * Generates advanced recursive multi-step automation script based on selected mode:
   * - FIND_MY_ACCOUNT: Searches and checks if an existing account is associated with the phone number.
   * - CREATE_ACCOUNT: Fills registration/creation details (name, password, random age 30-50).
   * Automatically detects the country of the phone number and injects authentic, randomized first and last names.
   */
  fun buildSmartAutomationScript(
    slotIndex: Int,
    serialNumbers: List<String>,
    automationMode: AutomationMode,
    configuredPassword: String = ""
  ): String {
    val assignedNumber = if (serialNumbers.isNotEmpty()) {
      serialNumbers[slotIndex % serialNumbers.size]
    } else {
      ""
    }

    val safeNumber = assignedNumber
      .replace("\\", "\\\\")
      .replace("'", "\\'")
      .replace("\"", "\\\"")

    val safePassword = configuredPassword
      .replace("\\", "\\\\")
      .replace("'", "\\'")
      .replace("\"", "\\\"")

    val modeName = automationMode.id

    // Generate authentic country-specific First Name and Last Name based on the assigned phone number
    val (countryFirstName, countryLastName) = CountryNameEngine.generateNamesForNumber(assignedNumber)
    val safeFirstName = countryFirstName
      .replace("\\", "\\\\")
      .replace("'", "\\'")
      .replace("\"", "\\\"")
    val safeLastName = countryLastName
      .replace("\\", "\\\\")
      .replace("'", "\\'")
      .replace("\"", "\\\"")

    return """
      (function() {
        try {
          const numberToFill = '$safeNumber';
          const sharedPassword = '$safePassword';
          const mode = '$modeName';
          const generatedFirstName = '$safeFirstName';
          const generatedLastName = '$safeLastName';
          const generatedFullName = '$safeFirstName $safeLastName';
          let actionTaken = false;
          let statusResult = 'Idle';

          const bodyText = (document.body ? document.body.innerText : '').toLowerCase();
          const currentUrl = window.location.href.toLowerCase();

          // Check page indicators for existing account or no account
          const hasAccountFoundMsg = 
            bodyText.includes('enter password') || 
            bodyText.includes('enter your password') || 
            bodyText.includes('choose your account') || 
            bodyText.includes('is this your account') || 
            bodyText.includes('send code') || 
            bodyText.includes('try another way') || 
            bodyText.includes('log in as') || 
            bodyText.includes('we found 1 account') || 
            bodyText.includes('we found an account') || 
            bodyText.includes('account found') ||
            bodyText.includes('পাসওয়ার্ড') ||
            bodyText.includes('কোড পাঠান') ||
            currentUrl.includes('/recover/') ||
            currentUrl.includes('/select_account/') ||
            (currentUrl.includes('identify') && document.querySelector('input[type="password"]') !== null);

          const hasNoAccountMsg = 
            bodyText.includes('no search results') || 
            bodyText.includes('couldn\'t find') || 
            bodyText.includes('could not find') || 
            bodyText.includes('no account found') || 
            bodyText.includes('no account matches') || 
            bodyText.includes('no accounts match') || 
            bodyText.includes('we couldn\'t find an account') || 
            bodyText.includes('not match any account') || 
            bodyText.includes('কোনো অ্যাকাউন্ট পাওয়া যায়নি') || 
            bodyText.includes('খুঁজে পাওয়া যায়নি') ||
            bodyText.includes('কোনো অনুসন্ধান ফলাফল নেই') ||
            (bodyText.includes('no account') && !bodyText.includes('is this your account'));

          if (mode === 'find_my_account') {
            if (hasAccountFoundMsg) {
              statusResult = 'Account found';
              setTimeout(() => {
                window.location.href = 'https://m.facebook.com/login/identify/';
              }, 1000);
              return statusResult;
            } else if (hasNoAccountMsg) {
              statusResult = 'No account';
              setTimeout(() => {
                window.location.href = 'https://m.facebook.com/login/identify/';
              }, 1000);
              return statusResult;
            }
          } else {
            if (hasAccountFoundMsg && !bodyText.includes('registration')) {
              statusResult = 'Account found';
              return statusResult;
            }
          }

          // Synthetic Keystroke & insertText Engine
          // Simulates authentic letter-by-letter human typing without triggering the mobile on-screen keyboard
          function simulateKeystrokeType(element, text) {
            if (!element || !text) return;
            try {
              element.focus();
              element.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }));
              element.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, cancelable: true }));
              element.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));

              // Clear element if needed
              if (element.value !== undefined) {
                element.value = '';
              }

              for (let i = 0; i < text.length; i++) {
                const ch = text[i];
                const code = ch.charCodeAt(0);

                // 1. keydown
                element.dispatchEvent(new KeyboardEvent('keydown', {
                  key: ch,
                  code: 'Key' + ch.toUpperCase(),
                  which: code,
                  keyCode: code,
                  charCode: code,
                  bubbles: true,
                  cancelable: true
                }));

                // 2. keypress
                element.dispatchEvent(new KeyboardEvent('keypress', {
                  key: ch,
                  which: code,
                  keyCode: code,
                  charCode: code,
                  bubbles: true,
                  cancelable: true
                }));

                // 3. insertText (native browser typing command)
                let inserted = false;
                try {
                  inserted = document.execCommand('insertText', false, ch);
                } catch (e) {
                  inserted = false;
                }

                if (!inserted || (element.value !== undefined && !element.value.includes(ch))) {
                  const currentVal = element.value || '';
                  element.value = currentVal + ch;
                }

                // 4. input event
                try {
                  element.dispatchEvent(new InputEvent('input', {
                    data: ch,
                    inputType: 'insertText',
                    bubbles: true,
                    cancelable: false
                  }));
                } catch (e) {
                  element.dispatchEvent(new Event('input', { bubbles: true }));
                }

                // 5. keyup
                element.dispatchEvent(new KeyboardEvent('keyup', {
                  key: ch,
                  code: 'Key' + ch.toUpperCase(),
                  which: code,
                  keyCode: code,
                  charCode: code,
                  bubbles: true,
                  cancelable: true
                }));
              }

              // Finalize input & blur
              element.dispatchEvent(new Event('change', { bubbles: true }));
              element.blur();
            } catch (err) {
              element.value = text;
              element.dispatchEvent(new Event('input', { bubbles: true }));
              element.dispatchEvent(new Event('change', { bubbles: true }));
            }
          }

          // 1. Scan and fill input fields for First Name, Last Name, Phone, Age, Password, etc.
          const inputs = document.querySelectorAll('input, textarea, select');
          let filledAny = false;

          inputs.forEach(input => {
            const type = (input.type || '').toLowerCase();
            const name = (input.name || '').toLowerCase();
            const id = (input.id || '').toLowerCase();
            const placeholder = (input.placeholder || '').toLowerCase();
            const aria = (input.getAttribute('aria-label') || '').toLowerCase();
            const autocomplete = (input.getAttribute('autocomplete') || '').toLowerCase();
            const parentText = (input.parentElement ? input.parentElement.innerText : '').toLowerCase();
            
            const combined = name + ' ' + id + ' ' + placeholder + ' ' + aria + ' ' + autocomplete + ' ' + parentText;
            
            if (type === 'hidden' || type === 'submit' || type === 'button' || type === 'image' || input.disabled || input.readOnly) {
              return;
            }

            if (!input.value || input.value.trim() === '') {
              // Age / Birthday detection (random 30-50)
              const isAgeField = combined.includes('old') || combined.includes('age') || combined.includes('birthday') || combined.includes('birth') || combined.includes('year') || name.includes('age') || id.includes('age');
              
              // First Name detection across English, Bengali, Hindi, Arabic, Spanish, French, German, Indonesian, etc.
              const isFirstNameBox = name === 'firstname' || name === 'fname' || name === 'fn' || name === 'first_name' || 
                combined.includes('first name') || combined.includes('firstname') || combined.includes('given-name') || 
                combined.includes('given name') || combined.includes('fname') || combined.includes('f_name') || 
                placeholder.includes('প্রথম') || placeholder.includes('पहला') || placeholder.includes('الاسم الأول') || 
                aria.includes('first') || combined.includes('nombre') || combined.includes('prénom') || 
                combined.includes('vorname') || combined.includes('nama depan');

              // Last Name / Surname detection across international languages
              const isLastNameBox = name === 'lastname' || name === 'lname' || name === 'ln' || name === 'last_name' || 
                name === 'surname' || combined.includes('last name') || combined.includes('lastname') || 
                combined.includes('family-name') || combined.includes('family name') || combined.includes('surname') || 
                combined.includes('lname') || combined.includes('l_name') || placeholder.includes('পদবি') || 
                placeholder.includes('শেষ') || placeholder.includes('উপাখ্য়া') || placeholder.includes('उपनाम') || 
                placeholder.includes('اسم العائلة') || placeholder.includes('اسم الشهرة') || aria.includes('last') || 
                combined.includes('apellido') || combined.includes('nom de famille') || combined.includes('nachname') || 
                combined.includes('nama belakang');

              if (isFirstNameBox) {
                simulateKeystrokeType(input, generatedFirstName);
                filledAny = true;
              } else if (isLastNameBox) {
                simulateKeystrokeType(input, generatedLastName);
                filledAny = true;
              } else if (isAgeField && (type === 'number' || type === 'text' || input.tagName === 'SELECT')) {
                const randomAge = 30 + Math.floor(Math.random() * 21);
                if (input.tagName === 'SELECT') {
                  input.value = randomAge.toString();
                  input.dispatchEvent(new Event('change', { bubbles: true }));
                } else {
                  simulateKeystrokeType(input, randomAge.toString());
                }
                filledAny = true;
              } else if (type === 'tel' || type === 'number' || combined.includes('phone') || combined.includes('mobile') || (mode === 'find_my_account' && (combined.includes('email') || combined.includes('identify') || type === 'text'))) {
                if (numberToFill) {
                  simulateKeystrokeType(input, numberToFill);
                  filledAny = true;
                }
              } else if (type === 'email' || combined.includes('email') || combined.includes('mail')) {
                if (numberToFill) {
                  simulateKeystrokeType(input, 'user_' + numberToFill.slice(-6) + '@gmail.com');
                  filledAny = true;
                }
              } else if (type === 'password' || combined.includes('pass') || combined.includes('pwd')) {
                if (sharedPassword && sharedPassword.trim() !== '') {
                  simulateKeystrokeType(input, sharedPassword);
                  filledAny = true;
                }
              } else if (combined.includes('name') && !combined.includes('user')) {
                simulateKeystrokeType(input, generatedFullName);
                filledAny = true;
              }
            }
          });

          if (filledAny) {
            statusResult = 'Action executed';
          }

          // 2. Look for action buttons to proceed
          const clickKeywords = ['search', 'find account', 'find your account', 'did_submit', 'sign up', 'register', 'continue', 'next', 'submit', 'log in', 'login', 'get started', 'done', 'create', 'ok', 'confirm', 'agree', 'accept', 'खोजें', 'بحث', 'بحث عن حسابك', 'تسجيل', 'إنشاء', 'التالي', 'متابعة', 'খুঁজুন', 'অনুসন্ধান', 'পরবর্তী', 'এগিয়ে যান', 'চালিয়ে যান', 'নিবন্ধন'];
          const clickableElements = document.querySelectorAll('button, input[type="submit"], input[type="button"], [role="button"], a');
          
          let clickedButton = false;
          for (let el of clickableElements) {
            const text = (el.innerText || el.value || el.getAttribute('aria-label') || el.name || el.id || '').toLowerCase().trim();
            const isTargetAction = clickKeywords.some(keyword => text === keyword || (text.includes(keyword) && text.length < 35));
            
            if (isTargetAction && el.offsetParent !== null) {
              setTimeout(() => {
                el.click();
              }, 300);
              clickedButton = true;
              break;
            }
          }

          if (filledAny || clickedButton) {
            statusResult = 'Action executed';
          }

          return statusResult;
        } catch (e) {
          return 'Error: ' + e.message;
        }
      })();
    """.trimIndent()
  }

  fun executeContinuousAutomation(
    webView: WebView,
    slotId: Int,
    serialNumbers: List<String>,
    automationMode: AutomationMode,
    configuredPassword: String = "",
    onNumberCategorized: (String, Boolean) -> Unit,
    onNumberConsumed: (String) -> Unit
  ) {
    val slotIndex = (slotId - 1).coerceAtLeast(0)
    val assignedNumber = if (serialNumbers.isNotEmpty()) {
      serialNumbers[slotIndex % serialNumbers.size]
    } else {
      ""
    }

    val script = buildSmartAutomationScript(slotIndex, serialNumbers, automationMode, configuredPassword)
    webView.evaluateJavascript(script) { result ->
      val resStr = result ?: ""
      if (!assignedNumber.isBlank()) {
        if (resStr.contains("Account found")) {
          onNumberCategorized(assignedNumber, true)
          onNumberConsumed(assignedNumber)
        } else if (resStr.contains("No account")) {
          onNumberCategorized(assignedNumber, false)
          onNumberConsumed(assignedNumber)
        } else if (resStr.contains("Action executed")) {
          if (automationMode == AutomationMode.CREATE_ACCOUNT) {
            onNumberConsumed(assignedNumber)
          }
        }
      }
    }
  }
}
