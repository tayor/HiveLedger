package app.hiveledger.android.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.domain.VarroaThresholds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hiveledger_prefs")

data class UserPreferences(
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val varroaThresholds: VarroaThresholds = VarroaThresholds(),
    val seasonStartMonth: Int = 1,
    val darkModeEnabled: Boolean = false,
    val gloveModeEnabled: Boolean = true,
    val keepScreenAwakeDuringInspection: Boolean = true,
    val lastBackupAt: Long = 0L,
    val lastDataMutationAt: Long = 0L
) {
    fun shouldShowBackupNudge(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (lastDataMutationAt == 0L) return false
        if (lastBackupAt >= lastDataMutationAt) return false
        val thirtyDaysMillis = 30L * 24L * 60L * 60L * 1000L
        return (lastBackupAt == 0L) || (nowMillis - lastBackupAt > thirtyDaysMillis)
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val WASH_CAUTION = floatPreferencesKey("varroa_wash_caution")
        val WASH_ACTION = floatPreferencesKey("varroa_wash_action")
        val STICKY_CAUTION = floatPreferencesKey("varroa_sticky_caution")
        val STICKY_ACTION = floatPreferencesKey("varroa_sticky_action")
        val SEASON_START_MONTH = intPreferencesKey("season_start_month")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val GLOVE_MODE = booleanPreferencesKey("glove_mode_enabled")
        val KEEP_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_MUTATION_AT = longPreferencesKey("last_mutation_at")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            unitSystem = runCatching {
                UnitSystem.valueOf(prefs[Keys.UNIT_SYSTEM] ?: UnitSystem.METRIC.name)
            }.getOrDefault(UnitSystem.METRIC),
            varroaThresholds = VarroaThresholds(
                washCautionPercent = prefs[Keys.WASH_CAUTION] ?: 2.0f,
                washActionPercent = prefs[Keys.WASH_ACTION] ?: 3.0f,
                stickyCautionDaily = prefs[Keys.STICKY_CAUTION] ?: 5.0f,
                stickyActionDaily = prefs[Keys.STICKY_ACTION] ?: 10.0f
            ),
            seasonStartMonth = (prefs[Keys.SEASON_START_MONTH] ?: 1).coerceIn(1, 12),
            darkModeEnabled = prefs[Keys.DARK_MODE] ?: false,
            gloveModeEnabled = prefs[Keys.GLOVE_MODE] ?: true,
            keepScreenAwakeDuringInspection = prefs[Keys.KEEP_AWAKE] ?: true,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT] ?: 0L,
            lastDataMutationAt = prefs[Keys.LAST_MUTATION_AT] ?: 0L
        )
    }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        context.dataStore.edit { it[Keys.UNIT_SYSTEM] = unitSystem.name }
    }

    suspend fun setVarroaThresholds(thresholds: VarroaThresholds) {
        context.dataStore.edit {
            it[Keys.WASH_CAUTION] = thresholds.washCautionPercent
            it[Keys.WASH_ACTION] = thresholds.washActionPercent
            it[Keys.STICKY_CAUTION] = thresholds.stickyCautionDaily
            it[Keys.STICKY_ACTION] = thresholds.stickyActionDaily
        }
    }

    suspend fun setSeasonStartMonth(month: Int) {
        context.dataStore.edit { it[Keys.SEASON_START_MONTH] = month.coerceIn(1, 12) }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setGloveMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GLOVE_MODE] = enabled }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
    }

    suspend fun markBackupCompleted(timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }

    suspend fun markDataMutated(timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[Keys.LAST_MUTATION_AT] = timestamp }
    }
}
