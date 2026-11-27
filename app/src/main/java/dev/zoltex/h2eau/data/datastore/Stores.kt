package dev.zoltex.h2eau.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.zoltex.h2eau.domain.rhythm.DayWindow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.settingsDataStore by preferencesDataStore("settings")
private val Context.runtimeDataStore by preferencesDataStore("runtime")

data class UserSettings(
    val weightKg: Int = 70,
    val wakeMinute: Int = 7 * 60,
    val bedMinute: Int = 23 * 60,
    val containers: List<Int> = listOf(250, 500, 750),
    val forcedGoalMl: Int? = null,
    val sportMinutes: Int = 0,
    val sportDate: String? = null,
    val hotDayDate: String? = null,
    val notificationsEnabled: Boolean = true,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val progressNotification: Boolean = false,
    val onboardingDone: Boolean = false,
) {
    val window: DayWindow get() = DayWindow(wakeMinute, bedMinute)

    fun sportOn(date: LocalDate): Int = if (sportDate == date.toString()) sportMinutes else 0

    fun hotOn(date: LocalDate): Boolean = hotDayDate == date.toString()
}

class SettingsStore(private val context: Context) {

    private object Keys {
        val WEIGHT = intPreferencesKey("weight")
        val WAKE = intPreferencesKey("wake")
        val BED = intPreferencesKey("bed")
        val CONTAINERS = stringPreferencesKey("containers")
        val FORCED_GOAL = intPreferencesKey("forced_goal")
        val SPORT_MINUTES = intPreferencesKey("sport_minutes")
        val SPORT_DATE = stringPreferencesKey("sport_date")
        val HOT_DATE = stringPreferencesKey("hot_date")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val SOUND = booleanPreferencesKey("sound")
        val VIBRATION = booleanPreferencesKey("vibration")
        val PROGRESS = booleanPreferencesKey("progress")
        val ONBOARDED = booleanPreferencesKey("onboarded")
    }

    val settings: Flow<UserSettings> = context.settingsDataStore.data.map { it.read() }

    suspend fun current(): UserSettings = settings.first()

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.settingsDataStore.edit { it.write(transform(it.read())) }
    }

    suspend fun clear() {
        context.settingsDataStore.edit { it.clear() }
    }

    private fun Preferences.read(): UserSettings {
        val defaults = UserSettings()
        return UserSettings(
            weightKg = this[Keys.WEIGHT] ?: defaults.weightKg,
            wakeMinute = this[Keys.WAKE] ?: defaults.wakeMinute,
            bedMinute = this[Keys.BED] ?: defaults.bedMinute,
            containers = this[Keys.CONTAINERS]?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 3 }
                ?: defaults.containers,
            forcedGoalMl = this[Keys.FORCED_GOAL],
            sportMinutes = this[Keys.SPORT_MINUTES] ?: 0,
            sportDate = this[Keys.SPORT_DATE],
            hotDayDate = this[Keys.HOT_DATE],
            notificationsEnabled = this[Keys.NOTIFICATIONS] ?: true,
            sound = this[Keys.SOUND] ?: true,
            vibration = this[Keys.VIBRATION] ?: true,
            progressNotification = this[Keys.PROGRESS] ?: false,
            onboardingDone = this[Keys.ONBOARDED] ?: false,
        )
    }

    private fun MutablePreferences.write(settings: UserSettings) {
        this[Keys.WEIGHT] = settings.weightKg
        this[Keys.WAKE] = settings.wakeMinute
        this[Keys.BED] = settings.bedMinute
        this[Keys.CONTAINERS] = settings.containers.joinToString(",")
        settings.forcedGoalMl?.let { this[Keys.FORCED_GOAL] = it } ?: remove(Keys.FORCED_GOAL)
        this[Keys.SPORT_MINUTES] = settings.sportMinutes
        settings.sportDate?.let { this[Keys.SPORT_DATE] = it } ?: remove(Keys.SPORT_DATE)
        settings.hotDayDate?.let { this[Keys.HOT_DATE] = it } ?: remove(Keys.HOT_DATE)
        this[Keys.NOTIFICATIONS] = settings.notificationsEnabled
        this[Keys.SOUND] = settings.sound
        this[Keys.VIBRATION] = settings.vibration
        this[Keys.PROGRESS] = settings.progressNotification
        this[Keys.ONBOARDED] = settings.onboardingDone
    }
}

data class RuntimeState(
    val ignoredInRow: Int = 0,
    val pendingReminderAt: Long? = null,
    val lastMessageKey: String? = null,
    val suspendedUntil: Long? = null,
    val nextReminderAt: Long? = null,
    val pendingEvents: List<String> = emptyList(),
    val lastWheelDate: String? = null,
)

class RuntimeStore(private val context: Context) {

    private object Keys {
        val IGNORED = intPreferencesKey("ignored")
        val PENDING_REMINDER = longPreferencesKey("pending_reminder")
        val LAST_MESSAGE = stringPreferencesKey("last_message")
        val SUSPENDED_UNTIL = longPreferencesKey("suspended_until")
        val NEXT_REMINDER = longPreferencesKey("next_reminder")
        val EVENTS = stringPreferencesKey("events")
        val LAST_WHEEL = stringPreferencesKey("last_wheel")
    }

    val state: Flow<RuntimeState> = context.runtimeDataStore.data.map { it.read() }

    suspend fun current(): RuntimeState = state.first()

    suspend fun update(transform: (RuntimeState) -> RuntimeState) {
        context.runtimeDataStore.edit { it.write(transform(it.read())) }
    }

    suspend fun clear() {
        context.runtimeDataStore.edit { it.clear() }
    }

    private fun Preferences.read() = RuntimeState(
        ignoredInRow = this[Keys.IGNORED] ?: 0,
        pendingReminderAt = this[Keys.PENDING_REMINDER],
        lastMessageKey = this[Keys.LAST_MESSAGE],
        suspendedUntil = this[Keys.SUSPENDED_UNTIL],
        nextReminderAt = this[Keys.NEXT_REMINDER],
        pendingEvents = this[Keys.EVENTS]?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
        lastWheelDate = this[Keys.LAST_WHEEL],
    )

    private fun MutablePreferences.write(state: RuntimeState) {
        this[Keys.IGNORED] = state.ignoredInRow
        state.pendingReminderAt?.let { this[Keys.PENDING_REMINDER] = it } ?: remove(Keys.PENDING_REMINDER)
        state.lastMessageKey?.let { this[Keys.LAST_MESSAGE] = it } ?: remove(Keys.LAST_MESSAGE)
        state.suspendedUntil?.let { this[Keys.SUSPENDED_UNTIL] = it } ?: remove(Keys.SUSPENDED_UNTIL)
        state.nextReminderAt?.let { this[Keys.NEXT_REMINDER] = it } ?: remove(Keys.NEXT_REMINDER)
        this[Keys.EVENTS] = state.pendingEvents.joinToString("|")
        state.lastWheelDate?.let { this[Keys.LAST_WHEEL] = it } ?: remove(Keys.LAST_WHEEL)
    }
}
