package com.example

import android.os.SystemClock
import android.view.MotionEvent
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
    configuredPassword: String = "",
    startUrl: String = ""
  ): String {
    val assignedNumber = if (serialNumbers.isNotEmpty()) {
      serialNumbers[slotIndex % serialNumbers.size]
    } else {
      ""
    }

    val safeNumber = escapeJsString(assignedNumber)
    val safePassword = escapeJsString(configuredPassword)
    val modeName = escapeJsString(automationMode.id)
    val safeStartUrl = escapeJsString(startUrl)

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
          const configuredStartUrl = '$safeStartUrl';
          const generatedFirstName = '$safeFirstName';
          const generatedLastName = '$safeLastName';
          const generatedFullName = '$safeFirstName $safeLastName';
          let statusResult = 'Idle';

          const bodyText = (document.body ? document.body.innerText : '').toLowerCase();
          const currentUrl = window.location.href.toLowerCase();

          const isAgeStepPage =
            bodyText.includes('how old are you') ||
            bodyText.includes('enter your real age') ||
            bodyText.includes('enter your age') ||
            bodyText.includes('your real age') ||
            bodyText.includes('what is your age') ||
            bodyText.includes('what\'s your age') ||
            bodyText.includes('কত বছর') ||
            bodyText.includes('বয়স লিখুন') ||
            bodyText.includes('বয়স লিখুন');

          const isOnRegPage =
            currentUrl.includes('/reg') ||
            currentUrl.includes('/r.php') ||
            currentUrl.includes('signup') ||
            bodyText.includes('join facebook') ||
            bodyText.includes('what\'s your name') ||
            isAgeStepPage ||
            bodyText.includes('create a password');

          // Check page indicators for existing account or no account
          const hasAlreadyExistsMsg =
            bodyText.includes('already an account') ||
            bodyText.includes('account already exists') ||
            bodyText.includes('already associated with an account') ||
            bodyText.includes('already registered') ||
            bodyText.includes('another account is using') ||
            bodyText.includes('ইতিমধ্যে একটি অ্যাকাউন্ট');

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
            bodyText.includes('কোড পাঠান') ||
            currentUrl.includes('/recover/') ||
            currentUrl.includes('/select_account/') ||
            (currentUrl.includes('identify') && !bodyText.includes('find your account') && !bodyText.includes('please enter your email') && !bodyText.includes('please enter your mobile') && document.querySelector('input[type="password"]') !== null) ||
            (mode === 'find_my_account' && bodyText.includes('পাসওয়ার্ড'));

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
            const returnUrl = configuredStartUrl || (window.location.origin + window.location.pathname + window.location.search);
            if (hasAccountFoundMsg) {
              statusResult = 'Account found';
              setTimeout(() => {
                if (returnUrl) window.location.href = returnUrl;
              }, 1000);
              return statusResult;
            } else if (hasNoAccountMsg) {
              statusResult = 'No account';
              setTimeout(() => {
                if (returnUrl) window.location.href = returnUrl;
              }, 1000);
              return statusResult;
            }
          } else if (mode === 'create_account') {
            // Never abort registration just because a password step or login link appears
            if (hasAlreadyExistsMsg) {
              statusResult = 'Account found';
              return statusResult;
            }
          } else {
            if (hasAccountFoundMsg && !isOnRegPage && !bodyText.includes('registration')) {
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
              return true;
            } catch (e) {
              return el.offsetParent !== null;
            }
          }

          function getButtonText(el) {
            return (el.innerText || el.textContent || el.value || el.getAttribute('aria-label') || el.name || el.id || '')
              .replace(/\s+/g, ' ')
              .toLowerCase()
              .trim();
          }

          function promoteClickableAncestor(el) {
            if (!el) return el;
            let curr = el;
            for (let depth = 0; depth < 3 && curr && curr !== document.body; depth++) {
              const tag = (curr.tagName || '').toLowerCase();
              const role = (curr.getAttribute ? (curr.getAttribute('role') || '') : '').toLowerCase();
              if (tag === 'button' || tag === 'input' || tag === 'a' || role === 'button' || (curr.getAttribute && curr.getAttribute('tabindex') === '0')) {
                return curr;
              }
              curr = curr.parentElement;
            }
            return el;
          }

          function clickElementSafely(el, delayMs) {
            if (!el) return false;
            const target = promoteClickableAncestor(el);
            const btnPrev = parseInt((el.getAttribute && el.getAttribute('data-sxfb-click-count')) || '0', 10) || 0;
            const targetPrev = parseInt((target.getAttribute && target.getAttribute('data-sxfb-click-count')) || '0', 10) || 0;
            const prevCount = Math.max(btnPrev, targetPrev);
            const ts = String(Date.now());
            if (el.setAttribute) {
              el.setAttribute('data-sxfb-last-click', ts);
              el.setAttribute('data-sxfb-click-count', String(prevCount + 1));
            }
            if (target.setAttribute && target !== el) {
              target.setAttribute('data-sxfb-last-click', ts);
              target.setAttribute('data-sxfb-click-count', String(prevCount + 1));
            }
            setTimeout(() => {
              try {
                if (target.scrollIntoView) {
                  target.scrollIntoView({ block: 'center', behavior: 'instant' });
                }
                if (typeof target.focus === 'function') target.focus();

                // Dispatch touch + pointer + mouse sequence for Meta WebLite / Bloks listeners
                try {
                  if (typeof window.TouchEvent === 'function' && typeof window.Touch === 'function') {
                    const rect = target.getBoundingClientRect ? target.getBoundingClientRect() : { left: 0, top: 0, width: 10, height: 10 };
                    const touchObj = new window.Touch({
                      identifier: Date.now(),
                      target: target,
                      clientX: rect.left + rect.width / 2,
                      clientY: rect.top + rect.height / 2
                    });
                    target.dispatchEvent(new window.TouchEvent('touchstart', { touches: [touchObj], targetTouches: [touchObj], changedTouches: [touchObj], bubbles: true, cancelable: true }));
                    target.dispatchEvent(new window.TouchEvent('touchend', { touches: [], targetTouches: [], changedTouches: [touchObj], bubbles: true, cancelable: true }));
                  }
                } catch (te) {}

                if (window.PointerEvent) {
                  target.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true, cancelable: true }));
                }
                target.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }));
                if (window.PointerEvent) {
                  target.dispatchEvent(new PointerEvent('pointerup', { bubbles: true, cancelable: true }));
                }
                target.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, cancelable: true }));
                target.click();
                // If clicking a promoted wrapper didn't match inner handler, also tap inner span/div once
                if (target !== el && typeof el.click === 'function' && prevCount >= 1) {
                  el.click();
                }
              } catch (e) {
                try { target.click(); } catch (err) {}
              }
            }, delayMs);
            return true;
          }

          // 0. Priority-0 Smart Dialog / Popup / Message Handler
          // Detects confirmation dialogs (e.g. "You're setting your birthday..." Cancel / OK),
          // backdrop-wrapped cards WITHOUT role="dialog", standalone Cancel/OK pairs,
          // cookie/terms prompts, retryable error popups, and app-upsell overlays.
          function findActiveDialogs() {
            const found = [];
            const seen = new Set();
            const addIfValid = (el, baseBoost) => {
              if (!el || seen.has(el) || el === document.body || el === document.documentElement) return;
              if (!isElementVisible(el)) return;
              const txt = (el.innerText || el.textContent || '').trim();
              if (!txt || txt.length < 2) return;
              seen.add(el);
              let z = 0;
              try {
                const parsedZ = parseInt(window.getComputedStyle(el).zIndex || '0', 10);
                if (!isNaN(parsedZ)) z = parsedZ;
              } catch (e) {}
              const rect = el.getBoundingClientRect();
              const area = rect.width * rect.height;
              found.push({ el, z, area, boost: baseBoost });
            };

            const semanticDialogs = document.querySelectorAll(
              '[role="dialog"], [role="alertdialog"], [aria-modal="true"], dialog[open], [data-sigil*="dialog" i], [data-sigil*="popup" i]'
            );
            semanticDialogs.forEach(el => addIfValid(el, 1000));

            if (found.length === 0) {
              const styledModals = document.querySelectorAll(
                '[class*="modal" i], [class*="dialog" i], [class*="popup" i], [id*="dialog" i], [id*="modal" i]'
              );
              styledModals.forEach(el => {
                if (!isElementVisible(el)) return;
                const rect = el.getBoundingClientRect();
                if (rect.width >= 160 && rect.height >= 60 && rect.height <= window.innerHeight * 0.96) {
                  addIfValid(el, 500);
                }
              });
            }

            // Detect full-screen fixed/absolute backdrops (including z-index: auto stacking contexts)
            if (found.length === 0) {
              const allNodes = Array.from(document.querySelectorAll('div, section, aside'));
              const vpArea = Math.max(1, window.innerWidth * window.innerHeight);
              for (const el of allNodes) {
                if (!isElementVisible(el)) continue;
                let style;
                try { style = window.getComputedStyle(el); } catch (e) { continue; }
                if (style.position !== 'fixed' && style.position !== 'absolute') continue;
                const rect = el.getBoundingClientRect();
                const area = rect.width * rect.height;
                const txt = (el.innerText || el.textContent || '').toLowerCase();
                if (!txt || txt.length > 900) continue;
                const hasActionPair =
                  (txt.includes('ok') && txt.includes('cancel')) ||
                  (txt.includes('okay') && txt.includes('cancel')) ||
                  (txt.includes('confirm') && txt.includes('cancel')) ||
                  (txt.includes('yes') && txt.includes('no')) ||
                  (txt.includes('agree') && (txt.includes('cancel') || txt.includes('decline'))) ||
                  txt.includes('setting your birthday') ||
                  txt.includes('confirm your birthday') ||
                  txt.includes('you\'re setting') ||
                  txt.includes('are you sure') ||
                  txt.includes('try again') ||
                  txt.includes('not now') ||
                  txt.includes('allow all') ||
                  txt.includes('accept all');
                if (!hasActionPair) continue;

                if (area <= vpArea * 0.95 && rect.width >= 160 && rect.height >= 70) {
                  addIfValid(el, 320);
                } else {
                  const childList = Array.from(el.querySelectorAll('div, section'));
                  for (const child of childList) {
                    if (!isElementVisible(child)) continue;
                    const cr = child.getBoundingClientRect();
                    const ct = (child.innerText || child.textContent || '').toLowerCase();
                    if (cr.width >= 160 && cr.height >= 70 && (cr.width * cr.height) <= vpArea * 0.85 &&
                        ((ct.includes('ok') && ct.includes('cancel')) || ct.includes('setting your birthday') || ct.includes('confirm') || ct.includes('try again') || ct.includes('not now'))) {
                      addIfValid(child, 300);
                    }
                  }
                  if (found.length === 0) addIfValid(el, 220);
                }
              }
            }

            // Final fallback: detect ANY compact parent container holding Cancel + OK/Confirm/Yes/Agree OR known confirmation text
            if (found.length === 0) {
              const allLeaves = Array.from(document.querySelectorAll('button, [role="button"], a, span, div'));
              const anchorLeaf = allLeaves.find(node => {
                if (!isElementVisible(node)) return false;
                if (node.children && node.children.length > 1) return false;
                const t = getButtonText(node);
                return t === 'cancel' || t === 'বাতিল' || t === 'decline' || t === 'reject';
              }) || allLeaves.find(node => {
                if (!isElementVisible(node)) return false;
                if (node.children && node.children.length > 1) return false;
                const t = getButtonText(node);
                return t === 'ok' || t === 'okay' || t === 'ঠিক আছে';
              });
              if (anchorLeaf) {
                let container = anchorLeaf.parentElement;
                for (let step = 0; step < 6 && container && container !== document.body; step++) {
                  const ct = (container.innerText || container.textContent || '').toLowerCase();
                  if (ct.length > 0 && ct.length <= 650 &&
                      ((ct.includes('cancel') || ct.includes('বাতিল')) &&
                       (ct.includes('ok') || ct.includes('okay') || ct.includes('confirm') || ct.includes('yes') || ct.includes('agree') || ct.includes('accept') || ct.includes('allow') || ct.includes('continue') || ct.includes('ঠিক আছে')) ||
                       ct.includes('setting your birthday') ||
                       ct.includes('confirm your birthday'))) {
                    addIfValid(container, 200);
                    break;
                  }
                  container = container.parentElement;
                }
              }
            }

            // Sort: highest priority boost, then highest z-index, then smallest focused card
            found.sort((a, b) => {
              if (b.boost !== a.boost) return b.boost - a.boost;
              if (b.z !== a.z) return b.z - a.z;
              return a.area - b.area;
            });
            return found.map(item => item.el);
          }

          function handleActiveDialogOrPopup() {
            const dialogs = findActiveDialogs();
            if (dialogs.length === 0) return 'none';

            const appUpsellPatterns = [
              'open in app', 'open app', 'get the app', 'use the app', 'download the app',
              'install app', 'install the app', 'turn on notifications', 'enable notifications',
              'add to home screen', 'save login info', 'save your login info', 'save password',
              'remember password', 'switch to the app', 'get facebook app', 'use facebook app'
            ];
            const retryErrorPatterns = [
              'something went wrong', 'try again', 'error occurred', 'please try again',
              'network error', 'connection lost', 'session expired', 'couldn\'t connect',
              'could not connect', 'unable to load', 'reload page', 'আবার চেষ্টা করুন'
            ];

            const dismissKeywords = [
              'not now', 'continue in browser', 'continue on web', 'stay on web',
              'no thanks', 'maybe later', 'skip', 'later', 'no', 'dismiss',
              'cancel', 'close', 'এখন নয়', 'পরে', 'না', 'বাতিল'
            ];
            const retryKeywords = [
              'try again', 'retry', 'reload', 'refresh', 'ok', 'continue',
              'আবার চেষ্টা করুন', 'ঠিক আছে', 'চালিয়ে যান', 'إعادة المحاولة'
            ];
            const confirmKeywords = [
              'ok', 'okay', 'confirm', 'yes', 'i agree', 'agree', 'accept all', 'accept',
              'allow all', 'allow', 'got it', 'continue', 'next', 'save', 'proceed',
              'submit', 'done', 'keep going', 'yes, continue', 'use this',
              'ঠিক আছে', 'হ্যাঁ', 'সম্মত', 'নিশ্চিত', 'চালিয়ে যান', 'পরবর্তী', 'এগিয়ে যান',
              'ठीक है', 'हाँ', 'सहमत', 'आगे', 'موافق', 'حسناً', 'نعم', 'متابعة', 'التالي',
              'confirmar', 'aceptar', 'sí', 'd\'accord', 'oui', 'setuju', 'ya', 'lanjut'
            ];
            const negativeKeywords = [
              'cancel', 'no', 'back', 'previous', 'close', 'dismiss', 'decline',
              'reject', 'deny', 'don\'t allow', 'dont allow', 'never', 'learn more',
              'বাতিল', 'না', 'পিছনে', 'रद्द करें', 'إلغاء'
            ];

            const now = Date.now();
            for (const dialog of dialogs) {
              const dialogText = (dialog.innerText || dialog.textContent || '').replace(/\s+/g, ' ').toLowerCase().trim();
              if (!dialogText) continue;

              // Do not auto-dismiss manual verification / OTP / CAPTCHA dialogs blindly or click behind them
              if (dialogText.includes('captcha') || dialogText.includes('verification code') || dialogText.includes('enter the code') || dialogText.includes('confirmation code')) {
                return 'manual';
              }

              const isUpsell = appUpsellPatterns.some(p => dialogText.includes(p));
              const isRetryError = retryErrorPatterns.some(p => dialogText.includes(p));
              const preferredKeywords = isUpsell
                ? dismissKeywords
                : isRetryError
                  ? retryKeywords
                  : confirmKeywords;

              // Collect both semantic interactive buttons and Bloks-style clickable divs/spans
              const rawCandidates = Array.from(dialog.querySelectorAll(
                'button, input[type="submit"], input[type="button"], [role="button"], a, [tabindex], [onclick]'
              ));
              // Fallback: leaf text elements (handles classic m.facebook dialogs where "OK" is a plain span/div)
              if (rawCandidates.length === 0 || !isUpsell) {
                const textNodes = dialog.querySelectorAll('span, div');
                for (const tn of textNodes) {
                  if (tn.children.length === 0) {
                    const t = (tn.textContent || '').replace(/\s+/g, ' ').toLowerCase().trim();
                    if (t.length > 0 && t.length <= 24 && preferredKeywords.includes(t)) {
                      rawCandidates.push(tn);
                    }
                  }
                }
              }

              let bestBtn = null;
              let bestScore = -1;
              for (const btn of rawCandidates) {
                if (!isElementVisible(btn)) continue;
                if (btn.disabled || btn.getAttribute('aria-disabled') === 'true') continue;
                const lastClick = parseInt(btn.getAttribute('data-sxfb-last-click') || '0', 10);
                if (now - lastClick < 1000) continue;

                const txt = getButtonText(btn);
                if (!txt || txt.length > 36) continue;

                if (!isUpsell && negativeKeywords.some(nk => txt === nk || (txt.startsWith(nk + ' ') && txt.length < 20))) {
                  continue;
                }

                let score = -1;
                for (let idx = 0; idx < preferredKeywords.length; idx++) {
                  const kw = preferredKeywords[idx];
                  if (txt === kw) {
                    score = 120 - Math.min(idx * 2, 30);
                    break;
                  } else if (txt.includes(kw) && txt.length <= kw.length + 14) {
                    score = 80 - Math.min(idx * 2, 25);
                    break;
                  }
                }
                if (score < 0) continue;

                const tag = (btn.tagName || '').toLowerCase();
                if (tag === 'button' || (tag === 'input' && (btn.type === 'submit' || btn.type === 'button'))) {
                  score += 20;
                } else if (btn.getAttribute('role') === 'button') {
                  score += 15;
                } else if (tag === 'a') {
                  score += 10;
                }

                if (score > bestScore) {
                  bestScore = score;
                  bestBtn = btn;
                }
              }

              if (bestBtn) {
                const targetBtn = promoteClickableAncestor(bestBtn);
                const prevClicks = Math.max(
                  parseInt((bestBtn.getAttribute && bestBtn.getAttribute('data-sxfb-click-count')) || '0', 10) || 0,
                  parseInt((targetBtn.getAttribute && targetBtn.getAttribute('data-sxfb-click-count')) || '0', 10) || 0
                );
                clickElementSafely(bestBtn, 150);
                // If synthetic JS click didn't dismiss the popup on the first attempt, escalate to a real WebView tap
                if (prevClicks >= 1 && targetBtn.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                  const rect = targetBtn.getBoundingClientRect();
                  if (rect.width > 0 && rect.height > 0) {
                    const nx = Math.max(0.02, Math.min(0.98, (rect.left + rect.width / 2) / window.innerWidth));
                    const ny = Math.max(0.02, Math.min(0.98, (rect.top + rect.height / 2) / window.innerHeight));
                    return 'handled|tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                  }
                }
                return 'handled';
              }
            }

            return 'none';
          }

          const dialogStatus = handleActiveDialogOrPopup();
          if (dialogStatus === 'handled') {
            return 'Dialog handled';
          }
          if (typeof dialogStatus === 'string' && dialogStatus.startsWith('handled|tap:')) {
            return 'Dialog handled|' + dialogStatus.slice('handled|'.length);
          }
          if (dialogStatus === 'manual') {
            return 'Waiting for verification';
          }

          // Do not interrupt active human-paced character-by-character typing
          if (window.__sxfbTypingActive && Date.now() < (window.__sxfbTypingUntil || 0)) {
            return 'Typing...';
          }

          // Select a sensible radio option on choice screens (e.g. Gender screen in Create Account)
          function handleUncheckedRadioGroups() {
            if (mode !== 'create_account' && mode !== 'default') return false;
            const radios = Array.from(document.querySelectorAll('input[type="radio"]')).filter(r => !r.disabled && isElementVisible(r));
            if (radios.length < 2) return false;
            const groups = {};
            for (const r of radios) {
              const gName = r.name || '__default__';
              if (!groups[gName]) groups[gName] = [];
              groups[gName].push(r);
            }
            let selectedAny = false;
            Object.values(groups).forEach(group => {
              if (group.some(r => r.checked)) return;
              // Prefer Female/Male standard option rather than Custom which opens extra inputs
              const preferred = group.find(r => {
                const hint = ((r.value || '') + ' ' + (r.id || '') + ' ' + (r.parentElement ? r.parentElement.innerText : '')).toLowerCase();
                return hint.includes('male') || hint.includes('female') || hint.includes('পুরুষ') || hint.includes('মহিলা');
              }) || group[0];
              if (preferred) {
                clickElementSafely(preferred, 100);
                selectedAny = true;
              }
            });
            return selectedAny;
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

          function dispatchSingleKeystroke(element, ch, typedSoFar) {
            const codeNum = ch.charCodeAt(0);
            const codeStr = keyCodeNameForChar(ch);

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

          // Synthetic Keystroke + Native Value Setter Typing Engine
          function simulateKeystrokeType(element, text) {
            if (!element || text === undefined || text === null) return false;
            const targetText = String(text);
            if (targetText.length === 0) return false;

            try {
              element.focus();
              element.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }));
              element.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, cancelable: true }));
              element.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));

              if (element.value && element.value.length > 0) {
                setNativeValue(element, '');
                element.dispatchEvent(new Event('input', { bubbles: true }));
              }

              let typedSoFar = '';
              for (let i = 0; i < targetText.length; i++) {
                typedSoFar += targetText[i];
                dispatchSingleKeystroke(element, targetText[i], typedSoFar);
              }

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

          // Visible human-paced character-by-character typing queue for First Name, Last Name, Age, Phone, Password, etc.
          function runHumanTypingQueue(queue) {
            if (!queue || queue.length === 0) return false;
            const totalChars = queue.reduce((sum, item) => sum + String(item.text || '').length, 0);
            window.__sxfbTypingActive = true;
            window.__sxfbTypingUntil = Date.now() + Math.max(1500, totalChars * 140 + queue.length * 600);

            function typeNextField(fieldIndex) {
              if (fieldIndex >= queue.length) {
                window.__sxfbTypingActive = false;
                window.__sxfbTypingUntil = 0;
                return;
              }
              const entry = queue[fieldIndex];
              const el = entry.el;
              const targetText = String(entry.text || '');
              if (!el || targetText.length === 0) {
                typeNextField(fieldIndex + 1);
                return;
              }
              try {
                if (el.scrollIntoView) el.scrollIntoView({ block: 'center', behavior: 'instant' });
                el.focus();
                el.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }));
                el.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, cancelable: true }));
                el.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
                if (el.value && String(el.value).length > 0) {
                  setNativeValue(el, '');
                  el.dispatchEvent(new Event('input', { bubbles: true }));
                }
              } catch (e) {}

              let charIndex = 0;
              let typedSoFar = '';
              function typeNextChar() {
                if (charIndex >= targetText.length) {
                  try {
                    if ((el.value || '') !== targetText) {
                      setNativeValue(el, targetText);
                      el.dispatchEvent(new Event('input', { bubbles: true }));
                    }
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                    el.dispatchEvent(new FocusEvent('focusout', { bubbles: true }));
                    el.blur();
                    if (entry.fieldKind === 'age' && el.setAttribute) {
                      el.setAttribute('data-sxfb-age-tried', String(el.value || targetText));
                    }
                  } catch (e) {}
                  if (fieldIndex + 1 < queue.length) {
                    setTimeout(() => typeNextField(fieldIndex + 1), 220);
                  } else {
                    typeNextField(fieldIndex + 1);
                  }
                  return;
                }
                const ch = targetText[charIndex];
                typedSoFar += ch;
                try {
                  dispatchSingleKeystroke(el, ch, typedSoFar);
                } catch (e) {
                  setNativeValue(el, typedSoFar);
                }
                charIndex++;
                const delay = 55 + Math.floor(Math.random() * 45);
                setTimeout(typeNextChar, delay);
              }
              typeNextChar();
            }

            typeNextField(0);
            return true;
          }

          function getFieldHintText(input) {
            const name = (input.name || '').toLowerCase();
            const id = (input.id || '').toLowerCase();
            const placeholder = (input.placeholder || '').toLowerCase();
            const aria = (input.getAttribute('aria-label') || '').toLowerCase();
            const autocomplete = (input.getAttribute('autocomplete') || '').toLowerCase();
            const inputMode = (input.getAttribute('inputmode') || '').toLowerCase();
            const titleAttr = (input.getAttribute('title') || '').toLowerCase();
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
              if (wrappingLabel && wrappingLabel.innerText && wrappingLabel.innerText.length < 80) {
                labelText += ' ' + wrappingLabel.innerText.toLowerCase();
              }
              const refAttrs = ['aria-labelledby', 'aria-describedby'];
              for (const attr of refAttrs) {
                const refs = input.getAttribute(attr);
                if (refs) {
                  refs.split(/\s+/).forEach(rid => {
                    const node = document.getElementById(rid);
                    if (node && (node.innerText || node.textContent)) {
                      labelText += ' ' + (node.innerText || node.textContent).toLowerCase();
                    }
                  });
                }
              }
              // Walk up to 3 single-input wrapper levels to capture floating labels (e.g. Bloks "Age")
              let wrapper = input.parentElement;
              for (let depth = 0; depth < 3 && wrapper && wrapper !== document.body; depth++) {
                if (wrapper.querySelectorAll('input, textarea, select').length !== 1) break;
                const wt = (wrapper.innerText || wrapper.textContent || '').replace(/\s+/g, ' ').trim().toLowerCase();
                if (wt.length > 0 && wt.length <= 90) {
                  labelText += ' ' + wt;
                }
                wrapper = wrapper.parentElement;
              }
            } catch (e) {}
            return [name, id, placeholder, aria, autocomplete, inputMode, titleAttr, labelText].join(' ').trim();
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
            const inputMode = (input.getAttribute('inputmode') || '').toLowerCase();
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

            const isAgeHint = name.includes('age') || id.includes('age') ||
              name.includes('birthday') || id.includes('birthday') ||
              name === 'birthday_day' || name === 'birthday_month' || name === 'birthday_year' ||
              combined.includes('birthday') || combined.includes('birth year') || combined.includes('birth date') ||
              combined.includes('how old') || combined.includes('your age') ||
              combined.includes('real age') || combined.includes('enter your age') ||
              /\bage\b/.test(combined) ||
              combined.includes('বয়স') || combined.includes('বয়স') ||
              combined.includes('उम्र') || combined.includes('आयु') ||
              combined.includes('العمر') || combined.includes('umur') ||
              combined.includes('edad') || combined.includes('âge') ||
              (input.tagName === 'SELECT' && (combined.includes('day') || combined.includes('month') || combined.includes('year')));

            const isPhoneHint = name.includes('phone') || name.includes('mobile') || name === 'reg_email__' ||
              combined.includes('phone') || combined.includes('mobile') || combined.includes('whatsapp');

            const isPasswordField = type === 'password' || name.includes('pass') || name.includes('pwd') ||
              combined.includes('password') || combined.includes('পাসওয়ার্ড');

            const isEmailField = type === 'email' || (combined.includes('email') && !isPhoneHint && type !== 'tel');

            const isGenericNameField = !isFirstNameBox && !isLastNameBox &&
              combined.includes('name') && !combined.includes('username') && !combined.includes('user name') && !combined.includes('user_name');

            const isSearchBox = type === 'search' || (input.getAttribute && input.getAttribute('role') === 'searchbox') ||
              (mode !== 'find_my_account' && combined.includes('search'));

            const isAgeCompatibleType = type === 'number' || type === 'text' || type === 'tel' || type === 'date' || type === '' || input.tagName === 'SELECT';

            if (isFirstNameBox) return 'first_name';
            if (isLastNameBox) return 'last_name';
            if (isAgeHint && isAgeCompatibleType && !isPasswordField && !isPhoneHint) return 'age';
            if (isAgeStepPage && !isPasswordField && !isEmailField && !isGenericNameField && !isPhoneHint && !isSearchBox &&
                (isAgeCompatibleType || inputMode === 'numeric')) {
              return 'age';
            }
            if (isPasswordField) return 'password';
            const isPhoneField = type === 'tel' || isPhoneHint ||
              (mode === 'find_my_account' && (type === 'text' || type === 'number' || combined.includes('email') || combined.includes('identify')));
            if (isPhoneField || type === 'number') return 'phone';
            if (isEmailField) return 'email';
            if (isGenericNameField) return 'full_name';
            return 'unknown';
          }

          // 1. Scan visible editable fields, type into empty ones via Native Value Setter,
          //    and track whether any fillable required/step field remains empty.
          const inputs = Array.from(document.querySelectorAll('input, textarea, select'));
          const skipTypes = new Set(['hidden', 'submit', 'button', 'image', 'reset', 'checkbox', 'radio', 'file', 'range', 'color']);
          const strictEditableTypes = new Set(['', 'text', 'number', 'tel', 'email', 'password']);
          let filledAny = false;
          let missingRequiredField = false;
          const touchedForms = new Set();
          const typingQueue = [];

          inputs.forEach(input => {
            const type = (input.type || '').toLowerCase();
            if (skipTypes.has(type) || input.disabled || input.readOnly) return;
            if (!isElementVisible(input)) return;

            const fieldKind = classifyField(input);
            if (fieldKind === 'unknown') {
              const isEmptyUnknown = !input.value || String(input.value).trim() === '';
              const hintUnknown = getFieldHintText(input);
              const isHeaderSearch = type === 'search' ||
                (input.getAttribute && input.getAttribute('role') === 'searchbox') ||
                (mode !== 'find_my_account' && hintUnknown.includes('search'));
              const isEditableStepInput = input.tagName === 'TEXTAREA' || strictEditableTypes.has(type);
              const isRequiredAttr = Boolean(input.required || (input.getAttribute && input.getAttribute('aria-required') === 'true'));
              if (isEmptyUnknown && (isRequiredAttr || (!isHeaderSearch && isEditableStepInput && (isAgeStepPage || mode === 'create_account' || mode === 'find_my_account')))) {
                missingRequiredField = true;
              }
              return;
            }

            if (input.form) touchedForms.add(input.form);

            const isEmpty = !input.value || String(input.value).trim() === '';
            if (!isEmpty) return;

            if (fieldKind === 'first_name') {
              typingQueue.push({ el: input, text: generatedFirstName });
            } else if (fieldKind === 'last_name') {
              typingQueue.push({ el: input, text: generatedLastName });
            } else if (fieldKind === 'age') {
              const randomAge = 30 + Math.floor(Math.random() * 21);
              if (input.tagName === 'SELECT') {
                if (selectAgeOption(input, randomAge)) filledAny = true;
                else missingRequiredField = true;
              } else if (type === 'date') {
                const birthYear = new Date().getFullYear() - randomAge;
                typingQueue.push({ el: input, text: birthYear + '-06-15', fieldKind: 'age' });
              } else {
                typingQueue.push({ el: input, text: String(randomAge), fieldKind: 'age' });
              }
            } else if (fieldKind === 'phone') {
              if (numberToFill) {
                const phoneValue = type === 'number' ? numberToFill.replace(/\D/g, '') : numberToFill;
                if (phoneValue) typingQueue.push({ el: input, text: phoneValue });
                else missingRequiredField = true;
              } else {
                missingRequiredField = true;
              }
            } else if (fieldKind === 'email') {
              if (numberToFill) {
                typingQueue.push({ el: input, text: 'user_' + numberToFill.replace(/\D/g, '').slice(-6) + '@gmail.com' });
              } else {
                missingRequiredField = true;
              }
            } else if (fieldKind === 'password') {
              if (mode === 'find_my_account') {
                // Ignore header login password bars on desktop identify pages
                return;
              }
              if (sharedPassword && sharedPassword.trim() !== '') {
                typingQueue.push({ el: input, text: sharedPassword });
              } else {
                missingRequiredField = true;
              }
            } else if (fieldKind === 'full_name') {
              typingQueue.push({ el: input, text: generatedFullName });
            }
          });

          // 2. Smart inline validation/error recovery before clicking Next/Submit
          if (mode === 'create_account' && typingQueue.length === 0 && !filledAny && (
            bodyText.includes('too young') ||
            bodyText.includes('valid age') ||
            bodyText.includes('real age') ||
            bodyText.includes('enter your real age') ||
            bodyText.includes('enter your age') ||
            bodyText.includes('real birthday') ||
            bodyText.includes('wrong age') ||
            bodyText.includes('বয়স') ||
            bodyText.includes('বয়স')
          )) {
            const ageInput = inputs.find(inp => !skipTypes.has((inp.type || '').toLowerCase()) && !inp.disabled && !inp.readOnly && isElementVisible(inp) && classifyField(inp) === 'age');
            const alreadyTriedVal = ageInput && ageInput.getAttribute ? ageInput.getAttribute('data-sxfb-age-tried') : null;
            if (ageInput && ageInput.tagName !== 'SELECT' && (!alreadyTriedVal || alreadyTriedVal !== String(ageInput.value || ''))) {
              const retryAge = 30 + Math.floor(Math.random() * 18);
              typingQueue.push({ el: ageInput, text: String(retryAge), fieldKind: 'age' });
            }
          }

          if (typingQueue.length > 0) {
            runHumanTypingQueue(typingQueue);
            // If all queued fields are already non-empty (e.g. synchronous timer environment), allow proceeding safely
            const allPopulatedNow = typingQueue.every(item => item.el && String(item.el.value || '').trim().length > 0);
            if (!allPopulatedNow) {
              return 'Typing...';
            }
            filledAny = true;
            if (window.__sxfbTypingActive) {
              return 'Typing...';
            }
          }

          if (filledAny) {
            statusResult = 'Action executed';
          } else if (handleUncheckedRadioGroups()) {
            statusResult = 'Action executed';
            return statusResult;
          }

          // Strict Fill-Before-Click gate: never click submit/next if any known target/required box is still empty
          if (missingRequiredField) {
            return filledAny ? 'Action executed' : 'Waiting for fields';
          }

          // 3. Precision scored Button Selector (supports semantic buttons AND Meta WebLite non-button CTAs)
          const excludedKeywords = [
            'cancel', 'back', 'previous', 'close', 'dismiss', 'not now', 'skip',
            'help', 'learn more', 'privacy', 'terms', 'cookie', 'forgot', 'forgotten',
            'switch account', 'change', 'edit', 'show password', 'hide password',
            'clear', 'remove', 'delete', 'menu', 'language', 'log out', 'logout',
            'use date of birth', 'use email', 'already have a profile', 'already have an account',
            'বাতিল', 'পিছনে', 'সাহায্য', 'ভুলে গেছেন'
          ];
          if (mode === 'create_account') {
            excludedKeywords.push('log in', 'login', 'sign in', 'find your account', 'find my account');
          } else if (mode === 'find_my_account') {
            excludedKeywords.push('log in', 'login', 'sign in', 'create new account', 'create account', 'sign up');
          }

          const modePrimaryKeywords = mode === 'find_my_account'
            ? ['search', 'find account', 'find your account', 'did_submit', 'continue', 'next', 'ok', 'okay', 'confirm', 'yes', 'try again', 'retry', 'submit', 'allow all', 'accept all', 'got it', 'খুঁজুন', 'অনুসন্ধান', 'ঠিক আছে', 'আবার চেষ্টা করুন', 'بحث', 'بحث عن حسابك', 'खोजें']
            : mode === 'create_account'
              ? ['next', 'continue', 'sign up', 'create account', 'create new account', 'register', 'ok', 'okay', 'confirm', 'yes', 'i agree', 'agree', 'accept all', 'accept', 'allow all', 'allow', 'got it', 'get started', 'save', 'proceed', 'try again', 'retry', 'submit', 'done', 'create', 'use mobile number', 'use phone number', 'নিবন্ধন', 'পরবর্তী', 'এগিয়ে যান', 'চালিয়ে যান', 'ঠিক আছে', 'সম্মত', 'হ্যাঁ', 'إنشاء', 'تسجيل', 'التالي', 'متابعة', 'موافق', 'حسناً']
              : ['submit', 'continue', 'next', 'ok', 'okay', 'confirm', 'yes', 'search', 'sign up', 'register', 'log in', 'login', 'get started', 'i agree', 'agree', 'accept all', 'accept', 'allow all', 'allow', 'got it', 'save', 'proceed', 'try again', 'retry', 'done', 'পরবর্তী', 'অনুসন্ধান', 'খুঁজুন', 'এগিয়ে যান', 'চালিয়ে যান', 'ঠিক আছে'];

          function findBestActionButton() {
            const candidateSet = new Set(Array.from(document.querySelectorAll(
              'button, input[type="submit"], input[type="button"], [role="button"], a[role="button"], [tabindex="0"], [onclick]'
            )));

            // Meta WebLite fallback: also check visible leaf div/span/a elements with exact primary CTA text
            const extraLeaves = document.querySelectorAll('div, span, a');
            for (const leaf of extraLeaves) {
              if (leaf.children && leaf.children.length > 0) continue;
              const t = getButtonText(leaf);
              if (t && t.length <= 24 && modePrimaryKeywords.includes(t)) {
                candidateSet.add(promoteClickableAncestor(leaf));
              }
            }

            const now = Date.now();
            let bestEl = null;
            let bestScore = -1;

            for (const el of candidateSet) {
              if (!isElementVisible(el)) continue;
              if (el.disabled || (el.getAttribute && el.getAttribute('aria-disabled') === 'true')) continue;

              const lastClick = parseInt((el.getAttribute && el.getAttribute('data-sxfb-last-click')) || '0', 10);
              if (now - lastClick < 1000) continue;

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
                score += 30;
              } else if (el.getAttribute && el.getAttribute('role') === 'button') {
                score += 24;
              } else if (el.getAttribute && el.getAttribute('tabindex') === '0') {
                score += 18;
              } else if (tag === 'a') {
                score += 10;
              } else {
                score += 8;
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
            const clickCount = parseInt((targetButton.getAttribute && targetButton.getAttribute('data-sxfb-click-count')) || '0', 10) || 0;
            clickElementSafely(targetButton, filledAny ? 350 : 150);
            clickedButton = true;

            // If repeated clicks on Next/Submit didn't advance the page, also press Enter on the last visible input
            if (clickCount >= 2) {
              const visibleInput = inputs.find(inp => !skipTypes.has((inp.type || '').toLowerCase()) && isElementVisible(inp) && inp.value && String(inp.value).trim() !== '');
              if (visibleInput) {
                setTimeout(() => {
                  try {
                    visibleInput.focus();
                    visibleInput.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true }));
                    visibleInput.dispatchEvent(new KeyboardEvent('keypress', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true }));
                    visibleInput.dispatchEvent(new KeyboardEvent('keyup', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true }));
                  } catch (e) {}
                }, 420);
              }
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
    startUrl: String = "",
    onNumberCategorized: (String, Boolean) -> Unit,
    onNumberConsumed: (String) -> Unit
  ) {
    val slotIndex = (slotId - 1).coerceAtLeast(0)
    val assignedNumber = if (serialNumbers.isNotEmpty()) {
      serialNumbers[slotIndex % serialNumbers.size]
    } else {
      ""
    }

    val script = buildSmartAutomationScript(
      slotIndex = slotIndex,
      serialNumbers = serialNumbers,
      automationMode = automationMode,
      configuredPassword = configuredPassword,
      startUrl = startUrl
    )
    webView.evaluateJavascript(script) { result ->
      val raw = result ?: ""
      val resStr = raw.trim('"')
      if (resStr.startsWith("Dialog handled|tap:")) {
        val coords = resStr.removePrefix("Dialog handled|tap:").split(",")
        val normX = coords.getOrNull(0)?.toFloatOrNull()
        val normY = coords.getOrNull(1)?.toFloatOrNull()
        if (normX != null && normY != null) {
          dispatchRealWebViewTap(webView, normX, normY)
        }
      }
      if (!assignedNumber.isBlank()) {
        if (resStr.contains("Account found")) {
          onNumberCategorized(assignedNumber, true)
          onNumberConsumed(assignedNumber)
        } else if (resStr.contains("No account")) {
          onNumberCategorized(assignedNumber, false)
          onNumberConsumed(assignedNumber)
        }
      }
    }
  }

  private fun dispatchRealWebViewTap(webView: WebView, normX: Float, normY: Float) {
    if (normX !in 0f..1f || normY !in 0f..1f) return
    webView.post {
      try {
        val w = webView.width
        val h = webView.height
        if (w <= 0 || h <= 0) return@post
        val x = normX * w
        val y = normY * h
        val downTime = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val upEvent = MotionEvent.obtain(downTime, downTime + 55L, MotionEvent.ACTION_UP, x, y, 0)
        webView.dispatchTouchEvent(downEvent)
        webView.postDelayed({
          try {
            webView.dispatchTouchEvent(upEvent)
          } catch (_: Throwable) {
          } finally {
            downEvent.recycle()
            upEvent.recycle()
          }
        }, 55L)
      } catch (_: Throwable) {
      }
    }
  }
}
