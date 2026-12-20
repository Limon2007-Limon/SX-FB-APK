package com.example

import android.webkit.WebView

object AutomationManager {
  /**
   * Generates JavaScript injection script that autofills input fields (text, email, tel, number, password)
   * using the provided serial numbers or list in order per window index (0-indexed).
   */
  fun buildAutofillScript(slotIndex: Int, serialNumbers: List<String>): String {
    val assignedNumber = if (serialNumbers.isNotEmpty()) {
      serialNumbers[slotIndex % serialNumbers.size]
    } else {
      ""
    }

    // Escape quotes for JS string literal
    val safeNumber = assignedNumber
      .replace("\\", "\\\\")
      .replace("'", "\\'")
      .replace("\"", "\\\"")

    return """
      (function() {
        try {
          const numberToFill = '$safeNumber';
          const inputs = document.querySelectorAll('input[type="text"], input[type="tel"], input[type="email"], input[type="number"], input:not([type]), input[type="password"]');
          let filledCount = 0;
          inputs.forEach(input => {
            const type = (input.type || '').toLowerCase();
            const name = (input.name || '').toLowerCase();
            const id = (input.id || '').toLowerCase();
            const placeholder = (input.placeholder || '').toLowerCase();
            
            const isPhoneOrUserField = type === 'tel' || type === 'number' || 
              name.includes('phone') || name.includes('mobile') || name.includes('user') || name.includes('email') || name.includes('login') ||
              id.includes('phone') || id.includes('mobile') || id.includes('user') || id.includes('email') || id.includes('login') ||
              placeholder.includes('phone') || placeholder.includes('mobile') || placeholder.includes('number') || placeholder.includes('email') || placeholder.includes('user');

            if (isPhoneOrUserField && numberToFill && (!input.value || input.value.trim() === '')) {
              input.value = numberToFill;
              input.dispatchEvent(new Event('input', { bubbles: true }));
              input.dispatchEvent(new Event('change', { bubbles: true }));
              filledCount++;
            }
          });
          return 'Autofilled ' + filledCount + ' fields with: ' + (numberToFill ? '****' + numberToFill.slice(-4) : 'none');
        } catch (e) {
          return 'Autofill error: ' + e.message;
        }
      })();
    """.trimIndent()
  }

  fun executeAutofillAndInjection(
    webView: WebView,
    slotId: Int,
    serialNumbers: List<String>,
    customJs: String? = null
  ) {
    val slotIndex = (slotId - 1).coerceAtLeast(0)
    val autofillJs = buildAutofillScript(slotIndex, serialNumbers)
    
    // Execute Autofill script
    webView.evaluateJavascript(autofillJs) { result ->
      // Optional callback or secondary custom JS injection if provided
      if (!customJs.isNullOrBlank()) {
        webView.evaluateJavascript(customJs, null)
      }
    }
  }
}
