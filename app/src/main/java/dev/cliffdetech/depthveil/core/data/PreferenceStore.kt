package dev.cliffdetech.depthveil.core.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.cliffdetech.depthveil.core.model.AppTheme
import dev.cliffdetech.depthveil.core.model.Preferences as AppPreferences
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.depthveilPreferences by preferencesDataStore("depthveil_preferences")

@Singleton
class PreferenceStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val onboardedKey = booleanPreferencesKey("onboarded")
    val preferences = context.depthveilPreferences.data.catch {
        if (it is IOException) emit(emptyPreferences()) else throw it
    }.map {
        AppPreferences(
            theme = AppTheme.entries.firstOrNull { theme -> theme.name == it[themeKey] } ?: AppTheme.SYSTEM,
            onboarded = it[onboardedKey] ?: false
        )
    }
    suspend fun setTheme(theme: AppTheme) {
        context.depthveilPreferences.edit { it[themeKey] = theme.name }
    }
    suspend fun finishOnboarding() {
        context.depthveilPreferences.edit { it[onboardedKey] = true }
    }
}
