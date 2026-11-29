package dev.zoltex.h2eau

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import dev.zoltex.h2eau.data.datastore.RuntimeStore
import dev.zoltex.h2eau.data.datastore.SettingsStore
import dev.zoltex.h2eau.data.datastore.runtimeDataStore
import dev.zoltex.h2eau.data.datastore.settingsDataStore
import dev.zoltex.h2eau.data.repository.HydrationRepository
import dev.zoltex.h2eau.data.room.H2eauDatabase
import dev.zoltex.h2eau.notif.Feedback
import dev.zoltex.h2eau.notif.ReminderCoordinator
import dev.zoltex.h2eau.notif.ReminderScheduler
import dev.zoltex.h2eau.notif.builder.NotificationFactory
import dev.zoltex.h2eau.notif.channels.NotificationChannels
import dev.zoltex.h2eau.ui.AppLanguage
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class H2eauApp : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensure(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            private var started = 0
            override fun onActivityStarted(activity: Activity) {
                started++
                isInForeground = true
            }

            override fun onActivityStopped(activity: Activity) {
                started--
                isInForeground = started > 0
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    companion object {
        @Volatile
        var isInForeground = false
    }
}

val Context.container: AppContainer
    get() = (applicationContext as H2eauApp).container

private object DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}

class AppContainer(context: Context) {
    private val app = context.applicationContext
    val repository = HydrationRepository(H2eauDatabase.create(app), SettingsStore(app.settingsDataStore), RuntimeStore(app.runtimeDataStore), DeviceClock)
    val reminders = ReminderCoordinator(app, repository, ReminderScheduler(app), NotificationFactory(app), Feedback(app))

    init {
        repository.afterChange = { reminders.refreshAll() }
    }
}
