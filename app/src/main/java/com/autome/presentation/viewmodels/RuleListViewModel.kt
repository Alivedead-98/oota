package com.autome.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autome.domain.engine.ConflictDetector
import com.autome.domain.models.Rule
import com.autome.domain.models.RuleConflict
import com.autome.domain.usecases.DeleteRuleUseCase
import com.autome.domain.usecases.ExportRulesUseCase
import com.autome.domain.usecases.GetRulesUseCase
import com.autome.domain.usecases.ImportRulesUseCase
import com.autome.domain.usecases.ToggleRuleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RuleListUiState(
    val exportJson: String? = null,
    val importResult: String? = null,
    val error: String? = null
)

@HiltViewModel
class RuleListViewModel @Inject constructor(
    getRules: GetRulesUseCase,
    private val toggleRule: ToggleRuleUseCase,
    private val deleteRule: DeleteRuleUseCase,
    private val exportRules: ExportRulesUseCase,
    private val importRules: ImportRulesUseCase,
    private val conflictDetector: ConflictDetector
) : ViewModel() {

    val rules: StateFlow<List<Rule>> = getRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** IDs of rules that participate in at least one conflict. */
    val conflictingRuleIds: StateFlow<Set<String>> = getRules()
        .map { list ->
            conflictDetector.detectAll(list)
                .flatMap { listOf(it.ruleAId, it.ruleBId) }
                .toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** All active conflicts, for the summary dialog. */
    val conflicts: StateFlow<List<RuleConflict>> = getRules()
        .map { conflictDetector.detectAll(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(RuleListUiState())
    val uiState: StateFlow<RuleListUiState> = _uiState.asStateFlow()

    fun toggle(id: String, enabled: Boolean) {
        viewModelScope.launch { toggleRule(id, enabled) }
    }

    fun delete(id: String) {
        viewModelScope.launch { deleteRule(id) }
    }

    /** Builds export JSON; screen consumes [RuleListUiState.exportJson] to write the file. */
    fun prepareExport() {
        viewModelScope.launch {
            runCatching { exportRules() }
                .onSuccess { json -> _uiState.update { it.copy(exportJson = json) } }
                .onFailure { e -> _uiState.update { it.copy(error = "Export failed: ${e.message}") } }
        }
    }

    fun onExportConsumed() = _uiState.update { it.copy(exportJson = null) }

    /** Called by the screen after reading the file the user selected. */
    fun importFromJson(json: String) {
        viewModelScope.launch {
            runCatching { importRules(json) }
                .onSuccess { count -> _uiState.update { it.copy(importResult = "Imported $count rule(s).") } }
                .onFailure { e -> _uiState.update { it.copy(error = "Import failed: ${e.message}") } }
        }
    }

    fun clearImportResult() = _uiState.update { it.copy(importResult = null) }
    fun clearError() = _uiState.update { it.copy(error = null) }
}
