package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.baatKiyaDataStore: DataStore<Preferences> by preferencesDataStore(name = "baatkiya_prefs")

object LanguagePreferences {
    private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")

    fun observeLanguage(context: Context): Flow<AppLang> =
        context.applicationContext.baatKiyaDataStore.data.map { prefs ->
            if (prefs[KEY_APP_LANGUAGE] == AppLang.BN.code) AppLang.BN else AppLang.EN
        }

    suspend fun setLanguage(context: Context, lang: AppLang) {
        context.applicationContext.baatKiyaDataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = lang.code
        }
    }

    suspend fun initializeFromCloudIfUnset(context: Context, cloudCode: String) {
        context.applicationContext.baatKiyaDataStore.edit { prefs ->
            if (!prefs.contains(KEY_APP_LANGUAGE) && (cloudCode == AppLang.BN.code || cloudCode == AppLang.EN.code)) {
                prefs[KEY_APP_LANGUAGE] = cloudCode
            }
        }
    }
}
