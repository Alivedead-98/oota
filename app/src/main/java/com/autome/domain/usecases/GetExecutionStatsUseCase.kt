package com.autome.domain.usecases

import com.autome.domain.models.ExecutionStats
import com.autome.domain.repository.RuleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetExecutionStatsUseCase @Inject constructor(
    private val repository: RuleRepository
) {
    operator fun invoke(): Flow<List<ExecutionStats>> = repository.observeExecutionStats()
}
