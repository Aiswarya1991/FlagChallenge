package com.example.testapp.data


import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "flags_prefs")

class PrefsManager(private val context: Context) {
    companion object {
        val KEY_SCHEDULED = longPreferencesKey("scheduled_start_millis")
        val KEY_CURRENT_INDEX = intPreferencesKey("current_index")
        val KEY_QUESTION_START = longPreferencesKey("question_start_millis")
        val KEY_SCORE = intPreferencesKey("score")
        const val ANSWER_KEY_PREFIX = "ans_" // int preference per question: ans_{index}
    }

    suspend fun saveScheduledStart(millis: Long) = context.dataStore.edit { it[KEY_SCHEDULED] = millis }
    suspend fun readScheduledStart(): Long = context.dataStore.data.map { it[KEY_SCHEDULED] ?: -1L }.first()

    suspend fun saveQuestionStart(millis: Long) = context.dataStore.edit { it[KEY_QUESTION_START] = millis }
    suspend fun readQuestionStart(): Long = context.dataStore.data.map { it[KEY_QUESTION_START] ?: -1L }.first()

    suspend fun saveCurrentIndex(index: Int) = context.dataStore.edit { it[KEY_CURRENT_INDEX] = index }
    suspend fun readCurrentIndex(): Int = context.dataStore.data.map { it[KEY_CURRENT_INDEX] ?: 0 }.first()

    suspend fun saveAnswerFor(index: Int, selectedId: Int) {
        val key = intPreferencesKey("${ANSWER_KEY_PREFIX}${index}")
        context.dataStore.edit { it[key] = selectedId }
    }

    suspend fun readAnswerFor(index: Int): Int? {
        val key = intPreferencesKey("${ANSWER_KEY_PREFIX}${index}")
        val map = context.dataStore.data.map { it[key] }.first()
        return map
    }

    suspend fun readAllPrefsMap() = context.dataStore.data.first()

    suspend fun clearAll() = context.dataStore.edit { it.clear() }
}
