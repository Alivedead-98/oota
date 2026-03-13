package com.autome.domain.usecases

import com.autome.domain.models.Rule
import com.autome.domain.repository.RuleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetRulesUseCase @Inject constructor(
    private val repository: RuleRepository
) {
    operator fun invoke(): Flow<List<Rule>> = repository.observeRules()
}
