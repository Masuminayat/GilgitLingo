package com.gilgitlingo.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gilgitlingo.app.data.model.Word
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(words: List<Word>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(word: Word)

    @Query("SELECT * FROM words ORDER BY id ASC")
    fun getAllWords(): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE category = :category ORDER BY id ASC")
    fun getWordsByCategory(category: String): Flow<List<Word>>

    @Query("SELECT DISTINCT category FROM words ORDER BY category ASC")
    fun getAllCategories(): Flow<List<String>>

    @Query("""
        SELECT * FROM words WHERE 
        english LIKE '%' || :query || '%' OR 
        urdu LIKE '%' || :query || '%' OR 
        burushaskiText LIKE '%' || :query || '%' OR 
        (shinaText IS NOT NULL AND shinaText LIKE '%' || :query || '%')
        ORDER BY id ASC
    """)
    fun searchWords(query: String): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE difficulty = :difficulty ORDER BY id ASC")
    fun getWordsByDifficulty(difficulty: String): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE category = :category AND difficulty = :difficulty ORDER BY id ASC")
    fun getWordsForLesson(category: String, difficulty: String): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE isFavorite = 1 ORDER BY id ASC")
    fun getFavorites(): Flow<List<Word>>

    @Query("UPDATE words SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Int, favorite: Boolean)

    @Query("SELECT COUNT(*) FROM words")
    fun getTotalCount(): Flow<Int>
}
