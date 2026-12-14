package dev.routinedonut.data

import android.app.LocaleManager
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.*

data class PlannerSettings(
    val twelve: Boolean = false,
    val notifications: Boolean = true,
    val snooze: Int = 5,
    val language: String = "",
    val sound: ReminderSound = ReminderSound.Mongle,
)

private val Context.store by preferencesDataStore("planner_settings")

@Singleton
class PlannerPreferences @Inject constructor(@ApplicationContext private val context: Context) {
    private val twelve = booleanPreferencesKey("twelve")
    private val alerts = booleanPreferencesKey("alerts")
    private val minutes = intPreferencesKey("minutes")
    private val language = stringPreferencesKey("language")
    private val sound = stringPreferencesKey("sound_channel")
    private val hasLegacyChannel by lazy {
        context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(ReminderSound.System.channelId) != null
    }

    private fun read(p: Preferences) =
        PlannerSettings(
            twelve = p[twelve] ?: false,
            notifications = p[alerts] ?: true,
            snooze = p[minutes] ?: 5,
            language = p[language].orEmpty(),
            sound = ReminderSound.resolve(p[sound], hasLegacyChannel),
        )

    val settings =
        context.store.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .map(::read)

    suspend fun update(change: (PlannerSettings) -> PlannerSettings) {
        context.store.edit { p ->
            val value = change(read(p))
            p[twelve] = value.twelve
            p[alerts] = value.notifications
            p[minutes] = value.snooze
            p[language] = value.language
            p[sound] = value.sound.channelId
        }
    }
}

fun Context.languageChoice(settings: PlannerSettings): String =
    if (Build.VERSION.SDK_INT >= 33)
        getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
    else settings.language

fun Context.setPlatformLanguage(tag: String) {
    if (Build.VERSION.SDK_INT >= 33) {
        getSystemService(LocaleManager::class.java).applicationLocales =
            LocaleList.forLanguageTags(tag)
    }
}

fun Context.localized(settings: PlannerSettings): Context {
    val tag = languageChoice(settings)
    if (tag.isBlank()) return this
    return createConfigurationContext(
        Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
    )
}
