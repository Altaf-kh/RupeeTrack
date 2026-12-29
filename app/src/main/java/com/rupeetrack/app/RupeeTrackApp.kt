package com.rupeetrack.app

import android.app.Application
import com.rupeetrack.app.data.local.AppDatabase
import com.rupeetrack.app.data.preferences.BudgetPreferences
import com.rupeetrack.app.data.repository.TransactionRepository

class RupeeTrackApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val budgetPreferences: BudgetPreferences by lazy { BudgetPreferences(this) }
    val repository: TransactionRepository by lazy {
        TransactionRepository(
            dao = database.transactionDao(),
            budgetPreferences = budgetPreferences
        )
    }
}
