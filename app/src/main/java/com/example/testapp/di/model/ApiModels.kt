package com.example.testapp.di.model

import kotlinx.serialization.Serializable

@Serializable
data class QuestionsResponse(
    val questions: List<QuestionJson> = emptyList()
)

@Serializable
data class QuestionJson(
    val answer_id: Int,
    val countries: List<CountryJson> = emptyList(),
    val country_code: String? = ""
)

@Serializable
data class CountryJson(
    val country_name: String,
    val id: Int
)
