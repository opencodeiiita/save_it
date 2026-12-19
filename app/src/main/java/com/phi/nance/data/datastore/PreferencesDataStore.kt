package com.phi.nance.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.phi.nance.domain.model.Achievement
import com.phi.nance.domain.model.DailyCheckIn
import com.phi.nance.domain.model.LevelUpReward
import com.phi.nance.domain.model.StreakData
import com.phi.nance.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "phinance_prefs")

private val JsonInstance = Json { ignoreUnknownKeys = true }

// ════════════════════════════════════════════════════════════════════════════
//  List serializers — avoids reified generics in extension functions
// ═══════════════════════════════════════════════════════════════════════════

private object ListSerializer {
    fun achievements() = serializer<List<Achievement>>()
    fun dailyCheckIns() = serializer<List<DailyCheckIn>>()
    fun pendingRewards() = serializer<List<LevelUpReward>>()
}

class PreferencesDataStore(private val context: Context) {

    private object Keys {
        // Existing keys
        val CURRENCY            = stringPreferencesKey("currency")
        val THEME_MODE          = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR        = stringPreferencesKey("accent_color")
        val NAV_HIDDEN          = booleanPreferencesKey("nav_hidden_mode")
        val DAILY_CAP           = doublePreferencesKey("daily_cap")
        val YEARLY_CAP          = doublePreferencesKey("yearly_cap")
        val MONTHLY_CAP         = doublePreferencesKey("monthly_cap")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

        // Gamification keys
        val USER_PROFILE       = stringPreferencesKey("user_profile")
        val STREAK_DATA        = stringPreferencesKey("streak_data")
        val ACHIEVEMENTS       = stringPreferencesKey("achievements")
        val DAILY_CHECKINS     = stringPreferencesKey("daily_checkins")
        val PENDING_REWARDS    = stringPreferencesKey("pending_rewards")
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  USER PREFERENCES FLOW
    // ═══════════════════════════════════════════════════════════════════════════

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            currency     = prefs[Keys.CURRENCY] ?: "USD",
            themeMode    = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            accentColor  = prefs[Keys.ACCENT_COLOR]?.let {
                runCatching { AccentColor.valueOf(it) }.getOrNull()
            } ?: AccentColor.VIOLET,
            navHiddenMode       = prefs[Keys.NAV_HIDDEN] ?: false,
            dailyCap            = prefs[Keys.DAILY_CAP]   ?: 0.0,
            yearlyCap           = prefs[Keys.YEARLY_CAP]  ?: 0.0,
            monthlyCap          = prefs[Keys.MONTHLY_CAP] ?: 0.0,
            onboardingComplete  = prefs[Keys.ONBOARDING_COMPLETE] ?: false
        )
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  GAMIFICATION FLOWS
    // ═══════════════════════════════════════════════════════════════════════════

    val userProfile: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        prefs[Keys.USER_PROFILE]
            ?.let { runCatching { JsonInstance.decodeFromString(UserProfile.serializer(), it) }.getOrNull() }
            ?: UserProfile()
    }

    val streakData: Flow<StreakData> = context.dataStore.data.map { prefs ->
        prefs[Keys.STREAK_DATA]
            ?.let { runCatching { JsonInstance.decodeFromString(StreakData.serializer(), it) }.getOrNull() }
            ?: StreakData()
    }

    val achievements: Flow<List<Achievement>> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACHIEVEMENTS]
            ?.let { runCatching { JsonInstance.decodeFromString(ListSerializer.achievements(), it) }.getOrNull() }
            ?: emptyList()
    }

    val dailyCheckIns: Flow<List<DailyCheckIn>> = context.dataStore.data.map { prefs ->
        prefs[Keys.DAILY_CHECKINS]
            ?.let { runCatching { JsonInstance.decodeFromString(ListSerializer.dailyCheckIns(), it) }.getOrNull() }
            ?: emptyList()
    }

    val pendingRewards: Flow<List<LevelUpReward>> = context.dataStore.data.map { prefs ->
        prefs[Keys.PENDING_REWARDS]
            ?.let { runCatching { JsonInstance.decodeFromString(ListSerializer.pendingRewards(), it) }.getOrNull() }
            ?: emptyList()
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  EXISTING SETTERS
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun updateCurrency(currency: String) =
        context.dataStore.edit { it[Keys.CURRENCY] = currency }

    suspend fun updateThemeMode(mode: ThemeMode) =
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }

    suspend fun updateAccentColor(color: AccentColor) =
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = color.name }

    suspend fun updateNavHiddenMode(hidden: Boolean) =
        context.dataStore.edit { it[Keys.NAV_HIDDEN] = hidden }

    suspend fun updateDailyCap(cap: Double) =
        context.dataStore.edit { it[Keys.DAILY_CAP] = cap }

    suspend fun updateYearlyCap(cap: Double) =
        context.dataStore.edit { it[Keys.YEARLY_CAP] = cap }

    suspend fun updateMonthlyCap(cap: Double) =
        context.dataStore.edit { it[Keys.MONTHLY_CAP] = cap }

    suspend fun setOnboardingComplete(complete: Boolean) =
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }

    // ═══════════════════════════════════════════════════════════════════════════
    //  GAMIFICATION SETTERS
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun setUserProfile(profile: UserProfile) =
        context.dataStore.edit { it[Keys.USER_PROFILE] = JsonInstance.encodeToString(UserProfile.serializer(), profile) }

    suspend fun setStreakData(streak: StreakData) =
        context.dataStore.edit { it[Keys.STREAK_DATA] = JsonInstance.encodeToString(StreakData.serializer(), streak) }

    suspend fun setAchievements(achievements: List<Achievement>) =
        context.dataStore.edit { it[Keys.ACHIEVEMENTS] = JsonInstance.encodeToString(ListSerializer.achievements(), achievements) }

    suspend fun setDailyCheckIns(checkIns: List<DailyCheckIn>) =
        context.dataStore.edit { it[Keys.DAILY_CHECKINS] = JsonInstance.encodeToString(ListSerializer.dailyCheckIns(), checkIns) }

    suspend fun setPendingRewards(rewards: List<LevelUpReward>) =
        context.dataStore.edit { it[Keys.PENDING_REWARDS] = JsonInstance.encodeToString(ListSerializer.pendingRewards(), rewards) }
}