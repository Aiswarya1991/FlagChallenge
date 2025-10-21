package com.example.testapp.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.testapp.R
import com.example.testapp.di.model.QuestionJson
import com.example.testapp.ui.screen.GameViewModel
import com.example.testapp.ui.screen.UiState
import kotlinx.coroutines.delay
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
            QuestionScreen(q, (state as UiState.Question).index, (state as UiState.Question).remainingSec, onSelect = { id ->
                vm.selectAnswer((state as UiState.Question).index, id)
            })
        }
        is UiState.Interval -> IntervalScreen((state as UiState.Interval).nextIndex, (state as UiState.Interval).remainingSec)
        is UiState.RevealAnswer -> RevealScreen((state as UiState.RevealAnswer), questions)
        is UiState.GameOver -> GameOverScreen((state as UiState.GameOver).score, (state as UiState.GameOver).total) {
            vm.resetGame()
        }
    }
}

//@Composable
//fun TimeSetterScreen(onSave: (Long) -> Unit) {
//    var minutesStr by remember { mutableStateOf("0") }
//    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
//        Text("FLAGS CHALLENGE", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
//        Spacer(Modifier.height(20.dp))
//        Text("Set timer (minutes from now):")
//        Spacer(Modifier.height(8.dp))
//        OutlinedTextField(value = minutesStr, onValueChange = { minutesStr = it }, label = { Text("Minutes") }, singleLine = true)
//        Spacer(Modifier.height(12.dp))
//        Button(onClick = {
//            val mins = minutesStr.toIntOrNull() ?: 0
//            val epoch = System.currentTimeMillis() + mins * 60_000L
//            onSave(epoch)
//        }) { Text("Save") }
//        Spacer(Modifier.height(16.dp))
//        Text("Tip: set 0 to begin prestart immediately.")
//    }
//}

@Composable
fun TimeSetterScreen(
    timerText: String = "00:10",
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
        // Header orange bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .background(orange)
        )

        // Timer top-left black box
        Box(
            modifier = Modifier
                .padding(16.dp)
                .background(Color.Black, shape = RoundedCornerShape(8.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .align(Alignment.TopStart)
        ) {
            Text(
                text = timerText,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Main content card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .align(Alignment.Center),
            shape = RoundedCornerShape(10.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF5F5F5))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Title
                Text(
                    text = "FLAGS CHALLENGE",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = orange,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Challenge + Schedule row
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
                            .background(Color.Black)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SCHEDULE",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Row for hour, minute, second boxes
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

                // Save button
                Button(
                    onClick = {
                        val hours = hoursStr.toIntOrNull() ?: 0
                        val mins = minutesStr.toIntOrNull() ?: 0
                        val secs = secondsStr.toIntOrNull() ?: 0
                        val totalMillis = (hours * 3600 + mins * 60 + secs) * 1000L
                        val epoch = System.currentTimeMillis() + totalMillis
                        onSave(epoch)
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

//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun TimeSetterScreen(
//    timerText: String = "00:10",
//    onSave: (Long) -> Unit
//) {
//    var minutesStr by remember { mutableStateOf("0") }
//    val orange = Color(0xFFE86C3A)
//
//    Box(
//        modifier = Modifier
//            .fillMaxSize()
//            .background(Color.White)
//    ) {
//        // Header orange bar
//        Box(
//            modifier = Modifier
//                .fillMaxWidth()
//                .height(80.dp)
//                .background(orange)
//        )
//
//        // Timer top-left black box
//        Box(
//            modifier = Modifier
//                .padding(16.dp)
//                .background(Color.Black, shape = RoundedCornerShape(8.dp))
//                .padding(horizontal = 16.dp, vertical = 8.dp)
//                .align(Alignment.TopStart)
//        ) {
//            Text(
//                text = timerText,
//                color = Color.White,
//                fontSize = 18.sp,
//                fontWeight = FontWeight.Bold
//            )
//        }
//
//        // Main content card
//        Card(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(24.dp)
//                .align(Alignment.Center),
//            shape = RoundedCornerShape(8.dp),
//            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
//        ) {
//            Column(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .background(Color(0xFFF5F5F5))
//                    .padding(16.dp),
//                horizontalAlignment = Alignment.CenterHorizontally
//            ) {
//                // Title
//                Text(
//                    text = "FLAGS CHALLENGE",
//                    fontSize = 20.sp,
//                    fontWeight = FontWeight.Bold,
//                    color = orange,
//                    modifier = Modifier.padding(bottom = 16.dp)
//                )
//
//                // Challenge + Schedule label
//                Row(
//                    verticalAlignment = Alignment.CenterVertically,
//                    horizontalArrangement = Arrangement.Center
//                ) {
//                    Text(
//                        text = "CHALLENGE ",
//                        fontSize = 16.sp,
//                        fontWeight = FontWeight.SemiBold
//                    )
//                    Box(
//                        modifier = Modifier
//                            .background(Color.Black)
//                            .padding(horizontal = 8.dp, vertical = 4.dp)
//                    ) {
//                        Text(
//                            text = "SCHEDULE",
//                            color = Color.White,
//                            fontWeight = FontWeight.Bold
//                        )
//                    }
//                }
//
//                Spacer(modifier = Modifier.height(20.dp))
//
//                // Single Minute input field
//                Column(horizontalAlignment = Alignment.CenterHorizontally) {
//                    Text("Minute", fontSize = 14.sp)
//                    Spacer(modifier = Modifier.height(4.dp))
//                    TextField(
//                        value = minutesStr,
//                        onValueChange = {
//                            if (it.length <= 3 && it.all { c -> c.isDigit() }) minutesStr = it
//                        },
//                        modifier = Modifier
//                            .width(100.dp)
//                            .height(56.dp),
//                        textStyle = LocalTextStyle.current.copy(
//                            textAlign = TextAlign.Center,
//                            fontSize = 22.sp
//                        ),
//                        colors = TextFieldDefaults.textFieldColors(
//                            containerColor = Color.LightGray,
//                            focusedIndicatorColor = Color.Transparent,
//                            unfocusedIndicatorColor = Color.Transparent
//                        ),
//                        singleLine = true
//                    )
//                }
//
//                Spacer(modifier = Modifier.height(20.dp))
//
//                // Save button
//                Button(
//                    onClick = {
//                        val mins = minutesStr.toIntOrNull() ?: 0
//                        val epoch = System.currentTimeMillis() + mins * 60_000L
//                        onSave(epoch)
//                    },
//                    colors = ButtonDefaults.buttonColors(containerColor = orange),
//                    shape = RoundedCornerShape(6.dp)
//                ) {
//                    Text(text = "Save", color = Color.White, fontSize = 16.sp)
//                }
//
//                Spacer(modifier = Modifier.height(12.dp))
//                Text("Tip: set 0 to begin prestart immediately.", fontSize = 13.sp)
//            }
//        }
//    }
//}

//@Composable
//fun ScheduledScreen(scheduledMillis: Long) {
//    val sdf = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.getDefault())
//    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
//        Text("FLAGS CHALLENGE", style = MaterialTheme.typography.bodyMedium)
//        Spacer(Modifier.height(12.dp))
//        Text("Scheduled for: ${sdf.format(Date(scheduledMillis))}")
//    }
//}
@Composable
fun ScheduledScreen(
    scheduledMillis: Long,
    modifier: Modifier = Modifier
) {
    val remainingTime = remember { mutableStateOf(scheduledMillis - System.currentTimeMillis()) }

    // Timer updating every second
    LaunchedEffect(scheduledMillis) {
        while (remainingTime.value > 0) {
            delay(1000)
            remainingTime.value = scheduledMillis - System.currentTimeMillis()
        }
    }

    // Format remaining time (HH:mm:ss)
    val totalSeconds = (remainingTime.value / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val formattedTime = String.format("%02d:%02d:%02d", hours, minutes, seconds)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .background(Color(0xFFF5F5F5)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header box with small timer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .padding(vertical = 16.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Black, Color.DarkGray)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = formattedTime,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "FLAGS CHALLENGE",
                    color = Color(0xFFE65100),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.3f),
                            offset = Offset(2f, 2f),
                            blurRadius = 2f
                        )
                    )
                )
                Spacer(modifier = Modifier.width(48.dp)) // balance layout
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // “WILL START IN” section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "WILL START IN",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = String.format("%02d:%02d", minutes, seconds),
                    fontSize = 32.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}


@Composable
fun PreStartScreen(remainingSec: Int) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("FLAGS CHALLENGE", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(40.dp))
        Text("CHALLENGE WILL START IN %02d : %02d".format(remainingSec / 60, remainingSec % 60), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun IntervalScreen(nextIndex: Int, remainingSec: Int) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Next question (#${nextIndex + 1}) in $remainingSec seconds", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun QuestionScreen(q: QuestionJson?, index: Int, remainingSec: Int, onSelect: (Int) -> Unit) {
    val ctx = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Card(shape = RoundedCornerShape(8.dp)) {
                Text(text = "%02d".format(remainingSec), modifier = Modifier.padding(8.dp).width(56.dp), fontWeight = FontWeight.Bold)
            }
            Text("FLAGS CHALLENGE", style = MaterialTheme.typography.bodyMedium)
            Text("Q ${index + 1}", style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(12.dp))
        Text("Guess the Country by the Flag", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        // Flag image
        val code = q?.country_code?.lowercase(Locale.getDefault()) ?: ""
        val resId = remember(code) {
            val name = "flag_$code"
            val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
            if (id == 0) R.drawable.ic_launcher_foreground else id
        }
        Image(painter = painterResource(resId), contentDescription = null, modifier = Modifier.fillMaxWidth().height(180.dp))
        Spacer(Modifier.height(12.dp))
        q?.countries?.forEach { opt ->
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .clickable { onSelect(opt.id) }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(opt.country_name)
                }
            }
        }
    }
}

@Composable
fun RevealScreen(state: UiState.RevealAnswer, questions: List<QuestionJson>) {
    val q = questions.getOrNull(state.index)
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text("Result for Q ${state.index + 1}", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        q?.countries?.forEach { opt ->
            val isSelected = state.selectedId == opt.id
            val isCorrect = state.correctId == opt.id
            val bg = when {
                isSelected && isCorrect -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                isSelected && !isCorrect -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                isCorrect -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                else -> MaterialTheme.colorScheme.surface
            }
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(opt.country_name)
                    if (isSelected && isCorrect) Text("Correct", color = MaterialTheme.colorScheme.primary)
                    else if (isSelected && !isCorrect) Text("Wrong", color = MaterialTheme.colorScheme.error)
                    else if (isCorrect) Text("Correct", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun GameOverScreen(score: Int, total: Int, onRestart: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("GAME OVER", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        Text("SCORE : $score/$total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRestart) { Text("Restart") }
    }
}
