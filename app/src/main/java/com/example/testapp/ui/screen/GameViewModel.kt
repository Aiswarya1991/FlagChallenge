package com.example.testapp.ui.screen


import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.testapp.data.GameRepository
import com.example.testapp.data.PrefsManager
import com.example.testapp.di.model.QuestionJson
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.max

sealed class UiState {
    object Idle : UiState()
    data class Scheduled(val scheduledMillis: Long) : UiState()
    data class PreStart(val remainingSec: Int) : UiState()
    data class Question(val index: Int, val remainingSec: Int) : UiState()
    data class Interval(val nextIndex: Int, val remainingSec: Int) : UiState()
    data class GameOver(val score: Int, val total: Int) : UiState()
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = GameRepository(application.applicationContext)
    private val prefs = repo.prefs
    private var _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score
    companion object {
        const val PRESTART_SECONDS = 20
        const val QUESTION_SECONDS = 30
        const val INTERVAL_SECONDS = 10
        const val MAX_QUESTIONS = 15
    }

    private val _questions = MutableStateFlow<List<QuestionJson>>(emptyList())
    val questions: StateFlow<List<QuestionJson>> = _questions

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState

    private val _mark = MutableStateFlow(0)
    val mark = _mark.asStateFlow()
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val all = repo.getQuestions().take(MAX_QUESTIONS)
            _questions.value = all
            restoreAndStart()
        }
    }

    private suspend fun restoreAndStart() {
        val scheduled = prefs.readScheduledStart()
        if (scheduled <= 0L) {
            _uiState.value = UiState.Idle
            return
        }

        val now = System.currentTimeMillis()
        val diffToStartSec = ((scheduled - now) / 1000).toInt()

        if (diffToStartSec > PRESTART_SECONDS) {
            _uiState.value = UiState.Scheduled(scheduled)
            pollForPrestart(scheduled)
            return
        }

        if (now < scheduled) {
            startPrestart(max(0, diffToStartSec))
            return
        }

        // scheduled time passed, determine where we are
        // check question start stamp
        val qStart = prefs.readQuestionStart()
        val currentIdx = prefs.readCurrentIndex()
        if (qStart <= 0L) {
            // start first question now
            startQuestion(0, QUESTION_SECONDS)
            prefs.saveQuestionStart(System.currentTimeMillis())
            return
        }
        val elapsed = ((now - qStart) / 1000).toInt()
        advanceToCorrectState(currentIdx, elapsed)
    }

    private fun pollForPrestart(scheduledMillis: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                val diffSec = ((scheduledMillis - now) / 1000).toInt()
                if (diffSec <= PRESTART_SECONDS) {
                    startPrestart(max(0, diffSec))
                    break
                }
                delay(500)
            }
        }
    }
    fun selectAnswerAndNext(questionIndex: Int, selectedId: Int) {
        viewModelScope.launch {
            prefs.saveAnswerFor(questionIndex, selectedId)
            val correctId = _questions.value[questionIndex].answer_id
            if (selectedId == correctId) {
                _score.value += 1
            }

            // Move to next question or show game over
            val nextIndex = questionIndex + 1
            if (nextIndex >= _questions.value.size) {
                _uiState.value = UiState.GameOver(_score.value, _questions.value.size)
            } else {
                _uiState.value = UiState.Question(nextIndex, QUESTION_SECONDS)
            }
        }
    }
    private fun startPrestart(initial: Int) {
        timerJob?.cancel()
        _uiState.value = UiState.PreStart(initial)
        timerJob = viewModelScope.launch {
            var rem = initial
            while (rem >= 0) {
                _uiState.value = UiState.PreStart(rem)
                if (rem == 0) {
                    prefs.saveQuestionStart(System.currentTimeMillis())
                    prefs.saveCurrentIndex(0)
                    startQuestion(0, QUESTION_SECONDS)
                    break
                }
                delay(1000)
                rem--
            }
        }
    }

    private fun advanceToCorrectState(index: Int, elapsedSinceQuestionStart: Int) {
        // Each cycle: QUESTION_SECONDS + INTERVAL_SECONDS
        var idx = index
        var elapsed = elapsedSinceQuestionStart
        val totalQ = _questions.value.size
        while (elapsed >= (QUESTION_SECONDS + INTERVAL_SECONDS) && idx + 1 < totalQ) {
            elapsed -= (QUESTION_SECONDS + INTERVAL_SECONDS)
            idx++
        }
        if (idx >= totalQ) {
            showGameOver()
            return
        }
        if (elapsed < QUESTION_SECONDS) {
            startQuestion(idx, QUESTION_SECONDS - elapsed)
        } else {
            // in interval
            val remInterval = QUESTION_SECONDS + INTERVAL_SECONDS - elapsed
            startInterval(idx + 1, remInterval)
        }
    }

    private fun startQuestion(index: Int, seconds: Int) {
        timerJob?.cancel()
        _uiState.value = UiState.Question(index, seconds)
        timerJob = viewModelScope.launch {
            var rem = seconds
            while (rem >= 0) {
                _uiState.value = UiState.Question(index, rem)
                if (rem == 0) {
                    // reveal correct/wrong then interval—first compute selected
                    val sel = prefs.readAnswerFor(index)
//                    val correct = _questions.value[index].answer_id
//                    _uiState.value = UiState.RevealAnswer(index, correct, sel)
//                    delay(2000) // reveal for 2 seconds
                    startInterval(index + 1, INTERVAL_SECONDS)
                    break
                }
                delay(500)
                rem--
            }
        }
    }

    private fun startInterval(nextIndex: Int, seconds: Int) {
        timerJob?.cancel()
        if (nextIndex >= _questions.value.size) {
            showGameOver(); return
        }
        _uiState.value = UiState.Interval(nextIndex, seconds)
        timerJob = viewModelScope.launch {
            var rem = seconds
            while (rem >= 0) {
                _uiState.value = UiState.Interval(nextIndex, rem)
                if (rem == 0) {
                    prefs.saveQuestionStart(System.currentTimeMillis())
                    prefs.saveCurrentIndex(nextIndex)
                    startQuestion(nextIndex, QUESTION_SECONDS)
                    break
                }
                delay(10)
                rem--
            }
        }
    }

    private fun showGameOver() {
        timerJob?.cancel()
        viewModelScope.launch {
            var score = 0
            val total = _questions.value.size
            for (i in _questions.value.indices) {
                val sel = prefs.readAnswerFor(i) ?: -1
                if (sel == _questions.value[i].answer_id) score++
            }
            _uiState.value = UiState.GameOver(score, total)
        }
    }

    // public functions:
    fun scheduleAt(epochMillis: Long) {
        viewModelScope.launch {
            prefs.saveScheduledStart(epochMillis)
            _uiState.value = UiState.Scheduled(epochMillis)
            pollForPrestart(epochMillis)
        }
    }

    fun selectAnswer(questionIndex: Int, selectedId: Int) {
        viewModelScope.launch {
            prefs.saveAnswerFor(questionIndex, selectedId)
        }
    }

    fun resetGame() {
        viewModelScope.launch {
            prefs.clearAll()
            _uiState.value = UiState.Idle
        }
    }
}
