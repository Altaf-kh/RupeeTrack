package com.rupeetrack.app.data.repository

import android.content.Context
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionDao
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.data.preferences.BudgetPreferences
import com.rupeetrack.app.sms.SmsReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TransactionRepository(
    private val dao: TransactionDao,
    private val budgetPreferences: BudgetPreferences
) {
    val transactions: Flow<List<TransactionEntity>> = dao.observeAll()
    val monthlyBudgetLimit: Flow<Double> = budgetPreferences.monthlyBudgetLimit

    suspend fun insert(transaction: TransactionEntity): Long = dao.insert(transaction)

    suspend fun update(transaction: TransactionEntity) = dao.update(transaction)

    suspend fun delete(transaction: TransactionEntity) = dao.delete(transaction)

    suspend fun setMonthlyBudgetLimit(limit: Double) {
        budgetPreferences.setMonthlyBudgetLimit(limit)
    }

    suspend fun syncFromSmsInbox(context: Context): Int {
        val parsed = SmsReader.readInboxTransactions(context)
        if (parsed.isEmpty()) return 0
        val insertedIds = dao.insertAll(parsed)
        return insertedIds.count { it > 0L }
    }

    suspend fun seedSampleDataIfEmpty() {
        val alreadySeeded = budgetPreferences.sampleSeeded.first()
        if (alreadySeeded || dao.countAll() > 0) return

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        fun ts(daysAgo: Long, hour: Int, minute: Int): Long =
            today.minusDays(daysAgo)
                .atTime(LocalTime.of(hour, minute))
                .atZone(zone)
                .toInstant()
                .toEpochMilli()

        val samples = listOf(
            TransactionEntity(
                amount = 500.0,
                type = TransactionType.DEBIT,
                merchant = "Swiggy",
                bankName = "HDFC",
                accountLast4 = "4821",
                category = TransactionCategory.FOOD,
                timestamp = ts(0, 13, 18),
                rawSms = "Sent Rs.500.00 from HDFC Bank A/c **4821 to VPA swiggy.payu@hdfcbank on 29-12-26. Ref 636412349876.",
                sender = "VK-HDFCBK",
                smsHash = "sample_swiggy_1"
            ),
            TransactionEntity(
                amount = 2000.0,
                type = TransactionType.CREDIT,
                merchant = "Rahul Sharma",
                bankName = "SBI",
                accountLast4 = "9012",
                category = TransactionCategory.TRANSFERS,
                timestamp = ts(0, 10, 42),
                rawSms = "Dear SBI User, your A/c X9012-credited by Rs.2,000.00 on 29Dec26 transfer from RAHUL SHARMA Ref No 636401928374.",
                sender = "AD-SBIINB",
                note = "Split dinner bill",
                smsHash = "sample_rahul_2"
            ),
            TransactionEntity(
                amount = 1850.0,
                type = TransactionType.DEBIT,
                merchant = "Blinkit",
                bankName = "ICICI",
                accountLast4 = "7734",
                category = TransactionCategory.GROCERIES,
                timestamp = ts(1, 19, 5),
                rawSms = "ICICI Bank Acct XX7734 debited for Rs 1,850.00 on 28-Dec-26; BLINKIT credited. UPI:636387654321.",
                sender = "VM-ICICIB",
                smsHash = "sample_blinkit_3"
            ),
            TransactionEntity(
                amount = 3499.0,
                type = TransactionType.DEBIT,
                merchant = "Amazon",
                bankName = "HDFC",
                accountLast4 = "3319",
                category = TransactionCategory.SHOPPING,
                timestamp = ts(1, 15, 22),
                rawSms = "Alert: You've spent Rs.3,499.00 on HDFC Bank Credit Card xx3319 at AMAZON PAY INDIA on 28-12-2026. Avl Limit: Rs.86,501.00.",
                sender = "VK-HDFCCC",
                smsHash = "sample_amazon_4"
            ),
            TransactionEntity(
                amount = 640.0,
                type = TransactionType.DEBIT,
                merchant = "Uber",
                bankName = "Kotak",
                accountLast4 = "5501",
                category = TransactionCategory.TRANSPORT,
                timestamp = ts(2, 9, 15),
                rawSms = "Sent Rs.640.00 from Kotak Bank AC X5501 to uberindia@axisbank on 27-12-26. UPI Ref 636211223344.",
                sender = "JM-KOTAKB",
                smsHash = "sample_uber_5"
            ),
            TransactionEntity(
                amount = 2490.0,
                type = TransactionType.DEBIT,
                merchant = "BESCOM Electricity",
                bankName = "HDFC",
                accountLast4 = "4821",
                category = TransactionCategory.BILLS,
                timestamp = ts(3, 11, 30),
                rawSms = "Rs.2,490.00 debited from A/c **4821 on 26-12-26 towards BESCOM Electricity Bill. Info: BBPS/636199887766.",
                sender = "VK-HDFCBK",
                smsHash = "sample_bescom_6"
            ),
            TransactionEntity(
                amount = 320.0,
                type = TransactionType.DEBIT,
                merchant = "Chai Point",
                bankName = "Cash",
                accountLast4 = null,
                category = TransactionCategory.FOOD,
                timestamp = ts(3, 17, 10),
                rawSms = null,
                sender = null,
                note = "Evening snacks with team",
                isManual = true,
                smsHash = "sample_cash_7"
            ),
            TransactionEntity(
                amount = 7499.0,
                type = TransactionType.DEBIT,
                merchant = "Zomato Gold & Dining",
                bankName = "ICICI",
                accountLast4 = "7734",
                category = TransactionCategory.FOOD,
                timestamp = ts(4, 21, 5),
                rawSms = "INR 7,499.00 spent on ICICI Bank Card XX7734 at ZOMATO DINING on 25-Dec-26. Avl Limit: INR 42,501.00.",
                sender = "VM-ICICIC",
                note = "Family anniversary dinner",
                smsHash = "sample_zomato_8"
            )
        )

        dao.insertAll(samples)
        budgetPreferences.markSampleSeeded()
    }
}
