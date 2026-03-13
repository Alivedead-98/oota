package com.autome.domain.usecases

import com.autome.domain.models.Rule
import com.autome.domain.repository.RuleRepository
import javax.inject.Inject

class SaveRuleUseCase @Inject constructor(
    private val repository: RuleRepository
) {
    suspend operator fun invoke(rule: Rule) = repository.saveRule(rule)
}
