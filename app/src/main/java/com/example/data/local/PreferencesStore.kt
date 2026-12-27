package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MoodVibe
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vibeDataStore: DataStore<Preferences> by preferencesDataStore(name = "vibesnap_prefs")

class PreferencesStore(private val context: Context) {
  private object Keys {
    val ACTIVE_MOOD = stringPreferencesKey("active_mood")
    val GHOST_MODE = booleanPreferencesKey("ghost_mode")
    val BLUR_SHIELD = booleanPreferencesKey("blur_shield_always_on")
    val AUTO_EXPIRE_ZONE = booleanPreferencesKey("auto_expire_zone")
    val REAL_MOMENT_ALERTS = booleanPreferencesKey("real_moment_alerts")
    val MY_ZONE_ID = stringPreferencesKey("my_zone_id")
    val REAL_MOMENT_DONE = booleanPreferencesKey("real_moment_completed_today")
    val PROMPT_INDEX = intPreferencesKey("prompt_index")
  }

  val preferences: Flow<UserPreferences> = context.vibeDataStore.data.map { prefs ->
    val moodRaw = prefs[Keys.ACTIVE_MOOD] ?: MoodVibe.HYPE.name
    UserPreferences(
      activeMood = runCatching { MoodVibe.valueOf(moodRaw) }.getOrDefault(MoodVibe.HYPE),
      ghostMode = prefs[Keys.GHOST_MODE] ?: false,
      blurShieldAlwaysOn = prefs[Keys.BLUR_SHIELD] ?: true,
      autoExpireZone = prefs[Keys.AUTO_EXPIRE_ZONE] ?: true,
      realMomentAlerts = prefs[Keys.REAL_MOMENT_ALERTS] ?: true,
      myZoneId = prefs[Keys.MY_ZONE_ID]?.ifBlank { null } ?: if (prefs.contains(Keys.MY_ZONE_ID)) null else "zone_coffee",
      realMomentCompletedToday = prefs[Keys.REAL_MOMENT_DONE] ?: false,
      promptIndex = prefs[Keys.PROMPT_INDEX] ?: 0,
    )
  }

  suspend fun setActiveMood(mood: MoodVibe) {
    context.vibeDataStore.edit { it[Keys.ACTIVE_MOOD] = mood.name }
  }

  suspend fun setGhostMode(enabled: Boolean) {
    context.vibeDataStore.edit {
      it[Keys.GHOST_MODE] = enabled
      if (enabled) it[Keys.MY_ZONE_ID] = ""
    }
  }

  suspend fun setBlurShieldAlwaysOn(enabled: Boolean) {
    context.vibeDataStore.edit { it[Keys.BLUR_SHIELD] = enabled }
  }

  suspend fun setAutoExpireZone(enabled: Boolean) {
    context.vibeDataStore.edit { it[Keys.AUTO_EXPIRE_ZONE] = enabled }
  }

  suspend fun setRealMomentAlerts(enabled: Boolean) {
    context.vibeDataStore.edit { it[Keys.REAL_MOMENT_ALERTS] = enabled }
  }

  suspend fun setMyZoneId(zoneId: String?) {
    context.vibeDataStore.edit {
      it[Keys.MY_ZONE_ID] = zoneId.orEmpty()
      if (zoneId != null) it[Keys.GHOST_MODE] = false
    }
  }

  suspend fun markRealMomentCompleted(completed: Boolean) {
    context.vibeDataStore.edit { it[Keys.REAL_MOMENT_DONE] = completed }
  }

  suspend fun cyclePrompt() {
    context.vibeDataStore.edit { prefs ->
      prefs[Keys.PROMPT_INDEX] = (prefs[Keys.PROMPT_INDEX] ?: 0) + 1
      prefs[Keys.REAL_MOMENT_DONE] = false
    }
  }
}
