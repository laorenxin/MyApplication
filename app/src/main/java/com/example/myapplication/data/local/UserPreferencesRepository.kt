package com.example.myapplication.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

data class UserProfile(
    val userId: String = "",
    val name: String = "",
    val age: String = "",
    val height: String = "",
    val weight: String = "",
    val gender: String = "男",
    val activityLevel: String = "中等",
    val goal: String = "维持健康",
    val isLoggedIn: Boolean = false,
    val isDarkMode: Boolean = false,
    val points: Int = 0,
    val isPremium: Boolean = false, // 商用新增：会员状态
    val premiumExpiry: Long = 0L,   // 商用新增：会员到期时间
    val defaultPaymentMethod: String = "微信支付",
    val searchHistory: List<String> = emptyList()
) {
    val bmi: Float
        get() {
            val h = height.toFloatOrNull() ?: return 0f
            val w = weight.toFloatOrNull() ?: return 0f
            return if (h > 0) w / ((h / 100) * (h / 100)) else 0f
        }

    val suggestedDailyCalories: Int
        get() {
            val h = height.toFloatOrNull() ?: 170f
            val w = weight.toFloatOrNull() ?: 65f
            val a = age.toIntOrNull() ?: 25
            val base = if (gender == "男") {
                10 * w + 6.25 * h - 5 * a + 5
            } else {
                10 * w + 6.25 * h - 5 * a - 161
            }
            val factor = when(activityLevel) {
                "低" -> 1.2
                "中等" -> 1.55
                "高" -> 1.9
                else -> 1.3
            }
            return (base * factor).toInt()
        }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val NAME = stringPreferencesKey("name")
        val AGE = stringPreferencesKey("age")
        val HEIGHT = stringPreferencesKey("height")
        val WEIGHT = stringPreferencesKey("weight")
        val GENDER = stringPreferencesKey("gender")
        val ACTIVITY_LEVEL = stringPreferencesKey("activity_level")
        val GOAL = stringPreferencesKey("goal")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val POINTS = intPreferencesKey("points")
        val IS_PREMIUM = booleanPreferencesKey("is_premium")
        val PREMIUM_EXPIRY = longPreferencesKey("premium_expiry")
        val DEFAULT_PAYMENT = stringPreferencesKey("default_payment")
        val SEARCH_HISTORY = stringSetPreferencesKey("search_history")
    }

    val userProfileFlow: Flow<UserProfile> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            UserProfile(
                userId = preferences[Keys.USER_ID] ?: "",
                name = preferences[Keys.NAME] ?: "",
                age = preferences[Keys.AGE] ?: "",
                height = preferences[Keys.HEIGHT] ?: "",
                weight = preferences[Keys.WEIGHT] ?: "",
                gender = preferences[Keys.GENDER] ?: "男",
                activityLevel = preferences[Keys.ACTIVITY_LEVEL] ?: "中等",
                goal = preferences[Keys.GOAL] ?: "维持健康",
                isLoggedIn = preferences[Keys.IS_LOGGED_IN] ?: false,
                isDarkMode = preferences[Keys.IS_DARK_MODE] ?: false,
                points = preferences[Keys.POINTS] ?: 0,
                isPremium = preferences[Keys.IS_PREMIUM] ?: false,
                premiumExpiry = preferences[Keys.PREMIUM_EXPIRY] ?: 0L,
                defaultPaymentMethod = preferences[Keys.DEFAULT_PAYMENT] ?: "微信支付",
                searchHistory = preferences[Keys.SEARCH_HISTORY]?.toList() ?: emptyList()
            )
        }

    suspend fun saveUserProfile(profile: UserProfile) {
        context.dataStore.edit { preferences ->
            preferences[Keys.USER_ID] = profile.userId
            preferences[Keys.NAME] = profile.name
            preferences[Keys.AGE] = profile.age
            preferences[Keys.HEIGHT] = profile.height
            preferences[Keys.WEIGHT] = profile.weight
            preferences[Keys.GENDER] = profile.gender
            preferences[Keys.ACTIVITY_LEVEL] = profile.activityLevel
            preferences[Keys.GOAL] = profile.goal
            preferences[Keys.IS_LOGGED_IN] = profile.isLoggedIn
            preferences[Keys.IS_DARK_MODE] = profile.isDarkMode
        }
    }

    suspend fun upgradeToPremium(months: Int) {
        context.dataStore.edit { preferences ->
            preferences[Keys.IS_PREMIUM] = true
            val currentExpiry = preferences[Keys.PREMIUM_EXPIRY] ?: System.currentTimeMillis()
            val addition = months * 30L * 24 * 60 * 60 * 1000
            preferences[Keys.PREMIUM_EXPIRY] = currentExpiry + addition
        }
    }

    suspend fun addPoints(amount: Int) {
        context.dataStore.edit { preferences ->
            val current = preferences[Keys.POINTS] ?: 0
            preferences[Keys.POINTS] = current + amount
        }
    }

    suspend fun addSearchTerm(term: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[Keys.SEARCH_HISTORY] ?: emptySet()
            val updated = (setOf(term) + current).take(10).toSet()
            preferences[Keys.SEARCH_HISTORY] = updated
        }
    }

    suspend fun clearSearchHistory() {
        context.dataStore.edit { preferences ->
            preferences.remove(Keys.SEARCH_HISTORY)
        }
    }

    suspend fun setLoginSession(userId: String, isLoggedIn: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.USER_ID] = userId
            preferences[Keys.IS_LOGGED_IN] = isLoggedIn
        }
    }
}
