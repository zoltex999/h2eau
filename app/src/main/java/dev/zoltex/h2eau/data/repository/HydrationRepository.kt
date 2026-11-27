package dev.zoltex.h2eau.data.repository

import dev.zoltex.h2eau.data.datastore.RuntimeState
import dev.zoltex.h2eau.data.datastore.RuntimeStore
import dev.zoltex.h2eau.data.datastore.SettingsStore
import dev.zoltex.h2eau.data.datastore.UserSettings
import dev.zoltex.h2eau.data.room.DayRecordEntity
import dev.zoltex.h2eau.data.room.H2eauDatabase
import dev.zoltex.h2eau.data.room.IntakeEntity
import dev.zoltex.h2eau.data.room.InventoryEntity
import dev.zoltex.h2eau.domain.DrinkType
import dev.zoltex.h2eau.domain.Intake
import dev.zoltex.h2eau.domain.economy.DayFlags
import dev.zoltex.h2eau.domain.economy.Economy
import dev.zoltex.h2eau.domain.economy.Purchase
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.economy.Wheel
import dev.zoltex.h2eau.domain.goal.GoalBreakdown
import dev.zoltex.h2eau.domain.goal.GoalCalculator
import dev.zoltex.h2eau.domain.goal.IntakeError
import dev.zoltex.h2eau.domain.goal.Limits
import dev.zoltex.h2eau.domain.mascotstate.OverflowGuard
import dev.zoltex.h2eau.domain.streak.DayResult
import dev.zoltex.h2eau.domain.streak.StreakEngine
import dev.zoltex.h2eau.domain.streak.StreakEvent
import dev.zoltex.h2eau.domain.streak.StreakState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

class HydrationRepository(
    private val db: H2eauDatabase,
    private val settingsStore: SettingsStore,
    private val runtimeStore: RuntimeStore,
    private val clock: Clock,
) {
    var afterChange: suspend () -> Unit = {}

    private val mutex = Mutex()
    private val intakeDao = db.intakeDao()
    private val dayDao = db.dayRecordDao()
    private val inventoryDao = db.inventoryDao()
    private val walletDao = db.walletDao()

    val settings: Flow<UserSettings> = settingsStore.settings
    val runtime = runtimeStore.state
    val wallet: Flow<Wallet> = walletDao.observe().map { it?.toDomain() ?: Wallet(lastEvaluated = today().minusDays(1)) }
    val inventory: Flow<Inventory> = inventoryDao.observeAll().map { it.toInventory() }
    val events: Flow<List<AppEvent>> = runtimeStore.state.map { state -> state.pendingEvents.mapNotNull(AppEvent::decode) }

    fun zone(): ZoneId = clock.zone

    fun now(): LocalDateTime = LocalDateTime.now(clock)

    fun nowMillis(): Long = clock.millis()

    fun today(): LocalDate = LocalDate.now(clock)

    fun bounds(date: LocalDate): Pair<Long, Long> =
        date.atStartOfDay(zone()).toInstant().toEpochMilli() to date.plusDays(1).atStartOfDay(zone()).toInstant().toEpochMilli()

    fun dateOf(timestamp: Long): LocalDate = Instant.ofEpochMilli(timestamp).atZone(zone()).toLocalDate()

    fun goalFor(settings: UserSettings, date: LocalDate): GoalBreakdown =
        GoalCalculator.compute(settings.weightKg, settings.sportOn(date), settings.hotOn(date), settings.forcedGoalMl)

    fun observeIntakes(date: LocalDate): Flow<List<Intake>> {
        val (from, to) = bounds(date)
        return intakeDao.observeBetween(from, to).map { list -> list.map { it.toDomain() } }
    }

    fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DayRecord>> =
        dayDao.observeRange(from.toString(), to.toString()).map { list -> list.map { it.toDomain() } }

    suspend fun snapshot(): TodaySnapshot {
        val now = now()
        val (from, to) = bounds(now.toLocalDate())
        return TodaySnapshot.build(
            now = now,
            settings = settingsStore.current(),
            intakes = intakeDao.between(from, to).map { it.toDomain() },
            wallet = currentWallet(),
            inventory = inventoryDao.all().toInventory(),
            nextReminderAt = runtimeStore.current().nextReminderAt,
        )
    }

    suspend fun ensureInitialized() = mutex.withLock {
        if (walletDao.get() == null) walletDao.upsert(Wallet(lastEvaluated = today().minusDays(1)).toEntity())
        if (inventoryDao.all().none { it.skinId == SkinId.CLASSIC.name }) {
            inventoryDao.upsert(InventoryEntity(SkinId.CLASSIC.name, owned = true, equipped = true))
        }
    }

    private suspend fun currentWallet(): Wallet = walletDao.get()?.toDomain() ?: Wallet(lastEvaluated = today().minusDays(1))

    suspend fun addIntake(volumeMl: Int, type: DrinkType, timestamp: Long = clock.millis()): AddResult {
        Limits.checkIntake(volumeMl)?.let { return AddResult.Rejected(it) }
        val result = mutex.withLock {
            val date = dateOf(timestamp)
            val (from, to) = bounds(date)
            val before = intakeDao.between(from, to)
            val beforeMl = before.sumOf { it.effectiveMl }
            val id = intakeDao.insert(IntakeEntity(timestamp = timestamp, volumeMl = volumeMl, drinkType = type.name, effectiveMl = type.effective(volumeMl)))
            val record = recompute(date)
            val time = Instant.ofEpochMilli(timestamp).atZone(zone()).toLocalTime()
            val rewards = Economy.intakeRewards(before.isEmpty(), time, record.reached, DayFlags.fromBits(record.rewardFlags))
            var flags = rewards.flags
            val wallet = currentWallet()
            val goalJustReached = record.reached && beforeMl < record.goalMl
            val streak = StreakEngine.displayed(wallet.streak, record.reached)
            val newEvents = mutableListOf<AppEvent>()
            if (goalJustReached && date == today()) {
                newEvents += AppEvent.GoalReached(streak)
                if (StreakEngine.isMilestone(streak) && !flags.milestoneShown) {
                    newEvents += AppEvent.Milestone(streak)
                    flags = flags.copy(milestoneShown = true)
                }
            }
            val runtime = runtimeStore.current()
            val answered = runtime.pendingReminderAt?.let { timestamp - it in 0..RECENT_REMINDER_MILLIS } == true
            dayDao.upsert(record.copy(rewardFlags = flags.toBits(), remindersAnswered = record.remindersAnswered + if (answered) 1 else 0))
            if (rewards.gems > 0) walletDao.upsert(wallet.copy(gems = wallet.gems + rewards.gems).toEntity())
            val recent = intakeDao.between(timestamp - OverflowGuard.WINDOW_MILLIS, timestamp + 1).map { it.timestamp to it.volumeMl }
            val overflow = OverflowGuard.isOverflow(recent, timestamp)
            runtimeStore.update {
                it.copy(
                    ignoredInRow = 0,
                    pendingReminderAt = null,
                    suspendedUntil = if (overflow) timestamp + OverflowGuard.WINDOW_MILLIS else it.suspendedUntil,
                    pendingEvents = it.pendingEvents + newEvents.map(AppEvent::encode),
                )
            }
            AddResult.Added(
                intakeId = id,
                crossedQuarters = Economy.crossedQuarters(record.goalMl, beforeMl, record.effectiveTotalMl),
                goalJustReached = goalJustReached,
                overflow = overflow,
                remainingMl = (record.goalMl - record.effectiveTotalMl).coerceAtLeast(0),
                streak = streak,
            )
        }
        afterChange()
        return result
    }

    suspend fun deleteIntake(id: Long) {
        mutex.withLock {
            val intake = intakeDao.get(id) ?: return
            intakeDao.delete(id)
            dayDao.upsert(recompute(dateOf(intake.timestamp)))
        }
        afterChange()
    }

    suspend fun updateIntake(id: Long, timestamp: Long, volumeMl: Int): IntakeError? {
        Limits.checkIntake(volumeMl)?.let { return it }
        mutex.withLock {
            val intake = intakeDao.get(id) ?: return null
            val type = runCatching { DrinkType.valueOf(intake.drinkType) }.getOrDefault(DrinkType.WATER)
            intakeDao.update(intake.copy(timestamp = timestamp, volumeMl = volumeMl, effectiveMl = type.effective(volumeMl)))
            dayDao.upsert(recompute(dateOf(intake.timestamp)))
            if (dateOf(timestamp) != dateOf(intake.timestamp)) dayDao.upsert(recompute(dateOf(timestamp)))
        }
        afterChange()
        return null
    }

    private suspend fun recompute(date: LocalDate): DayRecordEntity {
        val existing = dayDao.get(date.toString())
        val goal = if (existing == null || date == today()) goalFor(settingsStore.current(), date).totalMl else existing.goalMl
        val (from, to) = bounds(date)
        val total = intakeDao.between(from, to).sumOf { it.effectiveMl }
        return existing?.copy(goalMl = goal, effectiveTotalMl = total, reached = total >= goal)
            ?: DayRecordEntity(date.toString(), goal, total, total >= goal, freezeUsed = false)
    }

    suspend fun refreshToday() {
        mutex.withLock { dayDao.upsert(recompute(today())) }
    }

    suspend fun onReminderShown(timestamp: Long) = mutex.withLock {
        val date = dateOf(timestamp)
        val record = recompute(date)
        dayDao.upsert(record.copy(remindersShown = record.remindersShown + 1))
        runtimeStore.update {
            it.copy(
                ignoredInRow = if (it.pendingReminderAt != null) it.ignoredInRow + 1 else it.ignoredInRow,
                pendingReminderAt = timestamp,
            )
        }
    }

    suspend fun closeDays(): List<StreakEvent> {
        val closing = mutex.withLock {
            val wallet = currentWallet()
            val today = today()
            val state = StreakState(
                streak = wallet.streak,
                bestStreak = wallet.bestStreak,
                freezes = wallet.freezes,
                chestProgress = wallet.chestProgress,
                pendingChests = wallet.pendingChests,
                gems = wallet.gems,
                lastEvaluated = wallet.lastEvaluated,
            )
            val records = dayDao.range(wallet.lastEvaluated.plusDays(1).toString(), today.minusDays(1).toString())
            val results = records.associate {
                LocalDate.parse(it.date) to DayResult(LocalDate.parse(it.date), it.reached, it.remindersShown, it.remindersAnswered)
            }
            val closing = StreakEngine.closeDays(state, today, results)
            if (closing.state === state) return emptyList()
            val next = closing.state
            walletDao.upsert(
                Wallet(
                    gems = next.gems,
                    freezes = next.freezes,
                    chestProgress = next.chestProgress,
                    bestStreak = maxOf(next.bestStreak, wallet.bestStreak),
                    streak = next.streak,
                    lastEvaluated = next.lastEvaluated,
                    pendingChests = next.pendingChests,
                ).toEntity(),
            )
            val settings = settingsStore.current()
            closing.frozenDates.forEach { date ->
                val existing = dayDao.get(date.toString())
                dayDao.upsert(
                    existing?.copy(freezeUsed = true)
                        ?: DayRecordEntity(date.toString(), goalFor(settings, date).totalMl, 0, reached = false, freezeUsed = true),
                )
            }
            val appEvents = closing.events.mapNotNull {
                when (it) {
                    is StreakEvent.FreezeUsed -> AppEvent.FreezeSaved(it.streak)
                    is StreakEvent.StreakLost -> AppEvent.StreakLost(it.previous)
                    is StreakEvent.ChestReady -> null
                }
            }
            runtimeStore.update { it.copy(pendingEvents = it.pendingEvents + appEvents.map(AppEvent::encode), ignoredInRow = 0, pendingReminderAt = null) }
            dayDao.upsert(recompute(today))
            closing
        }
        afterChange()
        return closing.events
    }

    suspend fun dismissEvent(event: AppEvent) {
        runtimeStore.update { state ->
            val index = state.pendingEvents.indexOf(event.encode())
            state.copy(pendingEvents = if (index < 0) state.pendingEvents else state.pendingEvents.filterIndexed { i, _ -> i != index })
        }
    }

    suspend fun buyFreeze(): Purchase = mutex.withLock {
        val wallet = currentWallet()
        Economy.buyFreeze(wallet.gems, wallet.freezes).also {
            if (it is Purchase.Done) walletDao.upsert(wallet.copy(gems = it.gemsLeft, freezes = wallet.freezes + 1).toEntity())
        }
    }

    suspend fun buySkin(skin: SkinId): Purchase = mutex.withLock {
        val wallet = currentWallet()
        Economy.buySkin(skin, wallet.gems, inventoryDao.all().toInventory().owned).also {
            if (it is Purchase.Done) {
                walletDao.upsert(wallet.copy(gems = it.gemsLeft).toEntity())
                inventoryDao.upsert(InventoryEntity(skin.name, owned = true, equipped = false))
            }
        }
    }

    suspend fun equip(skin: SkinId) {
        mutex.withLock {
            if (skin !in inventoryDao.all().toInventory().owned) return
            inventoryDao.equip(skin.name)
        }
        afterChange()
    }

    suspend fun openChest(random: Random = Random.Default): OpenedChest? = mutex.withLock {
        val wallet = currentWallet()
        val kind = wallet.pendingChests.firstOrNull() ?: return null
        val owned = inventoryDao.all().toInventory().owned
        val reward = Economy.openChest(kind, owned, random)
        walletDao.upsert(wallet.copy(gems = wallet.gems + reward.gems, pendingChests = wallet.pendingChests.drop(1)).toEntity())
        reward.skin?.let { inventoryDao.upsert(InventoryEntity(it.name, owned = true, equipped = false)) }
        OpenedChest(kind, reward)
    }

    val wheelAvailable: Flow<Boolean> = runtimeStore.state.map { it.lastWheelDate != today().toString() }

    suspend fun spinWheel(random: Random = Random.Default): WheelSpin? = mutex.withLock {
        val today = today().toString()
        if (runtimeStore.current().lastWheelDate == today) return null
        val wallet = currentWallet()
        val index = Wheel.spin(random)
        val reward = Wheel.reward(Wheel.SEGMENTS[index], wallet.freezes)
        walletDao.upsert(wallet.copy(gems = wallet.gems + reward.gems, freezes = wallet.freezes + if (reward.freeze) 1 else 0).toEntity())
        runtimeStore.update { it.copy(lastWheelDate = today) }
        WheelSpin(index, reward)
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        settingsStore.update(transform)
        refreshToday()
        afterChange()
    }

    suspend fun resetAll() {
        mutex.withLock {
            intakeDao.clear()
            dayDao.clear()
            inventoryDao.clear()
            walletDao.clear()
            settingsStore.clear()
            runtimeStore.clear()
        }
        afterChange()
    }

    suspend fun updateRuntime(transform: (RuntimeState) -> RuntimeState) {
        runtimeStore.update(transform)
    }

    suspend fun runtimeState() = runtimeStore.current()

    companion object {
        const val RECENT_REMINDER_MILLIS = 30 * 60_000L
    }
}
