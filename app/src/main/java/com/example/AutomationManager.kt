package com.example

import android.webkit.WebView

object AutomationManager {
  private fun escapeJsString(value: String): String {
    return value
      .replace("\\", "\\\\")
      .replace("'", "\\'")
      .replace("\"", "\\\"")
      .replace("\n", "\\n")
      .replace("\r", "\\r")
      .replace("\u2028", "\\u2028")
      .replace("\u2029", "\\u2029")
  }

  /**
   * Generates advanced recursive multi-step automation script based on selected mode:
   * - FIND_MY_ACCOUNT: Searches and checks if an existing account is associated with the phone number.
   * - CREATE_ACCOUNT: Fills registration/creation details (name, password, random age 30-50).
   * Uses a Native Value Setter + character-by-character keystroke engine so React/SPA sites
   * reliably capture every typed character, verifies fillable fields are populated first,
   * and clicks only the highest-priority valid action button.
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

    val safeNumber = escapeJsString(assignedNumber)
    val safePassword = escapeJsString(configuredPassword)
    val modeName = escapeJsString(automationMode.id)

    // Generate authentic country-specific First Name and Last Name based on the assigned phone number
    val (countryFirstName, countryLastName) = CountryNameEngine.generateNamesForNumber(assignedNumber)
    val safeFirstName = escapeJsString(countryFirstName)
    val safeLastName = escapeJsString(countryLastName)

    return """
      (function() {
        try {
          const numberToFill = '$safeNumber';
          const sharedPassword = '$safePassword';
          const mode = '$modeName';
          const generatedFirstName = '$safeFirstName';
          const generatedLastName = '$safeLastName';
          const generatedFullName = '$safeFirstName $safeLastName';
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

          // Strict visibility helper (skips hidden, zero-size, opacity:0, display:none elements)
          function isElementVisible(el) {
            if (!el) return false;
            try {
              const style = window.getComputedStyle(el);
              if (!style || style.display === 'none' || style.visibility === 'hidden' || parseFloat(style.opacity || '1') === 0) {
                return false;
              }
              const rect = el.getBoundingClientRect();
              if (rect.width <= 0 || rect.height <= 0) return false;
              if (el.offsetParent === null && style.position !== 'fixed' && style.position !== 'sticky') {
                return false;
              }
              return true;
            } catch (e) {
              return el.offsetParent !== null;
            }
          }

          // Native Value Setter bypasses React/Vue/SPA overridden value descriptors and resets _valueTracker
          function setNativeValue(element, value) {
            const proto = element.tagName === 'TEXTAREA'
              ? window.HTMLTextAreaElement && window.HTMLTextAreaElement.prototype
              : element.tagName === 'SELECT'
                ? window.HTMLSelectElement && window.HTMLSelectElement.prototype
                : window.HTMLInputElement && window.HTMLInputElement.prototype;
            const descriptor = proto ? Object.getOwnPropertyDescriptor(proto, 'value') : null;
            const previousValue = element.value;

            if (descriptor && descriptor.set) {
              descriptor.set.call(element, value);
            } else {
              element.value = value;
            }

            if (element._valueTracker && typeof element._valueTracker.setValue === 'function') {
              try {
                element._valueTracker.setValue(previousValue);
              } catch (e) {}
            }
          }

          function keyCodeNameForChar(ch) {
            if (ch >= 'a' && ch <= 'z') return 'Key' + ch.toUpperCase();
            if (ch >= 'A' && ch <= 'Z') return 'Key' + ch;
            if (ch >= '0' && ch <= '9') return 'Digit' + ch;
            if (ch === ' ') return 'Space';
            if (ch === '@') return 'Digit2';
            if (ch === '.') return 'Period';
            if (ch === '-') return 'Minus';
            if (ch === '+') return 'Equal';
            if (ch === '_') return 'Minus';
            return 'Unidentified';
          }

          // Synthetic Keystroke + Native Value Setter Typing Engine
          // Types character-by-character so React/Meta/SPA frameworks capture every keystroke reliably
          function simulateKeystrokeType(element, text) {
            if (!element || text === undefined || text === null) return false;
            const targetText = String(text);
            if (targetText.length === 0) return false;

            try {
              element.focus();
              element.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }));
              element.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, cancelable: true }));
              element.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));

              // Clear existing value cleanly via native setter
              if (element.value && element.value.length > 0) {
                setNativeValue(element, '');
                element.dispatchEvent(new Event('input', { bubbles: true }));
              }

              let typedSoFar = '';
              for (let i = 0; i < targetText.length; i++) {
                const ch = targetText[i];
                const codeNum = ch.charCodeAt(0);
                const codeStr = keyCodeNameForChar(ch);
                typedSoFar += ch;

                // 1. keydown
                element.dispatchEvent(new KeyboardEvent('keydown', {
                  key: ch,
                  code: codeStr,
                  which: codeNum,
                  keyCode: codeNum,
                  charCode: codeNum,
                  bubbles: true,
                  cancelable: true
                }));

                // 2. keypress
                element.dispatchEvent(new KeyboardEvent('keypress', {
                  key: ch,
                  code: codeStr,
                  which: codeNum,
                  keyCode: codeNum,
                  charCode: codeNum,
                  bubbles: true,
                  cancelable: true
                }));

                // 3. beforeinput (used by modern editors and Bloks)
                try {
                  element.dispatchEvent(new InputEvent('beforeinput', {
                    data: ch,
                    inputType: 'insertText',
                    bubbles: true,
                    cancelable: true
                  }));
                } catch (e) {}

                // 4. Native Value Setter guarantees React/SPA state tracks every typed character
                setNativeValue(element, typedSoFar);

                // 5. input event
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

                // 6. keyup
                element.dispatchEvent(new KeyboardEvent('keyup', {
                  key: ch,
                  code: codeStr,
                  which: codeNum,
                  keyCode: codeNum,
                  charCode: codeNum,
                  bubbles: true,
                  cancelable: true
                }));
              }

              // Safety verify: if site reverted or truncated value, enforce once via native setter + change
              if ((element.value || '') !== targetText) {
                setNativeValue(element, targetText);
                try {
                  element.dispatchEvent(new InputEvent('input', {
                    data: targetText,
                    inputType: 'insertText',
                    bubbles: true,
                    cancelable: false
                  }));
                } catch (e) {
                  element.dispatchEvent(new Event('input', { bubbles: true }));
                }
              }

              element.dispatchEvent(new Event('change', { bubbles: true }));
              element.dispatchEvent(new FocusEvent('focusout', { bubbles: true }));
              element.blur();
              return (element.value || '').trim().length > 0;
            } catch (err) {
              setNativeValue(element, targetText);
              element.dispatchEvent(new Event('input', { bubbles: true }));
              element.dispatchEvent(new Event('change', { bubbles: true }));
              return (element.value || '').trim().length > 0;
            }
          }

          function getFieldHintText(input) {
            const name = (input.name || '').toLowerCase();
            const id = (input.id || '').toLowerCase();
            const placeholder = (input.placeholder || '').toLowerCase();
            const aria = (input.getAttribute('aria-label') || '').toLowerCase();
            const autocomplete = (input.getAttribute('autocomplete') || '').toLowerCase();
            let labelText = '';
            try {
              if (input.id) {
                const escapedId = (window.CSS && CSS.escape) ? CSS.escape(input.id) : input.id;
                const explicitLabel = document.querySelector('label[for="' + escapedId + '"]');
                if (explicitLabel && explicitLabel.innerText) {
                  labelText += ' ' + explicitLabel.innerText.toLowerCase();
                }
              }
              const wrappingLabel = input.closest('label');
              if (wrappingLabel && wrappingLabel.innerText && wrappingLabel.innerText.length < 60) {
                labelText += ' ' + wrappingLabel.innerText.toLowerCase();
              }
              const labelledBy = input.getAttribute('aria-labelledby');
              if (labelledBy) {
                labelledBy.split(/\s+/).forEach(lid => {
                  const node = document.getElementById(lid);
                  if (node && node.innerText) labelText += ' ' + node.innerText.toLowerCase();
                });
              }
              // Only include direct parent text if it is a small wrapper containing just this input
              const parent = input.parentElement;
              if (parent && parent.querySelectorAll('input, textarea, select').length === 1) {
                const pt = (parent.innerText || '').trim().toLowerCase();
                if (pt.length > 0 && pt.length <= 45) {
                  labelText += ' ' + pt;
                }
              }
            } catch (e) {}
            return [name, id, placeholder, aria, autocomplete, labelText].join(' ').trim();
          }

          function selectAgeOption(selectEl, targetAge) {
            if (!selectEl || !selectEl.options || selectEl.options.length === 0) return false;
            const currentYear = new Date().getFullYear();
            const targetYear = currentYear - targetAge;
            let chosenValue = null;

            for (let i = 0; i < selectEl.options.length; i++) {
              const opt = selectEl.options[i];
              if (opt.disabled) continue;
              const val = String(opt.value || '').trim();
              const txt = String(opt.text || '').trim();
              if (val === String(targetYear) || txt === String(targetYear)) {
                chosenValue = opt.value;
                break;
              }
            }

            if (chosenValue === null) {
              for (let i = 0; i < selectEl.options.length; i++) {
                const opt = selectEl.options[i];
                if (opt.disabled) continue;
                const val = String(opt.value || '').trim();
                const txt = String(opt.text || '').trim();
                if (val === String(targetAge) || txt === String(targetAge)) {
                  chosenValue = opt.value;
                  break;
                }
              }
            }

            if (chosenValue === null) {
              // Pick a valid non-placeholder option (safe fallback for day/month selects)
              const hint = getFieldHintText(selectEl);
              if (hint.includes('month') || hint.includes('day') || hint.includes('year')) {
                const validOpts = Array.from(selectEl.options).filter(o => !o.disabled && String(o.value || '').trim() !== '');
                if (validOpts.length > 0) {
                  const pick = hint.includes('year')
                    ? validOpts.find(o => {
                        const y = parseInt(o.value || o.text, 10);
                        return !isNaN(y) && y >= currentYear - 50 && y <= currentYear - 25;
                      }) || validOpts[Math.min(Math.floor(validOpts.length / 2), validOpts.length - 1)]
                    : validOpts[Math.floor(Math.random() * Math.min(validOpts.length, 12))];
                  if (pick) chosenValue = pick.value;
                }
              }
            }

            if (chosenValue !== null) {
              setNativeValue(selectEl, chosenValue);
              selectEl.dispatchEvent(new Event('input', { bubbles: true }));
              selectEl.dispatchEvent(new Event('change', { bubbles: true }));
              return String(selectEl.value || '').trim() !== '';
            }
            return false;
          }

          function classifyField(input) {
            const type = (input.type || '').toLowerCase();
            const name = (input.name || '').toLowerCase();
            const id = (input.id || '').toLowerCase();
            const placeholder = (input.placeholder || '').toLowerCase();
            const aria = (input.getAttribute('aria-label') || '').toLowerCase();
            const combined = getFieldHintText(input);

            const isFirstNameBox = name === 'firstname' || name === 'fname' || name === 'fn' || name === 'first_name' ||
              combined.includes('first name') || combined.includes('firstname') || combined.includes('given-name') ||
              combined.includes('given name') || combined.includes('fname') || combined.includes('f_name') ||
              placeholder.includes('প্রথম') || placeholder.includes('पहला') || placeholder.includes('الاسم الأول') ||
              aria.includes('first') || combined.includes('nombre') || combined.includes('prénom') ||
              combined.includes('vorname') || combined.includes('nama depan');

            const isLastNameBox = name === 'lastname' || name === 'lname' || name === 'ln' || name === 'last_name' ||
              name === 'surname' || combined.includes('last name') || combined.includes('lastname') ||
              combined.includes('family-name') || combined.includes('family name') || combined.includes('surname') ||
              combined.includes('lname') || combined.includes('l_name') || placeholder.includes('পদবি') ||
              placeholder.includes('শেষ') || placeholder.includes('উপাখ্য়া') || placeholder.includes('उपनाम') ||
              placeholder.includes('اسم العائلة') || placeholder.includes('اسم الشهرة') || aria.includes('last') ||
              combined.includes('apellido') || combined.includes('nom de famille') || combined.includes('nachname') ||
              combined.includes('nama belakang');

            const isAgeField = name.includes('age') || id.includes('age') ||
              name.includes('birthday') || id.includes('birthday') ||
              name === 'birthday_day' || name === 'birthday_month' || name === 'birthday_year' ||
              combined.includes('birthday') || combined.includes('birth year') || combined.includes('birth date') ||
              combined.includes('how old') || combined.includes('your age') ||
              (input.tagName === 'SELECT' && (combined.includes('day') || combined.includes('month') || combined.includes('year')));

            const isPhoneField = type === 'tel' ||
              name.includes('phone') || name.includes('mobile') || name === 'reg_email__' ||
              combined.includes('phone') || combined.includes('mobile') || combined.includes('whatsapp') ||
              (mode === 'find_my_account' && (type === 'text' || type === 'number' || combined.includes('email') || combined.includes('identify')));

            const isPasswordField = type === 'password' || name.includes('pass') || name.includes('pwd') ||
              combined.includes('password') || combined.includes('পাসওয়ার্ড');

            const isEmailField = type === 'email' || (combined.includes('email') && !isPhoneField);

            const isGenericNameField = !isFirstNameBox && !isLastNameBox &&
              combined.includes('name') && !combined.includes('username') && !combined.includes('user name') && !combined.includes('user_name');

            if (isFirstNameBox) return 'first_name';
            if (isLastNameBox) return 'last_name';
            if (isAgeField && (type === 'number' || type === 'text' || type === 'date' || input.tagName === 'SELECT')) return 'age';
            if (isPasswordField) return 'password';
            if (isPhoneField || type === 'number') return 'phone';
            if (isEmailField) return 'email';
            if (isGenericNameField) return 'full_name';
            return 'unknown';
          }

          // 1. Scan visible editable fields, type into empty ones via Native Value Setter,
          //    and track whether any fillable required field remains empty.
          const inputs = Array.from(document.querySelectorAll('input, textarea, select'));
          const skipTypes = new Set(['hidden', 'submit', 'button', 'image', 'reset', 'checkbox', 'radio', 'file', 'range', 'color']);
          let filledAny = false;
          let missingRequiredField = false;
          const touchedForms = new Set();

          inputs.forEach(input => {
            const type = (input.type || '').toLowerCase();
            if (skipTypes.has(type) || input.disabled || input.readOnly) return;
            if (!isElementVisible(input)) return;

            const fieldKind = classifyField(input);
            if (fieldKind === 'unknown') {
              if (input.required && (!input.value || input.value.trim() === '')) {
                missingRequiredField = true;
              }
              return;
            }

            if (input.form) touchedForms.add(input.form);

            const isEmpty = !input.value || String(input.value).trim() === '';
            if (!isEmpty) return;

            let didFill = false;
            if (fieldKind === 'first_name') {
              didFill = simulateKeystrokeType(input, generatedFirstName);
            } else if (fieldKind === 'last_name') {
              didFill = simulateKeystrokeType(input, generatedLastName);
            } else if (fieldKind === 'age') {
              const randomAge = 30 + Math.floor(Math.random() * 21);
              if (input.tagName === 'SELECT') {
                didFill = selectAgeOption(input, randomAge);
              } else if (type === 'date') {
                const birthYear = new Date().getFullYear() - randomAge;
                didFill = simulateKeystrokeType(input, birthYear + '-06-15');
              } else {
                didFill = simulateKeystrokeType(input, String(randomAge));
              }
            } else if (fieldKind === 'phone') {
              if (numberToFill) {
                const phoneValue = type === 'number' ? numberToFill.replace(/\D/g, '') : numberToFill;
                if (phoneValue) {
                  didFill = simulateKeystrokeType(input, phoneValue);
                }
              }
            } else if (fieldKind === 'email') {
              if (numberToFill) {
                didFill = simulateKeystrokeType(input, 'user_' + numberToFill.replace(/\D/g, '').slice(-6) + '@gmail.com');
              }
            } else if (fieldKind === 'password') {
              if (sharedPassword && sharedPassword.trim() !== '') {
                didFill = simulateKeystrokeType(input, sharedPassword);
              }
            } else if (fieldKind === 'full_name') {
              didFill = simulateKeystrokeType(input, generatedFullName);
            }

            if (didFill) {
              filledAny = true;
            } else if (fieldKind !== 'unknown') {
              // Required/target field could not be populated yet (e.g. password not set or input rejected value)
              missingRequiredField = true;
            }
          });

          if (filledAny) {
            statusResult = 'Action executed';
          }

          // Strict Fill-Before-Click gate: never click submit/next if any known target/required box is still empty
          if (missingRequiredField) {
            return filledAny ? 'Action executed' : 'Waiting for fields';
          }

          // 2. Precision scored Button Selector (only visible, enabled action buttons)
          const excludedKeywords = [
            'cancel', 'back', 'previous', 'close', 'dismiss', 'not now', 'skip',
            'help', 'learn more', 'privacy', 'terms', 'cookie', 'forgot', 'forgotten',
            'switch account', 'change', 'edit', 'show password', 'hide password',
            'clear', 'remove', 'delete', 'menu', 'language', 'log out', 'logout',
            'বাতিল', 'পিছনে', 'সাহায্য', 'ভুলে গেছেন'
          ];

          const modePrimaryKeywords = mode === 'find_my_account'
            ? ['search', 'find account', 'find your account', 'did_submit', 'continue', 'next', 'submit', 'খুঁজুন', 'অনুসন্ধান', 'بحث', 'بحث عن حسابك', 'खोजें']
            : mode === 'create_account'
              ? ['sign up', 'create account', 'create new account', 'register', 'next', 'continue', 'get started', 'agree', 'accept', 'confirm', 'submit', 'done', 'create', 'নিবন্ধন', 'পরবর্তী', 'এগিয়ে যান', 'চালিয়ে যান', 'إنشاء', 'تسجيل', 'التالي', 'متابعة']
              : ['submit', 'continue', 'next', 'search', 'sign up', 'register', 'log in', 'login', 'get started', 'confirm', 'agree', 'accept', 'done', 'ok', 'পরবর্তী', 'অনুসন্ধান', 'খুঁজুন', 'এগিয়ে যান', 'চালিয়ে যান'];

          function getButtonText(el) {
            return (el.innerText || el.textContent || el.value || el.getAttribute('aria-label') || el.name || el.id || '')
              .replace(/\s+/g, ' ')
              .toLowerCase()
              .trim();
          }

          function findBestActionButton() {
            const candidates = Array.from(document.querySelectorAll('button, input[type="submit"], input[type="button"], [role="button"], a[role="button"]'));
            const now = Date.now();
            let bestEl = null;
            let bestScore = -1;

            for (const el of candidates) {
              if (!isElementVisible(el)) continue;
              if (el.disabled || el.getAttribute('aria-disabled') === 'true') continue;

              const lastClick = parseInt(el.getAttribute('data-sxfb-last-click') || '0', 10);
              if (now - lastClick < 1200) continue;

              const tag = (el.tagName || '').toLowerCase();
              const type = (el.type || '').toLowerCase();
              const nameAttr = (el.name || '').toLowerCase();
              const idAttr = (el.id || '').toLowerCase();
              const text = getButtonText(el);

              if (text.length > 42) continue;

              // Skip cancel/back/forgot/etc. unless explicitly type="submit"
              const isSubmitType = (tag === 'button' && type === 'submit') || (tag === 'input' && type === 'submit') || nameAttr === 'did_submit' || idAttr === 'did_submit';
              const isExcluded = excludedKeywords.some(k => text === k || (text.includes(k) && !isSubmitType));
              if (isExcluded) continue;

              let score = 0;

              if (isSubmitType) {
                score += 60;
              } else if (tag === 'button' || (tag === 'input' && type === 'button')) {
                score += 25;
              } else if (el.getAttribute('role') === 'button') {
                score += 20;
              }

              // Strong bonus if button belongs to the same <form> we just typed into
              if (touchedForms.size > 0 && el.form && touchedForms.has(el.form)) {
                score += 45;
              } else if (touchedForms.size > 0 && isSubmitType) {
                score += 10;
              }

              let matchedKeyword = false;
              for (let idx = 0; idx < modePrimaryKeywords.length; idx++) {
                const kw = modePrimaryKeywords[idx];
                if (text === kw || nameAttr === kw || idAttr === kw) {
                  score += 50 - Math.min(idx * 2, 20);
                  matchedKeyword = true;
                  break;
                } else if (text.includes(kw) && text.length < 30) {
                  score += 30 - Math.min(idx, 12);
                  matchedKeyword = true;
                  break;
                }
              }

              // Require either an explicit submit button or a matching action keyword
              if (!isSubmitType && !matchedKeyword) continue;

              if (score > bestScore) {
                bestScore = score;
                bestEl = el;
              }
            }

            return bestEl;
          }

          const targetButton = findBestActionButton();
          let clickedButton = false;

          if (targetButton) {
            targetButton.setAttribute('data-sxfb-last-click', String(Date.now()));
            setTimeout(() => {
              try {
                if (targetButton.scrollIntoView) {
                  targetButton.scrollIntoView({ block: 'center', behavior: 'instant' });
                }
                if (typeof targetButton.focus === 'function') targetButton.focus();
                if (window.PointerEvent) {
                  targetButton.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true, cancelable: true }));
                }
                targetButton.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }));
                if (window.PointerEvent) {
                  targetButton.dispatchEvent(new PointerEvent('pointerup', { bubbles: true, cancelable: true }));
                }
                targetButton.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, cancelable: true }));
                targetButton.click();
              } catch (e) {
                try { targetButton.click(); } catch (err) {}
              }
            }, filledAny ? 350 : 180);
            clickedButton = true;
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
