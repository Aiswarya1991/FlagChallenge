package com.example.testapp.ui.navigation

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.testapp.R
import com.example.testapp.di.model.QuestionJson
import com.example.testapp.ui.screen.GameViewModel
import com.example.testapp.ui.screen.UiState
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MainNavHost(vm: GameViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val questions by vm.questions.collectAsState()

    when (state) {
        is UiState.Idle -> TimeSetterScreen(onSave = { epoch -> vm.scheduleAt(epoch) })
        is UiState.Scheduled -> ScheduledScreen((state as UiState.Scheduled).scheduledMillis)
        is UiState.PreStart -> PreStartScreen((state as UiState.PreStart).remainingSec)
        is UiState.Question -> {
            val q = questions.getOrNull((state as UiState.Question).index)
            QuestionScreen(q, (state as UiState.Question).index, (state as UiState.Question).remainingSec, vm)
        }
        is UiState.Interval -> IntervalScreen((state as UiState.Interval).nextIndex, (state as UiState.Interval).remainingSec)
     is UiState.GameOver -> GameOverScreen((state as UiState.GameOver).score, (state as UiState.GameOver).total) {
            vm.resetGame()
        }
    }
}
@Composable
fun TimeSetterScreen(   timerText: String = "00:10",
    onSave: (Long) -> Unit
) {
    var hoursStr by remember { mutableStateOf("0") }
    var minutesStr by remember { mutableStateOf("0") }
    var secondsStr by remember { mutableStateOf("0") }
    val orange = Color(0xFFE86C3A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(orange)
        )

        // Timer top-left black box


        // Main content card
        Card(
            modifier = Modifier
                .fillMaxWidth().height(400.dp)
                .padding(20.dp, top = 70.dp, end = 20.dp)
                .align(Alignment.TopCenter),
            shape = RoundedCornerShape(10.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth().wrapContentHeight()
                    .background(Color(0xFFF5F5F5))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row ( modifier = Modifier.weight(1f)
                    .fillMaxWidth().height(100.dp).align(Alignment.CenterHorizontally)
                    .background(Color(0xFFF5F5F5))){
                    Box(
                        modifier = Modifier
                            .padding(16.dp)
                            .background(Color.Black, shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)

                    ) {
                        Text(
                            text = timerText,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold)

                    }


                    // Title
                    Text(
                        text = "FLAGS CHALLENGE",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = orange,
                        modifier = Modifier.padding(bottom = 16.dp).weight(.8f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "CHALLENGE ",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .background(Color.White)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SCHEDULE",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                // Input fields
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeBox(label = "Hour", value = hoursStr) {
                        if (it.length <= 2 && it.all { c -> c.isDigit() }) hoursStr = it
                    }
                    Spacer(Modifier.width(12.dp))
                    TimeBox(label = "Minute", value = minutesStr) {
                        if (it.length <= 2 && it.all { c -> c.isDigit() }) minutesStr = it
                    }
                    Spacer(Modifier.width(12.dp))
                    TimeBox(label = "Second", value = secondsStr) {
                        if (it.length <= 2 && it.all { c -> c.isDigit() }) secondsStr = it
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val hours = hoursStr.toIntOrNull() ?: 0
                        val mins = minutesStr.toIntOrNull() ?: 0
                        val secs = secondsStr.toIntOrNull() ?: 0

                        val now = java.util.Calendar.getInstance()
                        val target = java.util.Calendar.getInstance().apply {
                            set(java.util.Calendar.HOUR_OF_DAY, hours)
                            set(java.util.Calendar.MINUTE, mins)
                            set(java.util.Calendar.SECOND, secs)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }

                        // If the entered time already passed today, set it for tomorrow
                        if (target.before(now)) {
                            target.add(java.util.Calendar.DAY_OF_YEAR, 1)
                        }

                        val targetEpoch = target.timeInMillis
                        onSave(targetEpoch)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = orange),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(text = "Save", color = Color.White, fontSize = 16.sp)
                }
            }
        }
    }
}




@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeBox(label: String, value: String, onValueChange: (String) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(4.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .width(70.dp)
                .height(56.dp),
            textStyle = LocalTextStyle.current.copy(
                textAlign = TextAlign.Center,
                fontSize = 22.sp
            ),
            colors = TextFieldDefaults.textFieldColors(
                containerColor = Color.LightGray,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            singleLine = true
        )
    }
}


@Composable
fun ScheduledScreen(scheduledMillis: Long) {
    val sdf = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.getDefault())


    val orange = Color(0xFFE86C3A)
    Column (
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(orange)
        )
        Card(
            modifier = Modifier
                .fillMaxWidth().height(300.dp)
                .padding(20.dp, top = 70.dp, end = 20.dp)
            ,
            shape = RoundedCornerShape(10.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth().wrapContentHeight()
                    .background(Color(0xFFF5F5F5))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.weight(1f)
                        .fillMaxWidth().height(100.dp).align(Alignment.CenterHorizontally)
                        .background(Color(0xFFF5F5F5))
                ) {
                    Box(
                        modifier = Modifier
                            .padding(16.dp)
                            .background(Color.Black, shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)

                    ) {
                        Text(
                            text = "20:00", style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                    }


                    // Title
                    Text(
                        text = "FLAGS CHALLENGE",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = orange,
                        modifier = Modifier.padding(bottom = 16.dp).weight(.8f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("FLAGS CHALLENGE", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(40.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Text("FLAGS CHALLENGE", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        Text("Scheduled for: ${sdf.format(Date(scheduledMillis))}")
                    }
                }
            }
        }}

}

@Composable
fun PreStartScreen(remainingSec: Int) {
    val orange = Color(0xFFE86C3A)
    Column (
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(orange)
        )
        Card(
            modifier = Modifier
                .fillMaxWidth().height(300.dp)
                .padding(20.dp, top = 70.dp, end = 20.dp)
                ,
            shape = RoundedCornerShape(10.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth().wrapContentHeight()
                    .background(Color(0xFFF5F5F5))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.weight(1f)
                        .fillMaxWidth().height(100.dp).align(Alignment.CenterHorizontally)
                        .background(Color(0xFFF5F5F5))
                ) {
                    Box(
                        modifier = Modifier
                            .padding(16.dp)
                            .background(Color.Black, shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)

                    ) {
                        Text(
                            text = "%02d : %02d".format(
                                remainingSec / 60,
                                remainingSec % 60
                            ), style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                    }


                    // Title
                    Text(
                        text = "FLAGS CHALLENGE",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = orange,
                        modifier = Modifier.padding(bottom = 16.dp).weight(.8f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("FLAGS CHALLENGE", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(40.dp))
                    Text(
                        "CHALLENGE WILL START IN %02d : %02d".format(
                            remainingSec / 60,
                            remainingSec % 60
                        ), style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
            }
}


@Composable
fun IntervalScreen(nextIndex: Int, remainingSec: Int) {
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
//        Text("Next question (#${nextIndex + 1}) in $remainingSec seconds", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun QuestionScreen(q: QuestionJson?, index: Int, remainingSec: Int, vm: GameViewModel) {
    val ctx = LocalContext.current
    val orange = Color(0xFFE86C3A)
    Column(modifier = Modifier
        .fillMaxSize()){


    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(orange))

    Column(modifier = Modifier
        .fillMaxSize()
        .padding(12.dp)) {
        Row (modifier = Modifier.wrapContentSize()){
        Text(" ${index + 1}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp).padding(end = 10.dp))
        Text("Guess the country by the flag", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
            }
        Spacer(Modifier.height(12.dp))
        // Flag image

        val code = q?.country_code?.lowercase(Locale.getDefault()) ?: ""
        val resId = remember(code) {
            val name = "flag_$code"
            val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
            if (id == 0) R.drawable.ic_newzland else id
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Image(
                painter = painterResource(resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(3f)) {
                val countries = q?.countries ?: emptyList()

                Row {
                    if (countries.size > 0) Text(countries[0].name, modifier = Modifier.weight(1f))
                    if (countries.size > 1) Text(countries[1].name, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(4.dp))

                Row {
                    if (countries.size > 2) Text(countries[2].name, modifier = Modifier.weight(1f))
                    if (countries.size > 3) Text(countries[3].name, modifier = Modifier.weight(1f))
                }
            }
        }




    }
}
}


@Composable
fun GameOverScreen(score: Int, total: Int, onRestart: () -> Unit) {
    val orange = Color(0xFFE86C3A)
    var currentTextIndex by remember { mutableStateOf(0) }
    Column(modifier = Modifier
        .fillMaxWidth().height(300.dp)
        .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(orange))

        Column(
            modifier = Modifier
                .fillMaxWidth().wrapContentHeight()
                .background(Color(0xFFF5F5F5))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.weight(1f)
                    .fillMaxWidth().height(100.dp)
                    .background(Color(0xFFF5F5F5))
            ) {
                Box(
                    modifier = Modifier
                        .padding(16.dp)
                        .background(Color.Black, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)

                ) {
                    Text(
                        text = "00:00",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                }


                // Title
                Text(
                    text = "FLAGS CHALLENGE",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = orange,
                    modifier = Modifier.padding(bottom = 16.dp).weight(.8f)
                )
            }

            Spacer(Modifier.height(20.dp))

            val messages = listOf(
                "GAME OVER",
                "SCORE : $score/$total"
            )

            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(500) // First 10 seconds
                currentTextIndex = 1

                kotlinx.coroutines.delay(500) // Second 10 seconds
                onRestart() // Call your function after that
            }

            // Display text only while within range
            if (currentTextIndex < messages.size) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .wrapContentSize(Alignment.Center)
                ) {
                    Text(
                        text = messages[currentTextIndex],
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

        }}
}
