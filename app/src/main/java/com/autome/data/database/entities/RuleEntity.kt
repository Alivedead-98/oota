package com.autome.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity that persists a single [Rule] as a flat row.
 *
 * The polymorphic [Trigger], [List<Condition>], and [List<Action>] fields are
 * serialised to JSON strings via [TypeConverters], keeping the schema simple
 * while retaining full flexibility for new trigger/condition/action types.
 */
@Entity(tableName = "rules")
data class RuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val isEnabled: Boolean,
    /** JSON-serialised [com.autome.domain.models.Trigger] */
    val triggerJson: String,
    /** JSON-serialised [List<com.autome.domain.models.Condition>] */
    val conditionsJson: String,
    /** JSON-serialised [List<com.autome.domain.models.Action>] */
    val actionsJson: String,
    val priority: Int = 5,
    val createdAt: Long,
    val lastTriggeredAt: Long?
)
