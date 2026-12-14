package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SubscriptionPlan
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tb_scan_prefs")

const val DEFAULT_VERICOUGH_BASE_URL = "https://process-greetings-mazda-doc.trycloudflare.com"

data class UserPreferences(
    val languageCode: String = "ar",
    val disclaimerAccepted: Boolean = false,
    val subscriptionPlan: SubscriptionPlan = SubscriptionPlan.NONE,
    val remainingTrialScans: Int = 3,
    val trialEverActivated: Boolean = false,
    val apiBaseUrl: String = DEFAULT_VERICOUGH_BASE_URL,
    val simulationMode: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val userName: String = "",
    val profilePhotoPath: String = ""
) {
    val isArabic: Boolean get() = languageCode == "ar"
    val canRunScan: Boolean
        get() = when (subscriptionPlan) {
            SubscriptionPlan.MONTHLY, SubscriptionPlan.ANNUAL -> true
            SubscriptionPlan.TRIAL -> remainingTrialScans > 0
            SubscriptionPlan.NONE -> false
        }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")
        val SUBSCRIPTION_PLAN = stringPreferencesKey("subscription_plan")
        val REMAINING_TRIAL_SCANS = intPreferencesKey("remaining_trial_scans")
        val TRIAL_EVER_ACTIVATED = booleanPreferencesKey("trial_ever_activated")
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val SIMULATION_MODE = booleanPreferencesKey("simulation_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USER_NAME = stringPreferencesKey("user_name")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "ar",
            disclaimerAccepted = prefs[Keys.DISCLAIMER_ACCEPTED] ?: false,
            subscriptionPlan = SubscriptionPlan.fromKey(prefs[Keys.SUBSCRIPTION_PLAN] ?: "NONE"),
            remainingTrialScans = prefs[Keys.REMAINING_TRIAL_SCANS] ?: 3,
            trialEverActivated = prefs[Keys.TRIAL_EVER_ACTIVATED] ?: false,
            apiBaseUrl = (prefs[Keys.API_BASE_URL] ?: DEFAULT_VERICOUGH_BASE_URL)
                .trim()
                .trimEnd('/')
                .ifBlank { DEFAULT_VERICOUGH_BASE_URL },
            simulationMode = prefs[Keys.SIMULATION_MODE] ?: true,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            userName = prefs[Keys.USER_NAME].orEmpty().trim(),
            profilePhotoPath = prefs[Keys.PROFILE_PHOTO_PATH].orEmpty()
        )
    }

    suspend fun setLanguage(languageCode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = languageCode
        }
    }

    suspend fun setDisclaimerAccepted(accepted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISCLAIMER_ACCEPTED] = accepted
        }
    }

    suspend fun setApiBaseUrl(url: String) {
        val normalized = url.trim().trimEnd('/').ifBlank { DEFAULT_VERICOUGH_BASE_URL }
        context.dataStore.edit { prefs ->
            prefs[Keys.API_BASE_URL] = normalized
        }
    }

    suspend fun setSimulationMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SIMULATION_MODE] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun updateUserProfile(userName: String, profilePhotoPath: String?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = userName.trim().take(40)
            if (profilePhotoPath != null) {
                prefs[Keys.PROFILE_PHOTO_PATH] = profilePhotoPath
            }
        }
    }

    suspend fun activateFreeTrial() {
        context.dataStore.edit { prefs ->
            val alreadyUsed = prefs[Keys.TRIAL_EVER_ACTIVATED] ?: false
            prefs[Keys.SUBSCRIPTION_PLAN] = SubscriptionPlan.TRIAL.key
            if (!alreadyUsed) {
                prefs[Keys.REMAINING_TRIAL_SCANS] = 3
                prefs[Keys.TRIAL_EVER_ACTIVATED] = true
            }
        }
    }

    suspend fun activateSubscription(plan: SubscriptionPlan) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SUBSCRIPTION_PLAN] = plan.key
        }
    }

    suspend fun consumeTrialScanIfApplicable() {
        context.dataStore.edit { prefs ->
            val currentPlan = SubscriptionPlan.fromKey(prefs[Keys.SUBSCRIPTION_PLAN] ?: "NONE")
            if (currentPlan == SubscriptionPlan.TRIAL) {
                val remaining = prefs[Keys.REMAINING_TRIAL_SCANS] ?: 0
                prefs[Keys.REMAINING_TRIAL_SCANS] = (remaining - 1).coerceAtLeast(0)
            }
        }
    }
}
