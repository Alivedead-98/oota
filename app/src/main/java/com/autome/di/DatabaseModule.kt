package com.autome.di

import android.content.Context
import androidx.room.Room
import com.autome.data.database.AppDatabase
import com.autome.data.database.RuleDao
import com.autome.data.mappers.RuleMapper
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideGson(): Gson = Gson()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "autome.db")
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideRuleDao(db: AppDatabase): RuleDao = db.ruleDao()

    @Provides
    @Singleton
    fun provideRuleMapper(gson: Gson): RuleMapper = RuleMapper(gson)
}
