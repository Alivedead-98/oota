package com.autome.domain.usecases

import com.autome.domain.repository.RuleRepository
import javax.inject.Inject

class ToggleRuleUseCase @Inject constructor(
    private val repository: RuleRepository
) {
    suspend operator fun invoke(id: String, enabled: Boolean) =
        repository.setRuleEnabled(id, enabled)
}
