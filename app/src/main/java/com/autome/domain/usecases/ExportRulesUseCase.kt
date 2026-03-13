package com.autome.domain.usecases

import com.autome.domain.repository.RuleRepository
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import javax.inject.Inject

/**
 * Serialises all persisted rules to a pretty-printed JSON string.
 * The caller (screen) writes this string to a user-chosen file URI.
 */
class ExportRulesUseCase @Inject constructor(
    private val repository: RuleRepository,
    private val gson: Gson
) {
    private val prettyGson: Gson = GsonBuilder().setPrettyPrinting().create()

    suspend operator fun invoke(): String {
        val rules = repository.getAllRules()
        return prettyGson.toJson(rules)
    }
}
