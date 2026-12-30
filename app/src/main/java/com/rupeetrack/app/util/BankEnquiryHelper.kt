package com.rupeetrack.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

data class BankEnquiryInfo(
    val bankLabel: String,
    val missedCallNumber: String?,
    val smsNumber: String?,
    val smsBody: String?
)

object BankEnquiryHelper {

    fun lookup(bankName: String, accountLast4: String?): BankEnquiryInfo? {
        val name = bankName.trim().lowercase()
        if (name.isEmpty() || name == "cash") return null
        val last4 = accountLast4?.trim()?.takeIf { it.isNotEmpty() }

        return when {
            name.contains("kotak") -> BankEnquiryInfo(
                bankLabel = "Kotak Mahindra Bank",
                missedCallNumber = "18002740110",
                smsNumber = "+919971056767",
                smsBody = "BAL"
            )
            name.contains("sbi") || name.contains("state bank") -> BankEnquiryInfo(
                bankLabel = "State Bank of India",
                missedCallNumber = "09223766666",
                smsNumber = "09223766666",
                smsBody = "BAL"
            )
            name.contains("hdfc") -> BankEnquiryInfo(
                bankLabel = "HDFC Bank",
                missedCallNumber = "18002703333",
                smsNumber = "5676712",
                smsBody = "BAL"
            )
            name.contains("icici") -> BankEnquiryInfo(
                bankLabel = "ICICI Bank",
                missedCallNumber = "9594612612",
                smsNumber = "9215676766",
                smsBody = "IBAL"
            )
            name.contains("axis") -> BankEnquiryInfo(
                bankLabel = "Axis Bank",
                missedCallNumber = "18004195959",
                smsNumber = "56161600",
                smsBody = "BAL"
            )
            name.contains("baroda") || name == "bob" || name.startsWith("bob ") -> BankEnquiryInfo(
                bankLabel = "Bank of Baroda",
                missedCallNumber = "8468001111",
                smsNumber = "8422009988",
                smsBody = if (last4 != null) "BAL $last4" else "BAL"
            )
            name.contains("pnb") || name.contains("punjab national") -> BankEnquiryInfo(
                bankLabel = "Punjab National Bank",
                missedCallNumber = "18001802223",
                smsNumber = null,
                smsBody = null
            )
            name.contains("union bank") || name == "ubi" -> BankEnquiryInfo(
                bankLabel = "Union Bank of India",
                missedCallNumber = "09223008586",
                smsNumber = "09223008486",
                smsBody = "UBAL"
            )
            name.contains("canara") -> BankEnquiryInfo(
                bankLabel = "Canara Bank",
                missedCallNumber = "8886610360",
                smsNumber = null,
                smsBody = null
            )
            name.contains("bank of india") || name == "boi" || name.startsWith("boi ") -> BankEnquiryInfo(
                bankLabel = "Bank of India",
                missedCallNumber = "09015135135",
                smsNumber = "9815545545",
                smsBody = if (last4 != null) "BAL $last4" else "BAL"
            )
            name.contains("idfc") -> BankEnquiryInfo(
                bankLabel = "IDFC First Bank",
                missedCallNumber = "18002700720",
                smsNumber = "5676732",
                smsBody = "BAL"
            )
            name.contains("indusind") -> BankEnquiryInfo(
                bankLabel = "IndusInd Bank",
                missedCallNumber = "18002741000",
                smsNumber = "9212299955",
                smsBody = "BAL"
            )
            name.contains("federal") -> BankEnquiryInfo(
                bankLabel = "Federal Bank",
                missedCallNumber = "8431900900",
                smsNumber = null,
                smsBody = null
            )
            name.contains("rbl") -> BankEnquiryInfo(
                bankLabel = "RBL Bank",
                missedCallNumber = "18004190610",
                smsNumber = "9223366333",
                smsBody = "BAL"
            )
            name.contains("au small") || name == "au" || name.startsWith("au ") -> BankEnquiryInfo(
                bankLabel = "AU Small Finance Bank",
                missedCallNumber = "18001202586",
                smsNumber = "56161600",
                smsBody = "BAL"
            )
            name.contains("idbi") -> BankEnquiryInfo(
                bankLabel = "IDBI Bank",
                missedCallNumber = "18008431122",
                smsNumber = "9820346920",
                smsBody = "BAL"
            )
            name.contains("bandhan") -> BankEnquiryInfo(
                bankLabel = "Bandhan Bank",
                missedCallNumber = "09223008666",
                smsNumber = null,
                smsBody = null
            )
            name.contains("central bank") || name == "cbi" -> BankEnquiryInfo(
                bankLabel = "Central Bank of India",
                missedCallNumber = "9555244442",
                smsNumber = null,
                smsBody = null
            )
            name.contains("maharashtra") || name == "bom" -> BankEnquiryInfo(
                bankLabel = "Bank of Maharashtra",
                missedCallNumber = "09222281818",
                smsNumber = null,
                smsBody = null
            )
            name.contains("karnataka") -> BankEnquiryInfo(
                bankLabel = "Karnataka Bank",
                missedCallNumber = "18004251445",
                smsNumber = null,
                smsBody = null
            )
            name.contains("indian bank") -> BankEnquiryInfo(
                bankLabel = "Indian Bank",
                missedCallNumber = "9677633000",
                smsNumber = null,
                smsBody = null
            )
            name.contains("uco") -> BankEnquiryInfo(
                bankLabel = "UCO Bank",
                missedCallNumber = "18002740123",
                smsNumber = null,
                smsBody = null
            )
            name.contains("india post") || name.contains("ippb") -> BankEnquiryInfo(
                bankLabel = "India Post Payments Bank",
                missedCallNumber = "9650121379",
                smsNumber = null,
                smsBody = null
            )
            else -> null
        }
    }

    fun openDialer(context: Context, phoneNumber: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$phoneNumber")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(context, "Could not open Phone app", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openSmsComposer(context: Context, phoneNumber: String, body: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$phoneNumber")
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(context, "Could not open Messages app", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
