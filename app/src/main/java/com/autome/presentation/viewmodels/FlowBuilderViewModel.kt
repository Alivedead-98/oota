package com.autome.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autome.domain.models.*
import com.autome.domain.usecases.SaveRuleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class FlowBuilderUiState(
    val ruleName: String = "",
    val trigger: Trigger = Trigger(
        TriggerType.TIME,
        mapOf("hour" to "8", "minute" to "0", "repeatDays" to "DAILY")
    ),
    val conditions: List<Condition> = emptyList(),
    val actions: List<Action> = emptyList(),
    val priority: Int = 5,
    /** true = trigger edit sheet is open */
    val editingTrigger: Boolean = false,
    /** -1 = adding new condition; >=0 = editing existing index; null = closed */
    val editingConditionIndex: Int? = null,
    /** -1 = adding new action; >=0 = editing existing index; null = closed */
    val editingActionIndex: Int? = null,
    val isSaved: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class FlowBuilderViewModel @Inject constructor(
    private val saveRule: SaveRuleUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlowBuilderUiState())
    val uiState: StateFlow<FlowBuilderUiState> = _uiState.asStateFlow()

    fun updateName(name: String) = _uiState.update { it.copy(ruleName = name) }
    fun updatePriority(p: Int) = _uiState.update { it.copy(priority = p.coerceIn(1, 10)) }

    // ── Trigger ──────────────────────────────────────────────────────────────

    fun startEditTrigger() = _uiState.update { it.copy(editingTrigger = true) }
    fun commitTrigger(trigger: Trigger) =
        _uiState.update { it.copy(trigger = trigger, editingTrigger = false) }
    fun dismissTriggerEdit() = _uiState.update { it.copy(editingTrigger = false) }

    // ── Conditions ────────────────────────────────────────────────────────────

    fun startAddCondition() = _uiState.update { it.copy(editingConditionIndex = -1) }
    fun startEditCondition(index: Int) = _uiState.update { it.copy(editingConditionIndex = index) }

    fun commitCondition(index: Int, condition: Condition) = _uiState.update { s ->
        val newList = if (index < 0) s.conditions + condition
        else s.conditions.toMutableList().also { it[index] = condition }
        s.copy(conditions = newList, editingConditionIndex = null)
    }

    fun removeCondition(index: Int) = _uiState.update { s ->
        s.copy(conditions = s.conditions.toMutableList().also { it.removeAt(index) })
    }

    fun dismissConditionEdit() = _uiState.update { it.copy(editingConditionIndex = null) }

    // ── Actions ───────────────────────────────────────────────────────────────

    fun startAddAction() = _uiState.update { it.copy(editingActionIndex = -1) }
    fun startEditAction(index: Int) = _uiState.update { it.copy(editingActionIndex = index) }

    fun commitAction(index: Int, action: Action) = _uiState.update { s ->
        val newList = if (index < 0) s.actions + action
        else s.actions.toMutableList().also { it[index] = action }
        s.copy(actions = newList, editingActionIndex = null)
    }

    fun removeAction(index: Int) = _uiState.update { s ->
        s.copy(actions = s.actions.toMutableList().also { it.removeAt(index) })
    }

    fun dismissActionEdit() = _uiState.update { it.copy(editingActionIndex = null) }

    // ── Save ──────────────────────────────────────────────────────────────────

    fun save() {
        val s = _uiState.value
        if (s.ruleName.isBlank()) {
            _uiState.update { it.copy(error = "Rule name is required") }
            return
        }
        if (s.actions.isEmpty()) {
            _uiState.update { it.copy(error = "Add at least one DO action") }
            return
        }
        viewModelScope.launch {
            saveRule(
                Rule(
                    id = UUID.randomUUID().toString(),
                    name = s.ruleName.trim(),
                    trigger = s.trigger,
                    conditions = s.conditions,
                    actions = s.actions,
                    priority = s.priority
                )
            )
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
