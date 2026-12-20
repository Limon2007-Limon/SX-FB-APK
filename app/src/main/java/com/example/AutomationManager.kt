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
    automationMode: AutomationMode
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
          const sharedPassword = 'Limon@2007!';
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
                input.value = generatedFirstName;
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                filledAny = true;
              } else if (isLastNameBox) {
                input.value = generatedLastName;
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                filledAny = true;
              } else if (isAgeField && (type === 'number' || type === 'text' || input.tagName === 'SELECT')) {
                const randomAge = 30 + Math.floor(Math.random() * 21);
                input.value = randomAge.toString();
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                filledAny = true;
              } else if (type === 'tel' || type === 'number' || combined.includes('phone') || combined.includes('mobile') || (mode === 'find_my_account' && (combined.includes('email') || combined.includes('identify') || type === 'text'))) {
                if (numberToFill) {
                  input.value = numberToFill;
                  input.dispatchEvent(new Event('input', { bubbles: true }));
                  input.dispatchEvent(new Event('change', { bubbles: true }));
                  filledAny = true;
                }
              } else if (type === 'email' || combined.includes('email') || combined.includes('mail')) {
                if (numberToFill) {
                  input.value = 'user_' + numberToFill.slice(-6) + '@gmail.com';
                  input.dispatchEvent(new Event('input', { bubbles: true }));
                  input.dispatchEvent(new Event('change', { bubbles: true }));
                  filledAny = true;
                }
              } else if (type === 'password' || combined.includes('pass') || combined.includes('pwd')) {
                input.value = sharedPassword;
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                filledAny = true;
              } else if (combined.includes('name') && !combined.includes('user')) {
                input.value = generatedFullName;
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                filledAny = true;
              }
            }
          });

          if (filledAny) {
            actionTaken = true;
            statusResult = 'Action executed';
          }

          // 2. If all visible inputs are already filled, look for action buttons to proceed
          if (!actionTaken) {
            const clickKeywords = ['search', 'find account', 'find your account', 'did_submit', 'sign up', 'register', 'continue', 'next', 'submit', 'log in', 'login', 'get started', 'done', 'create', 'ok', 'confirm', 'agree', 'accept', 'খুঁজুন', 'অনুসন্ধান', 'পরবর্তী', 'এগিয়ে যান'];
            const clickableElements = document.querySelectorAll('button, input[type="submit"], input[type="button"], [role="button"], a');
            
            for (let el of clickableElements) {
              const text = (el.innerText || el.value || el.getAttribute('aria-label') || el.name || el.id || '').toLowerCase().trim();
              const isTargetAction = clickKeywords.some(keyword => text === keyword || (text.includes(keyword) && text.length < 30));
              
              if (isTargetAction && el.offsetParent !== null) {
                setTimeout(() => {
                  el.click();
                }, 400);
                actionTaken = true;
                statusResult = 'Action executed';
                break;
              }
            }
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
    onNumberCategorized: (String, Boolean) -> Unit,
    onNumberConsumed: (String) -> Unit
  ) {
    val slotIndex = (slotId - 1).coerceAtLeast(0)
    val assignedNumber = if (serialNumbers.isNotEmpty()) {
      serialNumbers[slotIndex % serialNumbers.size]
    } else {
      ""
    }

    val script = buildSmartAutomationScript(slotIndex, serialNumbers, automationMode)
    webView.evaluateJavascript(script) { result ->
      val resStr = result?.toString() ?: ""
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
