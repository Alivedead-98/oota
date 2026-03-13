package com.autome.data.repository

import com.autome.data.database.RuleDao
import com.autome.data.mappers.RuleMapper
import com.autome.domain.models.ExecutionStats
import com.autome.domain.models.Rule
import com.autome.domain.models.RuleLog
import com.autome.domain.repository.RuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RuleRepositoryImpl @Inject constructor(
    private val dao: RuleDao,
    private val mapper: RuleMapper
) : RuleRepository {

    override fun observeRules(): Flow<List<Rule>> =
        dao.observeAllRules().map { it.map(mapper::toDomain) }

    override suspend fun getEnabledRules(): List<Rule> =
        dao.getEnabledRules().map(mapper::toDomain)

    override suspend fun getAllRules(): List<Rule> =
        dao.getAllRules().map(mapper::toDomain)

    override suspend fun getRuleById(id: String): Rule? =
        dao.getRuleById(id)?.let(mapper::toDomain)

    override suspend fun saveRule(rule: Rule) =
        dao.upsertRule(mapper.toEntity(rule))

    override suspend fun saveRules(rules: List<Rule>) =
        dao.upsertRules(rules.map(mapper::toEntity))

    override suspend fun deleteRule(id: String) =
        dao.deleteRuleById(id)

    override suspend fun setRuleEnabled(id: String, enabled: Boolean) =
        dao.setEnabled(id, enabled)

    override suspend fun updateLastTriggered(id: String, timestamp: Long) =
        dao.updateLastTriggered(id, timestamp)

    override fun observeLogs(): Flow<List<RuleLog>> =
        dao.observeRecentLogs().map { it.map(mapper::logToDomain) }

    override suspend fun addLog(log: RuleLog) =
        dao.insertLog(mapper.logToEntity(log))

    override fun observeExecutionStats(): Flow<List<ExecutionStats>> =
        dao.observeExecutionStats().map { it.map(mapper::statsToDomain) }
}
