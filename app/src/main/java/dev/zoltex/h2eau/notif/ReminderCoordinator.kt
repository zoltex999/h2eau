package dev.zoltex.h2eau.notif

import android.content.Context
import android.os.Build
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.datastore.RuntimeState
import dev.zoltex.h2eau.data.repository.HydrationRepository
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.rhythm.Rhythm
import dev.zoltex.h2eau.domain.scheduler.DueDecision
import dev.zoltex.h2eau.domain.scheduler.MessagePicker
import dev.zoltex.h2eau.domain.scheduler.MessageTone
import dev.zoltex.h2eau.domain.scheduler.MessageTones
import dev.zoltex.h2eau.domain.scheduler.ReminderInput
import dev.zoltex.h2eau.domain.scheduler.ReminderPlanner
import dev.zoltex.h2eau.domain.streak.StreakEvent
import dev.zoltex.h2eau.notif.builder.NotificationFactory
import dev.zoltex.h2eau.notif.channels.NotificationChannels
import dev.zoltex.h2eau.ui.pixel.Face
import dev.zoltex.h2eau.ui.pixel.MascotLook
import dev.zoltex.h2eau.widget.WidgetUpdater
import java.time.Instant
import java.time.LocalDateTime
import kotlin.random.Random

class ReminderCoordinator(
    private val context: Context,
    private val repository: HydrationRepository,
    private val scheduler: ReminderScheduler,
    private val factory: NotificationFactory,
    private val feedback: Feedback,
) {

    private fun days(count: Int): String = context.resources.getQuantityString(R.plurals.days, count, count)

    private fun toMillis(time: LocalDateTime): Long = time.atZone(repository.zone()).toInstant().toEpochMilli()

    private fun toLocal(millis: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), repository.zone())

    private fun input(snapshot: TodaySnapshot, runtime: RuntimeState) = ReminderInput(
        now = snapshot.now,
        window = snapshot.settings.window,
        goalMl = snapshot.goal.totalMl,
        drunkMl = snapshot.drunkMl,
        lastIntakeAt = snapshot.intakes.maxByOrNull { it.timestamp }?.let { toLocal(it.timestamp) },
        ignoredInRow = runtime.ignoredInRow,
        suspendedUntil = runtime.suspendedUntil?.let(::toLocal),
    )

    fun canScheduleExact(): Boolean = scheduler.canScheduleExact()

    suspend fun refreshAll() {
        replan()
        val snapshot = repository.snapshot()
        updateProgress(snapshot)
        WidgetUpdater.updateAll(context)
    }

    suspend fun resume() {
        val next = repository.runtimeState().nextReminderAt
        if (next == null || next <= repository.nowMillis()) replan() else scheduler.scheduleReminder(next)
        updateProgress(repository.snapshot())
        WidgetUpdater.updateAll(context)
    }

    suspend fun replan() {
        val snapshot = repository.snapshot()
        if (!snapshot.settings.onboardingDone || !snapshot.settings.notificationsEnabled) {
            scheduler.cancelReminder()
            repository.updateRuntime { it.copy(nextReminderAt = null) }
            return
        }
        schedule(ReminderPlanner.next(input(snapshot, repository.runtimeState())))
    }

    private suspend fun schedule(at: LocalDateTime) {
        val millis = toMillis(at)
        scheduler.scheduleReminder(millis)
        repository.updateRuntime { it.copy(nextReminderAt = millis) }
    }

    fun scheduleMidnight() {
        scheduler.scheduleMidnight(toMillis(repository.today().plusDays(1).atStartOfDay().plusMinutes(1)))
    }

    suspend fun snooze() {
        factory.cancel(NotificationFactory.ID_REMINDER)
        repository.updateRuntime { it.copy(pendingReminderAt = null) }
        schedule(repository.now().plusMinutes(ReminderPlanner.SNOOZE_MINUTES.toLong()))
    }

    suspend fun onReminderAlarm() {
        val snapshot = repository.snapshot()
        val runtime = repository.runtimeState()
        if (!snapshot.settings.onboardingDone || !snapshot.settings.notificationsEnabled) return
        val decision = ReminderPlanner.onDue(input(snapshot, runtime))
        if (decision is DueDecision.Reschedule) {
            schedule(decision.at)
            WidgetUpdater.updateAll(context)
            return
        }
        if (!factory.canPost()) {
            replan()
            return
        }
        val ignored = runtime.ignoredInRow + if (runtime.pendingReminderAt != null) 1 else 0
        val deficit = Rhythm.deficitMl(snapshot.goal.totalMl, snapshot.drunkMl, snapshot.settings.window, snapshot.now.hour * 60 + snapshot.now.minute)
        val tone = MessageTones.forReminder(deficit, snapshot.now.toLocalTime(), snapshot.streak, ignored)
        val key = showReminder(snapshot, tone, ReminderPlanner.interval(deficit, ignored), runtime.lastMessageKey, NotificationFactory.ID_REMINDER)
        repository.updateRuntime { it.copy(lastMessageKey = key) }
        repository.onReminderShown(repository.nowMillis())
        feedback.play(snapshot.settings)
        replan()
        WidgetUpdater.updateAll(context)
    }

    private fun showReminder(snapshot: TodaySnapshot, tone: MessageTone, interval: Int, lastKey: String?, id: Int): String {
        val titles = factory.titles(tone)
        val bodies = factory.bodies(tone)
        val key = MessagePicker.pick(tone, titles.size, lastKey, Random.Default)
        val index = MessagePicker.indexOf(key)
        val suggested = ReminderPlanner.suggestedMl(snapshot.remainingMl, snapshot.now, snapshot.settings.window, interval)
        val channel = if (tone == MessageTone.STREAK_DANGER) NotificationChannels.STREAK else NotificationChannels.REMINDERS
        factory.post(
            id,
            factory.reminder(
                channel = channel,
                title = MessagePicker.fill(titles[index], snapshot.remainingMl, days(snapshot.streak), suggested),
                body = MessagePicker.fill(bodies[index], snapshot.remainingMl, days(snapshot.streak), suggested),
                look = MascotLook.forMood(snapshot.inventory.equipped, snapshot.mood),
                containers = snapshot.settings.containers,
            ),
        )
        return key
    }

    suspend fun onMidnight() {
        scheduleMidnight()
        val events = repository.closeDays()
        if (events.any { it is StreakEvent.ChestReady }) {
            val snapshot = repository.snapshot()
            if (postReward(snapshot, MessageTone.CHEST_READY, NotificationFactory.ID_REWARD)) feedback.play(snapshot.settings)
        }
        refreshAll()
    }

    suspend fun postGoalReached() {
        val snapshot = repository.snapshot()
        if (postReward(snapshot, MessageTone.GOAL_REACHED, NotificationFactory.ID_REWARD)) feedback.play(snapshot.settings)
    }

    private fun postReward(snapshot: TodaySnapshot, tone: MessageTone, id: Int): Boolean {
        val title = factory.titles(tone).first()
        val body = factory.bodies(tone).first()
        return factory.post(
            id,
            factory.reward(
                title = MessagePicker.fill(title, snapshot.remainingMl, days(snapshot.streak), 0),
                body = MessagePicker.fill(body, snapshot.remainingMl, days(snapshot.streak), 0),
                look = MascotLook(snapshot.inventory.equipped, Face.HAPPY),
            ),
        )
    }

    fun postConfirmation(snapshot: TodaySnapshot, volumeMl: Int) {
        factory.post(
            NotificationFactory.ID_REMINDER,
            factory.confirmation(volumeMl, snapshot.remainingMl, MascotLook(snapshot.inventory.equipped, Face.HAPPY)),
        )
    }

    fun updateProgress(snapshot: TodaySnapshot) {
        if (Build.VERSION.SDK_INT >= 36 && snapshot.settings.progressNotification && snapshot.settings.onboardingDone) {
            factory.post(NotificationFactory.ID_PROGRESS, factory.progress(snapshot, MascotLook.forMood(snapshot.inventory.equipped, snapshot.mood)))
        } else {
            factory.cancel(NotificationFactory.ID_PROGRESS)
        }
    }

    suspend fun sendTestNotifications() {
        val snapshot = repository.snapshot()
        var id = NotificationFactory.ID_TEST
        listOf(MessageTone.ON_TRACK, MessageTone.SLIGHTLY_BEHIND, MessageTone.FAR_BEHIND, MessageTone.STREAK_DANGER, MessageTone.IGNORED)
            .forEach { tone -> showReminder(snapshot, tone, ReminderPlanner.BASE_INTERVAL, null, id++) }
        postReward(snapshot, MessageTone.GOAL_REACHED, id++)
        postReward(snapshot, MessageTone.CHEST_READY, id++)
        factory.post(id++, factory.confirmation(snapshot.settings.containers[0], snapshot.remainingMl, MascotLook(snapshot.inventory.equipped, Face.HAPPY)))
        if (Build.VERSION.SDK_INT >= 36) {
            factory.post(id, factory.progress(snapshot, MascotLook.forMood(snapshot.inventory.equipped, snapshot.mood)))
        }
        feedback.play(snapshot.settings)
    }
}
