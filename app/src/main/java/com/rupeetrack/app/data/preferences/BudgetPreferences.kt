package com.rupeetrack.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rupeetrack_prefs")

class BudgetPreferences(private val context: Context) {

    val monthlyBudgetLimit: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[KEY_MONTHLY_BUDGET] ?: DEFAULT_MONTHLY_BUDGET
    }

    val hiddenAccountKeys: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[KEY_HIDDEN_ACCOUNTS] ?: emptySet()
    }

    suspend fun setMonthlyBudgetLimit(limit: Double) {
        val sanitized = limit.coerceAtLeast(0.0)
        context.dataStore.edit { prefs ->
            prefs[KEY_MONTHLY_BUDGET] = sanitized
        }
    }

    suspend fun hideAccount(accountKey: String) {
        val key = accountKey.trim()
        if (key.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_HIDDEN_ACCOUNTS] ?: emptySet()
            prefs[KEY_HIDDEN_ACCOUNTS] = current + key
        }
    }

    suspend fun unhideAccount(accountKey: String) {
        val key = accountKey.trim()
        if (key.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_HIDDEN_ACCOUNTS] ?: emptySet()
            if (key in current) {
                prefs[KEY_HIDDEN_ACCOUNTS] = current - key
            }
        }
    }

    companion object {
        const val DEFAULT_MONTHLY_BUDGET = 20_000.0
        private val KEY_MONTHLY_BUDGET = doublePreferencesKey("monthly_budget_limit")
        private val KEY_HIDDEN_ACCOUNTS = stringSetPreferencesKey("hidden_account_keys")
    }
}
