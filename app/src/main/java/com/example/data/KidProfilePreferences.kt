package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kidProfileDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "santa_call_profile"
)

data class KidProfile(
    val kidName: String = "",
    val kidAge: String = "",
    val goodDeedNote: String = "",
    val wishHint: String = "",
    val showSubtitles: Boolean = true,
    val autoListenAfterSanta: Boolean = false,
    val preferAiVoice: Boolean = true
)

class KidProfileRepository(private val context: Context) {

    private object Keys {
        val KID_NAME = stringPreferencesKey("kid_name")
        val KID_AGE = stringPreferencesKey("kid_age")
        val GOOD_DEED_NOTE = stringPreferencesKey("good_deed_note")
        val WISH_HINT = stringPreferencesKey("wish_hint")
        val SHOW_SUBTITLES = booleanPreferencesKey("show_subtitles")
        val AUTO_LISTEN = booleanPreferencesKey("auto_listen")
        val PREFER_AI_VOICE = booleanPreferencesKey("prefer_ai_voice")
    }

    val profileFlow: Flow<KidProfile> = context.kidProfileDataStore.data.map { prefs ->
        KidProfile(
            kidName = prefs[Keys.KID_NAME].orEmpty(),
            kidAge = prefs[Keys.KID_AGE].orEmpty(),
            goodDeedNote = prefs[Keys.GOOD_DEED_NOTE].orEmpty(),
            wishHint = prefs[Keys.WISH_HINT].orEmpty(),
            showSubtitles = prefs[Keys.SHOW_SUBTITLES] ?: true,
            autoListenAfterSanta = prefs[Keys.AUTO_LISTEN] ?: false,
            preferAiVoice = prefs[Keys.PREFER_AI_VOICE] ?: true
        )
    }

    suspend fun saveProfile(profile: KidProfile) {
        context.kidProfileDataStore.edit { prefs ->
            prefs[Keys.KID_NAME] = profile.kidName.trim()
            prefs[Keys.KID_AGE] = profile.kidAge.trim()
            prefs[Keys.GOOD_DEED_NOTE] = profile.goodDeedNote.trim()
            prefs[Keys.WISH_HINT] = profile.wishHint.trim()
            prefs[Keys.SHOW_SUBTITLES] = profile.showSubtitles
            prefs[Keys.AUTO_LISTEN] = profile.autoListenAfterSanta
            prefs[Keys.PREFER_AI_VOICE] = profile.preferAiVoice
        }
    }

    suspend fun setShowSubtitles(show: Boolean) {
        context.kidProfileDataStore.edit { prefs ->
            prefs[Keys.SHOW_SUBTITLES] = show
        }
    }
}
