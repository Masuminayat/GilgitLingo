package com.gilgitlingo.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gilgitlingo.app.data.model.Phrase
import kotlinx.coroutines.flow.Flow

@Dao
interface PhraseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(phrases: List<Phrase>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(phrase: Phrase)

    @Query("SELECT * FROM phrases ORDER BY id ASC")
    fun getAllPhrases(): Flow<List<Phrase>>

    @Query("SELECT * FROM phrases WHERE category = :category ORDER BY id ASC")
    fun getPhrasesByCategory(category: String): Flow<List<Phrase>>

    @Query("SELECT DISTINCT category FROM phrases ORDER BY category ASC")
    fun getAllCategories(): Flow<List<String>>

    @Query("""
        SELECT * FROM phrases WHERE 
        english LIKE '%' || :query || '%' OR 
        urdu LIKE '%' || :query || '%' OR 
        burushaskiText LIKE '%' || :query || '%' OR 
        (shinaText IS NOT NULL AND shinaText LIKE '%' || :query || '%')
        ORDER BY id ASC
    """)
    fun searchPhrases(query: String): Flow<List<Phrase>>

    @Query("SELECT * FROM phrases WHERE isFavorite = 1 ORDER BY id ASC")
    fun getFavorites(): Flow<List<Phrase>>

    @Query("UPDATE phrases SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Int, favorite: Boolean)

    @Query("SELECT COUNT(*) FROM phrases")
    fun getTotalCount(): Flow<Int>
}
