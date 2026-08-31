package com.gilgitlingo.app.data.model

data class Contribution(
    val id: String = "",
    val type: String = "word", // "word" or "phrase"
    val submittedByUid: String = "",
    val submittedByName: String = "",
    val language: String = "Burushaski", // "Burushaski", "Shina", "Balti", "Wakhi", "Khowar", "Domaaki"
    val category: String = "",
    val english: String = "",
    val urdu: String = "",
    val burushaskiText: String = "",
    val burushaskiBreakdown: String? = null,
    val audioStoragePath: String? = null,
    val notes: String? = null,
    val status: String = "pending", // "pending" | "approved" | "rejected"
    val rejectionReason: String? = null,
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
    val reviewedByUid: String? = null
)
