package com.gilgitlingo.app.data.repository

import com.gilgitlingo.app.data.local.PhraseDao
import com.gilgitlingo.app.data.local.WordDao
import com.gilgitlingo.app.data.model.Phrase
import com.gilgitlingo.app.data.model.Word
import kotlinx.coroutines.flow.Flow

import javax.inject.Inject

class LanguageRepository @Inject constructor(
    private val wordDao: WordDao,
    private val phraseDao: PhraseDao
) {
    // Words
    fun getAllWords(): Flow<List<Word>> = wordDao.getAllWords()
    fun getWordsByCategory(category: String): Flow<List<Word>> = wordDao.getWordsByCategory(category)
    fun getWordCategories(): Flow<List<String>> = wordDao.getAllCategories()
    fun searchWords(query: String): Flow<List<Word>> = wordDao.searchWords(query)
    fun getFavoriteWords(): Flow<List<Word>> = wordDao.getFavorites()
    suspend fun toggleWordFavorite(id: Int, favorite: Boolean) = wordDao.setFavorite(id, favorite)
    fun getTotalWordCount(): Flow<Int> = wordDao.getTotalCount()

    // Phrases
    fun getAllPhrases(): Flow<List<Phrase>> = phraseDao.getAllPhrases()
    fun getPhrasesByCategory(category: String): Flow<List<Phrase>> = phraseDao.getPhrasesByCategory(category)
    fun getPhraseCategories(): Flow<List<String>> = phraseDao.getAllCategories()
    fun searchPhrases(query: String): Flow<List<Phrase>> = phraseDao.searchPhrases(query)
    fun getFavoritePhrases(): Flow<List<Phrase>> = phraseDao.getFavorites()
    suspend fun togglePhraseFavorite(id: Int, favorite: Boolean) = phraseDao.setFavorite(id, favorite)
    fun getTotalPhraseCount(): Flow<Int> = phraseDao.getTotalCount()
}
