package dev.routinedonut.presentation.home

import androidx.lifecycle.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.routinedonut.data.PlannerPreferences
import dev.routinedonut.data.PlannerSettings
import dev.routinedonut.domain.model.*
import dev.routinedonut.domain.repository.PlanRepository
import dev.routinedonut.domain.usecase.editPlan
import dev.routinedonut.presentation.editor.Draft
import dev.routinedonut.presentation.navigation.PlannerNavigation
import dev.routinedonut.presentation.navigation.Screen
import java.time.*
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

data class PlannerState(
    val navigation: PlannerNavigation,
    val plans: List<Plan> = emptyList(),
    val now: LocalDateTime = LocalDateTime.now(),
    val draft: Draft? = null,
    val saving: Boolean = false,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
) {
    fun visibleScreens(split: Boolean) =
        if (split) screens.filterNot { it == Screen.Detail } else screens

    val screens: List<Screen>
        get() = if (draft == null) navigation.stack else navigation.stack + Screen.Editor
}

sealed interface PlannerAction {
    data class Tab(val history: Boolean) : PlannerAction

    data class Select(val date: LocalDate) : PlannerAction

    data class Month(val month: YearMonth) : PlannerAction

    data class Edit(val draft: Draft?) : PlannerAction

    data class Save(val plan: Plan?, val single: Boolean) : PlannerAction

    data class Toggle(val piece: Piece) : PlannerAction

    data object Settings : PlannerAction

    data class ChangeSettings(val change: (PlannerSettings) -> PlannerSettings) : PlannerAction

    data object Back : PlannerAction

    data object LeaveSplitHistory : PlannerAction

    data object Retry : PlannerAction
}

enum class PlannerEffect {
    RequestPermission,
    Refresh,
    SaveFailed,
}

@HiltViewModel
class PlannerViewModel
@Inject
constructor(
    private val repository: PlanRepository,
    private val saved: SavedStateHandle,
    private val preferences: PlannerPreferences,
) : ViewModel() {
    private val mutable =
        MutableStateFlow(
            PlannerState(
                PlannerNavigation(
                    settings = saved["settings"] ?: false,
                    history = saved["history"] ?: false,
                    selected = saved.get<Long>("selected")?.let(LocalDate::ofEpochDay),
                    detail = saved.get<Long>("detail")?.let(LocalDate::ofEpochDay),
                    month = saved.get<String>("month")?.let { YearMonth.parse(it) },
                )
            )
        )
    val settings = preferences.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val state = mutable.asStateFlow()
    private val events = Channel<PlannerEffect>(Channel.BUFFERED)
    val effects = events.receiveAsFlow()

    init {
        observePlans()
        viewModelScope.launch {
            mutable.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()
                .collectLatest { visible ->
                    while (visible) {
                        val now = LocalDateTime.now()
                        mutable.update { it.copy(now = now) }
                        delay(60000L - System.currentTimeMillis().mod(60000L))
                    }
                }
        }
    }

    private fun observePlans() {
        mutable.update { it.copy(loading = true, loadFailed = false) }
        repository.plans
            .catch { mutable.update { it.copy(loading = false, loadFailed = true) } }
            .onEach { plans -> mutable.update { it.copy(plans = plans, loading = false) } }
            .launchIn(viewModelScope)
    }

    private fun navigate(nav: PlannerNavigation) {
        saved["settings"] = nav.settings
        saved["history"] = nav.history
        saved["selected"] = nav.selected?.toEpochDay()
        saved["detail"] = nav.detail?.toEpochDay()
        saved["month"] = nav.month?.toString()
        mutable.update { it.copy(navigation = nav) }
    }

    fun onAction(action: PlannerAction) {
        val current = state.value
        val nav = current.navigation
        when (action) {
            PlannerAction.Settings ->
                navigate(nav.copy(settings = true, history = false, detail = null))
            is PlannerAction.ChangeSettings ->
                viewModelScope.launch {
                    try {
                        preferences.update(action.change)
                        events.send(PlannerEffect.Refresh)
                    } catch (e: java.io.IOException) {
                        events.send(PlannerEffect.SaveFailed)
                    }
                }
            PlannerAction.Back -> navigate(nav.back())
            PlannerAction.LeaveSplitHistory -> navigate(nav.back(split = true))
            PlannerAction.Retry -> if (current.loadFailed) observePlans()
            is PlannerAction.Tab -> navigate(nav.tab(action.history))
            is PlannerAction.Select -> navigate(nav.select(action.date))
            is PlannerAction.Month -> navigate(nav.changeMonth(action.month))
            is PlannerAction.Edit ->
                if (!current.saving) mutable.update { it.copy(draft = action.draft) }
            is PlannerAction.Toggle ->
                write { plans ->
                    val piece = action.piece
                    plans.map {
                        if (it.id == piece.plan.id) it.toggle(piece.origin, LocalDateTime.now())
                        else it
                    }
                }
            is PlannerAction.Save -> {
                val draft = current.draft ?: return
                if (current.saving) return
                mutable.update { it.copy(saving = true) }
                write(closeEditor = true, ask = current.plans.isEmpty() && action.plan != null) {
                    editPlan(
                        it,
                        draft.plan.id,
                        action.plan,
                        if (action.single) draft.origin else null,
                    )
                }
            }
        }
    }

    private fun write(
        closeEditor: Boolean = false,
        ask: Boolean = false,
        change: (List<Plan>) -> List<Plan>,
    ) {
        viewModelScope.launch {
            try {
                repository.update(change)
                if (closeEditor) mutable.update { it.copy(draft = null, saving = false) }
                events.send(PlannerEffect.Refresh)
                if (ask && settings.value?.notifications == true)
                    events.send(PlannerEffect.RequestPermission)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (closeEditor) mutable.update { it.copy(saving = false) }
                events.send(PlannerEffect.SaveFailed)
            }
        }
    }
}
