package com.autome.domain.usecases

import com.autome.domain.models.RuleLog
import com.autome.domain.repository.RuleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetLogsUseCase @Inject constructor(
    private val repository: RuleRepository
) {
    operator fun invoke(): Flow<List<RuleLog>> = repository.observeLogs()
}
