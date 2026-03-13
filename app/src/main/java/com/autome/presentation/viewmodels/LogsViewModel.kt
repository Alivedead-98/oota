package com.autome.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autome.domain.models.ExecutionStats
import com.autome.domain.models.RuleLog
import com.autome.domain.usecases.GetExecutionStatsUseCase
import com.autome.domain.usecases.GetLogsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class LogsViewModel @Inject constructor(
    getLogs: GetLogsUseCase,
    getStats: GetExecutionStatsUseCase
) : ViewModel() {

    val logs: StateFlow<List<RuleLog>> = getLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<List<ExecutionStats>> = getStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
