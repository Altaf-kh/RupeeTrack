package com.rupeetrack.app.sms

import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsParserTest {

    private val fixedTime = 1798560000000L // Dec 2026 fixed timestamp

    // ==================== HDFC BANK ====================

    @Test
    fun hdfc_upiDebit_parsesCorrectly() {
        val sms = "Sent Rs.500.00 from HDFC Bank A/c **4821 to VPA swiggy.payu@hdfcbank on 29-12-26. Ref 636412349876."
        val parsed = SmsParser.parse(sms, sender = "VK-HDFCBK", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(500.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("HDFC", parsed.bankName)
        assertEquals("4821", parsed.accountLast4)
        assertEquals(TransactionCategory.FOOD, parsed.category)
        assertTrue(parsed.merchant.contains("Swiggy", ignoreCase = true))
    }

    @Test
    fun hdfc_creditCardSpend_ignoresAvailableLimit() {
        val sms = "Alert: You've spent Rs.3,499.50 on HDFC Bank Credit Card xx3319 at AMAZON PAY INDIA on 28-12-2026. Avl Limit: Rs.86,500.50. Not you? Call 18002586161."
        val parsed = SmsParser.parse(sms, sender = "VK-HDFCCC", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(3499.50, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("HDFC", parsed.bankName)
        assertEquals("3319", parsed.accountLast4)
        assertEquals(TransactionCategory.SHOPPING, parsed.category)
        assertTrue(parsed.merchant.contains("Amazon", ignoreCase = true))
    }

    @Test
    fun hdfc_salaryCredit_parsesAsCreditSalary() {
        val sms = "INR 85,000.00 credited to HDFC Bank A/c **4821 on 28-12-26 towards SALARY NEFT-ACME TECHNOLOGIES. Avl Bal: INR 1,12,450.00"
        val parsed = SmsParser.parse(sms, sender = "AD-HDFCBK", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(85000.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals("HDFC", parsed.bankName)
        assertEquals("4821", parsed.accountLast4)
        assertEquals(TransactionCategory.SALARY, parsed.category)
    }

    @Test
    fun hdfc_debitWithNeverShareOtpFooter_stillParsed() {
        val sms = "Rs.1,250.00 debited from A/c XX4821 at ZOMATO on 29-12-26. Never share OTP or PIN with anyone."
        val parsed = SmsParser.parse(sms, sender = "VK-HDFCBK", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(1250.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(TransactionCategory.FOOD, parsed.category)
    }

    // ==================== SBI ====================

    @Test
    fun sbi_upiDebitWithoutCurrencySymbol_parsesCorrectly() {
        val sms = "Dear UPI user A/C X9012 debited by 250.00 on date 29Dec26 trf to UBER INDIA Refno 636400998877. If not u? call 1800111109."
        val parsed = SmsParser.parse(sms, sender = "AD-SBIUPI", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(250.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("SBI", parsed.bankName)
        assertEquals("9012", parsed.accountLast4)
        assertEquals(TransactionCategory.TRANSPORT, parsed.category)
        assertTrue(parsed.merchant.contains("Uber", ignoreCase = true))
    }

    @Test
    fun sbi_accountCredited_parsesAsCredit() {
        val sms = "Dear SBI User, your A/c X9012-credited by Rs.2,000.00 on 29Dec26 transfer from RAHUL SHARMA Ref No 636401928374 -SBI"
        val parsed = SmsParser.parse(sms, sender = "AD-SBIINB", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(2000.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals("SBI", parsed.bankName)
        assertEquals("9012", parsed.accountLast4)
        assertTrue(parsed.merchant.contains("Rahul", ignoreCase = true))
    }

    @Test
    fun sbi_atmWithdrawal_parsesAsAtmTransfer() {
        val sms = "Dear Customer, Rs.5,000.00 withdrawn at ATM S1NW001 from A/c X9012 on 27Dec26. Avl Bal Rs.19,320.50."
        val parsed = SmsParser.parse(sms, sender = "JM-ATMSBI", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(5000.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("SBI", parsed.bankName)
        assertEquals("ATM Withdrawal", parsed.merchant)
        assertEquals(TransactionCategory.TRANSFERS, parsed.category)
    }

    @Test
    fun sbi_creditedWithDebitedFromClause_parsesAsCredit() {
        val sms = "Your a/c no. XXXXXXXX9012 is credited for Rs.1,500.00 on 26-12-26 and debited from a/c no. XXXXXXXX4321 (UPI Ref no 636123456789)"
        val parsed = SmsParser.parse(sms, sender = "VM-SBIINB", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(1500.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals("SBI", parsed.bankName)
    }

    @Test
    fun sbi_creditCardSpend_parsesCorrectly() {
        val sms = "Rs.1,999.00 spent on your SBI Credit Card ending 6789 at FLIPKART on 24/12/26. Available Limit Rs.48,001.00."
        val parsed = SmsParser.parse(sms, sender = "AD-SBICRD", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(1999.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("SBI", parsed.bankName)
        assertEquals("6789", parsed.accountLast4)
        assertEquals(TransactionCategory.SHOPPING, parsed.category)
    }

    // ==================== KOTAK MAHINDRA BANK ====================

    @Test
    fun kotak_upiSent_parsesCorrectly() {
        val sms = "Sent Rs.640.00 from Kotak Bank AC X5501 to rapido.ride@ybl on 27-12-26. UPI Ref 636211223344."
        val parsed = SmsParser.parse(sms, sender = "JM-KOTAKB", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(640.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("Kotak", parsed.bankName)
        assertEquals("5501", parsed.accountLast4)
        assertEquals(TransactionCategory.TRANSPORT, parsed.category)
    }

    @Test
    fun kotak_savingsCredit_parsesCorrectly() {
        val sms = "Received Rs.4,500.00 in your Kotak Bank AC X5501 from ananya.verma@okicici on 28-12-26. UPI Ref: 636312341234."
        val parsed = SmsParser.parse(sms, sender = "VK-KOTAKB", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(4500.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals("Kotak", parsed.bankName)
        assertEquals("5501", parsed.accountLast4)
    }

    @Test
    fun kotak_creditCardSpend_parsesCorrectly() {
        val sms = "Transaction of Rs.799.00 has been made on Kotak Credit Card xx8822 at NETFLIX on 25-12-26. Avl limit Rs.75,201.00."
        val parsed = SmsParser.parse(sms, sender = "AD-KOTAKB", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(799.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("Kotak", parsed.bankName)
        assertEquals("8822", parsed.accountLast4)
        assertEquals(TransactionCategory.ENTERTAINMENT, parsed.category)
    }

    // ==================== ICICI BANK ====================

    @Test
    fun icici_upiDebitWithCreditedMerchant_parsesAsDebit() {
        val sms = "ICICI Bank Acct XX7734 debited for Rs 1,850.00 on 28-Dec-26; BLINKIT credited. UPI:636387654321. Call 18002662 for dispute."
        val parsed = SmsParser.parse(sms, sender = "VM-ICICIB", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(1850.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("ICICI", parsed.bankName)
        assertEquals("7734", parsed.accountLast4)
        assertEquals(TransactionCategory.GROCERIES, parsed.category)
    }

    @Test
    fun icici_creditCardSpend_parsesCorrectly() {
        val sms = "INR 7,499.00 spent on ICICI Bank Card XX7734 at STARBUCKS COFFEE on 25-Dec-26. Avl Lmt: INR 42,501.00."
        val parsed = SmsParser.parse(sms, sender = "VM-ICICIC", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(7499.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("ICICI", parsed.bankName)
        assertEquals("7734", parsed.accountLast4)
        assertEquals(TransactionCategory.FOOD, parsed.category)
    }

    @Test
    fun icici_debitWithInfoField_extractsMerchant() {
        val sms = "Dear Customer, your ICICI Bank Account XX7734 has been debited with Rs.899.00 on 23-Dec-26. Info: UPI/635812349999/APOLLO PHARMACY. Avl Bal: Rs.24,100.00."
        val parsed = SmsParser.parse(sms, sender = "AX-ICICIB", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(899.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("ICICI", parsed.bankName)
        assertEquals(TransactionCategory.HEALTH, parsed.category)
        assertTrue(parsed.merchant.contains("Apollo", ignoreCase = true))
    }

    @Test
    fun icici_refundCredited_parsesAsCredit() {
        val sms = "Dear Customer, refund of Rs.1,299.00 credited to your ICICI Bank Credit Card XX7734 on 24-Dec-26."
        val parsed = SmsParser.parse(sms, sender = "VM-ICICIC", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(1299.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals("ICICI", parsed.bankName)
    }

    // ==================== AXIS & OTHER UPI ====================

    @Test
    fun axis_billPayment_parsesAsBills() {
        val sms = "INR 2,490.00 debited from Axis Bank A/c no. XX1122 on 26-12-26 towards BESCOM ELECTRICITY. Avl bal: INR 15,000.00"
        val parsed = SmsParser.parse(sms, sender = "BP-AXISBK", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(2490.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("Axis", parsed.bankName)
        assertEquals("1122", parsed.accountLast4)
        assertEquals(TransactionCategory.BILLS, parsed.category)
    }

    @Test
    fun rupeeSymbol_upiPayment_parsesCorrectly() {
        val sms = "Paid ₹320.00 to ZEPTO via UPI from A/c XX9900 on 29-12-26."
        val parsed = SmsParser.parse(sms, sender = "JD-UPIBNK", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(320.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(TransactionCategory.GROCERIES, parsed.category)
        assertTrue(parsed.merchant.contains("Zepto", ignoreCase = true))
    }

    // ==================== OTP / SPAM / NON-TRANSACTION REJECTION ====================

    @Test
    fun otpMessages_areRejected() {
        val otpSamples = listOf(
            "482910 is your OTP for HDFC Bank Card transaction of Rs.4,999.00 at AMAZON. Valid for 5 mins. Do not share.",
            "Your OTP is 783214 to login to SBI YONO. Do not share this One Time Password with anyone.",
            "Use OTP 112233 to complete your payment of Rs.500.00 on Swiggy.",
            "654321 is the verification code for your ICICI NetBanking transfer of INR 10,000.",
            "Dear Customer, 908172 is your secret code for UPI MPIN reset. Valid for 3 minutes."
        )

        otpSamples.forEach { sms ->
            assertNull("Should reject OTP SMS: $sms", SmsParser.parse(sms, "VK-HDFCBK", fixedTime))
        }
    }

    @Test
    fun spamPromosAndReminders_areRejected() {
        val spamSamples = listOf(
            "Congratulations! You are pre-approved for an instant loan of Rs.5,00,000 at 10.5% p.a. Apply now: bit.ly/loan123",
            "Get up to Rs.2,000 cashback offer on HDFC Credit Card! Spend Rs.5,000 today. Claim now!",
            "Dear Customer, your credit card bill of Rs.18,450.00 is due on 05-Jan-27. Minimum due Rs.925.00.",
            "Your e-statement for A/c XX4821 has been generated for Nov 2026. Total due Rs.12,300.",
            "Your KYC is pending! Update now or your account will be blocked. Click here tinyurl.com/xyz",
            "Your transaction of Rs.1,500.00 on ICICI Bank Card XX7734 was declined due to insufficient funds.",
            "Payment failed! Rs.899.00 could not be processed at Flipkart.",
            "Rahul has requested Rs.500.00 via UPI collect request. Open app to approve.",
            "Your available balance in A/c XX4821 as on 29-12-26 is Rs.42,150.00.",
            "UPI AutoPay mandate created for Rs.649.00 towards Netflix.",
            "OK"
        )

        spamSamples.forEach { sms ->
            assertNull("Should reject spam/non-txn SMS: $sms", SmsParser.parse(sms, "AD-PROMOS", fixedTime))
        }
    }

    // ==================== HASH & FORMATTING ====================

    @Test
    fun sameSmsInSameMinute_producesSameHash() {
        val sms = "Sent Rs.500.00 from HDFC Bank A/c **4821 to VPA swiggy@hdfcbank on 29-12-26."
        val a = SmsParser.parse(sms, "VK-HDFCBK", fixedTime)
        val b = SmsParser.parse(sms, "VK-HDFCBK", fixedTime + 15_000L)

        assertNotNull(a)
        assertNotNull(b)
        assertEquals(a!!.smsHash, b!!.smsHash)
    }

    @Test
    fun indianCurrencyFormatting_matchesExpected() {
        assertEquals("-₹500", FormatUtils.formatSignedCurrency(500.0, isCredit = false))
        assertEquals("+₹2,000", FormatUtils.formatSignedCurrency(2000.0, isCredit = true))
        assertEquals("₹1,25,000", FormatUtils.formatCurrency(125000.0, showDecimalsIfNonZero = false))
        assertEquals("₹3,499.50", FormatUtils.formatCurrency(3499.5, showDecimalsIfNonZero = true))
    }

    // ==================== ACCOUNT BALANCE EXTRACTION ====================

    @Test
    fun transactionSms_extractsAvailableBalanceSeparatelyFromAmount() {
        val hdfc = SmsParser.parse(
            "INR 85,000.00 credited to HDFC Bank A/c **4821 on 28-12-26 towards SALARY. Avl Bal: INR 1,12,450.00",
            sender = "AD-HDFCBK",
            timestamp = fixedTime
        )
        assertNotNull(hdfc)
        assertEquals(85000.0, hdfc!!.amount, 0.001)
        assertEquals(112450.0, hdfc.availableBalance!!, 0.001)

        val sbi = SmsParser.parse(
            "Dear Customer, Rs.5,000.00 withdrawn at ATM S1NW001 from A/c X9012 on 27Dec26. Avl Bal Rs.19,320.50.",
            sender = "JM-ATMSBI",
            timestamp = fixedTime
        )
        assertNotNull(sbi)
        assertEquals(5000.0, sbi!!.amount, 0.001)
        assertEquals(19320.50, sbi.availableBalance!!, 0.001)

        val kotak = SmsParser.parse(
            "Sent Rs.250.00 from Kotak Bank A/c X3723 to tea@ybl on 10-12-26. Avl Bal: Rs.4,485.00",
            sender = "JM-KOTAKB",
            timestamp = fixedTime
        )
        assertNotNull(kotak)
        assertEquals(250.0, kotak!!.amount, 0.001)
        assertEquals("3723", kotak.accountLast4)
        assertEquals(4485.0, kotak.availableBalance!!, 0.001)
    }

    @Test
    fun balanceOnlySms_parsedAsBalanceAlertNotTransaction() {
        val sms = "Your available balance in A/c XX3723 as on 29-12-26 is Rs.4,485.00."
        assertNull(SmsParser.parse(sms, sender = "VK-KOTAKB", timestamp = fixedTime))

        val alert = SmsParser.parseBalanceAlert(sms, sender = "VK-KOTAKB", timestamp = fixedTime)
        assertNotNull(alert)
        assertEquals("Kotak", alert!!.bankName)
        assertEquals("3723", alert.accountLast4)
        assertEquals(4485.0, alert.balance, 0.001)
    }

    // ==================== NON-BANK RECEIPTS & REGRESSION TESTS ====================

    @Test
    fun telecomAndBillerReceipts_areRejectedAsNonBankConfirmations() {
        val receipts = listOf(
            "VM-ViCARE" to "Payment of Rs. 512.36 received for your Vi number 9876543210. Thank you!",
            "AD-Vi" to "We have received Rs.512.36 against your Vi postpaid bill. Ref 123456.",
            "JM-VODA" to "Recharge of Rs.512.36 is successful on your Vi number 9876543210. Pack activated.",
            "AX-JIOINF" to "Recharge of Rs.299.00 credited to your Jio number 9988776655. Thank you for recharging.",
            "VK-AIRTEL" to "Thank you for your payment of Rs.479.00 received for your Airtel number.",
            "JD-BESCOM" to "Bill payment of Rs.1,240.00 received towards your electricity bill."
        )

        receipts.forEach { (sender, sms) ->
            assertNull("Should reject non-bank confirmation ($sender): $sms", SmsParser.parse(sms, sender, fixedTime))
        }
    }

    @Test
    fun kotak_vodafoneIdeaDebit_stillParsedAsBillsDebit() {
        val sms = "Sent Rs.512.36 from Kotak Bank AC X3723 to Vodafone Idea Limited on 31-12-26. UPI Ref 636512345678."
        val parsed = SmsParser.parse(sms, sender = "JM-KOTAKB", timestamp = fixedTime)

        assertNotNull(parsed)
        assertEquals(512.36, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("Kotak", parsed.bankName)
        assertEquals("3723", parsed.accountLast4)
        assertEquals(TransactionCategory.BILLS, parsed.category)
    }

    @Test
    fun kotak_honorificAndPetroleum_parsedCleanly() {
        val personSms = "Sent Rs.4,248.00 from Kotak Bank AC X3723 to Mr. Rajesh Kumar on 31-12-26. Ref 636500112233."
        val personParsed = SmsParser.parse(personSms, sender = "JM-KOTAKB", timestamp = fixedTime)
        assertNotNull(personParsed)
        assertEquals("Mr Rajesh Kumar", personParsed!!.merchant)
        assertEquals(TransactionType.DEBIT, personParsed.type)

        val fuelSms = "Sent Rs.100.00 from Kotak Bank AC X3723 to M M PETROLEUM on 31-12-26. Ref 636500445566."
        val fuelParsed = SmsParser.parse(fuelSms, sender = "JM-KOTAKB", timestamp = fixedTime)
        assertNotNull(fuelParsed)
        assertEquals(TransactionCategory.FUEL, fuelParsed!!.category)
    }

    // ==================== FAILED / REVERSED / REFUND / REF NO. ====================

    @Test
    fun failedAndPendingRefundAlerts_areRejected() {
        val failedSamples = listOf(
            "Your UPI transaction of Rs.200.00 sent to Rangrej Mohammad Sak Has from Kotak Bank AC X3723 has failed.",
            "Rs.200.00 debited from Kotak Bank AC X3723 has failed and will be refunded within 3-5 working days.",
            "Transaction of Rs.4,248.00 from AC X3723 could not be completed. If debited, amount will be reversed.",
            "Payment of Rs.200.00 to Sandeep Kumar timed out and was cancelled.",
            "Your IMPS transfer of Rs.2,000.00 from HDFC Bank A/c **4821 was rejected by beneficiary bank.",
            "Rs.500.00 debited from SBI A/c X9012. Refund initiated; will be credited within 48 hrs."
        )

        failedSamples.forEach { sms ->
            assertTrue("Should detect failed/pending: $sms", SmsParser.isFailedOrPendingRefundSms(sms))
            assertNull("Should reject failed/pending SMS: $sms", SmsParser.parse(sms, "JM-KOTAKB", fixedTime))
        }
    }

    @Test
    fun completedReversalAndRefundSms_alwaysParsedAsCreditEvenAfterDebitWord() {
        val reversalSamples = listOf(
            "Sent Rs.200.00 from Kotak Bank AC X3723 to Rangrej Mohammad Sak Has on 31-12-26 failed and has been reversed to your account. Ref 636599887766.",
            "Debit of Rs.200.00 on Kotak Bank AC X3723 has been reversed back. Avl Bal: Rs.5,000.00. UPI Ref 636599887766.",
            "UPI txn of Rs.4,248.00 paid from HDFC Bank A/c **4821 has been auto-reversed. Credited back to A/c **4821.",
            "Your transaction of Rs.350.00 on ICICI Bank Card XX7734 was refunded to your account on 31-Dec-26.",
            "Rs.200.00 sent from SBI A/c X9012 returned to your account. Refno 636511223344.",
            "Reversal of Rs.200.00 for failed UPI txn credited to Kotak Bank AC X3723. Ref 636599887766."
        )

        reversalSamples.forEach { sms ->
            assertTrue("Should detect completed reversal: $sms", SmsParser.isExplicitReversalOrRefundCredit(sms))
            val parsed = SmsParser.parse(sms, "JM-KOTAKB", fixedTime)
            assertNotNull("Should parse completed reversal as CREDIT: $sms", parsed)
            assertEquals("Must be CREDIT, not DEBIT for: $sms", TransactionType.CREDIT, parsed!!.type)
        }
    }

    @Test
    fun extractRefNumber_extractsCommonIndianBankFormats() {
        assertEquals(
            "636599887766",
            SmsParser.extractRefNumber("Sent Rs.200.00 from Kotak Bank AC X3723. UPI Ref 636599887766.")
        )
        assertEquals(
            "636400998877",
            SmsParser.extractRefNumber("Dear UPI user A/C X9012 debited by 250.00 Refno 636400998877.")
        )
        assertEquals(
            "636387654321",
            SmsParser.extractRefNumber("ICICI Bank Acct XX7734 debited for Rs 1,850.00; BLINKIT credited. UPI:636387654321.")
        )
        assertNull(SmsParser.extractRefNumber("Sent Rs.500.00 from HDFC Bank A/c **4821 on 29-12-26."))
    }

    // ==================== CREDIT CARD DETECTION ====================

    @Test
    fun creditCardDetection_matchesCreditCardsAndExcludesBankAndDebitCards() {
        assertTrue(
            SmsParser.isCreditCardSms(
                "Alert: You've spent Rs.3,499.50 on HDFC Bank Credit Card xx3319 at AMAZON on 28-12-26. Avl Limit: Rs.86,500.50.",
                "VK-HDFCCC"
            )
        )
        assertTrue(
            SmsParser.isCreditCardSms(
                "Rs.1,999.00 spent on your SBI Credit Card ending 6789 at FLIPKART on 24/12/26. Available Limit Rs.48,001.00.",
                "AD-SBICRD"
            )
        )
        assertTrue(
            SmsParser.isCreditCardSms(
                "Dear Customer, refund of Rs.1,299.00 credited to your ICICI Bank Card XX7734 on 24-Dec-26.",
                "VM-ICICIC"
            )
        )
        assertTrue(
            SmsParser.isCreditCardSms(
                "Transaction of Rs.799.00 has been made on Kotak Credit Card xx8822 at NETFLIX on 25-12-26.",
                "AD-KOTAKB"
            )
        )
        // Must NOT classify plain bank savings or Debit Card as Credit Card
        assertTrue(
            !SmsParser.isCreditCardSms(
                "Sent Rs.500.00 from Kotak Bank AC X3723 to Swiggy on 29-12-26. Avl Bal: Rs.4,000.00.",
                "JM-KOTAKB"
            )
        )
        assertTrue(
            !SmsParser.isCreditCardSms(
                "Rs.800.00 spent on HDFC Bank Debit Card xx4821 at DMART on 29-12-26.",
                "VK-HDFCBK"
            )
        )
    }
}
