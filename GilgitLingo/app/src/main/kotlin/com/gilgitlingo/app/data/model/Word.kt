package com.gilgitlingo.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "words")
data class Word(
    @PrimaryKey
    val id: Int,
    val category: String,
    val english: String,
    val urdu: String,
    @SerializedName("burushaskiText")
    val burushaskiText: String,
    @SerializedName("burushaskiAudioFile")
    val burushaskiAudioFile: String? = null,
    @SerializedName("shinaText")
    val shinaText: String? = null,
    @SerializedName("shinaAudioFile")
    val shinaAudioFile: String? = null,
    val difficulty: String = "Basic",
    val notes: String? = null,
    val isFavorite: Boolean = false,
    val isCommunity: Boolean = false
) {
    val hasBurushaskiAudio: Boolean
        get() = !burushaskiAudioFile.isNullOrBlank()

    val isShinaAvailable: Boolean
        get() = !shinaText.isNullOrBlank()
}
