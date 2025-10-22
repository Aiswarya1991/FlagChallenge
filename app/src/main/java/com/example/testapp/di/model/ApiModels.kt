package com.example.testapp.di.model

import com.example.testapp.data.Country

data class QuestionsResponse(
    val questions: List<QuestionJson>
)

data class QuestionJson(
    val answer_id: Int,
    val countries: MutableList<Country>,
    val country_code: String
)

data class Country(
    val country_name: String,
    val id: Int
)