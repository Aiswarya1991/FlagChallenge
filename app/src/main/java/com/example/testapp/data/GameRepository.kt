package com.example.testapp.data

import android.content.Context
import com.example.testapp.di.model.QuestionJson
class GameRepository(context: Context) {
    private val local = LocalDataSource(context)
    val prefs = PrefsManager(context)

    fun getQuestions(): List<QuestionJson> = local.loadQuestionsWithOrgJson()
}