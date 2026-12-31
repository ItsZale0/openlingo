package com.alessandro.openlingo.sync

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.feedbackStore by preferencesDataStore(name = "feedback_settings")

/** Preferenze del feedback rapido di verifica (suoni, senza penalità). */
class FeedbackSettings(private val context: Context) {

    val suoniAttivi: Flow<Boolean> = context.feedbackStore.data
        .map { it[SUONI_ATTIVI] ?: true }

    suspend fun setSuoniAttivi(attivo: Boolean) {
        context.feedbackStore.edit { it[SUONI_ATTIVI] = attivo }
    }

    companion object {
        val SUONI_ATTIVI = booleanPreferencesKey("suoni_verifica_attivi")
    }
}
