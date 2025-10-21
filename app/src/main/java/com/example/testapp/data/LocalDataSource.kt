package com.example.testapp.data

import android.content.Context
import com.example.testapp.di.model.QuestionJson
import com.example.testapp.di.model.QuestionsResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

class LocalDataSource(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadQuestions(filename: String = "questions.json"): List<QuestionJson> {
        val text = context.assets.open(filename).bufferedReader().use { it.readText() }
        return try {
            val parsed = json.decodeFromString<QuestionsResponse>(text)
            parsed.questions
        } catch (e: Exception) {
            // If JSON is malformed, return empty
            emptyList()
        }
    }
}

data class QuestionItemWrapped(
    val idx: Int,
    val answerId: Int,
    val options: List<Country>,
    val countryCode: String
)

data class Country(val name: String, val id: Int)
