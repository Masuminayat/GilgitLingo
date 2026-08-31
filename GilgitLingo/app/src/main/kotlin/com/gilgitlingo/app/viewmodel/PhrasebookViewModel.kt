package com.gilgitlingo.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gilgitlingo.app.data.local.AppDatabase
import com.gilgitlingo.app.data.model.Phrase
import com.gilgitlingo.app.data.model.Word
import com.gilgitlingo.app.data.repository.LanguageRepository
import com.gilgitlingo.app.utils.AudioPlayer
import com.gilgitlingo.app.utils.DataLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryInfo(
    val name: String,
    val count: Int,
    val isPhraseCategory: Boolean
)

data class PhrasebookUiState(
    val wordCategories: List<CategoryInfo> = emptyList(),
    val phraseCategories: List<CategoryInfo> = emptyList(),
    val selectedCategory: CategoryInfo? = null,
    val categoryWords: List<Word> = emptyList(),
    val categoryPhrases: List<Phrase> = emptyList(),
    val favoriteWords: List<Word> = emptyList(),
    val favoritePhrases: List<Phrase> = emptyList(),
    val searchResultsWords: List<Word> = emptyList(),
    val searchResultsPhrases: List<Phrase> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val showFavoritesScreen: Boolean = false,
    val showSearchScreen: Boolean = false
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class PhrasebookViewModel @Inject constructor(
    application: Application,
    private val repo: LanguageRepository
) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val audioPlayer = AudioPlayer(application)

    private val _uiState = MutableStateFlow(PhrasebookUiState())
    val uiState: StateFlow<PhrasebookUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            DataLoader.seedDatabase(application, db)
            _uiState.update { it.copy(isLoading = false) }
        }

        // Combine words and categories
        viewModelScope.launch {
            combine(repo.getAllWords(), repo.getWordCategories()) { words, cats ->
                val catInfos = cats.map { cat ->
                    val count = words.count { it.category == cat }
                    CategoryInfo(name = cat, count = count, isPhraseCategory = false)
                }
                catInfos
            }.collect { wordCats ->
                _uiState.update { it.copy(wordCategories = wordCats) }
            }
        }

        // Combine phrases and categories
        viewModelScope.launch {
            combine(repo.getAllPhrases(), repo.getPhraseCategories()) { phrases, cats ->
                val catInfos = cats.map { cat ->
                    val count = phrases.count { it.category == cat }
                    CategoryInfo(name = cat, count = count, isPhraseCategory = true)
                }
                catInfos
            }.collect { phraseCats ->
                _uiState.update { it.copy(phraseCategories = phraseCats) }
            }
        }

        // Favorites
        viewModelScope.launch {
            repo.getFavoriteWords().collect { favWords ->
                _uiState.update { it.copy(favoriteWords = favWords) }
            }
        }
        viewModelScope.launch {
            repo.getFavoritePhrases().collect { favPhrases ->
                _uiState.update { it.copy(favoritePhrases = favPhrases) }
            }
        }
    }

    fun selectCategory(catInfo: CategoryInfo?) {
        _uiState.update { it.copy(selectedCategory = catInfo) }
        if (catInfo != null) {
            viewModelScope.launch {
                if (catInfo.isPhraseCategory) {
                    repo.getPhrasesByCategory(catInfo.name).collect { list ->
                        _uiState.update { it.copy(categoryPhrases = list, categoryWords = emptyList()) }
                    }
                } else {
                    repo.getWordsByCategory(catInfo.name).collect { list ->
                        _uiState.update { it.copy(categoryWords = list, categoryPhrases = emptyList()) }
                    }
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (query.trim().length >= 2) {
            viewModelScope.launch {
                repo.searchWords(query.trim()).collect { words ->
                    _uiState.update { it.copy(searchResultsWords = words) }
                }
            }
            viewModelScope.launch {
                repo.searchPhrases(query.trim()).collect { phrases ->
                    _uiState.update { it.copy(searchResultsPhrases = phrases) }
                }
            }
        } else {
            _uiState.update { it.copy(searchResultsWords = emptyList(), searchResultsPhrases = emptyList()) }
        }
    }

    fun toggleWordFavorite(id: Int, favorite: Boolean) {
        viewModelScope.launch { repo.toggleWordFavorite(id, favorite) }
    }

    fun togglePhraseFavorite(id: Int, favorite: Boolean) {
        viewModelScope.launch { repo.togglePhraseFavorite(id, favorite) }
    }

    fun playWordAudio(audioFileName: String) {
        audioPlayer.playWordAudio(audioFileName)
    }

    fun playPhraseAudio(audioFileName: String) {
        audioPlayer.playPhraseAudio(audioFileName)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
