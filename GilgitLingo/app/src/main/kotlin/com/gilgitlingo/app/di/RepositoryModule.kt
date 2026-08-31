package com.gilgitlingo.app.di

import android.content.Context
import com.gilgitlingo.app.data.local.PhraseDao
import com.gilgitlingo.app.data.local.WordDao
import com.gilgitlingo.app.data.repository.AuthRepository
import com.gilgitlingo.app.data.repository.ContributionRepository
import com.gilgitlingo.app.data.repository.LanguageRepository
import com.gilgitlingo.app.data.repository.UserProgressRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideAuthRepository(
        auth: FirebaseAuth,
        firestore: FirebaseFirestore
    ): AuthRepository {
        return AuthRepository(auth, firestore)
    }

    @Provides
    @Singleton
    fun provideUserProgressRepository(
        @dagger.hilt.android.qualifiers.ApplicationContext context: Context,
        auth: FirebaseAuth,
        firestore: FirebaseFirestore
    ): UserProgressRepository {
        return UserProgressRepository(context, auth, firestore)
    }

    @Provides
    @Singleton
    fun provideContributionRepository(
        firestore: FirebaseFirestore,
        storage: FirebaseStorage
    ): ContributionRepository {
        return ContributionRepository(firestore, storage)
    }

    @Provides
    @Singleton
    fun provideLanguageRepository(
        wordDao: WordDao,
        phraseDao: PhraseDao
    ): LanguageRepository {
        return LanguageRepository(wordDao, phraseDao)
    }
}
