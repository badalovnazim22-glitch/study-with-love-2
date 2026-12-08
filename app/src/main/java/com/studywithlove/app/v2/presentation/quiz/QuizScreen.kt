package com.studywithlove.app.v2.presentation.quiz

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Surface
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.math.ceil
import java.time.LocalDate

import com.studywithlove.app.v2.data.database.QuizHistoryEntity
import com.studywithlove.app.v2.data.database.QuizMistakeEntity
import org.json.JSONArray
import com.studywithlove.app.v2.presentation.dashboard.StudyDashboardViewModel
import com.studywithlove.app.v2.presentation.navigation.LocalBottomBarPadding
import androidx.lifecycle.viewmodel.compose.viewModel
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity

@Composable
fun QuizScreen(onResultScreenChange: (Boolean) -> Unit = {}, onModePickerScreenChange: (Boolean) -> Unit = {}, onExit: () -> Unit = {}, soundEffectsEnabled: Boolean = true) {
    var subjectName by rememberSaveable { mutableStateOf(QuizSubject.MATH.name) }
    var difficultyName by rememberSaveable { mutableStateOf(QuizDifficulty.EASY.name) }
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var correctAnswers by rememberSaveable { mutableIntStateOf(0) }
    var selectedAnswer by rememberSaveable { mutableIntStateOf(-1) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var shuffleSeed by rememberSaveable { mutableIntStateOf(0) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(60) }
    var timerDeadlineElapsedRealtime by rememberSaveable { mutableLongStateOf(0L) }
    var roundStartedAtElapsedRealtime by rememberSaveable { mutableLongStateOf(0L) }
    var quizStarted by rememberSaveable { mutableStateOf(false) }
    var subjectSelected by rememberSaveable { mutableStateOf(false) }
    var showMathModePicker by rememberSaveable { mutableStateOf(false) }
    var timedMode by rememberSaveable { mutableStateOf(true) }
    var correctStreak by rememberSaveable { mutableIntStateOf(0) }
    var bestStreak by rememberSaveable { mutableIntStateOf(0) }
    var mistakes by rememberSaveable { mutableIntStateOf(0) }
    var elapsedSeconds by rememberSaveable { mutableIntStateOf(0) }
    var roundStartedAt by rememberSaveable { mutableStateOf(0L) }
    var historySaved by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val toneGenerator = remember(context) { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }
    DisposableEffect(toneGenerator) {
        onDispose { toneGenerator.release() }
    }
    val dailyPreferences = remember(context) { context.getSharedPreferences("quiz_daily_challenge", android.content.Context.MODE_PRIVATE) }
    var dailyCompletedDay by remember { mutableLongStateOf(dailyPreferences.getLong("completed_day", -1L)) }
    val todayDay = LocalDate.now().toEpochDay()
    val dailyCompleted = dailyCompletedDay == todayDay
    var modeName by rememberSaveable { mutableStateOf(QuizMode.CLASSIC.name) }
    var reviewMode by rememberSaveable { mutableStateOf(false) }
    var reviewQuestionSnapshot by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    val mode = QuizMode.valueOf(modeName)

    BackHandler {
        when {
            quizStarted && finished -> { finished = false; onResultScreenChange(false) }
            quizStarted -> { quizStarted = false; selectedAnswer = -1; onResultScreenChange(false) }
            subjectSelected && !showMathModePicker -> showMathModePicker = true
            subjectSelected -> { subjectSelected = false; showMathModePicker = false }
            else -> onExit()
        }
    }

    val dashboardViewModel: StudyDashboardViewModel = viewModel()
    val subjectExperienceFlow = remember(dashboardViewModel, subjectName) { dashboardViewModel.quizExperience(subjectName) }
    val subjectExperience by subjectExperienceFlow.collectAsStateWithLifecycle(initialValue = 0)
    val recentQuizHistory by dashboardViewModel.recentQuizHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    val mathMistakes by dashboardViewModel.quizMistakes("MATH").collectAsStateWithLifecycle(initialValue = emptyList())
    val englishMistakes by dashboardViewModel.quizMistakes("ENGLISH").collectAsStateWithLifecycle(initialValue = emptyList())
    val subject = QuizSubject.valueOf(subjectName)
    val difficulty = QuizDifficulty.valueOf(difficultyName)
    val regularQuestions = remember(subject, difficulty, shuffleSeed, mode) {
        val sourceQuestions = if (mode == QuizMode.SPEED) {
            timedQuestionsFor(subject, difficulty)
        } else {
            questionsFor(subject, difficulty) + extraQuestionsFor(subject, difficulty)
        }
        val shuffled = sourceQuestions.shuffled(Random(shuffleSeed))
        val requestedCount = when (mode) {
            QuizMode.DAILY -> 10
            QuizMode.SPEED -> minOf(20, shuffled.size)
            QuizMode.SURVIVAL, QuizMode.MARATHON -> 20
            QuizMode.CLASSIC, QuizMode.REVIEW -> shuffled.size
        }
        val expanded = if (shuffled.isEmpty()) emptyList() else List(requestedCount) { shuffled[it % shuffled.size] }
        expanded.mapIndexed { index, item ->
            val options = item.options.shuffled(Random(shuffleSeed + item.prompt.hashCode() + index))
            item.copy(options = options, answerIndex = options.indexOf(item.options[item.answerIndex]))
        }
    }
    val questions = if (reviewMode) reviewQuestionSnapshot else regularQuestions
    val bestScoreFlow = remember(dashboardViewModel, subject, difficulty) {
        dashboardViewModel.bestScore(subject.name, difficulty.name)
    }
    val bestScore by bestScoreFlow.collectAsStateWithLifecycle(initialValue = 0)
    val mathRecordFlow = remember(dashboardViewModel) {
        kotlinx.coroutines.flow.combine(listOf("EASY", "MEDIUM", "HARD").map {
            dashboardViewModel.bestScore("MATH", it)
        }) { values -> values.maxOrNull() ?: 0 }
    }
    val englishRecordFlow = remember(dashboardViewModel) {
        kotlinx.coroutines.flow.combine(listOf("EASY", "MEDIUM", "HARD").map {
            dashboardViewModel.bestScore("ENGLISH", it)
        }) { values -> values.maxOrNull() ?: 0 }
    }
    val mathRecord by mathRecordFlow.collectAsStateWithLifecycle(initialValue = 0)
    val englishRecord by englishRecordFlow.collectAsStateWithLifecycle(initialValue = 0)

    LaunchedEffect(finished) { onResultScreenChange(finished) }
    // Keep bottom navigation visible on the mode-selection screen and hide it
    // after a mode is chosen, throughout difficulty selection and gameplay.
    LaunchedEffect(subjectSelected, showMathModePicker, quizStarted, reviewMode) {
        // Repeat-errors is a focused full-screen flow: keep the global bottom bar hidden.
        onModePickerScreenChange((subjectSelected && !showMathModePicker) || (quizStarted && reviewMode))
    }

    // Only Speed uses a countdown; other modes rely on their own completion rules.
    val activeTimerLimitSeconds = 60
    val answeredQuestions = if (mode == QuizMode.SPEED) {
        correctAnswers + mistakes
    } else {
        (correctAnswers + mistakes).coerceAtMost(questions.size)
    }

    LaunchedEffect(quizStarted, finished, mode, timerDeadlineElapsedRealtime) {
        if (quizStarted && !finished && mode == QuizMode.SPEED && timerDeadlineElapsedRealtime > 0L) {
            while (quizStarted && !finished) {
                val now = android.os.SystemClock.elapsedRealtime()
                val remainingMillis = timerDeadlineElapsedRealtime - now
                remainingSeconds = ceil(remainingMillis.coerceAtLeast(0L) / 1_000.0).toInt()
                elapsedSeconds = ((now - roundStartedAtElapsedRealtime).coerceAtLeast(0L) / 1_000L).toInt()
                if (remainingMillis <= 0L) {
                    remainingSeconds = 0
                    finished = true
                    break
                }
                delay(100L)
            }
        }
    }
    LaunchedEffect(selectedAnswer, questionIndex, finished) {
        if (quizStarted && !finished && selectedAnswer >= 0) {
            delay(650)
            if (mode == QuizMode.SURVIVAL && mistakes >= 3) {
                finished = true
            } else if (questionIndex == questions.lastIndex && mode == QuizMode.SPEED) {
                shuffleSeed += 1
                questionIndex = 0
                selectedAnswer = -1
            } else if (questionIndex == questions.lastIndex) {
                finished = true
            } else {
                questionIndex += 1
                selectedAnswer = -1
                
            }
        }
    }
    LaunchedEffect(finished, score, subject, difficulty, answeredQuestions, mode) {
        if (finished) {
            if (mode == QuizMode.DAILY && answeredQuestions >= 10) {
                dailyPreferences.edit().putLong("completed_day", todayDay).apply()
                dailyCompletedDay = todayDay
            }
            if (!reviewMode) dashboardViewModel.saveBestScore(subject.name, difficulty.name, score)
            if (!historySaved) {
                historySaved = true
                val duration = if (timedMode) elapsedSeconds else ((System.currentTimeMillis() - roundStartedAt) / 1000L).toInt().coerceAtLeast(0)
                dashboardViewModel.saveQuizHistory(QuizHistoryEntity(subject = subject.name, mode = mode.name, difficulty = difficulty.name, score = score, totalQuestions = answeredQuestions, correctAnswers = correctAnswers, wrongAnswers = mistakes, accuracy = if (answeredQuestions == 0) 0 else correctAnswers * 100 / answeredQuestions, elapsedSeconds = duration, completedAtEpochMillis = System.currentTimeMillis()))
                dashboardViewModel.addQuizExperience(subject.name, score)
            }
        }
    }

    fun restart() {
        questionIndex = 0
        score = 0
        correctAnswers = 0
        selectedAnswer = -1
        correctStreak = 0
        bestStreak = 0
        mistakes = 0
        elapsedSeconds = 0
        historySaved = false
        roundStartedAt = System.currentTimeMillis()
        finished = false
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        roundStartedAtElapsedRealtime = nowElapsed
        timerDeadlineElapsedRealtime = if (mode == QuizMode.SPEED) nowElapsed + 60_000L else 0L
        remainingSeconds = 60
        if (mode == QuizMode.DAILY) shuffleSeed = LocalDate.now().toEpochDay().toInt()
        else shuffleSeed += 1
    }

    val startMistakeReview: (QuizSubject) -> Unit = { selectedSubject ->
        val now = System.currentTimeMillis()
        val saved = (if (selectedSubject == QuizSubject.MATH) mathMistakes else englishMistakes)
            .filter { !it.isResolved && it.nextReviewAtEpochMillis <= now }
        reviewQuestionSnapshot = saved.map { item ->
            val options = runCatching {
                val json = JSONArray(item.optionsJson)
                List(json.length()) { index -> json.getString(index) }
            }.getOrDefault(listOf(item.correctAnswer, item.chosenAnswer, "—", "—"))
            QuizQuestion(
                prompt = item.prompt,
                options = options,
                answerIndex = options.indexOf(item.correctAnswer).coerceAtLeast(0),
                difficulty = runCatching { QuizDifficulty.valueOf(item.difficulty) }.getOrDefault(QuizDifficulty.EASY),
                mistakeId = item.id
            )
        }.shuffled(Random(System.currentTimeMillis()))
        if (reviewQuestionSnapshot.isNotEmpty()) {
            subjectName = selectedSubject.name
            difficultyName = reviewQuestionSnapshot.first().difficulty?.name ?: QuizDifficulty.EASY.name
            reviewMode = true
            modeName = QuizMode.REVIEW.name
            timedMode = false
            quizStarted = true
            restart()
        }
    }

    if (!quizStarted) {
        AnimatedContent(
            targetState = when {
                !subjectSelected -> "landing"
                showMathModePicker -> "mode"
                else -> "difficulty"
            },
            transitionSpec = {
                (fadeIn(tween(260)) + slideInVertically(
                    initialOffsetY = { it / 12 },
                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                )) togetherWith (fadeOut(tween(180)) + slideOutVertically(
                    targetOffsetY = { -it / 16 },
                    animationSpec = tween(180)
                ))
            },
            label = "quiz-selection-navigation"
        ) { screen ->
            when (screen) {
                "landing" -> QuizLandingScreen(
                    mathRecord = mathRecord,
                    englishRecord = englishRecord,
                    recentHistory = recentQuizHistory,
                    onBack = onExit,
                    onChooseSubject = {
                        subjectName = it.name
                        subjectSelected = true
                        showMathModePicker = true
                        reviewMode = false
                        modeName = QuizMode.CLASSIC.name
                    }
                )
                "mode" -> QuizModeSelectionScreen(
                    onBack = { subjectSelected = false; showMathModePicker = false },
                    subjectExperience = subjectExperience,
                    subjectRecord = if (subject == QuizSubject.MATH) mathRecord else englishRecord,
                    dailyCompleted = dailyCompleted,
                    mistakeCount = (if (subject == QuizSubject.MATH) mathMistakes else englishMistakes).count { !it.isResolved && it.nextReviewAtEpochMillis <= System.currentTimeMillis() },
                    onRepeatMistakes = { startMistakeReview(subject) },
                    onChooseMode = {
                        if (it != QuizMode.DAILY || !dailyCompleted) {
                            modeName = it.name
                            timedMode = it == QuizMode.SPEED
                            showMathModePicker = false
                        }
                    }
                )
                else -> QuizSetupScreen(
                    selectedMode = mode,
                    onBack = { showMathModePicker = true },
                    onChooseDifficulty = {
                        difficultyName = it.name
                        quizStarted = true
                        restart()
                    }
                )
            }
        }
    } else if (finished) {
        QuizResultScreen(
            mode = mode,
            correctAnswers = correctAnswers,
            totalQuestions = answeredQuestions,
            score = score,
            bestScore = bestScore,
            bestStreak = bestStreak,
            mistakes = mistakes,
            elapsedSeconds = elapsedSeconds,
            totalExperience = subjectExperience,
            onReplay = {
                if (reviewMode) {
                    val saved = (if (subject == QuizSubject.MATH) mathMistakes else englishMistakes)
                        .filter { !it.isResolved && it.nextReviewAtEpochMillis <= System.currentTimeMillis() }
                    if (saved.isEmpty()) {
                        quizStarted = false
                        finished = false
                        reviewMode = false
                        modeName = QuizMode.CLASSIC.name
                        onResultScreenChange(false)
                    } else {
                        reviewQuestionSnapshot = saved.map { item ->
                            val options = runCatching {
                                val json = JSONArray(item.optionsJson)
                                List(json.length()) { index -> json.getString(index) }
                            }.getOrDefault(listOf(item.correctAnswer, item.chosenAnswer, "—", "—"))
                            QuizQuestion(item.prompt, options, options.indexOf(item.correctAnswer).coerceAtLeast(0),
                                runCatching { QuizDifficulty.valueOf(item.difficulty) }.getOrDefault(QuizDifficulty.EASY), item.id)
                        }
                        restart()
                    }
                } else {
                    restart()
                }
            },
            onBack = {
                quizStarted = false
                finished = false
                reviewMode = false
                modeName = QuizMode.CLASSIC.name
                onResultScreenChange(false)
            }
        )
    } else {
        val question = questions[questionIndex]
        val progress = if (mode == QuizMode.SPEED) {
            ((activeTimerLimitSeconds - remainingSeconds).toFloat() / activeTimerLimitSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
        } else (answeredQuestions.toFloat() / questions.size.coerceAtLeast(1)).coerceIn(0f, 1f)
        val timerFraction = (remainingSeconds / activeTimerLimitSeconds.toFloat()).coerceIn(0f, 1f)
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), MaterialTheme.colorScheme.background)))
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = LocalBottomBarPadding.current + 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Top)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(onClick = {
                    quizStarted = false
                    selectedAnswer = -1
                    onResultScreenChange(false)
                }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(11.dp))
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(if (reviewMode) "ПОВТОР ОШИБОК" else mode.title.uppercase(), color = quizModeAccent(mode), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("Раунд · " + (answeredQuestions + 1), color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            if (finished) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("✨", fontSize = 34.sp)
                        Text("Викторина завершена", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text("$correctAnswers из $answeredQuestions", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Личный рекорд: " + maxOf(bestScore, score) + " очков", color = MaterialTheme.colorScheme.onSurface)
                        Text(if (answeredQuestions > 0 && mistakes == 0) "Прекрасно! Все ответы правильные." else "Хорошая работа. Попробуй улучшить результат.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { restart() }, modifier = Modifier.fillMaxWidth()) { Text("Повторить викторину") }
                    }
                }
            } else {
                if (correctStreak >= 2) {
                    val streakProgress = (correctStreak % 5) / 5f
                    val nextMilestone = ((correctStreak / 5) + 1) * 5
                    val flameScale by animateFloatAsState(targetValue = if (correctStreak % 5 == 0) 1.18f else 1f,
                        animationSpec = tween(260, easing = FastOutSlowInEasing), label = "streak-flame-scale")
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB45F).copy(alpha = 0.48f))) {
                        Row(modifier = Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF513323), Color(0xFF33263A))))
                            .padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                            Text("🔥", modifier = Modifier.scale(flameScale), fontSize = 25.sp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("$correctStreak подряд", color = Color(0xFFFFD49A), fontWeight = FontWeight.ExtraBold)
                                    Spacer(Modifier.weight(1f))
                                    Text("цель $nextMilestone", color = Color(0xFFD8BCA8), style = MaterialTheme.typography.labelSmall)
                                }
                                LinearProgressIndicator(progress = streakProgress, modifier = Modifier.fillMaxWidth().height(5.dp),
                                    color = Color(0xFFFFB45F), trackColor = Color.White.copy(alpha = 0.13f))
                            }
                        }
                    }
                }
                Surface(modifier = Modifier.fillMaxWidth().animateContentSize(), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(1.dp, quizModeAccent(mode).copy(alpha = 0.42f))) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ВОПРОС ${answeredQuestions + 1} · ${questions.size}", modifier = Modifier.weight(1f), color = quizModeAccent(mode), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("🔥 $correctStreak", color = Color(0xFFFFC77D), fontWeight = FontWeight.Bold)
                        }
                        Text(question.prompt, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ТВОИ ОЧКИ", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("$score XP", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                        }
                    }
                }
            }
            if (mode == QuizMode.SPEED) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))) {
                    Column(Modifier.padding(horizontal = 15.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("◷", color = quizModeAccent(mode), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("  ВРЕМЯ РАУНДА", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("$remainingSeconds сек.", color = if (remainingSeconds <= 10) Color(0xFFFF7888) else Color.White,
                                fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                        LinearProgressIndicator(progress = timerFraction, modifier = Modifier.fillMaxWidth().height(5.dp),
                            color = if (remainingSeconds <= 10) Color(0xFFFF6878) else quizModeAccent(mode),
                            trackColor = Color.White.copy(alpha = 0.10f))
                    }
                }
            }

                question.options.forEachIndexed { index, option ->
                    val isCorrect = index == question.answerIndex
                    val wasSelected = selectedAnswer == index
                    val answered = selectedAnswer >= 0
                    val accentColor = quizModeAccent(mode)
                    val answerColor = when {
                        answered && isCorrect -> accentColor.copy(alpha = 0.34f)
                        wasSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                        answered -> Color(0xFF242437).copy(alpha = 0.72f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val borderColor = when {
                        answered && isCorrect -> accentColor
                        wasSelected && !isCorrect -> Color(0xFFFF778A)
                        else -> Color.White.copy(alpha = 0.10f)
                    }
                    val answerInteraction = remember(index, questionIndex) { MutableInteractionSource() }
                    val answerPressed by answerInteraction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (answerPressed) 0.975f else if (wasSelected) 1.01f else 1f,
                        animationSpec = tween(150, easing = FastOutSlowInEasing),
                        label = "answer-scale-$index"
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp).scale(scale).clickable(
                            enabled = !answered,
                            interactionSource = answerInteraction,
                            indication = null
                        ) {
                            selectedAnswer = index
                            if (soundEffectsEnabled) {
                                toneGenerator.startTone(
                                    if (isCorrect) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK,
                                    135
                                )
                            }
                            val activeDifficulty = question.difficulty ?: difficulty
                            if (isCorrect) {
                                score += when (activeDifficulty) { QuizDifficulty.EASY -> 5; QuizDifficulty.MEDIUM -> 10; QuizDifficulty.HARD -> 20 }
                                correctAnswers += 1
                                correctStreak += 1
                                bestStreak = maxOf(bestStreak, correctStreak)
                                if (reviewMode && question.mistakeId != null) dashboardViewModel.recordCorrectMistakeReview(question.mistakeId)
                            } else {
                                correctStreak = 0
                                mistakes += 1
                                dashboardViewModel.saveQuizMistake(QuizMistakeEntity(subject = subject.name, difficulty = activeDifficulty.name, prompt = question.prompt, optionsJson = JSONArray(question.options).toString(), correctAnswer = question.options[question.answerIndex], chosenAnswer = question.options[index], lastWrongAtEpochMillis = System.currentTimeMillis()))
                            }
                        },
                        shape = RoundedCornerShape(17.dp),
                        color = answerColor,
                        border = androidx.compose.foundation.BorderStroke(if (answered && isCorrect) 2.dp else 1.dp, borderColor),
                        shadowElevation = if (!answered) 4.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                option,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp,
                                fontWeight = if (answered && isCorrect || wasSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                when {
                                    answered && isCorrect -> "✓"
                                    wasSelected && !isCorrect -> "×"
                                    else -> "›"
                                },
                                color = if (answered && isCorrect) accentColor else Color.White.copy(alpha = 0.52f),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = selectedAnswer >= 0, enter = fadeIn(tween(180)) + expandVertically(animationSpec = tween(220)), exit = fadeOut(tween(120)) + shrinkVertically(animationSpec = tween(160))) {
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = if (selectedAnswer == question.answerIndex) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer, border = androidx.compose.foundation.BorderStroke(1.dp, if (selectedAnswer == question.answerIndex) Color(0xFF5CE0B4) else Color(0xFFFF778A))) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(if (selectedAnswer == question.answerIndex) "✓  Отлично! Верный ответ." else "Правильный ответ: " + question.options[question.answerIndex], color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                if (selectedAnswer != question.answerIndex) {
                                    Text("ПОЧЕМУ ЭТО ПРАВИЛЬНО", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(questionExplanation(subject, question.prompt, question.options[question.answerIndex]), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        Text("Следующий вопрос появится автоматически", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }


@Composable
private fun QuizResultScreen(
    mode: QuizMode,
    correctAnswers: Int,
    totalQuestions: Int,
    score: Int,
    bestScore: Int,
    bestStreak: Int,
    mistakes: Int,
    elapsedSeconds: Int,
    totalExperience: Int,
    onReplay: () -> Unit,
    onBack: () -> Unit
) {
    val background = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val accuracy = (correctAnswers * 100) / totalQuestions.coerceAtLeast(1)
    val levelProgress = ((totalExperience + score) % 250) / 250f
    val achievement = when {
        totalQuestions > 0 && correctAnswers == totalQuestions -> "Достижение: Без ошибок"
        bestStreak >= 10 -> "Достижение: Огненная серия"
        totalQuestions > 0 && elapsedSeconds in 1..60 && correctAnswers >= totalQuestions / 2 -> "Достижение: Молниеносный"
        accuracy >= 80 -> "Достижение: Знаток"
        else -> "Продолжай тренироваться — впереди новые достижения"
    }
    val title = when (mode) {
        QuizMode.DAILY -> "Ежедневный вызов завершён!"
        QuizMode.SPEED -> "Раунд на скорость завершён!"
        QuizMode.SURVIVAL -> "Испытание на выживание завершено!"
        QuizMode.MARATHON -> "Марафон завершён!"
        QuizMode.CLASSIC -> "Классический раунд завершён!"
        QuizMode.REVIEW -> "Повтор ошибок завершён!"
    }
    val description = when (mode) {
        QuizMode.DAILY -> "Дневная цель: 10 вопросов"
        QuizMode.SPEED -> "Цель: набрать максимум очков за 60 секунд"
        QuizMode.SURVIVAL -> "Испытание заканчивается после трёх ошибок"
        QuizMode.MARATHON -> ""
        QuizMode.CLASSIC -> "Свободная тренировка"
        QuizMode.REVIEW -> "Работа над сохранёнными ошибками"
    }
    val progressDescription = when (mode) {
        QuizMode.DAILY -> "Прогресс дня: ${totalQuestions.coerceAtMost(10)} / 10 вопросов"
        QuizMode.SPEED -> "Отвечено за 60 секунд: $totalQuestions вопросов"
        QuizMode.SURVIVAL -> "Пройдено вопросов: $totalQuestions · Ошибки: ${mistakes.coerceAtMost(3)} / 3"
        QuizMode.MARATHON -> ""
        QuizMode.CLASSIC -> "Пройдено вопросов: $totalQuestions"
        QuizMode.REVIEW -> "Разобрано ошибок: $totalQuestions"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = LocalBottomBarPadding.current + 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            if (mode == QuizMode.MARATHON) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🏆", fontSize = 30.sp)
                    Spacer(Modifier.width(9.dp))
                    Text(title, color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
            } else {
                Text("🏆", fontSize = 58.sp)
                Text(title, color = Color(0xFFF5F3FA),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cardColor,
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("$correctAnswers из $totalQuestions", color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
                    Text("правильных ответов", color = secondary, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (mode != QuizMode.MARATHON) {
                Text(description, color = secondary, style = MaterialTheme.typography.bodyMedium)
                Text(progressDescription, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ResultStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Точность",
                    value = "$accuracy%",
                    cardColor = cardColor,
                    borderColor = cardBorder
                )
                ResultStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Ошибки",
                    value = mistakes.toString(),
                    cardColor = cardColor,
                    borderColor = cardBorder
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ResultStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Лучшая серия",
                    value = "🔥 $bestStreak",
                    cardColor = cardColor,
                    borderColor = cardBorder
                )
                ResultStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Время",
                    value = "$elapsedSeconds сек.",
                    cardColor = cardColor,
                    borderColor = cardBorder
                )
            }
            if (mode == QuizMode.MARATHON) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = cardColor,
                    border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Награды за марафон", color = secondary, style = MaterialTheme.typography.labelLarge)
                        Text("+$score XP", color = accent, style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold)
                        Text(
                            when {
                                totalQuestions > 0 && correctAnswers == totalQuestions -> "Без ошибок — отличный результат!"
                                correctAnswers * 2 >= totalQuestions -> "Хорошая работа! Каждый раунд помогает стать увереннее."
                                else -> "Каждая завершённая викторина помогает закрепить знания."
                            },
                            color = Color(0xFFE5E1EF), style = MaterialTheme.typography.bodyMedium
                        )
                        Text("Уровень ${1 + (totalExperience + score) / 250} · ${(totalExperience + score) % 250} / 250 XP",
                            color = Color(0xFFE5E1EF), style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(
                            progress = { levelProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = cardColor,
                    border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Награда", color = secondary, style = MaterialTheme.typography.labelLarge)
                        Text("+$score XP", color = accent, style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold)
                        Text("Уровень ${1 + (totalExperience + score) / 250} · ${(totalExperience + score) % 250} / 250 XP",
                            color = Color(0xFFE5E1EF), style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(
                            progress = { levelProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = accent,
                            trackColor = Color(0xFF494257)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cardColor
                ) {
                    Text(achievement,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        color = Color(0xFFE5E1EF),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium)
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cardColor,
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ЛИЧНЫЙ РЕКОРД", color = secondary,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(maxOf(bestScore, score).toString() + " очков",
                        color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                }
            }
            if (mode != QuizMode.MARATHON) {
                Text(
                    when {
                        totalQuestions > 0 && correctAnswers == totalQuestions -> "Отличный результат! Продолжай в том же духе."
                        correctAnswers * 2 >= totalQuestions -> "Хорошая работа! Каждый раунд помогает стать увереннее."
                        else -> "Не останавливайся: практика шаг за шагом приближает тебя к цели."
                    },
                    color = secondary,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Button(onClick = onReplay, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
                Text("Повторить викторину")
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("Вернуться к предметам")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ResultStatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    cardColor: Color,
    borderColor: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun QuizLandingScreen(
    mathRecord: Int,
    englishRecord: Int,
    recentHistory: List<QuizHistoryEntity>,
    onBack: () -> Unit,
    onChooseSubject: (QuizSubject) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Let the page draw beneath the floating navigation, like the Exam tab.
            // The trailing spacer keeps the final card fully reachable by scrolling.
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp)
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("Викторина", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        }
        Card(
            modifier = Modifier.fillMaxWidth().height(154.dp),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Box(Modifier.fillMaxSize()) {
                Text(
                    "🏆",
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).alpha(0.13f),
                    fontSize = 92.sp
                )
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp).padding(end = 38.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ТВОЙ УЧЕБНЫЙ ВЫЗОВ",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("Проверь свои знания",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("Выбирай предмет, проходи уровни и улучшай личный рекорд",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        Text("Выбери предмет", style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
        SubjectChoiceCard("🧮", "Математика", "Примеры и логика", mathRecord,
            Modifier.fillMaxWidth()) { onChooseSubject(QuizSubject.MATH) }
        SubjectChoiceCard("🇬🇧", "Английский", "Слова и грамматика", englishRecord,
            Modifier.fillMaxWidth()) { onChooseSubject(QuizSubject.ENGLISH) }

        Card(
            modifier = Modifier.fillMaxWidth().wrapContentHeight().padding(bottom = 2.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.fillMaxWidth().wrapContentHeight().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🏆", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Локальный рейтинг", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Лучшие результаты на этом устройстве",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("ТОП 5", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                val leaders = recentHistory.sortedWith(
                    compareByDescending<QuizHistoryEntity> { it.score }
                        .thenByDescending { it.accuracy }
                        .thenBy { it.elapsedSeconds }
                ).take(5)
                if (leaders.isEmpty()) {
                    Text("Заверши первую викторину — результат появится здесь.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    leaders.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${index + 1}.", modifier = Modifier.width(26.dp),
                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    (if (item.subject == "MATH") "Математика" else "Английский") +
                                        " · " + (QuizMode.values().firstOrNull { it.name == item.mode }?.title ?: "Викторина"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("${item.accuracy}% точность · ${item.correctAnswers} верных",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${item.score} XP", color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(LocalBottomBarPadding.current + 16.dp))
    }
}

@Composable
private fun QuizModeSelectionScreen(
    onBack: () -> Unit,
    subjectExperience: Int,
    subjectRecord: Int,
    dailyCompleted: Boolean,
    mistakeCount: Int,
    onRepeatMistakes: () -> Unit,
    onChooseMode: (QuizMode) -> Unit
) {
    val colors = listOf(
        listOf(Color(0xFF5478F5), Color(0xFF7895FF)),
        listOf(Color(0xFF8A61E8), Color(0xFFB18BFF)),
        listOf(Color(0xFFD86F32), Color(0xFFEF9848)),
        listOf(Color(0xFFD62839), Color(0xFFFF5964)),
        listOf(Color(0xFF285A52), Color(0xFF438879))
    )
    Column(
        modifier = Modifier.fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад",
                    tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                "Режимы игры",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF563A91))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 21.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("ЛИЧНЫЙ РЕКОРД", color = Color.White.copy(alpha = 0.84f),
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("$subjectRecord очков", color = Color.White,
                            fontSize = 35.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("🏆", fontSize = 27.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("УРОВЕНЬ ${1 + subjectExperience / 250} · $subjectExperience XP",
                        modifier = Modifier.weight(1f), color = Color.White,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text("${listOf(subjectExperience >= 250, subjectExperience >= 750, subjectRecord >= 100).count { it }} / 3",
                        color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelSmall)
                }
                Text(
                    when {
                        subjectRecord >= 500 -> "Ты уже поставил высокую планку. Новый рекорд начинается с одной попытки!"
                        subjectRecord >= 100 -> "Отличный результат! Ещё один раунд — и ты сможешь превзойти себя."
                        else -> "Каждая тренировка приближает тебя к новому рекорду. Начни и покажи свой максимум!"
                    },
                    color = Color.White.copy(alpha = 0.94f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LinearProgressIndicator(
                    progress = (subjectExperience % 250) / 250f,
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = Color(0xFFB69AFF),
                    trackColor = Color(0xFF30204F)
                )
            }
        }
        OutlinedButton(
            onClick = onRepeatMistakes,
            enabled = mistakeCount > 0,
            modifier = Modifier.fillMaxWidth().height(42.dp),
            shape = RoundedCornerShape(14.dp),
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
            )
        ) {
            Text(
                if (mistakeCount > 0) "↻  Сегодня повторить · $mistakeCount" else "Сегодня повторить · пока нет заданий",
                style = MaterialTheme.typography.labelLarge
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth()
                .weight(1f)
                .padding(top = 2.dp, bottom = LocalBottomBarPadding.current + 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(
                "БЫСТРЫЙ СТАРТ",
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuizModeCard(QuizMode.CLASSIC, 0, colors[0], Modifier.weight(1f), false, onChooseMode)
                QuizModeCard(QuizMode.DAILY, 1, colors[1], Modifier.weight(1f), false, onChooseMode, dailyCompleted)
            }
            Text(
                "ИСПЫТАНИЯ",
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                QuizModeCard(QuizMode.SPEED, 2, colors[2], Modifier.weight(1f), true, onChooseMode)
                QuizModeCard(QuizMode.SURVIVAL, 3, colors[3], Modifier.weight(1f), true, onChooseMode)
                QuizModeCard(QuizMode.MARATHON, 4, colors[4], Modifier.weight(1f), true, onChooseMode)
            }
        }
    }
}

@Composable
private fun QuizModeCard(
    option: QuizMode,
    index: Int,
    palette: List<Color>,
    modifier: Modifier,
    compact: Boolean,
    onChooseMode: (QuizMode) -> Unit,
    disabled: Boolean = false
) {
    var visible by remember(option) { mutableStateOf(false) }
    LaunchedEffect(option) {
        delay(index * 115L)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(420)) +
            scaleIn(initialScale = 0.82f, animationSpec = tween(480, easing = FastOutSlowInEasing)) +
            slideInVertically(initialOffsetY = { it / 5 }, animationSpec = tween(480))
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = if (compact) 132.dp else 140.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            shadowElevation = if (disabled) 1.dp else 7.dp,
            onClick = { if (!disabled) onChooseMode(option) }
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .background(Brush.linearGradient(if (disabled) listOf(Color(0xFF777777), Color(0xFF999999)) else palette))
            ) {
                Text(option.icon, modifier = Modifier.align(Alignment.CenterEnd)
                    .padding(end = if (compact) 5.dp else 12.dp),
                    fontSize = when (option) {
                        QuizMode.SPEED, QuizMode.SURVIVAL -> if (compact) 88.sp else 104.sp
                        QuizMode.DAILY -> if (compact) 78.sp else 96.sp
                        else -> if (compact) 76.sp else 94.sp
                    },
                    color = Color.White.copy(alpha = when (option) {
                        QuizMode.SPEED, QuizMode.SURVIVAL -> 0.34f
                        QuizMode.DAILY -> 0.27f
                        else -> 0.19f
                    }))
                Column(
                    modifier = Modifier.fillMaxSize()
                        .padding(horizontal = if (compact) 8.dp else 15.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Spacer(Modifier.size(if (compact) 44.dp else 54.dp))
                        Spacer(Modifier.weight(1f))
                        Text(
                            "0${index + 1}",
                            color = Color.White.copy(alpha = 0.42f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            option.title,
                            color = Color.White,
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                        Text(
                            option.subtitle,
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2
                        )
                    }
                    Text(
                        if (disabled) "Выполнено сегодня ✓" else "Играть →",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizSetupScreen(
    selectedMode: QuizMode,
    onBack: () -> Unit,
    onChooseDifficulty: (QuizDifficulty) -> Unit
) {
    val options = listOf(
        DifficultyOption(QuizDifficulty.EASY, "Лёгкий", "", "🌱"),
        DifficultyOption(QuizDifficulty.MEDIUM, "Средний", "", "⚡"),
        DifficultyOption(QuizDifficulty.HARD, "Продвинутый", "", "🔥")
    )
    var selectedLevel by rememberSaveable { mutableStateOf(QuizDifficulty.MEDIUM.name) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val modeAccent = quizModeAccent(selectedMode)
    val backgroundPulse = rememberInfiniteTransition(label = "difficulty-background")
    val glow by backgroundPulse.animateFloat(initialValue = 0.025f, targetValue = 0.075f,
        animationSpec = infiniteRepeatable(tween(3200), repeatMode = RepeatMode.Reverse), label = "difficulty-glow")
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.primary.copy(alpha = glow),
                MaterialTheme.colorScheme.background
            )))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("Выберите сложность", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth()
                .padding(bottom = LocalBottomBarPadding.current + 16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(12.dp))
            options.forEachIndexed { index, option ->
                val selected = selectedLevel == option.level.name
                val scale by animateFloatAsState(if (selected) 1f else 0.95f, animationSpec = tween(260, easing = FastOutSlowInEasing), label = "difficulty-scale-$index")
                Surface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = if (selected) 116.dp else 96.dp).scale(scale)
                        .clickable {
                            selectedLevel = option.level.name
                            scope.launch {
                                scrollState.animateScrollTo(with(density) { (index * 108).dp.roundToPx() })
                            }
                        },
                    shape = RoundedCornerShape(23.dp),
                    color = when {
                        selected -> difficultyAccent(option.level).copy(alpha = 0.30f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = androidx.compose.foundation.BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) difficultyAccent(option.level) else Color.White.copy(alpha = 0.10f)
                    ),
                    shadowElevation = if (selected) 9.dp else 1.dp
                ) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 19.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(option.icon, fontSize = if (selected) 31.sp else 25.sp)
                        Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(option.title, color = MaterialTheme.colorScheme.onSurface, fontSize = if (selected) 21.sp else 18.sp, fontWeight = FontWeight.Bold)
                            Text(
                                when (option.level) {
                                    QuizDifficulty.EASY -> "+5 очков за ответ"
                                    QuizDifficulty.MEDIUM -> "+10 очков за ответ"
                                    QuizDifficulty.HARD -> "+20 очков за ответ"
                                },
                                color = Color(0xFFC8C1DA),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (selected) Text("✓", color = difficultyAccent(option.level), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    }
                }
            }
            Spacer(Modifier.height(5.dp))
        }
        Text(
            when (selectedMode) {
                QuizMode.SPEED -> "Режим «Скорость»"
                QuizMode.SURVIVAL -> "Режим «Выживание»: три ошибки — конец игры"
                QuizMode.MARATHON -> "Марафон: 20 вопросов подряд"
                QuizMode.DAILY -> "Ежедневный вызов: 10 вопросов"
                else -> "Время ответа зависит от выбранной сложности"
            },
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFAAA4BE),
            style = MaterialTheme.typography.bodySmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Button(
            onClick = { onChooseDifficulty(QuizDifficulty.valueOf(selectedLevel)) },
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text("Начать игру", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SubjectChoiceCard(
    emoji: String,
    title: String,
    subtitle: String,
    record: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.heightIn(min = 116.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.primaryContainer) {
                Text(emoji, modifier = Modifier.padding(13.dp),
                    style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Рекорд", color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall)
                Text(record.toString(), color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
