package com.example.testapp.data

import android.content.Context
import com.example.testapp.di.model.QuestionJson
import kotlinx.serialization.json.Json
import org.json.JSONObject

class LocalDataSource(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

//    fun loadQuestions(filename: String = "questions.json"): List<QuestionJson> {
//        val text = context.assets.open(filename).bufferedReader().use { it.readText() }
//        return try {
//            val parsed = json.decodeFromString<QuestionsResponse>(text)
//            parsed.questions
//        } catch (e: Exception) {
//            // If JSON is malformed, return empty
//            emptyList()
//        }
//    }

fun loadQuestionsWithOrgJson(filename: String = "questions.json"): List<QuestionJson> {
    val text = context.assets.open(filename).bufferedReader().use { it.readText() }
    return try {
        val jsonObject = JSONObject(text)
        val questionsArray = jsonObject.getJSONArray("questions")
        val questions = mutableListOf<QuestionJson>()

        for (i in 0 until questionsArray.length()) {
            val q = questionsArray.getJSONObject(i)
            val countriesJson = q.getJSONArray("countries")
            val countries = mutableListOf<Country>()
            for (j in 0 until countriesJson.length()) {
                val c = countriesJson.getJSONObject(j)
                countries.add(
                    Country(
                        name = c.getString("country_name"),
                        id = c.getInt("id")
                    )
                )
            }
            questions.add(
                QuestionJson(
                    answer_id = q.getInt("answer_id"),
                    countries = countries,
                    country_code = q.getString("country_code")
                )
            )
        }
        questions
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}}
data class QuestionItemWrapped(
    val idx: Int,
    val answerId: Int,
    val options: List<Country>,
    val countryCode: String
)

data class Country(val name: String, val id: Int)
