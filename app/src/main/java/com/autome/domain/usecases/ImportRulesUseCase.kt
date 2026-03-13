package com.autome.domain.usecases

import com.autome.domain.models.Rule
import com.autome.domain.repository.RuleRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID
import javax.inject.Inject

/**
 * Parses a JSON string (produced by [ExportRulesUseCase]) and saves each rule
 * with a freshly generated ID to avoid collisions with existing rules.
 *
 * @return The number of rules successfully imported.
 * @throws IllegalArgumentException if [json] cannot be parsed as a rule list.
 */
class ImportRulesUseCase @Inject constructor(
    private val repository: RuleRepository,
    private val gson: Gson
) {
    suspend operator fun invoke(json: String): Int {
        val type = object : TypeToken<List<Rule>>() {}.type
        val parsed: List<Rule> = try {
            gson.fromJson(json, type)
                ?: throw IllegalArgumentException("JSON parsed to null")
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid rule JSON: ${e.message}", e)
        }

        // Assign new IDs so imported rules never clash with existing ones
        val withNewIds = parsed.map { it.copy(id = UUID.randomUUID().toString()) }
        repository.saveRules(withNewIds)
        return withNewIds.size
    }
}
