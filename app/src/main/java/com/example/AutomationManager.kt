package com.example

import android.os.SystemClock
import android.view.MotionEvent
import android.webkit.WebView
import java.util.Collections
import java.util.WeakHashMap

object AutomationManager {
  private val syntheticTouchWebViews: MutableSet<WebView> =
    Collections.newSetFromMap(WeakHashMap())

  fun isDispatchingSyntheticTouch(webView: WebView): Boolean {
    return syntheticTouchWebViews.contains(webView)
  }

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
   * - CREATE_ACCOUNT: Fills registration/creation details (name, birthday dropdowns/age, gender, contact, password).
   * Supports both Windows PC keyboard simulation (Desktop mode) and mobile character-by-character typing.
   *
   * IMPORTANT FOR FUTURE AI MODELS / DEVELOPERS:
   * Read `/AUTOMATION_FLOW_GUIDE.md` (project root) and `AutomationFlowSpec.kt` (same package)
   * before editing automation, Website & View selection, or WebView touch handling.
   * Core invariants:
   * 1. Never hardcode or override URLs inside Select Mode or START; URLs come from `WebsiteUrlDialog` (`activeUrl`).
   * 2. Keep human-paced visible letter-by-letter typing (Windows PC Shift/Tab in Desktop; mobile cadence in Mobile).
   * 3. Never fight manual user scroll/tap inside WebViews (5s touch yield + smartScrollIntoView guard).
   * 4. Handle Mobile Gender rows (random Female/Male + Next), Age error recovery (no loop), and OK confirmation popups.
   */
  fun buildSmartAutomationScript(
    slotIndex: Int,
    serialNumbers: List<String>,
    automationMode: AutomationMode,
    configuredPassword: String = "",
    startUrl: String = "",
    isDesktopMode: Boolean = false,
    activeLanguage: AppLanguage? = null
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

    val pack = AutomationLanguagePack.resolvePack(activeLanguage)
    val jsAgeStep = AutomationLanguagePack.toJsArray(pack.ageStep)
    val jsAlreadyExists = AutomationLanguagePack.toJsArray(pack.alreadyExists)
    val jsAccountFound = AutomationLanguagePack.toJsArray(pack.accountFound)
    val jsNoAccount = AutomationLanguagePack.toJsArray(pack.noAccount)
    val jsOtpWait = AutomationLanguagePack.toJsArray(pack.otpWait)
    val jsDialogCues = AutomationLanguagePack.toJsArray(pack.dialogCues)
    val jsAppUpsell = AutomationLanguagePack.toJsArray(pack.appUpsell)
    val jsRetryErrors = AutomationLanguagePack.toJsArray(pack.retryErrors)
    val jsDismissKw = AutomationLanguagePack.toJsArray(pack.dismiss)
    val jsRetryKw = AutomationLanguagePack.toJsArray(pack.retry)
    val jsConfirmKw = AutomationLanguagePack.toJsArray(pack.confirm)
    val jsNegativeKw = AutomationLanguagePack.toJsArray(pack.negative)
    val jsExcludedActions = AutomationLanguagePack.toJsArray(pack.excludedActions)
    val jsCreateExcludeExtra = AutomationLanguagePack.toJsArray(pack.createExcludeExtra)
    val jsFindExcludeExtra = AutomationLanguagePack.toJsArray(pack.findExcludeExtra)
    val jsCreatePrimaryKw = AutomationLanguagePack.toJsArray(pack.createPrimary)
    val jsFindPrimaryKw = AutomationLanguagePack.toJsArray(pack.findPrimary)
    val jsSwitchMobileCta = AutomationLanguagePack.toJsArray(pack.switchMobile)
    val jsGenderScreen = AutomationLanguagePack.toJsArray(pack.genderScreen)
    val jsFemaleLabels = AutomationLanguagePack.toJsArray(pack.female)
    val jsMaleLabels = AutomationLanguagePack.toJsArray(pack.male)
    val jsGenderSkipCustom = AutomationLanguagePack.toJsArray(pack.genderSkipCustom)
    val jsFirstNameKw = AutomationLanguagePack.toJsArray(pack.firstName)
    val jsLastNameKw = AutomationLanguagePack.toJsArray(pack.lastName)
    val jsPasswordKw = AutomationLanguagePack.toJsArray(pack.password)
    val jsPhoneKw = AutomationLanguagePack.toJsArray(pack.phone)
    val jsEmailKw = AutomationLanguagePack.toJsArray(pack.email)
    val jsDropdownMonth = AutomationLanguagePack.toJsArray(pack.monthHint)
    val jsDropdownDay = AutomationLanguagePack.toJsArray(pack.dayHint)
    val jsDropdownYear = AutomationLanguagePack.toJsArray(pack.yearHint)
    val jsMonthSamples = AutomationLanguagePack.toJsArray(pack.monthSamples)
    val jsNamePolicyErrors = AutomationLanguagePack.toJsArray(pack.namePolicyErrors)
    val jsSmsDelivery = AutomationLanguagePack.toJsArray(pack.smsDelivery)
    val jsWhatsappDelivery = AutomationLanguagePack.toJsArray(pack.whatsappDelivery)
    val jsFindEntryKw = AutomationLanguagePack.toJsArray(pack.findEntry)
    val jsTryAnotherWayKw = AutomationLanguagePack.toJsArray(pack.tryAnotherWay)
    val jsChooseAccountKw = AutomationLanguagePack.toJsArray(pack.chooseAccount)
    val jsRegPageCues = AutomationLanguagePack.toJsArray(pack.regPageCues)
    val jsBirthdayConfirmCues = AutomationLanguagePack.toJsArray(pack.birthdayConfirmCues)
    val jsGenderErrorCues = AutomationLanguagePack.toJsArray(pack.genderErrorCues)

    return """
      (function() {
        try {
          const numberToFill = '$safeNumber';
          const sharedPassword = '$safePassword';
          const mode = '$modeName';
          const configuredStartUrl = '$safeStartUrl';
          const isDesktopMode = ${if (isDesktopMode) "true" else "false"};
          const windowsKeyboard = isDesktopMode;
          const generatedFirstName = '$safeFirstName';
          const generatedLastName = '$safeLastName';
          const generatedFullName = '$safeFirstName $safeLastName';
          let statusResult = 'Idle';

          const lpAgeStep = $jsAgeStep;
          const lpAlreadyExists = $jsAlreadyExists;
          const lpAccountFound = $jsAccountFound;
          const lpNoAccount = $jsNoAccount;
          const lpOtpWait = $jsOtpWait;
          const lpDialogCues = $jsDialogCues;
          const lpAppUpsell = $jsAppUpsell;
          const lpRetryErrors = $jsRetryErrors;
          const lpDismissKw = $jsDismissKw;
          const lpRetryKw = $jsRetryKw;
          const lpConfirmKw = $jsConfirmKw;
          const lpNegativeKw = $jsNegativeKw;
          const lpExcludedActions = $jsExcludedActions;
          const lpCreateExcludeExtra = $jsCreateExcludeExtra;
          const lpFindExcludeExtra = $jsFindExcludeExtra;
          const lpCreatePrimaryKw = $jsCreatePrimaryKw;
          const lpFindPrimaryKw = $jsFindPrimaryKw;
          const lpSwitchMobileCta = $jsSwitchMobileCta;
          const lpGenderScreen = $jsGenderScreen;
          const lpFemaleLabels = $jsFemaleLabels;
          const lpMaleLabels = $jsMaleLabels;
          const lpGenderSkipCustom = $jsGenderSkipCustom;
          const lpFirstNameKw = $jsFirstNameKw;
          const lpLastNameKw = $jsLastNameKw;
          const lpPasswordKw = $jsPasswordKw;
          const lpPhoneKw = $jsPhoneKw;
          const lpEmailKw = $jsEmailKw;
          const lpDropdownMonth = $jsDropdownMonth;
          const lpDropdownDay = $jsDropdownDay;
          const lpDropdownYear = $jsDropdownYear;
          const lpMonthSamples = $jsMonthSamples;
          const lpNamePolicyErrors = $jsNamePolicyErrors;
          const lpSmsDelivery = $jsSmsDelivery;
          const lpWhatsappDelivery = $jsWhatsappDelivery;
          const lpFindEntryKw = $jsFindEntryKw;
          const lpTryAnotherWayKw = $jsTryAnotherWayKw;
          const lpChooseAccountKw = $jsChooseAccountKw;
          const lpRegPageCues = $jsRegPageCues;
          const lpBirthdayConfirmCues = $jsBirthdayConfirmCues;
          const lpGenderErrorCues = $jsGenderErrorCues;

          function normalizeText(str) {
            if (!str) return '';
            let s = String(str);
            try {
              if (typeof s.normalize === 'function') s = s.normalize('NFC');
            } catch (e) {}
            // Fix Turkish dotted capital İ -> "i\u0307" produced by JS toLowerCase()
            return s.replace(/\s+/g, ' ').toLowerCase().replace(/i\u0307/g, 'i').trim();
          }

          function isShortAscii(kw) {
            return kw && kw.length <= 3 && /^[a-z0-9]+$/i.test(kw);
          }

          function isShortSpacedNonAscii(kw) {
            if (!kw || kw.length > 2) return false;
            if (/^[a-z0-9]+$/i.test(kw)) return false;
            // CJK, Kana, Hangul, Thai, Myanmar, and Khmer do not separate words with spaces
            return !/[\u3040-\u30ff\u3400-\u9fff\uac00-\ud7af\u0e00-\u0e7f\u1000-\u109f\u1780-\u17ff]/.test(kw);
          }

          function escapeRegExp(str) {
            return String(str).replace(/[.*+?^${'$'}()|[\]\\]/g, '\\$&');
          }

          function matchesToken(text, kw) {
            if (!text || !kw) return false;
            const normText = normalizeText(text);
            const normKw = normalizeText(kw);
            if (!normText || !normKw) return false;
            if (normText === normKw) return true;
            if (isShortAscii(normKw)) {
              const re = new RegExp('(^|[^a-z0-9])' + escapeRegExp(normKw) + '([^a-z0-9]|$)', 'i');
              return re.test(normText);
            }
            if (isShortSpacedNonAscii(normKw)) {
              try {
                const re = new RegExp('(^|[^\\p{L}\\p{M}\\p{N}])' + escapeRegExp(normKw) + '([^\\p{L}\\p{M}\\p{N}]|$)', 'iu');
                return re.test(normText);
              } catch (e) {
                const sep = '[\\s.,;:!?()\\[\\]{}"\'\\/\\-·•]';
                const re = new RegExp('(^|' + sep + ')' + escapeRegExp(normKw) + '(' + sep + '|$)');
                return re.test(normText);
              }
            }
            return normText.includes(normKw);
          }

          function hasAnyToken(text, list) {
            if (!text || !list) return false;
            for (let i = 0; i < list.length; i++) {
              if (matchesToken(text, list[i])) return true;
            }
            return false;
          }

          function matchesButtonPhrase(txt, kw) {
            if (!txt || !kw) return false;
            const normTxt = normalizeText(txt);
            const normKw = normalizeText(kw);
            if (!normTxt || !normKw) return false;
            if (normTxt === normKw) return true;
            if (isShortAscii(normKw)) {
              return normTxt.length <= 20 && matchesToken(normTxt, normKw);
            }
            return matchesToken(normTxt, normKw) && normTxt.length <= normKw.length + 20;
          }

          // Track manual user scroll/touch inside the page so automation never fights the user
          if (!window.__sxfbScrollGuardInstalled) {
            window.__sxfbScrollGuardInstalled = true;
            const markUserGesture = () => { window.__sxfbUserScrolledAt = Date.now(); };
            try {
              window.addEventListener('touchstart', markUserGesture, { passive: true, capture: true });
              window.addEventListener('touchmove', markUserGesture, { passive: true, capture: true });
              window.addEventListener('wheel', markUserGesture, { passive: true, capture: true });
            } catch (e) {}
          }

          function isUserRecentlyInteracting() {
            return (Date.now() - (window.__sxfbUserScrolledAt || 0)) < 3500;
          }

          function smartScrollIntoView(el) {
            if (!el || typeof el.scrollIntoView !== 'function') return;
            if (isUserRecentlyInteracting()) return;
            try {
              const rect = el.getBoundingClientRect();
              const vh = window.innerHeight || 800;
              if (rect.top < 12 || rect.bottom > vh - 12) {
                el.scrollIntoView({ block: 'center', behavior: 'smooth' });
              }
            } catch (e) {}
          }

          const bodyText = normalizeText(document.body ? document.body.innerText : '');
          const currentUrl = window.location.href.toLowerCase();

          const isAgeStepPage =
            /\bage\b/.test(bodyText) ||
            hasAnyToken(bodyText, lpAgeStep);

          const isOnRegPage =
            currentUrl.includes('/reg') ||
            currentUrl.includes('/r.php') ||
            currentUrl.includes('signup') ||
            isAgeStepPage ||
            hasAnyToken(bodyText, lpRegPageCues);

          // Check page indicators for existing account or no account across all supported languages
          const hasAlreadyExistsMsg = hasAnyToken(bodyText, lpAlreadyExists);

          const hasNonHeaderPasswordInput = Array.from(document.querySelectorAll('input[type="password"]'))
            .some(p => {
              const f = p.form;
              return !f || (!f.querySelector('input[name="email"]') && !f.id.includes('login_form'));
            });

          const hasAccountFoundMsg =
            hasAnyToken(bodyText, lpAccountFound) ||
            currentUrl.includes('/recover/') ||
            currentUrl.includes('/select_account/') ||
            (currentUrl.includes('identify') && !bodyText.includes('find your account') && !hasAnyToken(bodyText, lpFindEntryKw) && !bodyText.includes('please enter your email') && !bodyText.includes('please enter your mobile') && hasNonHeaderPasswordInput);

          const hasNoAccountMsg =
            hasAnyToken(bodyText, lpNoAccount) ||
            (bodyText.includes('no account') && !hasAnyToken(bodyText, ['is this your account', 'this is my account']));

          const returnUrl = configuredStartUrl || (window.location.origin + window.location.pathname + window.location.search);
          if (window.__sxfbLastLoggedUrl === currentUrl && (Date.now() - (window.__sxfbLastLoggedAt || 0)) < 5000) {
            return 'Reloading...';
          }

          if (mode === 'find_my_account') {
            if (hasAccountFoundMsg) {
              window.__sxfbLastLoggedUrl = currentUrl;
              window.__sxfbLastLoggedAt = Date.now();
              statusResult = 'Account found';
              setTimeout(() => {
                if (returnUrl) window.location.href = returnUrl;
              }, 900);
              return statusResult;
            } else if (hasNoAccountMsg) {
              window.__sxfbLastLoggedUrl = currentUrl;
              window.__sxfbLastLoggedAt = Date.now();
              statusResult = 'No account';
              setTimeout(() => {
                if (returnUrl) window.location.href = returnUrl;
              }, 900);
              return statusResult;
            }
          } else if (mode === 'create_account') {
            // Never abort registration just because a password step or login link appears
            if (hasAlreadyExistsMsg) {
              window.__sxfbLastLoggedUrl = currentUrl;
              window.__sxfbLastLoggedAt = Date.now();
              statusResult = 'Account found';
              setTimeout(() => {
                if (returnUrl) window.location.href = returnUrl;
              }, 900);
              return statusResult;
            }
          } else if (mode === 'pc_clone') {
            const hasOtpInput = Boolean(document.querySelector('input[autocomplete="one-time-code"], input[inputmode="numeric"][maxlength="6"], input[inputmode="numeric"][maxlength="8"], input[name*="code"], input[name="n"]'));
            const hasDeliveryChoices = Boolean(
              document.querySelector('input[type="radio"], [role="radio"], .option-title, [class*="option-title" i]') &&
              hasAnyToken(bodyText, lpSmsDelivery)
            );
            const isRecoveryUrl =
              currentUrl.includes('recover') ||
              currentUrl.includes('checkpoint') ||
              currentUrl.includes('code') ||
              currentUrl.includes('confirm');
            const isIdentifyInputUrl = currentUrl.includes('/login/identify');
            const isCodeSentScreen =
              !isIdentifyInputUrl &&
              isRecoveryUrl &&
              (hasOtpInput || (hasAnyToken(bodyText, lpOtpWait) && !hasDeliveryChoices));
            if (isCodeSentScreen) {
              window.__sxfbLastLoggedUrl = currentUrl;
              window.__sxfbLastLoggedAt = Date.now();
              statusResult = 'Account found';
              setTimeout(() => {
                if (returnUrl) window.location.href = returnUrl;
              }, 1200);
              return statusResult;
            } else if (hasNoAccountMsg) {
              window.__sxfbLastLoggedUrl = currentUrl;
              window.__sxfbLastLoggedAt = Date.now();
              statusResult = 'No account';
              setTimeout(() => {
                if (returnUrl) window.location.href = returnUrl;
              }, 900);
              return statusResult;
            }
          } else {
            if (hasAccountFoundMsg && !isOnRegPage && !bodyText.includes('registration')) {
              window.__sxfbLastLoggedUrl = currentUrl;
              window.__sxfbLastLoggedAt = Date.now();
              statusResult = 'Account found';
              setTimeout(() => {
                if (returnUrl) window.location.href = returnUrl;
              }, 900);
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
            return normalizeText(el.innerText || el.textContent || el.value || el.getAttribute('aria-label') || el.name || el.id || '');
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
                smartScrollIntoView(target);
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
          function isDialogCandidateUsable(el) {
            if (!el || !isElementVisible(el)) return false;
            try {
              if (el.getAttribute && el.getAttribute('aria-hidden') === 'true') return false;
              const rect = el.getBoundingClientRect();
              const vw = window.innerWidth || 390;
              const vh = window.innerHeight || 844;
              if (rect.right <= 0 || rect.left >= vw || rect.bottom <= 0 || rect.top >= vh) return false;
              const txt = (el.innerText || el.textContent || '').replace(/\s+/g, ' ').toLowerCase().trim();
              if (!txt || txt.length < 2) return false;
              const hasDialogCue =
                hasAnyToken(txt, lpDialogCues) ||
                hasAnyToken(txt, lpConfirmKw) ||
                hasAnyToken(txt, lpNegativeKw) ||
                hasAnyToken(txt, lpOtpWait);
              return hasDialogCue;
            } catch (e) {
              return true;
            }
          }

          function findActiveDialogs() {
            const found = [];
            const seen = new Set();
            const addIfValid = (el, baseBoost) => {
              if (!el || seen.has(el) || el === document.body || el === document.documentElement) return;
              if (!isDialogCandidateUsable(el)) return;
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
                if (rect.width >= 150 && rect.height >= 60 && rect.height <= window.innerHeight * 0.96) {
                  addIfValid(el, 500);
                }
              });
            }

            // Detect full-screen fixed/absolute backdrops (including z-index: auto stacking contexts)
            if (found.length === 0) {
              const allNodes = Array.from(document.querySelectorAll('div, section, aside'));
              const vpArea = Math.max(1, (window.innerWidth || 390) * (window.innerHeight || 844));
              for (const el of allNodes) {
                if (!isElementVisible(el)) continue;
                let style;
                try { style = window.getComputedStyle(el); } catch (e) { continue; }
                if (style.position !== 'fixed' && style.position !== 'absolute') continue;
                const rect = el.getBoundingClientRect();
                const area = rect.width * rect.height;
                const txt = (el.innerText || el.textContent || '').toLowerCase();
                if (!txt || txt.length > 1600) continue;
                const hasActionPair =
                  (hasAnyToken(txt, lpConfirmKw) && hasAnyToken(txt, lpNegativeKw)) ||
                  hasAnyToken(txt, lpRetryErrors) ||
                  hasAnyToken(txt, lpDismissKw) ||
                  hasAnyToken(txt, lpBirthdayConfirmCues);
                if (!hasActionPair) continue;

                if (area <= vpArea * 0.95 && rect.width >= 160 && rect.height >= 70) {
                  addIfValid(el, 320);
                } else {
                  const childList = Array.from(el.querySelectorAll('div, section'));
                  for (const child of childList) {
                    if (!isElementVisible(child)) continue;
                    const cr = child.getBoundingClientRect();
                    const ct = (child.innerText || child.textContent || '').toLowerCase();
                    if (cr.width >= 150 && cr.height >= 65 && (cr.width * cr.height) <= vpArea * 0.88 &&
                        ((hasAnyToken(ct, lpConfirmKw) && hasAnyToken(ct, lpNegativeKw)) ||
                         hasAnyToken(ct, lpBirthdayConfirmCues) ||
                         hasAnyToken(ct, lpRetryErrors) ||
                         hasAnyToken(ct, lpDismissKw))) {
                      addIfValid(child, 300);
                    }
                  }
                  if (found.length === 0) addIfValid(el, 220);
                }
              }
            }

            // Final fallback: detect ANY compact parent container (up to 14 Bloks wrapper levels) holding Cancel + OK/Confirm OR birthday popup text
            if (found.length === 0) {
              const allLeaves = Array.from(document.querySelectorAll('button, [role="button"], a, span, div'));
              const anchorLeaf = allLeaves.find(node => {
                if (!isElementVisible(node)) return false;
                if (node.children && node.children.length > 1) return false;
                const t = getButtonText(node);
                return t.length <= 24 && hasAnyToken(t, lpNegativeKw);
              }) || allLeaves.find(node => {
                if (!isElementVisible(node)) return false;
                if (node.children && node.children.length > 1) return false;
                const t = getButtonText(node);
                return t.length <= 24 && hasAnyToken(t, lpConfirmKw);
              });
              if (anchorLeaf) {
                let container = anchorLeaf.parentElement;
                let bestCard = null;
                for (let step = 0; step < 14 && container && container !== document.body && container !== document.documentElement; step++) {
                  const ct = (container.innerText || container.textContent || '').toLowerCase();
                  const cr = container.getBoundingClientRect ? container.getBoundingClientRect() : { width: 0, height: 0 };
                  if (ct.length > 0 && ct.length <= 900 && cr.height <= (window.innerHeight || 844) * 0.85 &&
                      ((hasAnyToken(ct, lpNegativeKw) && hasAnyToken(ct, lpConfirmKw)) ||
                       hasAnyToken(ct, lpBirthdayConfirmCues))) {
                    bestCard = container;
                    break;
                  }
                  container = container.parentElement;
                }
                if (bestCard) {
                  addIfValid(bestCard, 250);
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

            const appUpsellPatterns = lpAppUpsell;
            const retryErrorPatterns = lpRetryErrors;
            const dismissKeywords = lpDismissKw;
            const retryKeywords = lpRetryKw;
            const confirmKeywords = lpConfirmKw;
            const negativeKeywords = lpNegativeKw;

            const now = Date.now();
            for (const dialog of dialogs) {
              const dialogText = (dialog.innerText || dialog.textContent || '').replace(/\s+/g, ' ').toLowerCase().trim();
              if (!dialogText) continue;

              // Do not auto-dismiss manual verification / OTP / CAPTCHA dialogs blindly or click behind them
              const hasOtpInput = Boolean(dialog.querySelector('input[autocomplete="one-time-code"], input[inputmode="numeric"][maxlength="6"], input[inputmode="numeric"][maxlength="5"]'));
              if (hasOtpInput || hasAnyToken(dialogText, lpOtpWait)) {
                return 'manual';
              }

              const isUpsell = hasAnyToken(dialogText, appUpsellPatterns);
              const isRetryError = hasAnyToken(dialogText, retryErrorPatterns);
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
                    if (t.length > 0 && t.length <= 28 && preferredKeywords.some(kw => matchesButtonPhrase(t, kw))) {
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
                if (now - lastClick < 700) continue;

                const txt = getButtonText(btn);
                if (!txt || txt.length > 36) continue;

                if (!isUpsell && negativeKeywords.some(nk => txt === nk || (!isShortAscii(nk) && txt.startsWith(nk + ' ') && txt.length < 22))) {
                  continue;
                }

                let score = -1;
                for (let idx = 0; idx < preferredKeywords.length; idx++) {
                  const kw = preferredKeywords[idx];
                  if (txt === kw) {
                    score = 120 - Math.min(idx, 30);
                    break;
                  } else if (matchesButtonPhrase(txt, kw)) {
                    score = 80 - Math.min(idx, 25);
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

              // Structural fallback for semantic dialogs in unseen custom ISO locales: pick rightmost non-negative CTA
              if (!bestBtn && (dialog.getAttribute('role') === 'dialog' || dialog.getAttribute('aria-modal') === 'true' || dialog.tagName === 'DIALOG')) {
                const modalBtns = rawCandidates.filter(b => {
                  if (!isElementVisible(b) || b.disabled) return false;
                  const bt = getButtonText(b);
                  if (!bt || bt.length > 32) return false;
                  const lc = parseInt((b.getAttribute && b.getAttribute('data-sxfb-last-click')) || '0', 10);
                  if (now - lc < 700) return false;
                  return !negativeKeywords.some(nk => bt === nk || matchesToken(bt, nk));
                });
                if (modalBtns.length > 0 && modalBtns.length <= 3) {
                  bestBtn = modalBtns[modalBtns.length - 1];
                }
              }

              if (bestBtn) {
                const targetBtn = promoteClickableAncestor(bestBtn);
                const prevClicks = Math.max(
                  parseInt((bestBtn.getAttribute && bestBtn.getAttribute('data-sxfb-click-count')) || '0', 10) || 0,
                  parseInt((targetBtn.getAttribute && targetBtn.getAttribute('data-sxfb-click-count')) || '0', 10) || 0
                );
                clickElementSafely(bestBtn, 40);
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

          function selectSmsDeliveryOptionIfPresent() {
            if (mode !== 'create_account' && mode !== 'default' && mode !== 'pc_clone') return 'none';

            function isSmsOptionText(txt) {
              const t = normalizeText(txt);
              if (!t || t.length > 84) return false;
              return hasAnyToken(t, lpSmsDelivery) && !hasAnyToken(t, lpWhatsappDelivery);
            }

            function extractOptionHint(el) {
              let labelTxt = '';
              try {
                if (el.id) {
                  const esc = (window.CSS && CSS.escape) ? CSS.escape(el.id) : el.id;
                  const lbl = document.querySelector('label[for="' + esc + '"]');
                  if (lbl) labelTxt += ' ' + (lbl.innerText || lbl.textContent || '');
                }
                const wrapLbl = el.closest && el.closest('label');
                if (wrapLbl) labelTxt += ' ' + (wrapLbl.innerText || wrapLbl.textContent || '');
                if (el.parentElement && el.parentElement.innerText && el.parentElement.innerText.length < 160) {
                  labelTxt += ' ' + el.parentElement.innerText;
                }
                if (el.parentElement && el.parentElement.parentElement && el.parentElement.parentElement.innerText && el.parentElement.parentElement.innerText.length < 160) {
                  labelTxt += ' ' + el.parentElement.parentElement.innerText;
                }
              } catch (e) {}
              return normalizeText((el.value || '') + ' ' + (el.id || '') + ' ' + (el.getAttribute ? (el.getAttribute('aria-label') || '') : '') + ' ' + labelTxt);
            }

            // 1. Native <input type="radio"> groups (even if WhatsApp is pre-checked by default)
            const allRadios = Array.from(document.querySelectorAll('input[type="radio"]')).filter(r => !r.disabled);
            const smsRadio = allRadios.find(r => {
              const visible = isElementVisible(r) || (r.closest && r.closest('label') && isElementVisible(r.closest('label'))) || (r.parentElement && isElementVisible(r.parentElement));
              return visible && isSmsOptionText(extractOptionHint(r));
            });
            if (smsRadio) {
              if (smsRadio.checked) return 'already_selected';
              const clickTarget = (smsRadio.closest && smsRadio.closest('label')) || smsRadio;
              const prevAttempts = parseInt((clickTarget.getAttribute && clickTarget.getAttribute('data-sxfb-sms-clicks')) || '0', 10) || 0;
              if (clickTarget.setAttribute) clickTarget.setAttribute('data-sxfb-sms-clicks', String(prevAttempts + 1));
              smartScrollIntoView(clickTarget);
              try {
                smsRadio.checked = true;
                smsRadio.dispatchEvent(new Event('input', { bubbles: true }));
                smsRadio.dispatchEvent(new Event('change', { bubbles: true }));
              } catch (e) {}
              clickElementSafely(clickTarget, 50);
              if (clickTarget !== smsRadio) clickElementSafely(smsRadio, 80);
              if (prevAttempts >= 1 && clickTarget.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                const r = clickTarget.getBoundingClientRect();
                if (r.width > 0 && r.height > 0) {
                  const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                  const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                  return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                }
              }
              return 'selected';
            }

            // 2. ARIA [role="radio"] options
            const roleRadios = Array.from(document.querySelectorAll('[role="radio"]')).filter(isElementVisible);
            const smsRole = roleRadios.find(el => isSmsOptionText(getButtonText(el) + ' ' + extractOptionHint(el)));
            if (smsRole) {
              if (smsRole.getAttribute('aria-checked') === 'true') return 'already_selected';
              const prevAttempts = parseInt(smsRole.getAttribute('data-sxfb-sms-clicks') || '0', 10) || 0;
              smsRole.setAttribute('data-sxfb-sms-clicks', String(prevAttempts + 1));
              smartScrollIntoView(smsRole);
              clickElementSafely(smsRole, 50);
              if (prevAttempts >= 1 && smsRole.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                const r = smsRole.getBoundingClientRect();
                if (r.width > 0 && r.height > 0) {
                  const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                  const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                  return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                }
              }
              return 'selected';
            }

            // 3. Meta Bloks / .option-title rows ("option-title">Send code via SMS</div>)
            const explicitOptionTitles = Array.from(document.querySelectorAll('.option-title, [class*="option-title" i]')).filter(isElementVisible);
            let smsLeaf = explicitOptionTitles.find(n => isSmsOptionText(n.innerText || n.textContent || ''));
            if (!smsLeaf && (hasAnyToken(bodyText, lpWhatsappDelivery) || (mode === 'pc_clone' && currentUrl.includes('recover')))) {
              const optionNodes = Array.from(document.querySelectorAll('span, div, label, [role="button"], a')).filter(n => {
                if (!isElementVisible(n)) return false;
                if (n.children && n.children.length > 2) return false;
                const t = normalizeText(n.innerText || n.textContent || '');
                return isSmsOptionText(t);
              });
              optionNodes.sort((a, b) => ((a.innerText || a.textContent || '').length) - ((b.innerText || b.textContent || '').length));
              smsLeaf = optionNodes[0] || null;
            }

            if (smsLeaf) {
              let rowTarget = promoteClickableAncestor(smsLeaf);
              if (rowTarget === smsLeaf) {
                let p = smsLeaf.parentElement;
                for (let d = 0; d < 3 && p && p !== document.body && p !== document.documentElement; d++) {
                  if (!isElementVisible(p)) break;
                  const pt = normalizeText(p.innerText || p.textContent || '');
                  const pr = p.getBoundingClientRect ? p.getBoundingClientRect() : { width: 0, height: 0 };
                  if (hasAnyToken(pt, lpWhatsappDelivery)) break;
                  if (pr.height <= 130 && pr.width >= 100) rowTarget = p;
                  p = p.parentElement;
                }
              }

              const alreadyConfirmed =
                rowTarget.getAttribute('data-sxfb-sms-confirmed') === '1' ||
                rowTarget.getAttribute('aria-checked') === 'true' ||
                rowTarget.getAttribute('aria-selected') === 'true' ||
                Boolean(rowTarget.querySelector && rowTarget.querySelector('input[type="radio"]:checked, [aria-checked="true"]'));
              if (alreadyConfirmed) return 'already_selected';

              const prevAttempts = parseInt((rowTarget.getAttribute && rowTarget.getAttribute('data-sxfb-sms-clicks')) || '0', 10) || 0;
              if (rowTarget.setAttribute) rowTarget.setAttribute('data-sxfb-sms-clicks', String(prevAttempts + 1));
              smartScrollIntoView(rowTarget);
              clickElementSafely(rowTarget, 50);
              if (prevAttempts >= 1 && rowTarget.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                if (rowTarget.setAttribute) rowTarget.setAttribute('data-sxfb-sms-confirmed', '1');
                const r = rowTarget.getBoundingClientRect();
                if (r.width > 0 && r.height > 0) {
                  const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                  const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                  return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                }
              }
              return 'selected';
            }

            return 'none';
          }

          function handlePcCloneLoginLandingEntry() {
            if (mode !== 'pc_clone') return 'none';
            if (currentUrl.includes('/login/identify') || currentUrl.includes('/recover/')) return 'none';

            // 1. Prefer explicit <a> href links first (avoids picking an outer wrapper <div>)
            const hrefMatch = Array.from(document.querySelectorAll('a[href]')).find(el => {
              if (!isElementVisible(el)) return false;
              const href = (el.getAttribute && el.getAttribute('href')) || '';
              return href.includes('/login/identify') || href.includes('/recover/initiate') || (href.includes('identify') && !href.includes('help'));
            });

            let entryEl = hrefMatch || null;
            if (!entryEl) {
              const textMatches = Array.from(document.querySelectorAll('a, button, [role="button"], span, div')).filter(el => {
                if (!isElementVisible(el)) return false;
                if (el.children && el.children.length > 2) return false;
                const t = getButtonText(el);
                return t && t.length <= 68 && lpFindEntryKw.some(kw => matchesToken(t, kw));
              });
              // Pick the innermost/shortest match first so wrappers never swallow links
              textMatches.sort((a, b) => getButtonText(a).length - getButtonText(b).length);
              entryEl = textMatches[0] || null;
            }

            if (entryEl) {
              const target = promoteClickableAncestor(entryEl);
              const lastPcClick = parseInt((target.getAttribute && target.getAttribute('data-sxfb-pc-last-click')) || '0', 10) || 0;
              if (Date.now() - lastPcClick < 2500) return 'none';
              if (target.setAttribute) target.setAttribute('data-sxfb-pc-last-click', String(Date.now()));

              smartScrollIntoView(target);
              clickElementSafely(target, 50);

              const href = (target.getAttribute && target.getAttribute('href')) || (entryEl.getAttribute && entryEl.getAttribute('href')) || '';
              if (href && (href.startsWith('http') || href.startsWith('/')) && (!target.getAttribute || target.getAttribute('data-sxfb-pc-nav') !== '1')) {
                if (target.setAttribute) target.setAttribute('data-sxfb-pc-nav', '1');
                setTimeout(() => {
                  try {
                    const dest = href.startsWith('/') ? (window.location.origin + href) : href;
                    if (!window.location.href.includes('identify') && !window.location.href.includes('recover')) {
                      window.location.href = dest;
                    }
                  } catch (e) {}
                }, 300);
              }

              if (target.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                const r = target.getBoundingClientRect();
                if (r.width > 0 && r.height > 0) {
                  const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                  const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                  return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                }
              }
              return 'clicked';
            }
            return 'none';
          }

          function selectAnyAccountIfPresent() {
            if (mode !== 'pc_clone') return 'none';
            const now = Date.now();

            const accountRadios = Array.from(document.querySelectorAll('input[type="radio"][name*="account"], input[type="radio"][id*="account"]')).filter(isElementVisible);
            if (accountRadios.length > 0) {
              if (accountRadios.some(r => r.checked)) return 'already_selected';
              const r = accountRadios[0];
              const target = (r.closest && r.closest('label')) || r;
              const lastPcClick = parseInt((target.getAttribute && target.getAttribute('data-sxfb-pc-last-click')) || '0', 10) || 0;
              if (now - lastPcClick < 2500) return 'none';
              if (target.setAttribute) target.setAttribute('data-sxfb-pc-last-click', String(now));

              smartScrollIntoView(target);
              try {
                r.checked = true;
                r.dispatchEvent(new Event('input', { bubbles: true }));
                r.dispatchEvent(new Event('change', { bubbles: true }));
              } catch (e) {}
              clickElementSafely(target, 50);
              if (target.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                const rect = target.getBoundingClientRect();
                if (rect.width > 0 && rect.height > 0) {
                  const nx = Math.max(0.02, Math.min(0.98, (rect.left + rect.width / 2) / window.innerWidth));
                  const ny = Math.max(0.02, Math.min(0.98, (rect.top + rect.height / 2) / window.innerHeight));
                  return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                }
              }
              return 'clicked';
            }

            let accountCandidates = Array.from(document.querySelectorAll(
              'a[href*="/recover/account"], [data-sigil*="account"], .account_item, [role="button"][data-sigil*="touchable"], li[data-sigil*="account"]'
            )).filter(isElementVisible);

            // Modern React / Bloks account picker fallback (no legacy data-sigil attributes)
            const onChooseAccountScreen = hasAnyToken(bodyText, lpChooseAccountKw) || currentUrl.includes('/select_account/');
            if (accountCandidates.length === 0 && onChooseAccountScreen) {
              const items = Array.from(document.querySelectorAll('[role="button"], a, li, button, div[tabindex="0"]')).filter(el => {
                if (!isElementVisible(el)) return false;
                const t = getButtonText(el);
                if (!t || t.length < 2 || t.length > 90) return false;
                // Exclude action/navigation buttons like Back, Cancel, Try another way, Continue
                if (hasAnyToken(t, lpNegativeKw) || hasAnyToken(t, lpExcludedActions) || hasAnyToken(t, lpTryAnotherWayKw) || hasAnyToken(t, lpFindEntryKw)) {
                  return false;
                }
                const isContinueLike = lpFindPrimaryKw.some(kw => t === kw);
                if (isContinueLike) return false;
                const hasProfileVisual = Boolean(el.querySelector && el.querySelector('img, svg[aria-label], [role="img"]'));
                const sigil = (el.getAttribute && el.getAttribute('data-sigil')) || '';
                return hasProfileVisual || sigil.includes('touchable') || (el.className && String(el.className).includes('account'));
              });
              if (items.length > 0) accountCandidates = items;
            }

            if (accountCandidates.length > 0) {
              const target = promoteClickableAncestor(accountCandidates[0]);
              if (target.getAttribute && target.getAttribute('data-sxfb-account-selected') === '1') {
                return 'already_selected';
              }
              const lastPcClick = parseInt((target.getAttribute && target.getAttribute('data-sxfb-pc-last-click')) || '0', 10) || 0;
              if (now - lastPcClick < 2500) return 'none';
              if (target.setAttribute) {
                target.setAttribute('data-sxfb-pc-last-click', String(now));
                target.setAttribute('data-sxfb-account-selected', '1');
              }

              smartScrollIntoView(target);
              clickElementSafely(target, 50);

              const href = (target.getAttribute && target.getAttribute('href')) || '';
              if (href && (href.startsWith('http') || href.startsWith('/')) && (!target.getAttribute || target.getAttribute('data-sxfb-pc-nav') !== '1')) {
                if (target.setAttribute) target.setAttribute('data-sxfb-pc-nav', '1');
                setTimeout(() => {
                  try {
                    const dest = href.startsWith('/') ? (window.location.origin + href) : href;
                    window.location.href = dest;
                  } catch (e) {}
                }, 350);
              }

              if (target.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                const r = target.getBoundingClientRect();
                if (r.width > 0 && r.height > 0) {
                  const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                  const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                  return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                }
              }
              return 'clicked';
            }

            return 'none';
          }

          function clickTryAnotherWayIfPresent() {
            if (mode !== 'pc_clone') return 'none';
            const candidates = Array.from(document.querySelectorAll('a, button, [role="button"], span, div')).filter(el => {
              if (!isElementVisible(el)) return false;
              const href = (el.getAttribute && el.getAttribute('href')) || '';
              if (href.includes('/recover/extended') || href.includes('/recover/code') || href.includes('another_way')) {
                return true;
              }
              if (el.children && el.children.length > 2) return false;
              const t = getButtonText(el);
              if (!t || t.length > 68) return false;
              return lpTryAnotherWayKw.some(kw => matchesToken(t, kw));
            });

            candidates.sort((a, b) => {
              const aHasHref = Boolean(a.getAttribute && a.getAttribute('href')) ? 0 : 1;
              const bHasHref = Boolean(b.getAttribute && b.getAttribute('href')) ? 0 : 1;
              if (aHasHref !== bHasHref) return aHasHref - bHasHref;
              return getButtonText(a).length - getButtonText(b).length;
            });

            if (candidates.length > 0) {
              const target = promoteClickableAncestor(candidates[0]);
              const lastPcClick = parseInt((target.getAttribute && target.getAttribute('data-sxfb-pc-last-click')) || '0', 10) || 0;
              if (Date.now() - lastPcClick < 2500) return 'none';
              if (target.setAttribute) target.setAttribute('data-sxfb-pc-last-click', String(Date.now()));

              smartScrollIntoView(target);
              clickElementSafely(target, 50);

              const href = (target.getAttribute && target.getAttribute('href')) || (candidates[0].getAttribute && candidates[0].getAttribute('href')) || '';
              if (href && (href.startsWith('http') || href.startsWith('/')) && (!target.getAttribute || target.getAttribute('data-sxfb-pc-nav') !== '1')) {
                if (target.setAttribute) target.setAttribute('data-sxfb-pc-nav', '1');
                setTimeout(() => {
                  try {
                    const dest = href.startsWith('/') ? (window.location.origin + href) : href;
                    if (!window.location.href.includes('extended') && !window.location.href.includes('code')) {
                      window.location.href = dest;
                    }
                  } catch (e) {}
                }, 350);
              }

              if (target.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                const r = target.getBoundingClientRect();
                if (r.width > 0 && r.height > 0) {
                  const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                  const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                  return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                }
              }
              return 'clicked';
            }
            return 'none';
          }

          const smsOptionStatus = selectSmsDeliveryOptionIfPresent();
          if (typeof smsOptionStatus === 'string' && smsOptionStatus.startsWith('tap:')) {
            return 'SmsOption|' + smsOptionStatus;
          }
          if (smsOptionStatus === 'selected') {
            return 'Action executed';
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

          if (mode === 'pc_clone') {
            const entryStatus = handlePcCloneLoginLandingEntry();
            if (typeof entryStatus === 'string' && entryStatus.startsWith('tap:')) {
              return 'Action|' + entryStatus;
            }
            if (entryStatus === 'clicked') {
              return 'Action executed';
            }

            const chooseStatus = selectAnyAccountIfPresent();
            if (typeof chooseStatus === 'string' && chooseStatus.startsWith('tap:')) {
              return 'Action|' + chooseStatus;
            }
            if (chooseStatus === 'clicked') {
              return 'Action executed';
            }

            // Never click "Try another way" once SMS delivery is already selected on this screen -> let Continue run!
            if (smsOptionStatus !== 'already_selected') {
              const anotherWayStatus = clickTryAnotherWayIfPresent();
              if (typeof anotherWayStatus === 'string' && anotherWayStatus.startsWith('tap:')) {
                return 'Action|' + anotherWayStatus;
              }
              if (anotherWayStatus === 'clicked') {
                return 'Action executed';
              }
            }
          }

          // Do not interrupt active human-paced character-by-character typing
          if (window.__sxfbTypingActive && Date.now() < (window.__sxfbTypingUntil || 0)) {
            return 'Typing...';
          }

          // Select Female or Male randomly on Gender / radio screens (handles native radios AND Meta Bloks rows)
          function handleUncheckedRadioGroups() {
            if (mode !== 'create_account' && mode !== 'default') return 'none';

            function isFemaleLabel(txt) {
              const t = (txt || '').replace(/\s+/g, ' ').toLowerCase().trim();
              if (!t) return false;
              return hasAnyToken(t, lpFemaleLabels);
            }
            function isMaleLabel(txt) {
              const t = (txt || '').replace(/\s+/g, ' ').toLowerCase().trim();
              if (!t || isFemaleLabel(t)) return false;
              return hasAnyToken(t, lpMaleLabels);
            }
            function isGenderScreen() {
              return hasAnyToken(bodyText, lpGenderScreen);
            }

            // Helper to extract readable hint for a radio input or row
            function radioHint(r) {
              let labelTxt = '';
              try {
                if (r.id) {
                  const esc = (window.CSS && CSS.escape) ? CSS.escape(r.id) : r.id;
                  const lbl = document.querySelector('label[for="' + esc + '"]');
                  if (lbl) labelTxt += ' ' + (lbl.innerText || lbl.textContent || '');
                }
                const wrapLbl = r.closest && r.closest('label');
                if (wrapLbl) labelTxt += ' ' + (wrapLbl.innerText || wrapLbl.textContent || '');
                if (r.parentElement && r.parentElement.innerText && r.parentElement.innerText.length < 120) {
                  labelTxt += ' ' + r.parentElement.innerText;
                }
                if (r.parentElement && r.parentElement.parentElement && r.parentElement.parentElement.innerText && r.parentElement.parentElement.innerText.length < 120) {
                  labelTxt += ' ' + r.parentElement.parentElement.innerText;
                }
              } catch (e) {}
              return ((r.value || '') + ' ' + (r.id || '') + ' ' + (r.getAttribute ? (r.getAttribute('aria-label') || '') : '') + ' ' + labelTxt)
                .replace(/\s+/g, ' ')
                .toLowerCase()
                .trim();
            }

            // 1. Native <input type="radio"> groups (supports hidden inputs inside visible clickable labels/rows)
            const allRadios = Array.from(document.querySelectorAll('input[type="radio"]')).filter(r => !r.disabled);
            const usableRadios = allRadios.filter(r => {
              if (isElementVisible(r)) return true;
              const lbl = r.closest && r.closest('label');
              if (lbl && isElementVisible(lbl)) return true;
              return r.parentElement && isElementVisible(r.parentElement);
            });
            if (usableRadios.length >= 2) {
              const groups = {};
              for (const r of usableRadios) {
                const gName = r.name || '__default__';
                if (!groups[gName]) groups[gName] = [];
                groups[gName].push(r);
              }
              let acted = 'none';
              Object.values(groups).forEach(group => {
                if (acted !== 'none') return;
                if (group.some(r => r.checked)) return;
                const standardPool = group.filter(r => {
                  const h = radioHint(r);
                  return (isFemaleLabel(h) || isMaleLabel(h)) && !hasAnyToken(h, lpGenderSkipCustom);
                });
                const fallbackPool = group.filter(r => !hasAnyToken(radioHint(r), lpGenderSkipCustom));
                const pool = standardPool.length > 0
                  ? standardPool
                  : (fallbackPool.length >= 2 ? fallbackPool.slice(0, 2) : group.slice(0, Math.min(2, group.length)));
                const chosen = pool[Math.floor(Math.random() * pool.length)];
                if (chosen) {
                  const clickTarget = (chosen.closest && chosen.closest('label')) || chosen;
                  smartScrollIntoView(clickTarget);
                  try {
                    chosen.checked = true;
                    chosen.dispatchEvent(new Event('input', { bubbles: true }));
                    chosen.dispatchEvent(new Event('change', { bubbles: true }));
                  } catch (e) {}
                  clickElementSafely(clickTarget, 80);
                  if (clickTarget !== chosen) {
                    clickElementSafely(chosen, 100);
                  }
                  acted = 'selected';
                }
              });
              return acted;
            }

            // 2. Meta Bloks / React Gender screen: [role="radio"] or clickable Female / Male rows
            if (isGenderScreen()) {
              const hasGenderError = hasAnyToken(bodyText, lpGenderErrorCues);
              if (
                hasGenderError &&
                window.__sxfbNextClickedAfterGenderAt &&
                window.__sxfbGenderTapAt &&
                window.__sxfbNextClickedAfterGenderAt > window.__sxfbGenderTapAt &&
                (Date.now() - window.__sxfbNextClickedAfterGenderAt > 900)
              ) {
                window.__sxfbGenderTapDone = false;
              }

              const roleRadios = Array.from(document.querySelectorAll('[role="radio"]')).filter(isElementVisible);
              if (roleRadios.length >= 2) {
                if (roleRadios.some(el => el.getAttribute('aria-checked') === 'true')) {
                  return 'none'; // Already selected -> proceed to Next button
                }
                const femaleOpts = roleRadios.filter(el => isFemaleLabel(getButtonText(el)));
                const maleOpts = roleRadios.filter(el => isMaleLabel(getButtonText(el)));
                const pool = [];
                if (femaleOpts.length > 0) pool.push(femaleOpts[0]);
                if (maleOpts.length > 0) pool.push(maleOpts[0]);
                if (pool.length === 0) {
                  roleRadios
                    .filter(el => !hasAnyToken(getButtonText(el), lpGenderSkipCustom))
                    .slice(0, 2)
                    .forEach(el => pool.push(el));
                }
                if (pool.length > 0) {
                  if (typeof window.__sxfbGenderChoiceIdx !== 'number' || window.__sxfbGenderChoiceIdx >= pool.length) {
                    window.__sxfbGenderChoiceIdx = Math.floor(Math.random() * pool.length);
                  }
                  const picked = pool[window.__sxfbGenderChoiceIdx];
                  const prevAttempts = parseInt(picked.getAttribute('data-sxfb-gender-clicks') || '0', 10) || 0;
                  picked.setAttribute('data-sxfb-gender-clicks', String(prevAttempts + 1));
                  smartScrollIntoView(picked);
                  clickElementSafely(picked, 80);
                  window.__sxfbGenderTapAt = Date.now();
                  if (prevAttempts >= 1 && picked.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                    const r = picked.getBoundingClientRect();
                    if (r.width > 0 && r.height > 0) {
                      const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                      const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                      return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                    }
                  }
                  return 'selected';
                }
              }

              // Fallback: plain clickable Bloks rows/labels matching Female / Male across all supported languages
              if (!window.__sxfbGenderTapDone && !document.querySelector('[role="combobox"]')) {
                const textLeaves = Array.from(document.querySelectorAll('span, div, label, button, [role="button"]')).filter(node => {
                  if (!isElementVisible(node)) return false;
                  if (node.children && node.children.length > 1) return false;
                  if (node.closest && node.closest('[role="combobox"], [aria-haspopup="listbox"], [role="listbox"]')) return false;
                  const t = (node.innerText || node.textContent || '').replace(/\s+/g, ' ').toLowerCase().trim();
                  return t.length > 0 && t.length <= 24 && (isFemaleLabel(t) || isMaleLabel(t));
                });
                const femaleRow = textLeaves.find(n => isFemaleLabel(n.innerText || n.textContent));
                const maleRow = textLeaves.find(n => isMaleLabel(n.innerText || n.textContent));
                const rowPool = [];
                if (femaleRow) rowPool.push(femaleRow);
                if (maleRow) rowPool.push(maleRow);
                if (rowPool.length >= 2) {
                  if (typeof window.__sxfbGenderChoiceIdx !== 'number' || window.__sxfbGenderChoiceIdx >= rowPool.length) {
                    window.__sxfbGenderChoiceIdx = Math.floor(Math.random() * rowPool.length);
                  }
                  const chosenLeaf = rowPool[window.__sxfbGenderChoiceIdx];
                  const rowTarget = promoteClickableAncestor(chosenLeaf);
                  // Walk up to find full clickable row card if available (never document.body)
                  let tapTarget = rowTarget;
                  if (
                    tapTarget === chosenLeaf &&
                    chosenLeaf.parentElement &&
                    chosenLeaf.parentElement !== document.body &&
                    chosenLeaf.parentElement !== document.documentElement &&
                    isElementVisible(chosenLeaf.parentElement)
                  ) {
                    const pr = chosenLeaf.parentElement.getBoundingClientRect();
                    if (pr.height <= 96 && pr.width >= 120) tapTarget = chosenLeaf.parentElement;
                  }
                  const prevAttempts = parseInt((tapTarget.getAttribute && tapTarget.getAttribute('data-sxfb-gender-clicks')) || '0', 10) || 0;
                  if (tapTarget.setAttribute) tapTarget.setAttribute('data-sxfb-gender-clicks', String(prevAttempts + 1));
                  smartScrollIntoView(tapTarget);
                  clickElementSafely(tapTarget, 80);
                  window.__sxfbGenderTapAt = Date.now();
                  if (prevAttempts >= 1 && tapTarget.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                    window.__sxfbGenderTapDone = true;
                    const r = tapTarget.getBoundingClientRect();
                    if (r.width > 0 && r.height > 0) {
                      const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                      const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                      return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                    }
                  }
                  if (prevAttempts >= 1) {
                    window.__sxfbGenderTapDone = true;
                  }
                  return 'selected';
                }
              }
            }

            return 'none';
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

          function getWindowsKeyMeta(ch) {
            const shiftedSymbols = {
              '!': 'Digit1', '@': 'Digit2', '#': 'Digit3', '$': 'Digit4', '%': 'Digit5',
              '^': 'Digit6', '&': 'Digit7', '*': 'Digit8', '(': 'Digit9', ')': 'Digit0',
              '_': 'Minus', '+': 'Equal', '{': 'BracketLeft', '}': 'BracketRight',
              '|': 'Backslash', ':': 'Semicolon', '"': 'Quote', '<': 'Comma',
              '>': 'Period', '?': 'Slash', '~': 'Backquote'
            };
            if (ch >= 'A' && ch <= 'Z') {
              return { code: 'Key' + ch, shiftKey: true };
            }
            if (ch >= 'a' && ch <= 'z') {
              return { code: 'Key' + ch.toUpperCase(), shiftKey: false };
            }
            if (ch >= '0' && ch <= '9') {
              return { code: 'Digit' + ch, shiftKey: false };
            }
            if (shiftedSymbols[ch]) {
              return { code: shiftedSymbols[ch], shiftKey: true };
            }
            if (ch === ' ') return { code: 'Space', shiftKey: false };
            if (ch === '.') return { code: 'Period', shiftKey: false };
            if (ch === ',') return { code: 'Comma', shiftKey: false };
            if (ch === '-') return { code: 'Minus', shiftKey: false };
            if (ch === '=') return { code: 'Equal', shiftKey: false };
            if (ch === '/') return { code: 'Slash', shiftKey: false };
            return { code: 'Unidentified', shiftKey: false };
          }

          function dispatchSpecialKey(element, keyName, codeName, keyCodeNum) {
            try {
              const opts = {
                key: keyName,
                code: codeName,
                which: keyCodeNum,
                keyCode: keyCodeNum,
                location: keyName === 'Shift' ? 1 : 0,
                repeat: false,
                bubbles: true,
                cancelable: true
              };
              element.dispatchEvent(new KeyboardEvent('keydown', opts));
              element.dispatchEvent(new KeyboardEvent('keyup', opts));
            } catch (e) {}
          }

          function dispatchSingleKeystroke(element, ch, typedSoFar) {
            const codeNum = ch.charCodeAt(0);
            const meta = getWindowsKeyMeta(ch);
            const keyOpts = {
              key: ch,
              code: meta.code,
              which: codeNum,
              keyCode: codeNum,
              charCode: codeNum,
              shiftKey: meta.shiftKey,
              location: 0,
              repeat: false,
              bubbles: true,
              cancelable: true
            };

            // Windows PC keyboard mode dispatches ShiftLeft around uppercase/shifted characters
            if (windowsKeyboard && meta.shiftKey) {
              try {
                element.dispatchEvent(new KeyboardEvent('keydown', {
                  key: 'Shift', code: 'ShiftLeft', keyCode: 16, which: 16, location: 1, shiftKey: true, bubbles: true, cancelable: true
                }));
              } catch (e) {}
            }

            // 1. keydown
            element.dispatchEvent(new KeyboardEvent('keydown', keyOpts));

            // 2. keypress
            element.dispatchEvent(new KeyboardEvent('keypress', keyOpts));

            // 3. beforeinput (used by modern editors, React Comet, and Bloks)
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
            element.dispatchEvent(new KeyboardEvent('keyup', keyOpts));

            if (windowsKeyboard && meta.shiftKey) {
              try {
                element.dispatchEvent(new KeyboardEvent('keyup', {
                  key: 'Shift', code: 'ShiftLeft', keyCode: 16, which: 16, location: 1, shiftKey: false, bubbles: true, cancelable: true
                }));
              } catch (e) {}
            }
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

          // Visible human-paced character-by-character typing queue.
          // Desktop mode uses Windows PC keyboard events + Tab field navigation; Mobile mode uses mobile keystroke cadence.
          function runHumanTypingQueue(queue) {
            if (!queue || queue.length === 0) return false;
            const totalChars = queue.reduce((sum, item) => sum + String(item.text || '').length, 0);
            window.__sxfbTypingActive = true;
            window.__sxfbTypingUntil = Date.now() + Math.max(1500, totalChars * 155 + queue.length * 650);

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
                smartScrollIntoView(el);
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
                    if (windowsKeyboard && fieldIndex + 1 < queue.length) {
                      dispatchSpecialKey(el, 'Tab', 'Tab', 9);
                    }
                    el.dispatchEvent(new FocusEvent('focusout', { bubbles: true }));
                    el.blur();
                    if (entry.fieldKind === 'age' && el.setAttribute) {
                      el.setAttribute('data-sxfb-age-tried', String(el.value || targetText));
                    }
                    if (entry.fieldKind === 'name_retry') {
                      window.__sxfbNameRetried = true;
                    }
                  } catch (e) {}
                  if (fieldIndex + 1 < queue.length) {
                    setTimeout(() => typeNextField(fieldIndex + 1), windowsKeyboard ? 260 : 220);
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
                const delay = windowsKeyboard
                  ? (60 + Math.floor(Math.random() * 55))
                  : (55 + Math.floor(Math.random() * 45));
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
              // Pick a valid non-placeholder option (safe fallback for day/month selects in all languages)
              const hint = getFieldHintText(selectEl);
              if (hasAnyToken(hint, lpDropdownMonth) || hasAnyToken(hint, lpDropdownDay) || hasAnyToken(hint, lpDropdownYear)) {
                const validOpts = Array.from(selectEl.options).filter(o => !o.disabled && String(o.value || '').trim() !== '');
                if (validOpts.length > 0) {
                  const pick = hasAnyToken(hint, lpDropdownYear)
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

          function selectGenderOption(selectEl) {
            if (!selectEl || !selectEl.options || selectEl.options.length === 0) return false;
            const validOpts = Array.from(selectEl.options).filter(o => !o.disabled && String(o.value || '').trim() !== '');
            const femaleOpt = validOpts.find(o => hasAnyToken((o.text || o.value || '').toLowerCase().trim(), lpFemaleLabels));
            const maleOpt = validOpts.find(o => {
              const t = (o.text || o.value || '').toLowerCase().trim();
              return !hasAnyToken(t, lpFemaleLabels) && hasAnyToken(t, lpMaleLabels);
            });
            const stdPool = [femaleOpt, maleOpt].filter(Boolean);
            const pick = stdPool.length > 0
              ? stdPool[Math.floor(Math.random() * stdPool.length)]
              : validOpts.find(o => !hasAnyToken((o.text || '').toLowerCase(), lpGenderSkipCustom));
            if (pick) {
              setNativeValue(selectEl, pick.value);
              selectEl.dispatchEvent(new Event('input', { bubbles: true }));
              selectEl.dispatchEvent(new Event('change', { bubbles: true }));
              return String(selectEl.value || '').trim() !== '';
            }
            return false;
          }

          // Detect & operate custom React/Comet combobox dropdowns (e.g. Desktop Month / Day / Year / "Select your gender")
          const MONTH_NAMES = ['january', 'february', 'march', 'april', 'may', 'june', 'july', 'august', 'september', 'october', 'november', 'december'];
          const MONTH_SHORT = ['jan', 'feb', 'mar', 'apr', 'may', 'jun', 'jul', 'aug', 'sep', 'oct', 'nov', 'dec'];

          function getDropdownText(el) {
            return (el.innerText || el.textContent || el.getAttribute('aria-label') || '').replace(/\s+/g, ' ').toLowerCase().trim();
          }

          function classifyCustomDropdown(el) {
            const rawTxt = getDropdownText(el);
            const hint = (getFieldHintText(el) + ' ' + rawTxt).toLowerCase();
            if (hasAnyToken(hint, lpGenderScreen)) return 'gender';
            if (hasAnyToken(rawTxt, lpDropdownMonth) || hasAnyToken(hint, lpDropdownMonth)) return 'month';
            if (hasAnyToken(rawTxt, lpDropdownDay) || hasAnyToken(hint, lpDropdownDay)) return 'day';
            if (hasAnyToken(rawTxt, lpDropdownYear) || hasAnyToken(hint, lpDropdownYear)) return 'year';
            return 'unknown';
          }

          function isCustomDropdownUnselected(el, kind) {
            const txt = (el.innerText || el.textContent || '').replace(/\s+/g, ' ').toLowerCase().trim();
            if (!txt) return true;
            if (kind === 'month') return hasAnyToken(txt, lpDropdownMonth);
            if (kind === 'day') return hasAnyToken(txt, lpDropdownDay);
            if (kind === 'year') return hasAnyToken(txt, lpDropdownYear);
            if (kind === 'gender') return hasAnyToken(txt, lpGenderScreen) || hasAnyToken(txt, lpGenderSkipCustom);
            return false;
          }

          function handleOpenCustomListbox() {
            const listboxes = Array.from(document.querySelectorAll('[role="listbox"], [role="menu"]')).filter(isElementVisible);
            let options = [];
            for (const lb of listboxes) {
              const foundOpts = Array.from(lb.querySelectorAll('[role="option"], [role="menuitem"], [role="menuitemradio"], li, div[tabindex]')).filter(o => {
                if (!isElementVisible(o)) return false;
                const t = (o.innerText || o.textContent || '').replace(/\s+/g, ' ').trim();
                return t.length > 0 && t.length <= 36;
              });
              if (foundOpts.length >= 2) {
                options = foundOpts;
                break;
              }
            }
            if (options.length === 0) return 'none';

            let kind = window.__sxfbPendingDropdownKind || '';
            const optTexts = options.map(o => (o.innerText || o.textContent || '').replace(/\s+/g, ' ').toLowerCase().trim());
            const isGenderOpt = t => hasAnyToken(t, lpFemaleLabels) || hasAnyToken(t, lpMaleLabels);
            if (!kind) {
              if (optTexts.some(isGenderOpt)) kind = 'gender';
              else if (optTexts.some(t => MONTH_NAMES.includes(t) || MONTH_SHORT.includes(t) || lpMonthSamples.includes(t))) kind = 'month';
              else if (optTexts.some(t => /^(19|20)\d{2}$/.test(t))) kind = 'year';
              else if (optTexts.some(t => /^([1-9]|[12]\d|3[01])$/.test(t))) kind = 'day';
              else if (options.length === 12) kind = 'month';
            }

            let targetOpt = null;
            if (kind === 'gender') {
              const genderMatches = options.filter(o => {
                const t = (o.innerText || o.textContent || '').replace(/\s+/g, ' ').toLowerCase().trim();
                return (hasAnyToken(t, lpFemaleLabels) || hasAnyToken(t, lpMaleLabels)) && !hasAnyToken(t, lpGenderSkipCustom);
              });
              if (genderMatches.length > 0) {
                targetOpt = genderMatches[Math.floor(Math.random() * genderMatches.length)];
              } else {
                const fallbackGender = options.filter(o => !hasAnyToken((o.innerText || o.textContent || '').toLowerCase(), lpGenderSkipCustom));
                const pool = fallbackGender.length > 0 ? fallbackGender.slice(0, 2) : options.slice(0, Math.min(2, options.length));
                if (pool.length > 0) targetOpt = pool[Math.floor(Math.random() * pool.length)];
              }
            } else if (kind === 'month') {
              const idx = Math.floor(Math.random() * 12);
              const wantFull = MONTH_NAMES[idx];
              const wantShort = MONTH_SHORT[idx];
              targetOpt = options.find(o => {
                const t = (o.innerText || o.textContent || '').toLowerCase().trim();
                return t === wantFull || t === wantShort || t === String(idx + 1);
              }) || options[idx % options.length] || options.find(o => lpMonthSamples.includes((o.innerText || o.textContent || '').toLowerCase().trim()));
            } else if (kind === 'day') {
              const wantDay = String(1 + Math.floor(Math.random() * 28));
              targetOpt = options.find(o => (o.innerText || o.textContent || '').trim() === wantDay) || options[Math.floor(Math.random() * Math.min(28, options.length))];
            } else if (kind === 'year') {
              const cy = new Date().getFullYear();
              const wantYear = cy - (30 + Math.floor(Math.random() * 16));
              targetOpt = options.find(o => (o.innerText || o.textContent || '').trim() === String(wantYear)) ||
                options.find(o => {
                  const y = parseInt((o.innerText || o.textContent || '').trim(), 10);
                  return !isNaN(y) && y >= cy - 50 && y <= cy - 22;
                });
            }

            if (!targetOpt) return 'none';
            const optAttempts = parseInt((targetOpt.getAttribute && targetOpt.getAttribute('data-sxfb-opt-attempts')) || '0', 10) || 0;
            if (targetOpt.setAttribute) targetOpt.setAttribute('data-sxfb-opt-attempts', String(optAttempts + 1));
            window.__sxfbPendingDropdownKind = '';
            smartScrollIntoView(targetOpt);
            if (windowsKeyboard) {
              try {
                targetOpt.focus();
                dispatchSpecialKey(targetOpt, 'Enter', 'Enter', 13);
              } catch (e) {}
            }
            clickElementSafely(targetOpt, 40);
            if (optAttempts >= 1 && targetOpt.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
              const r = targetOpt.getBoundingClientRect();
              if (r.width > 0 && r.height > 0) {
                const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                return 'tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
              }
            }
            return 'selected';
          }

          function findCustomDropdownControls() {
            const seen = new Set();
            const result = [];
            const candidates = Array.from(document.querySelectorAll(
              '[role="combobox"], [aria-haspopup="listbox"], [aria-haspopup="menu"], div[tabindex="0"], button[aria-expanded]'
            ));
            for (const el of candidates) {
              if (seen.has(el) || el.tagName === 'SELECT' || el.tagName === 'INPUT') continue;
              if (el.getAttribute && el.getAttribute('role') === 'radio') continue;
              if (!isElementVisible(el)) continue;
              if (el.disabled || (el.getAttribute && el.getAttribute('aria-disabled') === 'true')) continue;
              const txt = getDropdownText(el);
              if (!txt || txt.length > 40) continue;
              const isExplicitCombo = el.getAttribute('role') === 'combobox' ||
                el.getAttribute('aria-haspopup') === 'listbox' ||
                el.getAttribute('aria-haspopup') === 'menu' ||
                el.hasAttribute('aria-expanded');
              const kind = classifyCustomDropdown(el);
              if (kind === 'unknown') continue;
              if (!isExplicitCombo && !isCustomDropdownUnselected(el, kind)) continue;
              seen.add(el);
              result.push({ el, kind });
            }
            return result;
          }

          function classifyField(input) {
            const type = (input.type || '').toLowerCase();
            const name = (input.name || '').toLowerCase();
            const id = (input.id || '').toLowerCase();
            const aria = (input.getAttribute('aria-label') || '').toLowerCase();
            const inputMode = (input.getAttribute('inputmode') || '').toLowerCase();
            const combined = getFieldHintText(input);

            const isFirstNameBox = name === 'firstname' || name === 'fname' || name === 'fn' || name === 'first_name' ||
              aria.includes('first') || hasAnyToken(combined, lpFirstNameKw);

            const isLastNameBox = name === 'lastname' || name === 'lname' || name === 'ln' || name === 'last_name' ||
              name === 'surname' || aria.includes('last') || hasAnyToken(combined, lpLastNameKw);

            const isAgeHint = name.includes('age') || id.includes('age') ||
              name.includes('birthday') || id.includes('birthday') ||
              name === 'birthday_day' || name === 'birthday_month' || name === 'birthday_year' ||
              /\bage\b/.test(combined) ||
              hasAnyToken(combined, lpAgeStep) ||
              (input.tagName === 'SELECT' && (hasAnyToken(combined, lpDropdownDay) || hasAnyToken(combined, lpDropdownMonth) || hasAnyToken(combined, lpDropdownYear)));

            const isPhoneHint = name.includes('phone') || name.includes('mobile') || name === 'reg_email__' ||
              hasAnyToken(combined, lpPhoneKw);

            const isPasswordField = type === 'password' || name.includes('pass') || name.includes('pwd') ||
              hasAnyToken(combined, lpPasswordKw);

            const isEmailField = type === 'email' || (!isPhoneHint && type !== 'tel' && hasAnyToken(combined, lpEmailKw));

            const isGenericNameField = !isFirstNameBox && !isLastNameBox &&
              combined.includes('name') && !combined.includes('username') && !combined.includes('user name') && !combined.includes('user_name');

            const isSearchBox = type === 'search' || (input.getAttribute && input.getAttribute('role') === 'searchbox') ||
              (mode !== 'find_my_account' && mode !== 'pc_clone' && combined.includes('search'));

            const isAgeCompatibleType = type === 'number' || type === 'text' || type === 'tel' || type === 'date' || type === '' || input.tagName === 'SELECT';

            const autocomplete = (input.getAttribute('autocomplete') || '').toLowerCase();
            const maxLen = parseInt(input.getAttribute('maxlength') || '0', 10) || 0;
            const isNonOtpCodeHint = name.includes('country') || id.includes('country') ||
              name.includes('postal') || id.includes('postal') ||
              name.includes('zip') || id.includes('zip') ||
              combined.includes('country code') || combined.includes('dial code') ||
              combined.includes('postal code') || combined.includes('zip code');

            const isOtpField = !isPasswordField && !isPhoneHint && !isFirstNameBox && !isLastNameBox && !isNonOtpCodeHint && (
              autocomplete === 'one-time-code' ||
              name === 'n' ||
              name.includes('otp') || id.includes('otp') ||
              name.includes('code') || id.includes('code') ||
              hasAnyToken(combined, lpOtpWait) ||
              (!isAgeHint && (inputMode === 'numeric' || type === 'number' || type === 'tel' || type === 'text') && maxLen >= 4 && maxLen <= 8)
            );

            if (isOtpField) return 'otp';
            if (isFirstNameBox) return 'first_name';
            if (isLastNameBox) return 'last_name';
            if (isAgeHint && isAgeCompatibleType && !isPasswordField && !isPhoneHint) return 'age';
            if (isAgeStepPage && !isPasswordField && !isEmailField && !isGenericNameField && !isPhoneHint && !isSearchBox &&
                (isAgeCompatibleType || inputMode === 'numeric')) {
              return 'age';
            }
            if (isPasswordField) return 'password';
            const isPhoneField = type === 'tel' || isPhoneHint ||
              ((mode === 'find_my_account' || mode === 'pc_clone') && (type === 'text' || type === 'number' || hasAnyToken(combined, lpEmailKw) || combined.includes('identify')));
            if (isPhoneField || type === 'number') return 'phone';
            if (isEmailField) return 'email';
            if (isGenericNameField) return 'full_name';
            return 'unknown';
          }

          // Handle already-open custom listbox dropdowns (Desktop Month / Day / Year / Gender)
          if (mode === 'create_account' || mode === 'default') {
            const lbResult = handleOpenCustomListbox();
            if (lbResult === 'selected') {
              return 'Action executed';
            }
            if (typeof lbResult === 'string' && lbResult.startsWith('tap:')) {
              return 'Dropdown|' + lbResult;
            }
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

          // If Desktop registration rejected the generated name with the red name-policy error, retry once with a fresh everyday name
          const hasNamePolicyError = hasAnyToken(bodyText, lpNamePolicyErrors);
          if (mode === 'create_account' && hasNamePolicyError && !window.__sxfbNameRetried) {
            const fnEl = inputs.find(inp => isElementVisible(inp) && classifyField(inp) === 'first_name' && (inp.getAttribute('aria-invalid') === 'true' || Boolean(inp.value)));
            const lnEl = inputs.find(inp => isElementVisible(inp) && classifyField(inp) === 'last_name' && (inp.getAttribute('aria-invalid') === 'true' || Boolean(inp.value)));
            if (fnEl && generatedFirstName && String(fnEl.value || '').toLowerCase() !== generatedFirstName.toLowerCase()) {
              typingQueue.push({ el: fnEl, text: generatedFirstName, fieldKind: 'name_retry' });
            }
            if (lnEl && generatedLastName && String(lnEl.value || '').toLowerCase() !== generatedLastName.toLowerCase()) {
              typingQueue.push({ el: lnEl, text: generatedLastName, fieldKind: 'name_retry' });
            }
          }

          inputs.forEach(input => {
            const type = (input.type || '').toLowerCase();
            if (skipTypes.has(type) || input.disabled || input.readOnly) return;
            if (!isElementVisible(input)) return;

            const hintForSelect = input.tagName === 'SELECT' ? getFieldHintText(input) : '';
            if (input.tagName === 'SELECT' && hasAnyToken(hintForSelect, lpGenderScreen)) {
              const curVal = String(input.value || '').trim();
              if (!curVal) {
                if (selectGenderOption(input)) filledAny = true;
                else missingRequiredField = true;
              }
              return;
            }

            const fieldKind = classifyField(input);
            if (fieldKind === 'otp') {
              // Never type into OTP/verification code boxes and never submit them empty
              missingRequiredField = true;
              return;
            }
            if (fieldKind === 'unknown') {
              const isEmptyUnknown = !input.value || String(input.value).trim() === '';
              const hintUnknown = getFieldHintText(input);
              const isHeaderSearch = type === 'search' ||
                (input.getAttribute && input.getAttribute('role') === 'searchbox') ||
                (mode !== 'find_my_account' && mode !== 'pc_clone' && hintUnknown.includes('search'));
              const isEditableStepInput = input.tagName === 'TEXTAREA' || strictEditableTypes.has(type);
              const isRequiredAttr = Boolean(input.required || (input.getAttribute && input.getAttribute('aria-required') === 'true'));
              if (isEmptyUnknown && (isRequiredAttr || (mode !== 'pc_clone' && !isHeaderSearch && isEditableStepInput && (isAgeStepPage || mode === 'create_account' || mode === 'find_my_account')))) {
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
              // Ignore top Desktop Log In bar input on login/identify when it shares a form with a password box
              if ((mode === 'find_my_account' || mode === 'pc_clone') && input.form && input.form.querySelector('input[type="password"]')) {
                return;
              }
              if (numberToFill) {
                const phoneValue = type === 'number' ? numberToFill.replace(/\D/g, '') : numberToFill;
                if (phoneValue) typingQueue.push({ el: input, text: phoneValue });
                else missingRequiredField = true;
              } else {
                missingRequiredField = true;
              }
            } else if (fieldKind === 'email') {
              if ((mode === 'find_my_account' || mode === 'pc_clone') && input.form && input.form.querySelector('input[type="password"]')) {
                return;
              }
              // On Mobile Create Account email screen, prefer switching to "Sign up with mobile number" across all languages
              const switchToMobileCta = mode === 'create_account' && numberToFill && !numberToFill.includes('@')
                ? Array.from(document.querySelectorAll('button, a, [role="button"], span, div')).find(node => {
                    if (!isElementVisible(node)) return false;
                    const t = getButtonText(node);
                    return t.length <= 48 && lpSwitchMobileCta.some(kw => matchesButtonPhrase(t, kw));
                  })
                : null;
              if (switchToMobileCta) {
                clickElementSafely(switchToMobileCta, 80);
                filledAny = true;
                return;
              }
              if (numberToFill) {
                if ((mode === 'pc_clone' || mode === 'find_my_account') && !numberToFill.includes('@')) {
                  typingQueue.push({ el: input, text: numberToFill });
                } else {
                  typingQueue.push({ el: input, text: 'user_' + numberToFill.replace(/\D/g, '').slice(-6) + '@gmail.com' });
                }
              } else {
                missingRequiredField = true;
              }
            } else if (fieldKind === 'password') {
              if (mode === 'find_my_account' || mode === 'pc_clone') {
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
          if (mode === 'create_account' && typingQueue.length === 0 && !filledAny && hasAnyToken(bodyText, lpAgeStep)) {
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
          } else {
            const radioOutcome = handleUncheckedRadioGroups();
            if (typeof radioOutcome === 'string' && radioOutcome.startsWith('tap:')) {
              return 'Gender|' + radioOutcome;
            }
            if (radioOutcome === 'selected' || radioOutcome === true) {
              statusResult = 'Action executed';
              return statusResult;
            }
          }

          // Open unselected custom combobox dropdowns (Month / Day / Year / Select your gender) before clicking Submit
          if (mode === 'create_account' || mode === 'default') {
            const customDropdowns = findCustomDropdownControls();
            const unselectedDd = customDropdowns.find(item => isCustomDropdownUnselected(item.el, item.kind));
            if (unselectedDd) {
              const ddEl = unselectedDd.el;
              const attempts = parseInt((ddEl.getAttribute && ddEl.getAttribute('data-sxfb-dd-attempts')) || '0', 10) || 0;
              const lastTry = parseInt((ddEl.getAttribute && ddEl.getAttribute('data-sxfb-dd-last')) || '0', 10) || 0;
              if (Date.now() - lastTry > 900) {
                window.__sxfbPendingDropdownKind = unselectedDd.kind;
                if (ddEl.setAttribute) {
                  ddEl.setAttribute('data-sxfb-dd-attempts', String(attempts + 1));
                  ddEl.setAttribute('data-sxfb-dd-last', String(Date.now()));
                }
                smartScrollIntoView(ddEl);
                if (windowsKeyboard) {
                  try {
                    ddEl.focus();
                    dispatchSpecialKey(ddEl, 'Enter', 'Enter', 13);
                  } catch (e) {}
                }
                clickElementSafely(ddEl, 80);
                if (attempts >= 1 && ddEl.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
                  const r = ddEl.getBoundingClientRect();
                  if (r.width > 0 && r.height > 0) {
                    const nx = Math.max(0.02, Math.min(0.98, (r.left + r.width / 2) / window.innerWidth));
                    const ny = Math.max(0.02, Math.min(0.98, (r.top + r.height / 2) / window.innerHeight));
                    return 'Dropdown|tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
                  }
                }
              }
              return 'Selecting dropdown...';
            }
          }

          // Strict Fill-Before-Click gate: never click submit/next if any known target/required box is still empty
          if (missingRequiredField) {
            return filledAny ? 'Action executed' : 'Waiting for fields';
          }

          // 3. Precision scored Button Selector (supports semantic buttons AND Meta WebLite non-button CTAs across all 30 languages)
          const excludedKeywords = lpExcludedActions.slice();
          if (mode === 'create_account') {
            lpCreateExcludeExtra.forEach(k => excludedKeywords.push(k));
          } else if (mode === 'find_my_account' || mode === 'pc_clone') {
            lpFindExcludeExtra.forEach(k => excludedKeywords.push(k));
          }

          const modePrimaryKeywords = (mode === 'find_my_account' || mode === 'pc_clone')
            ? lpFindPrimaryKw
            : mode === 'create_account'
              ? lpCreatePrimaryKw
              : lpFindPrimaryKw.concat(lpCreatePrimaryKw).concat(['log in', 'login']);

          function findBestActionButton() {
            const candidateSet = new Set(Array.from(document.querySelectorAll(
              'button, input[type="submit"], input[type="button"], [role="button"], a[role="button"], [tabindex="0"], [onclick]'
            )));

            // Meta WebLite fallback: also check visible leaf div/span/a elements with primary CTA text
            const extraLeaves = document.querySelectorAll('div, span, a');
            for (const leaf of extraLeaves) {
              if (leaf.children && leaf.children.length > 0) continue;
              const t = getButtonText(leaf);
              if (t && t.length <= 44 && modePrimaryKeywords.some(kw => t === kw || (!isShortAscii(kw) && matchesToken(t, kw) && t.length <= kw.length + 14))) {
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

              if (text.length > 68) continue;

              // Skip cancel/back/forgot/etc. unless explicitly type="submit"
              const isSubmitType = (tag === 'button' && type === 'submit') || (tag === 'input' && type === 'submit') || nameAttr === 'did_submit' || idAttr === 'did_submit';
              const isExcluded = excludedKeywords.some(k => text === k || (!isSubmitType && matchesToken(text, k)));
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
                  score += 50 - Math.min(Math.floor(idx / 6), 18);
                  matchedKeyword = true;
                  break;
                } else if (matchesButtonPhrase(text, kw) && text.length < 56) {
                  score += 30 - Math.min(Math.floor(idx / 10), 12);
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
            clickElementSafely(targetButton, filledAny ? 350 : 80);
            clickedButton = true;
            window.__sxfbNextClickedAfterGenderAt = Date.now();

            // If synthetic JS click didn't advance the page, escalate to real WebView tap (and Enter if input exists)
            if (clickCount >= 1 && targetButton.getBoundingClientRect && window.innerWidth > 0 && window.innerHeight > 0) {
              const rect = targetButton.getBoundingClientRect();
              if (rect.width > 0 && rect.height > 0) {
                const nx = Math.max(0.02, Math.min(0.98, (rect.left + rect.width / 2) / window.innerWidth));
                const ny = Math.max(0.02, Math.min(0.98, (rect.top + rect.height / 2) / window.innerHeight));
                return 'Action|tap:' + nx.toFixed(4) + ',' + ny.toFixed(4);
              }
            }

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
    isDesktopMode: Boolean = false,
    activeLanguage: AppLanguage? = null,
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
      startUrl = startUrl,
      isDesktopMode = isDesktopMode,
      activeLanguage = activeLanguage
    )
    webView.evaluateJavascript(script) { result ->
      val raw = result ?: ""
      val resStr = raw.trim('"')
      if (
        resStr.startsWith("Dialog handled|tap:") ||
        resStr.startsWith("Dropdown|tap:") ||
        resStr.startsWith("Gender|tap:") ||
        resStr.startsWith("SmsOption|tap:") ||
        resStr.startsWith("Action|tap:")
      ) {
        val tapPayload = resStr.substringAfter("|tap:")
        val coords = tapPayload.split(",")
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
        val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0).apply {
          source = android.view.InputDevice.SOURCE_TOUCHSCREEN
        }
        val upEvent = MotionEvent.obtain(downTime, downTime + 55L, MotionEvent.ACTION_UP, x, y, 0).apply {
          source = android.view.InputDevice.SOURCE_TOUCHSCREEN
        }
        syntheticTouchWebViews.add(webView)
        webView.dispatchTouchEvent(downEvent)
        webView.postDelayed({
          try {
            webView.dispatchTouchEvent(upEvent)
          } catch (_: Throwable) {
          } finally {
            syntheticTouchWebViews.remove(webView)
            downEvent.recycle()
            upEvent.recycle()
          }
        }, 55L)
      } catch (_: Throwable) {
        syntheticTouchWebViews.remove(webView)
      }
    }
  }
}
