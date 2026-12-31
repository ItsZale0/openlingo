package com.alessandro.openlingo.sync

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.feedbackStore by preferencesDataStore(name = "feedback_settings")

/** Preferenze del feedback rapido di verifica (suoni, preferenza movimento ridotto, senza penalità). */
class FeedbackSettings(private val context: Context) {

    val suoniAttivi: Flow<Boolean> = context.feedbackStore.data
        .map { it[SUONI_ATTIVI] ?: true }

    suspend fun setSuoniAttivi(attivo: Boolean) {
        context.feedbackStore.edit { it[SUONI_ATTIVI] = attivo }
    }

    /** Preferenza in-app «Riduci animazioni», in aggiunta all'impostazione di sistema. */
    val movimentoRidotto: Flow<Boolean> = context.feedbackStore.data
        .map { it[MOVIMENTO_RIDOTTO] ?: false }

    suspend fun setMovimentoRidotto(attivo: Boolean) {
        context.feedbackStore.edit { it[MOVIMENTO_RIDOTTO] = attivo }
    }

    companion object {
        val SUONI_ATTIVI = booleanPreferencesKey("suoni_verifica_attivi")
        val MOVIMENTO_RIDOTTO = booleanPreferencesKey("movimento_ridotto")
    }
}
