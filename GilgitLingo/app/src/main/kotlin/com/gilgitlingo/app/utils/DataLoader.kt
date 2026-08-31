package com.gilgitlingo.app.utils

import android.content.Context
import android.util.Log
import com.gilgitlingo.app.data.local.AppDatabase
import com.gilgitlingo.app.data.model.Phrase
import com.gilgitlingo.app.data.model.Word
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DataLoader {

    suspend fun seedDatabase(context: Context, db: AppDatabase) = withContext(Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences("gilgitlingo_prefs", Context.MODE_PRIVATE)
            val isSeeded = prefs.getBoolean("is_database_seeded_v2", false)
            if (isSeeded) return@withContext

            val gson = Gson()

            // 1. Load words from data/words.json
            val wordsJson = context.assets.open("data/words.json")
                .bufferedReader()
                .use { it.readText() }
            val wordListType = object : TypeToken<List<Word>>() {}.type
            val words: List<Word> = gson.fromJson(wordsJson, wordListType)

            // 2. Load phrases from data/phrases.json
            val phrasesJson = context.assets.open("data/phrases.json")
                .bufferedReader()
                .use { it.readText() }
            val phraseListType = object : TypeToken<List<Phrase>>() {}.type
            val phrases: List<Phrase> = gson.fromJson(phrasesJson, phraseListType)

            // Insert into Room
            db.wordDao().insertAll(words)
            db.phraseDao().insertAll(phrases)

            prefs.edit().putBoolean("is_database_seeded_v2", true).apply()
            Log.d("DataLoader", "Successfully seeded ${words.size} words and ${phrases.size} phrases")
        } catch (e: Exception) {
            Log.e("DataLoader", "Error seeding database from assets/data/", e)
        }
    }
}
