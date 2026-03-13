package com.autome.domain.models

import java.util.UUID

/**
 * The central domain entity representing a complete automation rule.
 *
 * A rule binds together:
 *  - One [Trigger] that describes when to consider the rule.
 *  - Zero or more [Condition]s that all must pass at evaluation time.
 *  - One or more [Action]s that execute when the rule is activated.
 */
data class Rule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val isEnabled: Boolean = true,
    val trigger: Trigger,
    val conditions: List<Condition> = emptyList(),
    val actions: List<Action>,
    /** 1 = lowest priority, 10 = highest. Higher-priority rules win exclusive actions. */
    val priority: Int = 5,
    val createdAt: Long = System.currentTimeMillis(),
    val lastTriggeredAt: Long? = null
)
