package dev.zoltex.h2eau.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.zoltex.h2eau.AppContainer
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.datastore.UserSettings
import dev.zoltex.h2eau.data.repository.AddResult
import dev.zoltex.h2eau.data.repository.AppEvent
import dev.zoltex.h2eau.data.repository.DayRecord
import dev.zoltex.h2eau.data.repository.Inventory
import dev.zoltex.h2eau.data.repository.OpenedChest
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.data.repository.Wallet
import dev.zoltex.h2eau.data.repository.WheelSpin
import dev.zoltex.h2eau.domain.DrinkType
import dev.zoltex.h2eau.domain.Intake
import dev.zoltex.h2eau.domain.economy.Economy
import dev.zoltex.h2eau.domain.economy.Purchase
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.goal.IntakeError
import dev.zoltex.h2eau.ui.pixel.ReactionKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface UiEffect {
    data class Added(val intakeId: Long, val volumeMl: Int, val reaction: ReactionKind) : UiEffect
    data class Toast(@StringRes val message: Int, val argument: Any? = null) : UiEffect
}

private data class SnapshotParts(
    val settings: UserSettings,
    val intakes: List<Intake>,
    val wallet: Wallet,
    val inventory: Inventory,
    val nextReminderAt: Long?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val repository = container.repository

    private val ticker = flow {
        while (true) {
            emit(repository.now())
            delay(30_000)
        }
    }.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    val settings: StateFlow<UserSettings?> = repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val today: StateFlow<TodaySnapshot?> = ticker
        .map { it.toLocalDate() }
        .distinctUntilChanged()
        .flatMapLatest { date ->
            combine(repository.settings, repository.observeIntakes(date), repository.wallet, repository.inventory, repository.runtime) { settings, intakes, wallet, inventory, runtime ->
                SnapshotParts(settings, intakes, wallet, inventory, runtime.nextReminderAt)
            }.combine(ticker) { parts, now ->
                TodaySnapshot.build(now, parts.settings, parts.intakes, parts.wallet, parts.inventory, parts.nextReminderAt)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val events: StateFlow<List<AppEvent>> = repository.events.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _chest = MutableStateFlow<OpenedChest?>(null)
    val chest: StateFlow<OpenedChest?> = _chest.asStateFlow()

    val wheelAvailable: StateFlow<Boolean> = repository.wheelAvailable.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _wheel = MutableStateFlow<WheelSpin?>(null)
    val wheel: StateFlow<WheelSpin?> = _wheel.asStateFlow()

    fun spinWheel() {
        viewModelScope.launch { _wheel.value = repository.spinWheel() }
    }

    fun closeWheel() {
        _wheel.value = null
    }

    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects: Flow<UiEffect> = _effects.receiveAsFlow()

    fun records(from: LocalDate, to: LocalDate): Flow<List<DayRecord>> = repository.observeRecords(from, to)

    fun canScheduleExact(): Boolean = container.reminders.canScheduleExact()

    fun onStart() {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.closeDays()
            container.reminders.scheduleMidnight()
            container.reminders.resume()
        }
    }

    fun add(volumeMl: Int, type: DrinkType) {
        viewModelScope.launch {
            when (val result = repository.addIntake(volumeMl, type)) {
                is AddResult.Rejected -> _effects.send(UiEffect.Toast(errorMessage(result.error)))
                is AddResult.Added -> {
                    val reaction = when {
                        result.overflow -> ReactionKind.OVERFLOW
                        result.goalJustReached -> ReactionKind.GOAL
                        result.crossedQuarters.isNotEmpty() -> ReactionKind.QUARTER
                        else -> ReactionKind.SIP
                    }
                    _effects.send(UiEffect.Added(result.intakeId, volumeMl, reaction))
                    if (result.overflow) _effects.send(UiEffect.Toast(R.string.day_overflow))
                }
            }
        }
    }

    fun undo(intakeId: Long) {
        viewModelScope.launch { repository.deleteIntake(intakeId) }
    }

    fun delete(intakeId: Long) {
        viewModelScope.launch {
            repository.deleteIntake(intakeId)
            _effects.send(UiEffect.Toast(R.string.stats_deleted))
        }
    }

    fun update(intakeId: Long, timestamp: Long, volumeMl: Int) {
        viewModelScope.launch {
            repository.updateIntake(intakeId, timestamp, volumeMl)?.let { _effects.send(UiEffect.Toast(errorMessage(it))) }
        }
    }

    fun buyFreeze() {
        viewModelScope.launch {
            val gems = repository.snapshot().wallet.gems
            _effects.send(
                when (repository.buyFreeze()) {
                    is Purchase.Done -> UiEffect.Toast(R.string.shop_freeze_bought)
                    Purchase.Full -> UiEffect.Toast(R.string.shop_full)
                    else -> UiEffect.Toast(R.string.shop_not_enough, Economy.FREEZE_PRICE - gems)
                },
            )
        }
    }

    fun buySkin(skin: SkinId) {
        viewModelScope.launch {
            val gems = repository.snapshot().wallet.gems
            when (repository.buySkin(skin)) {
                is Purchase.Done -> {
                    repository.equip(skin)
                    _effects.send(UiEffect.Toast(R.string.shop_bought))
                }
                Purchase.NotEnoughGems -> _effects.send(UiEffect.Toast(R.string.shop_not_enough, (skin.price ?: 0) - gems))
                else -> Unit
            }
        }
    }

    fun equip(skin: SkinId) {
        viewModelScope.launch { repository.equip(skin) }
    }

    fun openChest() {
        viewModelScope.launch { _chest.value = repository.openChest() }
    }

    fun closeChest() {
        _chest.value = null
    }

    fun dismissEvent(event: AppEvent) {
        viewModelScope.launch { repository.dismissEvent(event) }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { repository.updateSettings(transform) }
    }

    fun completeOnboarding(weightKg: Int, wakeMinute: Int, bedMinute: Int, containers: List<Int>) {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.updateSettings {
                it.copy(weightKg = weightKg, wakeMinute = wakeMinute, bedMinute = bedMinute, containers = containers, onboardingDone = true)
            }
            container.reminders.scheduleMidnight()
        }
    }

    fun sendTestNotifications() {
        viewModelScope.launch {
            container.reminders.sendTestNotifications()
            _effects.send(UiEffect.Toast(R.string.settings_test_sent))
        }
    }

    fun reset() {
        viewModelScope.launch {
            repository.resetAll()
            repository.ensureInitialized()
        }
    }

    private fun errorMessage(error: IntakeError): Int = when (error) {
        IntakeError.EMPTY -> R.string.error_empty
        IntakeError.TOO_MUCH -> R.string.error_too_much
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { MainViewModel(container) }
        }
    }
}
