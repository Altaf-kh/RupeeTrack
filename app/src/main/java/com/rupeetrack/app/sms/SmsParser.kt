package com.rupeetrack.app.sms

import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import java.security.MessageDigest
import java.util.Locale

data class ParsedTransaction(
    val amount: Double,
    val type: TransactionType,
    val merchant: String,
    val bankName: String,
    val accountLast4: String?,
    val category: TransactionCategory,
    val rawSms: String,
    val sender: String?,
    val timestamp: Long,
    val smsHash: String,
    val availableBalance: Double? = null
) {
    fun toEntity(): TransactionEntity = TransactionEntity(
        amount = amount,
        type = type,
        merchant = merchant,
        bankName = bankName,
        accountLast4 = accountLast4,
        category = category,
        timestamp = timestamp,
        rawSms = rawSms,
        sender = sender,
        smsHash = smsHash,
        isManual = false,
        availableBalance = availableBalance
    )
}

data class ParsedBalanceAlert(
    val bankName: String,
    val accountLast4: String?,
    val balance: Double,
    val timestamp: Long
)

object SmsParser {

    // OTP / security code rejection (avoids rejecting real bank alerts ending with "Never share OTP")
    private val OTP_PATTERN = Regex(
        """(?i)(?:^|\b)(?:your\s+otp|otp\s+(?:is|for|:)|one[\s-]?time\s+password|verification\s+code|auth(?:entication)?\s+code|security\s+code|login\s+otp|use\s+otp|enter\s+otp|is\s+your\s+(?:otp|verification\s+code|passcode|mpin)|\d{4,8}\s+is\s+(?:your\s+|the\s+)?(?:otp|secret\s+code|verification\s+code)|valid\s+for\s+\d+\s*(?:min|mins|minutes|sec|secs|seconds))"""
    )

    // Promotional / spam / non-completed alerts
    private val SPAM_OR_NON_TXN_PATTERN = Regex(
        """(?i)\b(?:pre[\s-]?approved|instant\s+loan|personal\s+loan\s+offer|apply\s+now|get\s+up\s+to|cashback\s+offer|flat\s+\d+%?\s+off|win\s+(?:rs|inr|₹)|congratulations|lucky\s+winner|click\s+here|bit\.ly|tinyurl|claim\s+now|limited\s+period|upgrade\s+your\s+card|kyc\s+(?:update|expired|pending)|will\s+be\s+blocked|account\s+suspended|is\s+due\s+on|payment\s+due\s+on|minimum\s+due|min\s+due|total\s+due|amount\s+due|bill\s+generated|statement\s+generated|e-?statement|payment\s+reminder|mandate\s+(?:is\s+)?created|autopay\s+(?:is\s+)?(?:registered|setup|set\s+up|enabled)|collect\s+request|has\s+requested\s+(?:rs|inr|₹|money)|requested\s+payment|insufficient\s+(?:funds|balance))\b"""
    )

    // Future/conditional refund promises (money has NOT returned yet, or failed txn alert)
    private val PENDING_FUTURE_REVERSAL_PATTERN = Regex(
        """(?i)\b(?:will\s+be\s+(?:auto[\s-]?)?(?:reversed|refunded|credited|re[\s-]?credited|returned)|shall\s+be\s+(?:auto[\s-]?)?(?:reversed|refunded|credited)|may\s+be\s+(?:reversed|refunded)|would\s+be\s+(?:reversed|refunded)|if\s+(?:any\s+)?(?:amount\s+)?(?:is\s+|was\s+)?debited|reversal\s+within|refund\s+within|credited\s+within\s+\d+|refund\s+initiated)\b"""
    )

    // Explicit failure / cancellation / rejection signals
    private val FAILED_PATTERN = Regex(
        """(?i)\b(?:failed|declined|unsuccessful|not\s+successful|could\s+not\s+be\s+(?:processed|completed)|cannot\s+be\s+(?:processed|completed)|unable\s+to\s+process|not\s+processed|not\s+completed|timed\s*out|timeout|was\s+rejected|has\s+been\s+rejected|rejected\s+by|was\s+cancell?ed|has\s+been\s+cancell?ed|txn\s+cancell?ed|transaction\s+cancell?ed|payment\s+cancell?ed|returned\s+unpaid|dishonoured|dishonored|bounced)\b"""
    )

    // Explicit confirmation that a failed/returned payment is ALREADY credited back / reversed
    private val COMPLETED_REVERSAL_PATTERN = Regex(
        """(?i)\b(?:has\s+been\s+(?:auto[\s-]?)?reversed|have\s+been\s+(?:auto[\s-]?)?reversed|was\s+(?:auto[\s-]?)?reversed|is\s+(?:auto[\s-]?)?reversed|auto[\s-]?reversed|auto[\s-]?reversal|reversal\s+of|upi\s+reversal|imps\s+reversal|neft\s+reversal|reversed\s+(?:to|in|into|back)|txn\s+reversed|transaction\s+reversed|payment\s+reversed|amount\s+reversed|re[\s-]?credited|credited\s+back|refunded\s+(?:back|to|in|into)|has\s+been\s+refunded|is\s+refunded|was\s+refunded|refund\s+of\s+(?:rs\.?|inr|₹)?\s*[\d,]+|refund\s+credited|returned\s+to\s+your|has\s+been\s+returned|money\s+returned|payment\s+returned|bounced\s+back|upi\s+return|imps\s+return|neft\s+return)\b"""
    )

    // Bank/UPI/IMPS/RRN reference numbers (10-18 digits) used to deduplicate retried SMS and match reversals
    private val REF_NUMBER_PATTERN = Regex(
        """(?i)\b(?:upi\s*ref(?:\s*no\.?|\s*id)?|ref(?:\s*no\.?|no|erence)?|rrn|utr|txn\s*id|upi)\s*[:#\-/\s]?\s*(\d{10,18})\b"""
    )

    private val CREDIT_PATTERN = Regex(
        """(?i)\b(?:credited|re[\s-]?credited|received|deposited|refund(?:ed)?|cashback\s+credited|salary\s+credited|reversed\s+(?:to|in|into|back)|auto[\s-]?reversed|auto[\s-]?reversal|reversal\s+of|returned\s+to\s+your|added\s+to\s+your\s+(?:a/c|account|wallet))\b"""
    )

    private val DEBIT_PATTERN = Regex(
        """(?i)\b(?:debited|spent|paid|withdrawn|sent|deducted|purchase\s+of|charged|used\s+(?:at|for)|made\s+a\s+payment|auto-?debited|transferred\s+from|txn\s+of|transaction\s+of)\b"""
    )

    private val AMOUNT_WITH_CURRENCY = Regex(
        """(?i)(?:rs\.?|inr|₹)\s*([\d,]+(?:\.\d{1,2})?)"""
    )

    private val AMOUNT_AFTER_VERB = Regex(
        """(?i)(?:debited|credited|spent|paid|withdrawn|sent|deducted|received|refund\s+of)\s+(?:by|for|with|of|rs\.?|inr|₹)?\s*([\d,]+(?:\.\d{1,2})?)"""
    )

    private val BALANCE_CONTEXT_BEFORE = Regex(
        """(?i)(?:avl\.?\s*bal(?:ance)?|available\s+bal(?:ance)?|total\s+bal(?:ance)?|bal(?:ance)?|avl\.?\s*limit|available\s+limit|credit\s+limit|limit|lmt|outstanding)\s*(?:is|:|-|of)?\s*$"""
    )

    private val ACCOUNT_PATTERNS = listOf(
        Regex("""(?i)(?:a/c|acct|account)\s*(?:no\.?|number|ending(?:\s+with)?)?\s*[:\-]?\s*(?:x+|X+|\*+)?(\d{3,4})\b"""),
        Regex("""(?i)(?:credit\s+card|debit\s+card|card)\s*(?:no\.?|number|ending(?:\s+with)?|xx+|\*+)?\s*[:\-]?\s*(?:x+|X+|\*+)?(\d{3,4})\b"""),
        Regex("""(?i)\b(?:xx|x|\*{2,})(\d{3,4})\b""")
    )

    private val MERCHANT_PATTERNS = listOf(
        // ICICI "Info: UPI/123456/Swiggy" or "Info: NEFT*..." or "Info: VPS/..."
        Regex("""(?i)\binfo\s*:\s*([^.;\n]+?)(?:\.\s|\.\s*$|\s+avl\b|\s+bal\b|\s+call\b|\s+sms\b|\s+if\s+not\b|$)"""),
        // SBI "trf to Merchant Refno ..."
        Regex("""(?i)\btrf\s+to\s+([A-Za-z0-9&'.,@_\-/ ]+?)(?:\s+refno\b|\s+ref\b|\s+on\s+\d|\s+if\s+not\b|\s+avl\b|\s+bal\b|\.|$)"""),
        // SBI credit "transfer from Sender Ref No ..."
        Regex("""(?i)\btransfer\s+from\s+([A-Za-z0-9&'.,@_\-/ ]+?)(?:\s+ref\s*no\b|\s+refno\b|\s+ref\b|\s+on\s+\d|\s+avl\b|\s+bal\b|\.|$)"""),
        // HDFC/Kotak/ICICI UPI "to VPA xyz@okaxis (Name)" or "to VPA xyz@ybl on"
        Regex("""(?i)\bto\s+vpa\s+([A-Za-z0-9._\-]+@[A-Za-z0-9._\-]+)(?:\s+(?!on\b|ref\b|avl\b|bal\b|not\b|via\b|upi\b)([A-Za-z][A-Za-z0-9 &'.\-]*?))?(?:\s+on\s+\d|\s+ref\b|\s+avl\b|\s+not\s+you\b|\.|$)"""),
        // HDFC credit "from VPA xyz@okaxis (Name)"
        Regex("""(?i)\bfrom\s+vpa\s+([A-Za-z0-9._\-]+@[A-Za-z0-9._\-]+)(?:\s+(?!on\b|ref\b|avl\b|bal\b|not\b|via\b|upi\b)([A-Za-z][A-Za-z0-9 &'.\-]*?))?(?:\s+on\s+\d|\s+ref\b|\s+avl\b|\.|$)"""),
        // UPI "credited to <name>" after debit
        Regex("""(?i)\b(?:and\s+)?credited\s+to\s+([A-Za-z0-9&'.,@_\- ]+?)(?:\s+ref\b|\s+upi\b|\s+on\s+\d|\s+avl\b|\s+if\s+not\b|\.|$)"""),
        // Card spend "at AMAZON PAY INDIA on 12-12-26"
        Regex("""(?i)\bat\s+([A-Za-z0-9&'.,@_\-/ ]+?)(?:\s+on\s+\d|\s+via\b|\s+for\b|\s+avl\b|\s+bal\b|\s+ref\b|\s+not\s+you\b|\s+if\s+not\b|\.|$)"""),
        // "sent to ..." / "paid to ..." / "transferred to ..."
        Regex("""(?i)\b(?:sent|paid|transferred|payment\s+made)\s+to\s+([A-Za-z0-9&'.,@_\-/ ]+?)(?:\s+on\s+\d|\s+via\b|\s+ref\b|\s+upi\b|\s+avl\b|\s+bal\b|\s+for\b|\s+from\b|\.|$)"""),
        // "Paid ₹320.00 to ZEPTO via UPI from A/c ..."
        Regex("""(?i)\bto\s+(?!vpa\b|your\b|a/c\b|acct\b|account\b|card\b|report\b|block\b|dispute\b)([A-Za-z0-9&'.,@_\-/ ]+?)(?:\s+via\b|\s+from\b|\s+on\s+\d|\s+ref\b|\s+upi\b|\s+avl\b|\s+bal\b|\.|$)"""),
        // "towards ..."
        Regex("""(?i)\btowards\s+([A-Za-z0-9&'.,@_\-/ ]+?)(?:\s+on\s+\d|\s+via\b|\s+ref\b|\s+avl\b|\s+bal\b|\.|$)"""),
        // "received from ..." / "credited by ..." / "by ..."
        Regex("""(?i)\b(?:received\s+from|credited\s+by|deposited\s+by)\s+([A-Za-z0-9&'.,@_\-/ ]+?)(?:\s+on\s+\d|\s+via\b|\s+ref\b|\s+avl\b|\s+bal\b|\s+in\s+your\b|\.|$)"""),
        // Kotak/ICICI trailing "for <merchant>"
        Regex("""(?i)\bfor\s+(?!a/c|acct|rs\.?|inr|₹|the\s+period|your\s+card)([A-Za-z][A-Za-z0-9&'.,@_\-/ ]+?)(?:\s+on\s+\d|\s+ref\b|\s+avl\b|\s+bal\b|\s+not\s+you\b|\.|$)""")
    )

    private val BANK_SENDER_MAP = listOf(
        "HDFCBK" to "HDFC",
        "HDFCCC" to "HDFC",
        "HDFC" to "HDFC",
        "SBIINB" to "SBI",
        "SBIPSG" to "SBI",
        "SBICRD" to "SBI",
        "SBIUPI" to "SBI",
        "ATMSBI" to "SBI",
        "CBSBI" to "SBI",
        "SBI" to "SBI",
        "KOTAKB" to "Kotak",
        "KOTAK" to "Kotak",
        "ICICIB" to "ICICI",
        "ICICIC" to "ICICI",
        "ICICI" to "ICICI",
        "AXISBK" to "Axis",
        "AXISCC" to "Axis",
        "AXIS" to "Axis",
        "KOTAKC" to "Kotak",
        "PNBSMS" to "PNB",
        "BOBTXN" to "BOB",
        "BOIIND" to "BOI",
        "IDFCFB" to "IDFC",
        "IDFCFC" to "IDFC",
        "INDUSB" to "IndusInd",
        "INDUSC" to "IndusInd",
        "CANBNK" to "Canara",
        "FEDBNK" to "Federal",
        "YESBNK" to "Yes Bank",
        "RBLBNK" to "RBL",
        "RBLCC" to "RBL",
        "AUBANK" to "AU Bank",
        "AMEX" to "Amex",
        "ONECARD" to "OneCard",
        "ONECAR" to "OneCard",
        "SCARD" to "SC Bank",
        "CITICC" to "Citi",
        "HSBCCC" to "HSBC",
        "PAYTMB" to "Paytm",
        "PYTM" to "Paytm",
        "PHONEPE" to "PhonePe",
        "GPAY" to "GPay"
    )

    private val BANK_BODY_MAP = listOf(
        Regex("""(?i)\bhdfc\b""") to "HDFC",
        Regex("""(?i)\b(?:state\s+bank\s+of\s+india|sbi\s+card|sbi\s+bank|sbi\s+upi|sbi)\b""") to "SBI",
        Regex("""(?i)\bkotak\b""") to "Kotak",
        Regex("""(?i)\bicici\b""") to "ICICI",
        Regex("""(?i)\baxis\s*bank\b""") to "Axis",
        Regex("""(?i)\bpunjab\s+national\s+bank|\bpnb\b""") to "PNB",
        Regex("""(?i)\bbank\s+of\s+baroda\b""") to "BOB",
        Regex("""(?i)\bidfc\s*first\b""") to "IDFC",
        Regex("""(?i)\bindusind\b""") to "IndusInd",
        Regex("""(?i)\bcanara\s*bank\b""") to "Canara",
        Regex("""(?i)\bfederal\s*bank\b""") to "Federal",
        Regex("""(?i)\byes\s*bank\b""") to "Yes Bank",
        Regex("""(?i)\brbl\s*bank\b""") to "RBL",
        Regex("""(?i)\b(?:american\s*express|amex)\b""") to "Amex",
        Regex("""(?i)\bone\s*card\b""") to "OneCard",
        Regex("""(?i)\bhsbc\b""") to "HSBC",
        Regex("""(?i)\bpaytm\b""") to "Paytm",
        Regex("""(?i)\bphonepe\b""") to "PhonePe",
        Regex("""(?i)\bgoogle\s*pay|\bgpay\b""") to "GPay",
        Regex("""(?i)\bupi\b""") to "UPI"
    )

    private val CREDIT_CARD_SENDER_PATTERN = Regex(
        """(?i)(?:sbicrd|hdfccc|icicic|axiscc|kotakc|rblcc|idfcfc|indusc|amex|onecard|onecar|citicc|hsbccc|scard|icicicc|ausfcc)"""
    )

    private val CREDIT_CARD_BODY_PATTERN = Regex(
        """(?i)\b(?:credit\s*card|sbi\s*card|one\s*card|american\s*express|amex|avl\.?\s*(?:lmt|limit)|available\s+(?:credit\s+)?limit|credit\s*limit|card\s+bill|credit\s+card\s+payment|cc\s*(?:no\.?|ending|x+|\*+|\d{4}))\b"""
    )

    private val DEBIT_CARD_ONLY_PATTERN = Regex(
        """(?i)\bdebit\s*card\b"""
    )

    private val GENERIC_CARD_SPEND_PATTERN = Regex(
        """(?i)\b(?:spent|charged|txn|transaction|refund(?:ed)?|credited)\b.*\bcard\s*(?:no\.?|ending|xx+|\*+)\s*\d{3,4}\b"""
    )

    /**
     * Identifies whether an SMS / transaction belongs to a Credit Card rather than a savings/bank account.
     */
    fun isCreditCardSms(body: String?, sender: String?): Boolean {
        if (!sender.isNullOrBlank() && CREDIT_CARD_SENDER_PATTERN.containsMatchIn(sender)) {
            return true
        }
        val cleaned = body?.replace("\r", " ")?.replace("\n", " ")?.replace(Regex("""\s+"""), " ")?.trim()
            ?: return false
        if (cleaned.isEmpty()) return false
        if (CREDIT_CARD_BODY_PATTERN.containsMatchIn(cleaned)) {
            return true
        }
        if (DEBIT_CARD_ONLY_PATTERN.containsMatchIn(cleaned)) {
            return false
        }
        return GENERIC_CARD_SPEND_PATTERN.containsMatchIn(cleaned)
    }

    // Non-bank telecom/utility/biller confirmation SMS (e.g. Vi/Jio/Airtel "Payment of Rs.512.36 received for your Vi number")
    private val NON_BANK_RECEIPT_PATTERN = Regex(
        """(?i)\b(?:received\s+(?:for|against|towards|on)\s+(?:your\s+)?(?:vi|vodafone|idea|jio|airtel|bsnl|mobile|prepaid|postpaid|broadband|fiber|dth|tata\s*play|dish\s*tv|electricity|gas|water|policy|insurance|bill|plan|number|order|booking|subscription)|payment\s+(?:of\s+(?:rs\.?|inr|₹)?\s*[\d,]+(?:\.\d{1,2})?\s+)?(?:is\s+|has\s+been\s+)?received\s+(?:for|against|towards|on|via)|we\s+have\s+received\s+(?:your\s+)?(?:payment|rs\.?|inr|₹)|thank\s+you\s+for\s+(?:your\s+)?(?:payment|recharging|recharge|bill\s+payment)|recharge\s+(?:of\s+(?:rs\.?|inr|₹)?\s*[\d,]+(?:\.\d{1,2})?\s+)?(?:is\s+|has\s+been\s+)?(?:successful|done|completed|received|credited|processed)|successfully\s+recharged|bill\s+payment\s+(?:of\s+(?:rs\.?|inr|₹)?\s*[\d,]+(?:\.\d{1,2})?\s+)?(?:is\s+)?(?:received|successful|done)|pack\s+(?:activated|is\s+active)|plan\s+(?:activated|is\s+active)|talktime\s+(?:received|credited)|your\s+(?:vi|vodafone|jio|airtel|bsnl)\s+(?:number|prepaid|postpaid|recharge|bill|plan)|vodafone\s+idea\s+(?:number|bill|recharge))\b"""
    )

    private val NON_BANK_SENDER_PATTERN = Regex(
        """(?i)(?:^|[-_])(?:voda|vodafn|vodafone|idea|ideac|myvi|vi|vicare|viin|visms|viapp|vitel|vipost|viprep|vimsg|jio|jioinf|jionet|jiofib|jiomar|airtel|airtlm|bsnl|tatap|tatasky|dishtv|d2h|swiggy|zomato|amazon|amzind|flpkrt|myntra|blinkt|zepto|bigbkt|irctc|uberi|olacab|rapido|msedcl|bescom|tpddl|adanie)(?:$|[-_])"""
    )

    private val HAS_BANK_OR_INSTRUMENT_SIGNAL = Regex(
        """(?i)\b(?:a/c|acct|account\s*(?:no\.?|number|ending|x+|\*+|\d)|credit\s+card|debit\s+card|card\s*(?:no\.?|ending|x+|\*+)|bank|upi|neft|imps|rtgs|avl\.?\s*bal|available\s+bal|wallet|atm)\b"""
    )

    private val HONORIFIC_DOT_PATTERN = Regex(
        """(?i)\b(mr|mrs|ms|dr|shri|sh|smt|m/s|prof)\.\s+"""
    )

    private val KNOWN_ACRONYMS = setOf("ATM", "UPI", "NEFT", "IMPS", "RTGS", "IRCTC", "KFC", "HPCL", "BPCL", "IOCL", "PVR", "LIC", "EMI", "HDFC", "SBI", "ICICI", "POS", "VPA", "TV", "AC")

    /**
     * Returns true when an SMS is a telecom/utility/merchant payment confirmation receipt
     * (e.g. Vi/Jio/Airtel "Payment received for your Vi number") rather than a real bank/wallet alert.
     */
    fun isNonBankReceiptSms(body: String, sender: String? = null): Boolean {
        val cleaned = body.replace("\r", " ").replace("\n", " ").replace(Regex("""\s+"""), " ").trim()
        if (cleaned.isEmpty()) return false
        if (NON_BANK_RECEIPT_PATTERN.containsMatchIn(cleaned)) return true
        val bankName = detectBank(cleaned, sender)
        val accountLast4 = extractAccountLast4(cleaned)
        if (!sender.isNullOrBlank() && bankName == "Bank" && accountLast4 == null &&
            NON_BANK_SENDER_PATTERN.containsMatchIn(sender)
        ) {
            return true
        }
        return bankName == "Bank" && accountLast4 == null && !HAS_BANK_OR_INSTRUMENT_SIGNAL.containsMatchIn(cleaned)
    }

    /**
     * Returns true when an SMS confirms money has ALREADY been reversed, refunded, re-credited,
     * or returned to the user's account (NOT a future "will be refunded" promise).
     */
    fun isExplicitReversalOrRefundCredit(body: String): Boolean {
        val cleaned = body.replace("\r", " ").replace("\n", " ").replace(Regex("""\s+"""), " ").trim()
        if (cleaned.isEmpty()) return false
        if (PENDING_FUTURE_REVERSAL_PATTERN.containsMatchIn(cleaned)) return false
        return COMPLETED_REVERSAL_PATTERN.containsMatchIn(cleaned)
    }

    /**
     * Returns true when an SMS reports a failed/cancelled/declined/timed-out payment WITHOUT
     * confirming an immediate completed reversal/refund credit back to the account.
     */
    fun isFailedOrPendingRefundSms(body: String): Boolean {
        val cleaned = body.replace("\r", " ").replace("\n", " ").replace(Regex("""\s+"""), " ").trim()
        if (cleaned.isEmpty()) return false
        if (PENDING_FUTURE_REVERSAL_PATTERN.containsMatchIn(cleaned)) return true
        return FAILED_PATTERN.containsMatchIn(cleaned) && !COMPLETED_REVERSAL_PATTERN.containsMatchIn(cleaned)
    }

    /**
     * Extracts a 10–18 digit UPI/IMPS/NEFT/RRN reference number when present, used to deduplicate
     * duplicate SMS broadcasts and accurately pair reversals with their original debit.
     */
    fun extractRefNumber(body: String): String? {
        val cleaned = body.replace("\r", " ").replace("\n", " ").replace(Regex("""\s+"""), " ")
        return REF_NUMBER_PATTERN.find(cleaned)?.groupValues?.get(1)
    }

    fun parse(
        body: String,
        sender: String? = null,
        timestamp: Long = System.currentTimeMillis()
    ): ParsedTransaction? {
        val cleaned = body.replace("\r", " ").replace("\n", " ").replace(Regex("""\s+"""), " ").trim()
        if (cleaned.length < 15) return null

        // Reject OTPs, spam, promotions, reminders, failed/pending-refund alerts, and non-bank payment receipts
        if (OTP_PATTERN.containsMatchIn(cleaned)) return null
        if (SPAM_OR_NON_TXN_PATTERN.containsMatchIn(cleaned)) return null
        if (isFailedOrPendingRefundSms(cleaned)) return null
        if (isNonBankReceiptSms(cleaned, sender)) return null

        // Must have an explicit debit or credit signal
        val type = detectTransactionType(cleaned) ?: return null

        // Extract transaction amount (ignoring balance / limit / account numbers)
        val amount = extractAmount(cleaned) ?: return null
        if (amount <= 0.0 || amount >= 100_000_000.0) return null

        val bankName = detectBank(cleaned, sender)
        val accountLast4 = extractAccountLast4(cleaned)
        val normalizedForMerchant = cleaned.replace(HONORIFIC_DOT_PATTERN, "$1 ")
        val merchant = extractMerchant(normalizedForMerchant, type)
        val category = categorize(merchant, cleaned, type)
        val availableBalance = extractAvailableBalance(cleaned)
        val hash = computeHash(sender, cleaned, timestamp)

        return ParsedTransaction(
            amount = amount,
            type = type,
            merchant = merchant,
            bankName = bankName,
            accountLast4 = accountLast4,
            category = category,
            rawSms = body.trim(),
            sender = sender,
            timestamp = timestamp,
            smsHash = hash,
            availableBalance = availableBalance
        )
    }

    private val AVAILABLE_BALANCE_PATTERN = Regex(
        """(?i)\b(?:avl\.?\s*bal(?:ance)?|available\s+bal(?:ance)?|avail\.?\s*bal(?:ance)?|clear\s+bal(?:ance)?|clr\.?\s*bal(?:ance)?|closing\s+bal(?:ance)?|total\s+bal(?:ance)?|net\s+bal(?:ance)?|bal(?:ance)?|avl\.?\s*lmt|avl\.?\s*limit|available\s+limit)\s*(?:is|as\s+on\s+[\d\-/a-zA-Z]+\s+is|:|-|of)?\s*(?:rs\.?|inr|₹)?\s*([\d,]+(?:\.\d{1,2})?)"""
    )

    private val BALANCE_ENQUIRY_PATTERN = Regex(
        """(?i)\b(?:available\s+bal(?:ance)?|avl\.?\s*bal(?:ance)?|closing\s+bal(?:ance)?|clear\s+bal(?:ance)?|total\s+bal(?:ance)?|current\s+bal(?:ance)?)\b.{0,45}?\b(?:rs\.?|inr|₹)\s*([\d,]+(?:\.\d{1,2})?)"""
    )

    fun extractAvailableBalance(text: String): Double? {
        val cleaned = text.replace("\r", " ").replace("\n", " ").replace(Regex("""\s+"""), " ")
        val directMatch = AVAILABLE_BALANCE_PATTERN.find(cleaned)
        if (directMatch != null) {
            val value = directMatch.groupValues[1].replace(",", "").toDoubleOrNull()
            if (value != null && value >= 0.0 && value < 1_000_000_000.0) return value
        }
        val enquiryMatch = BALANCE_ENQUIRY_PATTERN.find(cleaned)
        if (enquiryMatch != null) {
            val value = enquiryMatch.groupValues[1].replace(",", "").toDoubleOrNull()
            if (value != null && value >= 0.0 && value < 1_000_000_000.0) return value
        }
        return null
    }

    /**
     * Parses standalone balance-enquiry SMS messages (e.g. "Your available balance in A/c XX3723 is Rs.4,485.00")
     * without treating them as debit/credit transactions.
     */
    fun parseBalanceAlert(
        body: String,
        sender: String? = null,
        timestamp: Long = System.currentTimeMillis()
    ): ParsedBalanceAlert? {
        val cleaned = body.replace("\r", " ").replace("\n", " ").replace(Regex("""\s+"""), " ").trim()
        if (cleaned.length < 15) return null
        if (OTP_PATTERN.containsMatchIn(cleaned)) return null
        if (SPAM_OR_NON_TXN_PATTERN.containsMatchIn(cleaned)) return null
        // Must explicitly mention balance/limit phrase
        val balance = extractAvailableBalance(cleaned) ?: return null
        val bankName = detectBank(cleaned, sender)
        val accountLast4 = extractAccountLast4(cleaned)
        if (bankName == "Bank" && accountLast4 == null) return null
        return ParsedBalanceAlert(
            bankName = bankName,
            accountLast4 = accountLast4,
            balance = balance,
            timestamp = timestamp
        )
    }

    private fun detectTransactionType(text: String): TransactionType? {
        // Reversal/refund/return credits often quote the original debit earlier in the sentence
        // (e.g. "Rs.200 sent to X has been reversed/credited back to A/c X3723") -> ALWAYS CREDIT.
        if (isExplicitReversalOrRefundCredit(text)) {
            return TransactionType.CREDIT
        }

        val creditMatch = CREDIT_PATTERN.find(text)
        val debitMatch = DEBIT_PATTERN.find(text)

        if (creditMatch == null && debitMatch == null) return null
        if (creditMatch != null && debitMatch == null) return TransactionType.CREDIT
        if (debitMatch != null && creditMatch == null) return TransactionType.DEBIT

        // Both matched! Resolve Indian bank wording carefully:
        val lower = text.lowercase(Locale.ENGLISH)
        // Example: "A/c XX1234 debited for Rs.500 and credited to Swiggy" -> DEBIT
        if (lower.contains("debited") && lower.contains("credited to") &&
            lower.indexOf("debited") < lower.indexOf("credited to")
        ) {
            return TransactionType.DEBIT
        }
        // Example: "Your A/c XX1234 is credited for Rs.2000 and debited from A/c XX5678" -> CREDIT
        if (lower.contains("credited") && lower.contains("debited from") &&
            lower.indexOf("credited") < lower.indexOf("debited from")
        ) {
            return TransactionType.CREDIT
        }
        // Example: "UPI user A/C X1234 debited ... (Refno ...); Zomato credited" -> DEBIT
        if (debitMatch!!.range.first < creditMatch!!.range.first) {
            return TransactionType.DEBIT
        }
        return TransactionType.CREDIT
    }

    private fun extractAmount(text: String): Double? {
        for (match in AMOUNT_WITH_CURRENCY.findAll(text)) {
            val prefixStart = (match.range.first - 35).coerceAtLeast(0)
            val prefix = text.substring(prefixStart, match.range.first)
            if (BALANCE_CONTEXT_BEFORE.containsMatchIn(prefix)) {
                continue
            }
            val value = match.groupValues[1].replace(",", "").toDoubleOrNull()
            if (value != null && value > 0.0) {
                return value
            }
        }

        // Fallback for formats like "A/C X1234 debited by 500.00 on date"
        val verbMatch = AMOUNT_AFTER_VERB.find(text)
        if (verbMatch != null) {
            val value = verbMatch.groupValues[1].replace(",", "").toDoubleOrNull()
            if (value != null && value > 0.0) {
                return value
            }
        }

        return null
    }

    private fun detectBank(text: String, sender: String?): String {
        if (!sender.isNullOrBlank()) {
            val upperSender = sender.uppercase(Locale.ENGLISH)
            for ((token, bank) in BANK_SENDER_MAP) {
                if (upperSender.contains(token)) {
                    return bank
                }
            }
        }

        for ((pattern, bank) in BANK_BODY_MAP) {
            if (pattern.containsMatchIn(text)) {
                return bank
            }
        }

        return "Bank"
    }

    private fun extractAccountLast4(text: String): String? {
        for (pattern in ACCOUNT_PATTERNS) {
            val match = pattern.find(text)
            if (match != null) {
                val digits = match.groupValues[1]
                // Avoid matching years like 2025/2026 accidentally
                if (digits.startsWith("202") && text.substring(
                        (match.range.first - 10).coerceAtLeast(0),
                        match.range.first
                    ).contains("-")
                ) {
                    continue
                }
                return digits
            }
        }
        return null
    }

    private fun extractMerchant(text: String, type: TransactionType): String {
        // Special handling for ATM withdrawals
        if (Regex("""(?i)\b(?:atm\s*(?:cash\s*)?(?:w/d|wdl|withdrawal)|withdrawn\s+(?:at|from)\s+atm|cash\s+withdrawal)\b""").containsMatchIn(text)) {
            return "ATM Withdrawal"
        }

        // Special handling for Salary credit
        if (type == TransactionType.CREDIT && Regex("""(?i)\bsalary\b""").containsMatchIn(text)) {
            return "Salary"
        }

        for (pattern in MERCHANT_PATTERNS) {
            val match = pattern.find(text) ?: continue
            val rawCandidate = if (match.groupValues.size > 2 && match.groupValues[2].isNotBlank()) {
                match.groupValues[2]
            } else {
                match.groupValues[1]
            }
            val normalized = cleanMerchantName(rawCandidate)
            if (normalized.isNotBlank() && normalized.length >= 2) {
                return normalized
            }
        }

        // Fallback check for bare VPA anywhere in text
        val vpaMatch = Regex("""([A-Za-z0-9._\-]+@[A-Za-z0-9._\-]+)""").find(text)
        if (vpaMatch != null) {
            val fromVpa = cleanMerchantName(vpaMatch.groupValues[1])
            if (fromVpa.isNotBlank()) return fromVpa
        }

        return when {
            Regex("""(?i)\brefund\b""").containsMatchIn(text) -> "Refund"
            Regex("""(?i)\bcashback\b""").containsMatchIn(text) -> "Cashback"
            Regex("""(?i)\bupi\b""").containsMatchIn(text) -> "UPI Transfer"
            Regex("""(?i)\bneft\b""").containsMatchIn(text) -> "NEFT Transfer"
            Regex("""(?i)\bimps\b""").containsMatchIn(text) -> "IMPS Transfer"
            type == TransactionType.CREDIT -> "Account Credit"
            else -> "Bank Debit"
        }
    }

    internal fun cleanMerchantName(raw: String): String {
        var name = raw.trim()

        // Strip common ICICI Info prefixes like "UPI/336123456789/Swiggy" or "VPS/Zomato/2026"
        if (name.contains("/")) {
            val parts = name.split("/")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.all { c -> c.isDigit() } }
            val nonPrefix = parts.filterNot {
                val up = it.uppercase(Locale.ENGLISH)
                up in setOf("UPI", "IMPS", "NEFT", "RTGS", "VPS", "POS", "MMT", "IN", "IND", "DR", "CR", "PAY", "P2M", "P2A", "ECOM", "PUR")
            }
            name = nonPrefix.firstOrNull() ?: parts.lastOrNull() ?: name
        }

        // Convert VPA like "swiggy.payu@hdfcbank" or "zomato-online@icici" -> "Swiggy" / "Zomato"
        if (name.contains("@")) {
            val localPart = name.substringBefore("@")
            name = localPart.replace(Regex("""[._\-]+"""), " ")
                .replace(Regex("""\b(?:payu|online|razorpay|paytm|upi|merchant|store|orders?)\b""", RegexOption.IGNORE_CASE), "")
                .trim()
        }

        // Strip trailing noise like "Ref", "UPI", long digits, punctuation
        name = name
            .replace(Regex("""(?i)\s+(?:upi|imps|neft|rtgs|ref(?:no)?|via|on|txn|id|avl|bal)\b.*$"""), "")
            .replace(Regex("""(?i)^(?:vpa|upi|mmt|neft|imps|pos|bil\*|ach\*)\s*[:\-*]?\s*"""), "")
            .replace(Regex("""\b\d{6,}\b"""), "")
            .replace(Regex("""[*_]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', '.', ',', ':', ';', '/', '(', ')')

        if (name.isBlank()) return ""

        // Title-case nicely while preserving known acronyms
        return name.split(" ")
            .filter { it.isNotBlank() }
            .take(4)
            .joinToString(" ") { word ->
                val upper = word.uppercase(Locale.ENGLISH)
                when {
                    upper in KNOWN_ACRONYMS -> upper
                    word.length <= 2 && word.all { it.isUpperCase() } -> word
                    else -> word.lowercase(Locale.ENGLISH)
                        .replaceFirstChar { it.titlecase(Locale.ENGLISH) }
                }
            }
    }

    fun categorize(
        merchant: String,
        rawText: String,
        type: TransactionType
    ): TransactionCategory {
        val hay = "$merchant $rawText".lowercase(Locale.ENGLISH)

        if (type == TransactionType.CREDIT) {
            if (Regex("""\b(salary|payroll|stipend|bonus|dividend|interest\s+credited)\b""").containsMatchIn(hay)) {
                return TransactionCategory.SALARY
            }
        }

        return when {
            Regex("""\b(swiggy|zomato|dominos|domino's|pizza\s*hut|mcdonald|kfc|starbucks|cafe|coffee|ccd|chai|biryani|restaurant|bakery|burger\s*king|subway|eatsure|haldiram|barbeque|dineout|food)\b""").containsMatchIn(hay) ->
                TransactionCategory.FOOD

            Regex("""\b(blinkit|zepto|instamart|bigbasket|dmart|d-mart|jiomart|reliance\s*smart|more\s*retail|supermarket|grocery|groceries|licious|nature's\s*basket|milk|country\s*delight)\b""").containsMatchIn(hay) ->
                TransactionCategory.GROCERIES

            Regex("""\b(petrol|petroleum|petrol\s*pump|diesel|fuel|filling\s*station|gas\s*station|hpcl|bpcl|iocl|indian\s*oil|shell|bharat\s*petroleum|hindustan\s*petroleum)\b""").containsMatchIn(hay) ->
                TransactionCategory.FUEL

            Regex("""\b(emi|loan\s+emi|bajaj\s*finserv|home\s+loan|car\s+loan|personal\s+loan)\b""").containsMatchIn(hay) ->
                TransactionCategory.EMI

            Regex("""\b(sip|mutual\s*fund|zerodha|groww|upstox|kuvera|angel\s*one|nse|bse|ppf|nps|investment)\b""").containsMatchIn(hay) ->
                TransactionCategory.INVESTMENT

            Regex("""\b(uber|ola|rapido|metro|irctc|indigo|air\s*india|vistara|akasa|spicejet|makemytrip|goibibo|redbus|fastag|toll|parking|cab|auto|hotel|flight)\b""").containsMatchIn(hay) ->
                TransactionCategory.TRANSPORT

            Regex("""\b(amazon|flipkart|myntra|ajio|nykaa|meesho|tatacliq|croma|reliance\s*digital|apple|ikea|zara|h&m|uniqlo|westside|decathlon|pantaloons|lifestyle|shoppers\s*stop|lenskart)\b""").containsMatchIn(hay) ->
                TransactionCategory.SHOPPING

            Regex("""\b(jio|airtel|vodafone|vi\s*recharge|bsnl|electricity|bescom|tata\s*power|adani\s*power|broadband|act\s*fibernet|indane|bharat\s*gas|hp\s*gas|water\s*bill|rent|maintenance|insurance|lic|policybazaar|billpay|postpaid|prepaid|recharge|dth|tatasky|tata\s*play)\b""").containsMatchIn(hay) ->
                TransactionCategory.BILLS

            Regex("""\b(apollo|1mg|pharmeasy|netmeds|medplus|hospital|clinic|doctor|diagnostic|pathology|pharmacy|medicine|medical|dental|gym|cult\.?fit|healthify)\b""").containsMatchIn(hay) ->
                TransactionCategory.HEALTH

            Regex("""\b(netflix|spotify|prime\s*video|hotstar|disney|youtube|bookmyshow|pvr|inox|cinepolis|sony\s*liv|zee5|steam|playstation|xbox|movie|cinema)\b""").containsMatchIn(hay) ->
                TransactionCategory.ENTERTAINMENT

            Regex("""\b(atm|cash\s*withdrawal|neft|imps|rtgs|self\s*transfer|wallet|upi\s*transfer)\b""").containsMatchIn(hay) ->
                TransactionCategory.TRANSFERS

            else -> TransactionCategory.OTHER
        }
    }

    private fun computeHash(sender: String?, normalizedBody: String, timestamp: Long): String {
        val minuteBucket = timestamp / 60_000L
        val payload = "${sender.orEmpty().uppercase(Locale.ENGLISH)}|$normalizedBody|$minuteBucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
