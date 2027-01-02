package com.phi.nance.service

/**
 * Shared transaction parsing logic used by both [ExpenseNotificationService]
 * (notification-based) and [SmsBroadcastReceiver] (SMS-based).
 *
 * Handles Indian banking patterns: UPI, NEFT, IMPS, RTGS, ATM, POS.
 * Also handles USD, EUR, GBP for international apps.
 */
object TransactionParser {

    data class ParseResult(
        val amount: Double,
        val merchant: String,
        val currency: String,
        val isExpense: Boolean,
        val rawText: String
    )

    // ── Skip filters ─────────────────────────────────────────────────────────
    private val skipPatterns = listOf(
        Regex("""\bOTP\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:PIN|MPIN|IPIN|TPIN)\b"""),
        Regex("""\bpassword\b""", RegexOption.IGNORE_CASE),
        Regex("""account.*(?:opened|created|activated)""", RegexOption.IGNORE_CASE),
        Regex("""\bKYC\b"""),
        Regex("""loan\s+(?:offer|emi|interest|due)""", RegexOption.IGNORE_CASE),
        Regex("""statement\s+(?:for|of|is)""", RegexOption.IGNORE_CASE),
        Regex("""balance\s+(?:is|:)\s*(?:INR|Rs\.?|₹)?\s*[\d,]+""", RegexOption.IGNORE_CASE),
        // Promotional / marketing messages
        Regex("""\bflat\b.{0,20}\boff\b""", RegexOption.IGNORE_CASE),
        Regex("""\d+\s*%\s*off\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:shop now|use code|promo(?:code)?|discount|next order|offer)\b""", RegexOption.IGNORE_CASE),
        // Declined / failed transactions
        Regex("""\b(?:declined|failed|unsuccessful|rejected|cancelled|canceled|insufficient)\b""", RegexOption.IGNORE_CASE),
        // Upcoming / future-tense debit reminders
        Regex("""\b(?:will be debited|will be charged|to be debited|scheduled to be debited|upcoming|due on)\b""", RegexOption.IGNORE_CASE),
    )

    // ── Transaction action signals (must have an actual action, not just ₹) ──
    private val transactionActionPattern = Regex(
        """\b(?:debited|debit|spent|charged|paid|payment|purchase|withdrawn|credited|refund|refunded|cashback|received|deposited|reversal|reversed)\b""",
        RegexOption.IGNORE_CASE
    )

    // ── Credit vs debit classification ────────────────────────────────────────
    private val creditCardOrLimitPattern = Regex(
        """\bcredit\s+(?:card|limit)\b""",
        RegexOption.IGNORE_CASE
    )

    private val refundOrIncomeVerbPattern = Regex(
        """\b(?:refund(?:ed)?|cashback|revers(?:al|ed)|received|deposited)\b""",
        RegexOption.IGNORE_CASE
    )

    private val debitVerbPattern = Regex(
        """\b(?:debited|spent|paid|charged|withdrawn|purchase)\b""",
        RegexOption.IGNORE_CASE
    )

    private val creditVerbPattern = Regex(
        """\b(?:credited|reward)\b""",
        RegexOption.IGNORE_CASE
    )

    // ── Balance & limit segment stripping ─────────────────────────────────────
    private val balanceOrLimitPattern = Regex(
        """(?:(?:avl|avail(?:able)?|closing|opening|current|total|remaining|clr|clear)\s+)?(?:bal(?:ance)?|credit\s+limit|limit)\s*(?:is|:|-)?\s*(?:INR|Rs\.?|₹|USD|EUR|GBP|\$|€|£)?\s*[\d,]+(?:\.\d{1,2})?""",
        RegexOption.IGNORE_CASE
    )

    // ── Amount patterns (ordered: action-anchored → specific → generic) ──────
    private val amountPatterns = listOf(
        // "debited by Rs 250.00" / "credited with Rs 10,000" / "paid Rs 450"
        Regex("""(?:debited?|charged?|spent|paid|withdrawn|credited?|refunded?|received|deposited?)\s+(?:by\s+|with\s+|for\s+)?(?:INR|Rs\.?|₹|USD|EUR|GBP|\$|€|£)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // "Rs.500.00 spent" / "Rs 300 debited" / "Rs 150 refunded"
        Regex("""(?:INR|Rs\.?|₹|USD|EUR|GBP|\$|€|£)\s*([\d,]+(?:\.\d{1,2})?)\s+(?:has\s+been\s+|was\s+|is\s+)?(?:debited?|charged?|spent|paid|withdrawn|credited?|refunded?|received|deposited?)""", RegexOption.IGNORE_CASE),
        // "debited by 500" (no currency symbol, but keyword present)
        Regex("""(?:debited?|charged?)\s+by\s+([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // "amount of INR 2500" / "amount Rs 500" / "amount of 300"
        Regex("""amount\s+of\s+(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // "payment of Rs 1000" / "transfer of INR 500"
        Regex("""(?:payment|transfer)\s+of\s+(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // "A/c XX1234 debited INR 500" / "a/c debited by Rs 200"
        Regex("""a/?c\b.*?(?:debited?|debit)\s+(?:by\s+)?(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // "Your account has been debited with 500"
        Regex("""debited\s+with\s+(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // Generic currency fallback on balance-stripped text
        Regex("""(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // International: "$45.00" / "USD 1,234" / "€ 99.99"
        Regex("""[$€£¥]\s*([\d,]+(?:\.\d{1,2})?)"""),
        Regex("""(?:USD|EUR|GBP|AUD|CAD|SGD)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // Fallback: debit keyword followed by any number within 25 chars
        Regex("""(?:debit|spent|charged)\D{0,25}([\d,]{2,}(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
    )

    // ── Merchant patterns (ordered: most reliable → fallback) ─────────────────
    private val merchantPatterns = listOf(
        // "at Swiggy" / "at HDFC ATM" / "to Zomato"
        Regex("""(?:\bat\b|\bto\b|@)\s+([A-Za-z][A-Za-z0-9 &'.@\-]{2,40})"""),
        // "VPA: user@upi" (checked before generic UPI to avoid matching "UPI Ref")
        Regex("""VPA[:\s]+([A-Za-z0-9@._\-]{3,40})""", RegexOption.IGNORE_CASE),
        // "UPI-user@bank" / "UPI: merchant" (skip "UPI Ref", "UPI txn", etc.)
        Regex("""UPI[:\s\-]+(?!ref\b|txn\b|id\b|no\b|payment\b|transfer\b)([A-Za-z0-9@._\-]{3,40})""", RegexOption.IGNORE_CASE),
        // "Merchant: NAME"
        Regex("""(?:merchant|store)[:\s]+([A-Za-z][A-Za-z0-9 &'.\-]{2,40})""", RegexOption.IGNORE_CASE),
        // "trf to NAME" / "paid to NAME"
        Regex("""(?:trf|paid)\s+to\s+([A-Za-z][A-Za-z0-9 &'.\-]{2,30})""", RegexOption.IGNORE_CASE),
        // "towards NAME"
        Regex("""towards\s+([A-Za-z][A-Za-z0-9 &'.\-]{2,30})""", RegexOption.IGNORE_CASE),
        // "Info: NAME" — common in ICICI and Axis alerts
        Regex("""Info[:\s]+([A-Za-z][A-Za-z0-9 &'.\-@]{2,40})""", RegexOption.IGNORE_CASE),
    )

    private val merchantCutoffPatterns = listOf(
        Regex("""\s+\bon\s+\d.*$""", RegexOption.IGNORE_CASE),
        Regex(
            """[.,;:\s]+\b(?:upi\s+ref|utr|txn(?:\s+id|\s+no)?|ref(?:erence)?(?:\s+no|\s+id)?|info|credited|debited|avl|avail(?:able)?|bal(?:ance)?)\b.*$""",
            RegexOption.IGNORE_CASE
        ),
    )

    private val ignoredMerchantPattern = Regex(
        """^(?:your(?:\s+a/?c|\s+a|\s+account)?|the|a|an|this|my|our|bank|account|a/?c|card|ref|txn|upi)$""",
        RegexOption.IGNORE_CASE
    )

    // ─────────────────────────────────────────────────────────────────────────

    fun parse(text: String): ParseResult? {
        if (skipPatterns.any { it.containsMatchIn(text) }) return null
        if (!transactionActionPattern.containsMatchIn(text)) return null

        val cleanedForAmount = balanceOrLimitPattern.replace(text, " ")
        val amount = extractAmount(cleanedForAmount) ?: return null
        val isExpense = classifyIsExpense(text)
        val merchant = extractMerchant(text)
        val currency = detectCurrency(text)

        return ParseResult(
            amount    = amount,
            merchant  = merchant,
            currency  = currency,
            isExpense = isExpense,
            rawText   = text.take(260)
        )
    }

    private fun classifyIsExpense(text: String): Boolean {
        val sanitized = creditCardOrLimitPattern.replace(text, "")
        if (refundOrIncomeVerbPattern.containsMatchIn(sanitized)) return false
        if (debitVerbPattern.containsMatchIn(sanitized)) return true
        if (creditVerbPattern.containsMatchIn(sanitized)) return false
        return true
    }

    private fun extractAmount(text: String): Double? {
        for (pattern in amountPatterns) {
            val raw = pattern.find(text)?.groupValues?.getOrNull(1)?.replace(",", "") ?: continue
            val value = raw.toDoubleOrNull() ?: continue
            if (value in 1.0..9_999_999.0) return value
        }
        return null
    }

    private fun extractMerchant(text: String): String {
        for (pattern in merchantPatterns) {
            val rawCandidate = pattern.find(text)?.groupValues?.getOrNull(1)?.trim() ?: continue
            val candidate = cleanMerchant(rawCandidate)
            if (candidate.length < 3) continue
            if (ignoredMerchantPattern.matches(candidate)) continue
            // Title-case the result
            return candidate.split(" ")
                .filter { it.isNotBlank() }
                .joinToString(" ") { it.lowercase().replaceFirstChar(Char::uppercase) }
        }
        return "Transaction"
    }

    private fun cleanMerchant(raw: String): String {
        var cleaned = raw
        for (cutoff in merchantCutoffPatterns) {
            cleaned = cutoff.replace(cleaned, "")
        }
        return cleaned.trim().trimEnd('.', ',', ';', ':', '-', '/', ' ')
    }

    fun detectCurrency(text: String): String = when {
        text.contains("₹") ||
            text.contains("INR", ignoreCase = true) ||
            Regex("""Rs\.?\s*\d""", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "₹"
        text.contains("$") || text.contains("USD", ignoreCase = true) -> "$"
        text.contains("€") || text.contains("EUR", ignoreCase = true) -> "€"
        text.contains("£") || text.contains("GBP", ignoreCase = true) -> "£"
        else -> "₹"
    }
}
