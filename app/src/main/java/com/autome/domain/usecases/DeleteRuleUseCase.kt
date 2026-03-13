package com.autome.domain.usecases

import com.autome.domain.repository.RuleRepository
import javax.inject.Inject

class DeleteRuleUseCase @Inject constructor(
    private val repository: RuleRepository
) {
    suspend operator fun invoke(id: String) = repository.deleteRule(id)
}
