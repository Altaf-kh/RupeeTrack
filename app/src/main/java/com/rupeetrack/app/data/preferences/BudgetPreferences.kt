package com.rupeetrack.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rupeetrack_prefs")

class BudgetPreferences(private val context: Context) {

    val monthlyBudgetLimit: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[KEY_MONTHLY_BUDGET] ?: DEFAULT_MONTHLY_BUDGET
    }

    val sampleSeeded: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SAMPLE_SEEDED] ?: false
    }

    suspend fun setMonthlyBudgetLimit(limit: Double) {
        val sanitized = limit.coerceAtLeast(0.0)
        context.dataStore.edit { prefs ->
            prefs[KEY_MONTHLY_BUDGET] = sanitized
        }
    }

    suspend fun markSampleSeeded() {
        context.dataStore.edit { prefs ->
            prefs[KEY_SAMPLE_SEEDED] = true
        }
    }

    companion object {
        const val DEFAULT_MONTHLY_BUDGET = 20_000.0
        private val KEY_MONTHLY_BUDGET = doublePreferencesKey("monthly_budget_limit")
        private val KEY_SAMPLE_SEEDED = booleanPreferencesKey("sample_seeded")
    }
}
