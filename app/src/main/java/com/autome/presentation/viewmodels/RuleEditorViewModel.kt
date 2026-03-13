package com.autome.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autome.domain.engine.ConflictDetector
import com.autome.domain.models.*
import com.autome.domain.repository.RuleRepository
import com.autome.domain.usecases.GetRulesUseCase
import com.autome.domain.usecases.SaveRuleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class EditorUiState(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val isEnabled: Boolean = true,
    val priority: Int = 5,
    val trigger: Trigger = Trigger(TriggerType.TIME),
    val conditions: List<Condition> = emptyList(),
    val actions: List<Action> = emptyList(),
    val conflicts: List<RuleConflict> = emptyList(),
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class RuleEditorViewModel @Inject constructor(
    private val repository: RuleRepository,
    private val saveRule: SaveRuleUseCase,
    private val getRules: GetRulesUseCase,
    private val conflictDetector: ConflictDetector
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    fun loadRule(ruleId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val rule = repository.getRuleById(ruleId)
            if (rule != null) {
                _uiState.update {
                    it.copy(
                        id = rule.id,
                        name = rule.name,
                        description = rule.description,
                        isEnabled = rule.isEnabled,
                        priority = rule.priority,
                        trigger = rule.trigger,
                        conditions = rule.conditions,
                        actions = rule.actions,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false, error = "Rule not found") }
            }
        }
    }

    fun updateName(name: String) = _uiState.update { it.copy(name = name) }
    fun updateDescription(desc: String) = _uiState.update { it.copy(description = desc) }
    fun updateEnabled(enabled: Boolean) = _uiState.update { it.copy(isEnabled = enabled) }
    fun updatePriority(priority: Int) = _uiState.update { it.copy(priority = priority.coerceIn(1, 10)) }
    fun updateTrigger(trigger: Trigger) = _uiState.update { it.copy(trigger = trigger) }
    fun updateConditions(conditions: List<Condition>) = _uiState.update { it.copy(conditions = conditions) }
    fun updateActions(actions: List<Action>) = _uiState.update { it.copy(actions = actions) }

    fun addCondition(condition: Condition) =
        _uiState.update { it.copy(conditions = it.conditions + condition) }

    fun removeCondition(index: Int) =
        _uiState.update { it.copy(conditions = it.conditions.toMutableList().also { l -> l.removeAt(index) }) }

    fun addAction(action: Action) =
        _uiState.update { it.copy(actions = it.actions + action) }

    fun removeAction(index: Int) =
        _uiState.update { it.copy(actions = it.actions.toMutableList().also { l -> l.removeAt(index) }) }

    /** Detect conflicts against existing rules and surface them without blocking save. */
    fun checkConflicts() {
        viewModelScope.launch {
            val s = _uiState.value
            val candidate = buildRule(s) ?: return@launch
            val allRules = getRules().first()
            val detected = conflictDetector.detectForRule(candidate, allRules)
            _uiState.update { it.copy(conflicts = detected) }
        }
    }

    fun dismissConflicts() = _uiState.update { it.copy(conflicts = emptyList()) }

    fun save() {
        val s = _uiState.value
        if (s.name.isBlank()) {
            _uiState.update { it.copy(error = "Rule name cannot be empty") }
            return
        }
        if (s.actions.isEmpty()) {
            _uiState.update { it.copy(error = "Add at least one action") }
            return
        }
        viewModelScope.launch {
            val rule = buildRule(s) ?: return@launch
            saveRule(rule)
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    private fun buildRule(s: EditorUiState) = Rule(
        id = s.id.ifBlank { UUID.randomUUID().toString() },
        name = s.name.trim(),
        description = s.description.trim(),
        isEnabled = s.isEnabled,
        priority = s.priority,
        trigger = s.trigger,
        conditions = s.conditions,
        actions = s.actions
    )

    fun clearError() = _uiState.update { it.copy(error = null) }
}
