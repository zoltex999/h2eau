package dev.zoltex.h2eau.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.zoltex.h2eau.data.datastore.RuntimeState
import dev.zoltex.h2eau.data.datastore.RuntimeStore
import dev.zoltex.h2eau.data.datastore.SettingsStore
import dev.zoltex.h2eau.data.datastore.UserSettings
import dev.zoltex.h2eau.data.repository.toDomain
import dev.zoltex.h2eau.data.room.WalletEntity
import dev.zoltex.h2eau.domain.economy.ChestKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

class DataCompatibilityTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun preferences(name: String): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { File(folder.root, "$name.preferences_pb") },
    )

    @Test
    fun settingsWrittenByTheCurrentVersionAreReadBack() = runBlocking {
        val store = preferences("settings")
        store.edit {
            it[intPreferencesKey("weight")] = 82
            it[intPreferencesKey("wake")] = 480
            it[intPreferencesKey("bed")] = 1410
            it[stringPreferencesKey("containers")] = "200,400,600"
            it[intPreferencesKey("forced_goal")] = 2600
            it[intPreferencesKey("sport_minutes")] = 30
            it[stringPreferencesKey("sport_date")] = "2026-11-27"
            it[stringPreferencesKey("hot_date")] = "2026-11-27"
            it[booleanPreferencesKey("notifications")] = false
            it[booleanPreferencesKey("sound")] = false
            it[booleanPreferencesKey("vibration")] = true
            it[booleanPreferencesKey("progress")] = true
            it[booleanPreferencesKey("onboarded")] = true
            it[stringPreferencesKey("key_from_a_future_version")] = "ignored"
        }
        val expected = UserSettings(
            weightKg = 82,
            wakeMinute = 480,
            bedMinute = 1410,
            containers = listOf(200, 400, 600),
            forcedGoalMl = 2600,
            sportMinutes = 30,
            sportDate = "2026-11-27",
            hotDayDate = "2026-11-27",
            notificationsEnabled = false,
            sound = false,
            vibration = true,
            progressNotification = true,
            onboardingDone = true,
        )
        assertEquals(expected, SettingsStore(store).current())
    }

    @Test
    fun missingSettingsFallBackToDefaults() = runBlocking {
        assertEquals(UserSettings(), SettingsStore(preferences("empty")).current())
    }

    @Test
    fun malformedContainersFallBackToDefaults() = runBlocking {
        val store = preferences("broken")
        store.edit { it[stringPreferencesKey("containers")] = "250,abc" }
        assertEquals(UserSettings().containers, SettingsStore(store).current().containers)
    }

    @Test
    fun runtimeStateWrittenByTheCurrentVersionIsReadBack() = runBlocking {
        val store = preferences("runtime")
        store.edit {
            it[intPreferencesKey("ignored")] = 2
            it[longPreferencesKey("pending_reminder")] = 1_700_000_000_000L
            it[stringPreferencesKey("last_message")] = "ON_TRACK:1"
            it[longPreferencesKey("next_reminder")] = 1_700_000_900_000L
            it[stringPreferencesKey("events")] = "GOAL:3|LOST:5"
            it[stringPreferencesKey("last_wheel")] = "2026-11-27"
        }
        val expected = RuntimeState(
            ignoredInRow = 2,
            pendingReminderAt = 1_700_000_000_000L,
            lastMessageKey = "ON_TRACK:1",
            nextReminderAt = 1_700_000_900_000L,
            pendingEvents = listOf("GOAL:3", "LOST:5"),
            lastWheelDate = "2026-11-27",
        )
        assertEquals(expected, RuntimeStore(store).current())
    }

    @Test
    fun walletRowWithAnUnknownChestIsStillReadable() {
        val wallet = WalletEntity(
            gems = 340,
            freezes = 1,
            chestProgress = 5,
            bestStreak = 12,
            streak = 9,
            lastEvaluatedDate = "2026-11-26",
            pendingChests = "STANDARD,CHEST_FROM_A_FUTURE_VERSION",
        ).toDomain()
        assertEquals(listOf(ChestKind.STANDARD), wallet.pendingChests)
        assertEquals(LocalDate.of(2026, 11, 26), wallet.lastEvaluated)
        assertEquals(340, wallet.gems)
    }
}
