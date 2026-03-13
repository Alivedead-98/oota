package com.autome.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.autome.data.database.entities.RuleEntity
import com.autome.data.database.entities.RuleLogEntity

@Database(
    entities = [RuleEntity::class, RuleLogEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ruleDao(): RuleDao

    companion object {
        /**
         * v1 → v2: add `priority` column to rules, add `executionTimeMs` column to rule_logs.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN priority INTEGER NOT NULL DEFAULT 5")
                db.execSQL("ALTER TABLE rule_logs ADD COLUMN executionTimeMs INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
