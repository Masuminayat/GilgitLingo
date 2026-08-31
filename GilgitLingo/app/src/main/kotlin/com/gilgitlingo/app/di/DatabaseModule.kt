package com.gilgitlingo.app.di

import android.content.Context
import com.gilgitlingo.app.data.local.AppDatabase
import com.gilgitlingo.app.data.local.PhraseDao
import com.gilgitlingo.app.data.local.WordDao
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
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }

    @Provides
    fun provideWordDao(database: AppDatabase): WordDao {
        return database.wordDao()
    }

    @Provides
    fun providePhraseDao(database: AppDatabase): PhraseDao {
        return database.phraseDao()
    }
}
