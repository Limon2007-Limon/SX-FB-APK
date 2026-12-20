package com.example

import android.webkit.WebView

object AutomationManager {
  /**
   * Generates advanced recursive multi-step automation script that:
   * 1. Inspects the current page in the WebView.
   * 2. Autofills phone numbers (taking unique numbers per window from saved serial numbers) and shared password.
   * 3. Detects "how old are you" or age/birthdate inputs and automatically inputs a random age between 30 and 50 (or birth year).
   * 4. Automatically clicks action buttons (Sign Up, Continue, Next, etc.) and keeps looping until the page workflow completes.
   */
  fun buildSmartAutomationScript(slotIndex: Int, serialNumbers: List<String>): String {
    // We pick the number assigned to this window
    val assignedNumber = if (serialNumbers.isNotEmpty()) {
      serialNumbers[slotIndex % serialNumbers.size]
    } else {
      ""
    }

    val safeNumber = assignedNumber
      .replace("\\", "\\\\")
      .replace("'", "\\'")
      .replace("\"", "\\\"")

    return """
      (function() {
        try {
          const numberToFill = '$safeNumber';
          const sharedPassword = 'Limon@2007!';
          let actionTaken = false;

          // 1. Scan and fill input fields
          const inputs = document.querySelectorAll('input, textarea, select');
          inputs.forEach(input => {
            if (actionTaken) return;
            const type = (input.type || '').toLowerCase();
            const name = (input.name || '').toLowerCase();
            const id = (input.id || '').toLowerCase();
            const placeholder = (input.placeholder || '').toLowerCase();
            const aria = (input.getAttribute('aria-label') || '').toLowerCase();
            const parentText = (input.parentElement ? input.parentElement.innerText : '').toLowerCase();
            
            const combined = name + ' ' + id + ' ' + placeholder + ' ' + aria + ' ' + parentText;
            
            if (type === 'hidden' || type === 'submit' || type === 'button' || type === 'image' || input.disabled || input.readOnly) {
              return;
            }

            if (!input.value || input.value.trim() === '') {
              // Check for Age / How old are you question
              const isAgeField = combined.includes('old') || combined.includes('age') || combined.includes('birthday') || combined.includes('birth') || combined.includes('year') || name.includes('age') || id.includes('age');
              
              if (isAgeField && (type === 'number' || type === 'text' || input.tagName === 'SELECT')) {
                // Pick random age between 30 and 50
                const randomAge = 30 + Math.floor(Math.random() * 21);
                input.value = randomAge.toString();
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                actionTaken = true;
              } else if (type === 'tel' || type === 'number' || combined.includes('phone') || combined.includes('mobile')) {
                if (numberToFill) {
                  input.value = numberToFill;
                  input.dispatchEvent(new Event('input', { bubbles: true }));
                  input.dispatchEvent(new Event('change', { bubbles: true }));
                  actionTaken = true;
                }
              } else if (type === 'email' || combined.includes('email') || combined.includes('mail')) {
                if (numberToFill) {
                  input.value = 'user_' + numberToFill.slice(-6) + '@gmail.com';
                  input.dispatchEvent(new Event('input', { bubbles: true }));
                  input.dispatchEvent(new Event('change', { bubbles: true }));
                  actionTaken = true;
                }
              } else if (type === 'password' || combined.includes('pass') || combined.includes('pwd')) {
                input.value = sharedPassword;
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                actionTaken = true;
              } else if (combined.includes('name') || combined.includes('first') || combined.includes('last')) {
                const sampleNames = ['Limon', 'SX User', 'Rahim', 'Karim', 'Tanvir', 'Sakib'];
                input.value = sampleNames[Math.floor(Math.random() * sampleNames.length)];
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                actionTaken = true;
              }
            }
          });

          // 2. If no input was filled on this tick, look for action buttons to proceed to next step
          if (!actionTaken) {
            const clickKeywords = ['sign up', 'register', 'continue', 'next', 'submit', 'log in', 'login', 'get started', 'done', 'create', 'ok', 'confirm', 'agree', 'accept'];
            const clickableElements = document.querySelectorAll('button, input[type="submit"], input[type="button"], [role="button"], a');
            
            for (let el of clickableElements) {
              const text = (el.innerText || el.value || el.getAttribute('aria-label') || '').toLowerCase().trim();
              const isTargetAction = clickKeywords.some(keyword => text === keyword || (text.includes(keyword) && text.length < 25));
              
              if (isTargetAction && el.offsetParent !== null) {
                setTimeout(() => {
                  el.click();
                }, 400);
                actionTaken = true;
                break;
              }
            }
          }

          return actionTaken ? 'Action executed' : 'Idle';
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
    onNumberConsumed: (String) -> Unit
  ) {
    val slotIndex = (slotId - 1).coerceAtLeast(0)
    val assignedNumber = if (serialNumbers.isNotEmpty()) {
      serialNumbers[slotIndex % serialNumbers.size]
    } else {
      ""
    }

    val script = buildSmartAutomationScript(slotIndex, serialNumbers)
    webView.evaluateJavascript(script) { result ->
      if (!assignedNumber.isBlank() && (result?.contains("Action executed") == true)) {
        // If this number was successfully consumed in form filling, notify callback to remove it
        onNumberConsumed(assignedNumber)
      }
    }
  }
}
