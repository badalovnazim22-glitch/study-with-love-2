package com.studywithlove.app.v2.presentation.quiz

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Surface
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import kotlinx.coroutines.delay
import kotlin.random.Random

import com.studywithlove.app.v2.presentation.dashboard.StudyDashboardViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

private enum class QuizSubject { MATH, ENGLISH }
private enum class QuizDifficulty { EASY, MEDIUM, HARD }

private data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int
)

private fun questionsFor(subject: QuizSubject, difficulty: QuizDifficulty): List<QuizQuestion> =
    when (subject) {
        QuizSubject.MATH -> when (difficulty) {
            QuizDifficulty.EASY -> listOf(
                QuizQuestion("7 + 5 = ?", listOf("10", "12", "13", "14"), 1),
                QuizQuestion("9 × 3 = ?", listOf("18", "21", "27", "36"), 2),
                QuizQuestion("20 − 8 = ?", listOf("10", "11", "12", "14"), 2),
                QuizQuestion("36 ÷ 6 = ?", listOf("5", "6", "7", "8"), 1),
                QuizQuestion("14 + 19 = ?", listOf("31", "32", "33", "34"), 2),
                QuizQuestion("8 × 7 = ?", listOf("54", "56", "58", "64"), 1),
                QuizQuestion("50 − 17 = ?", listOf("31", "32", "33", "34"), 2),
                QuizQuestion("81 ÷ 9 = ?", listOf("7", "8", "9", "10"), 2)
            )
            QuizDifficulty.MEDIUM -> listOf(
                QuizQuestion("12 × 8 = ?", listOf("86", "92", "96", "108"), 2),
                QuizQuestion("144 ÷ 12 = ?", listOf("10", "11", "12", "14"), 2),
                QuizQuestion("15² = ?", listOf("125", "200", "225", "250"), 2),
                QuizQuestion("3/4 от 40 = ?", listOf("20", "25", "30", "35"), 2),
                QuizQuestion("18 × 14 = ?", listOf("242", "252", "262", "272"), 1),
                QuizQuestion("√625 = ?", listOf("15", "20", "25", "30"), 2),
                QuizQuestion("2/5 от 150 = ?", listOf("50", "55", "60", "65"), 2),
                QuizQuestion("96 ÷ 8 + 7 = ?", listOf("17", "18", "19", "20"), 2)
            )
            QuizDifficulty.HARD -> listOf(
                QuizQuestion("Реши: 3x + 7 = 22", listOf("3", "4", "5", "6"), 2),
                QuizQuestion("√196 = ?", listOf("12", "13", "14", "16"), 2),
                QuizQuestion("2⁵ × 2² = ?", listOf("64", "96", "128", "256"), 2),
                QuizQuestion("Если x² = 81 и x > 0, то x = ?", listOf("7", "8", "9", "10"), 2),
                QuizQuestion("Реши: 5x − 9 = 26", listOf("5", "6", "7", "8"), 2),
                QuizQuestion("Упрости: (2³)²", listOf("16", "32", "64", "128"), 2),
                QuizQuestion("Корни уравнения x² − 5x + 6 = 0", listOf("1 и 6", "2 и 3", "−2 и −3", "0 и 5"), 1),
                QuizQuestion("15% от 240 = ?", listOf("24", "30", "36", "42"), 2)
            )
        }
        QuizSubject.ENGLISH -> when (difficulty) {
            QuizDifficulty.EASY -> listOf(
                QuizQuestion("Choose the correct translation: «яблоко»", listOf("Apple", "Orange", "Bread", "Water"), 0),
                QuizQuestion("I ___ a student.", listOf("am", "is", "are", "be"), 0),
                QuizQuestion("Plural of «book»", listOf("bookes", "books", "bookies", "book"), 1),
                QuizQuestion("Opposite of «big»", listOf("long", "small", "tall", "wide"), 1),
                QuizQuestion("Choose the translation: «учиться»", listOf("Study", "Sleep", "Travel", "Cook"), 0),
                QuizQuestion("She ___ my sister.", listOf("am", "is", "are", "be"), 1),
                QuizQuestion("Plural of «child»", listOf("childs", "childes", "children", "childrens"), 2),
                QuizQuestion("Opposite of «early»", listOf("late", "soon", "fast", "quick"), 0),
                QuizQuestion("«Окно» по-английски", listOf("Door", "Window", "Floor", "Wall"), 1),
                QuizQuestion("«Дружелюбный» по-английски", listOf("Friendly", "Angry", "Lazy", "Shy"), 0),
                QuizQuestion("Opposite of «clean»", listOf("Neat", "Dirty", "Fresh", "Bright"), 1),
                QuizQuestion("«Путешествие» по-английски", listOf("Journey", "Lesson", "Weather", "Answer"), 0),
                QuizQuestion("Choose the correct form: They ___ football.", listOf("plays", "playing", "play", "is play"), 2),
                QuizQuestion("«Завтрак» по-английски", listOf("Dinner", "Lunch", "Breakfast", "Supper"), 2),
                QuizQuestion("Opposite of «expensive»", listOf("Cheap", "Rich", "Useful", "Large"), 0),
                QuizQuestion("«Всегда» по-английски", listOf("Never", "Sometimes", "Always", "Rarely"), 2),
                QuizQuestion("Choose the correct word: I ___ coffee every morning.", listOf("drink", "drinks", "drinking", "drank"), 0),
                QuizQuestion("«Погода» по-английски", listOf("Season", "Weather", "Nature", "Climate"), 1),
                QuizQuestion("Opposite of «noisy»", listOf("Loud", "Quiet", "Busy", "Crowded"), 1)
            )
            QuizDifficulty.MEDIUM -> listOf(
                QuizQuestion("She ___ to school every day.", listOf("go", "goes", "going", "gone"), 1),
                QuizQuestion("Past form of «write»", listOf("writed", "written", "wrote", "writes"), 2),
                QuizQuestion("Choose the correct phrase.", listOf("There is many", "There are many", "There be many", "There am many"), 1),
                QuizQuestion("Synonym of «begin»", listOf("finish", "start", "close", "leave"), 1),
                QuizQuestion("I have lived here ___ 2020.", listOf("for", "since", "during", "from"), 1),
                QuizQuestion("If she ___ earlier, she would catch the bus.", listOf("leaves", "left", "will leave", "leave"), 1),
                QuizQuestion("Synonym of «accurate»", listOf("careless", "precise", "ordinary", "unclear"), 1),
                QuizQuestion("They ___ dinner when I arrived.", listOf("have", "had", "were having", "are having"), 2),
                QuizQuestion("Synonym of «rapid»", listOf("Swift", "Distant", "Silent", "Weak"), 0),
                QuizQuestion("Meaning of «accurate»", listOf("Precise", "Unusual", "Careless", "Doubtful"), 0),
                QuizQuestion("Choose the correct preposition: depend ___", listOf("at", "on", "in", "by"), 1),
                QuizQuestion("Past participle of «break»", listOf("Breaked", "Broke", "Broken", "Breaking"), 2),
                QuizQuestion("Synonym of «purchase»", listOf("Borrow", "Buy", "Lend", "Waste"), 1),
                QuizQuestion("Meaning of «expand»", listOf("Become larger", "Become weaker", "Disappear", "Move backward"), 0),
                QuizQuestion("Choose the correct form: I wish I ___ taller.", listOf("am", "were", "will be", "be"), 1),
                QuizQuestion("Opposite of «temporary»", listOf("Brief", "Permanent", "Recent", "Limited"), 1),
                QuizQuestion("Synonym of «assist»", listOf("Refuse", "Help", "Prevent", "Delay"), 1),
                QuizQuestion("Choose the correct phrase.", listOf("Much people", "Many people", "A people", "People is"), 1),
                QuizQuestion("Meaning of «scarce»", listOf("Rare or insufficient", "Plentiful", "Ordinary", "Accurate"), 0),
                QuizQuestion("The manager insisted ___ seeing the report.", listOf("on", "at", "for", "to"), 0)
            )
            QuizDifficulty.HARD -> listOf(
                QuizQuestion("If I ___ more time, I would travel.", listOf("have", "had", "will have", "has"), 1),
                QuizQuestion("Choose the correct form: «The report ___ yesterday.»", listOf("finished", "was finished", "is finish", "has finish"), 1),
                QuizQuestion("Synonym of «reluctant»", listOf("eager", "unwilling", "certain", "careless"), 1),
                QuizQuestion("Neither of the answers ___ correct.", listOf("are", "were", "is", "be"), 2),
                QuizQuestion("Hardly ___ the station when the train arrived.", listOf("I reached", "had I reached", "I had reach", "did I reached"), 1),
                QuizQuestion("The proposal, ___ carefully, was approved.", listOf("review", "reviewing", "having reviewed", "having been reviewed"), 3),
                QuizQuestion("Were he ___ the truth, he would understand.", listOf("know", "to know", "knew", "known"), 1),
                QuizQuestion("Choose the closest meaning of «meticulous».", listOf("careful", "impatient", "uncertain", "generous"), 0),
                QuizQuestion("Meaning of «pragmatic»", listOf("Practical", "Imaginative", "Careless", "Uncertain"), 0),
                QuizQuestion("Synonym of «alleviate»", listOf("Worsen", "Relieve", "Complicate", "Ignore"), 1),
                QuizQuestion("Meaning of «ubiquitous»", listOf("Found everywhere", "Very expensive", "Short-lived", "Hard to understand"), 0),
                QuizQuestion("Synonym of «discrepancy»", listOf("Agreement", "Difference", "Prediction", "Permission"), 1),
                QuizQuestion("Meaning of «eloquent»", listOf("Fluent and persuasive", "Quiet and shy", "Rough and careless", "Brief and unclear"), 0),
                QuizQuestion("Synonym of «mitigate»", listOf("Intensify", "Lessen", "Measure", "Reject"), 1),
                QuizQuestion("Meaning of «plausible»", listOf("Seemingly reasonable", "Clearly impossible", "Completely unrelated", "Highly unusual"), 0),
                QuizQuestion("Synonym of «obsolete»", listOf("Outdated", "Innovative", "Essential", "Frequent"), 0),
                QuizQuestion("Meaning of «scrupulous»", listOf("Careful and principled", "Impatient and loud", "Uncertain and vague", "Casual and careless"), 0),
                QuizQuestion("Synonym of «exacerbate»", listOf("Worsen", "Resolve", "Explain", "Prevent"), 0),
                QuizQuestion("Meaning of «concise»", listOf("Brief but clear", "Long and detailed", "Unclear and vague", "Formal and complex"), 0),
                QuizQuestion("Synonym of «vindicate»", listOf("Clear from blame", "Accuse publicly", "Delay a decision", "Hide evidence"), 0)
            )
        }
    }

@Composable
fun QuizScreen() {
    var subjectName by rememberSaveable { mutableStateOf(QuizSubject.MATH.name) }
    var difficultyName by rememberSaveable { mutableStateOf(QuizDifficulty.EASY.name) }
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var selectedAnswer by rememberSaveable { mutableIntStateOf(-1) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var shuffleSeed by rememberSaveable { mutableIntStateOf(0) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(60) }
    var quizStarted by rememberSaveable { mutableStateOf(false) }
    var timedMode by rememberSaveable { mutableStateOf(true) }
    var correctStreak by rememberSaveable { mutableIntStateOf(0) }

    val dashboardViewModel: StudyDashboardViewModel = viewModel()
    val subject = QuizSubject.valueOf(subjectName)
    val difficulty = QuizDifficulty.valueOf(difficultyName)
    val questions = remember(subject, difficulty, shuffleSeed) {
        questionsFor(subject, difficulty).shuffled(Random(shuffleSeed))
            .take(if (subject == QuizSubject.ENGLISH) 10 else 8).map { item ->
            val shuffledOptions = item.options.shuffled(Random(shuffleSeed + item.prompt.hashCode()))
            item.copy(options = shuffledOptions, answerIndex = shuffledOptions.indexOf(item.options[item.answerIndex]))
        }
    }
    val bestScoreFlow = remember(dashboardViewModel, subject, difficulty) {
        dashboardViewModel.bestScore(subject.name, difficulty.name)
    }
    val bestScore by bestScoreFlow.collectAsState(initial = 0)

    // Build aggregate record flows once per screen instance instead of recreating them on
    // every recomposition caused by the countdown and answer selection.
    val mathRecordFlow = remember(dashboardViewModel) {
        kotlinx.coroutines.flow.combine(
            listOf("EASY", "MEDIUM", "HARD").map { dashboardViewModel.bestScore("MATH", it) }
        ) { values -> values.maxOrNull() ?: 0 }
    }
    val englishRecordFlow = remember(dashboardViewModel) {
        kotlinx.coroutines.flow.combine(
            listOf("EASY", "MEDIUM", "HARD").map { dashboardViewModel.bestScore("ENGLISH", it) }
        ) { values -> values.maxOrNull() ?: 0 }
    }
    val mathRecord by mathRecordFlow.collectAsState(initial = 0)
    val englishRecord by englishRecordFlow.collectAsState(initial = 0)

    LaunchedEffect(finished, remainingSeconds, timedMode, quizStarted) {
        if (quizStarted && timedMode && !finished && remainingSeconds > 0) {
            delay(1_000)
            remainingSeconds -= 1
        } else if (quizStarted && timedMode && !finished && remainingSeconds == 0) {
            finished = true
        }
    }
    LaunchedEffect(finished, score, subject, difficulty) {
        if (finished) dashboardViewModel.saveBestScore(subject.name, difficulty.name, score)
    }
    val question = questions[questionIndex]

    fun restart() {
        questionIndex = 0
        score = 0
        selectedAnswer = -1
        correctStreak = 0
        finished = false
        remainingSeconds = 60
        shuffleSeed += 1
    }

    if (!quizStarted) {
        QuizLandingScreen(
            mathRecord = mathRecord,
            englishRecord = englishRecord,
            onChooseSubject = { chosen ->
                subjectName = chosen.name
                quizStarted = true
                restart()
            }
        )
    } else Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedButton(onClick = { quizStarted = false }, modifier = Modifier.fillMaxWidth()) { Text("← К предметам") }
        Text(
            "ПРОВЕРЬ СЕБЯ",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (subject == QuizSubject.MATH) {
                Button(onClick = { subjectName = QuizSubject.MATH.name; restart() }, modifier = Modifier.weight(1f)) { Text("Математика") }
            } else {
                OutlinedButton(onClick = { subjectName = QuizSubject.MATH.name; restart() }, modifier = Modifier.weight(1f)) { Text("Математика") }
            }
            if (subject == QuizSubject.ENGLISH) {
                Button(onClick = { subjectName = QuizSubject.ENGLISH.name; restart() }, modifier = Modifier.weight(1f)) { Text("English") }
            } else {
                OutlinedButton(onClick = { subjectName = QuizSubject.ENGLISH.name; restart() }, modifier = Modifier.weight(1f)) { Text("English") }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (timedMode) "Режим: 60 секунд" else "Режим: без таймера", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { timedMode = !timedMode; remainingSeconds = 60 }) { Text(if (timedMode) "Без таймера" else "Включить таймер") }
        }
        Text("Сложность", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QuizDifficulty.entries.forEach { level ->
                val label = when (level) {
                    QuizDifficulty.EASY -> "Легко"
                    QuizDifficulty.MEDIUM -> "Средне"
                    QuizDifficulty.HARD -> "Сложно"
                }
                if (difficulty == level) {
                    Button(onClick = { difficultyName = level.name; restart() }, modifier = Modifier.weight(1f)) { Text(label) }
                } else {
                    OutlinedButton(onClick = { difficultyName = level.name; restart() }, modifier = Modifier.weight(1f)) { Text(label) }
                }
            }
        }

        if (finished) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Викторина завершена", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Твой результат: $score из ${questions.size}", style = MaterialTheme.typography.titleLarge)
                    Text("Личный рекорд: ${maxOf(bestScore, score)} из ${questions.size}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Text(if (!timedMode) "Режим без ограничения времени" else if (remainingSeconds == 0) "Время закончилось" else "Осталось: $remainingSeconds сек.")
                    Text(
                        if (score == questions.size) "Отличный результат!"
                        else "Хорошая работа. Попробуй ещё раз и улучши результат.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { restart() }, modifier = Modifier.fillMaxWidth()) { Text("Пройти ещё раз") }
                }
            }
        } else {
            Text("Вопрос ${questionIndex + 1} из ${questions.size} · Баллы: $score", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (correctStreak >= 2) {
                Text("🔥 Серия правильных ответов: $correctStreak", color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(progress = (questionIndex + if (selectedAnswer >= 0) 1f else 0f) / questions.size.toFloat(), modifier = Modifier.fillMaxWidth())
            Text((if (timedMode) "Осталось: $remainingSeconds сек. · " else "Без таймера · ") + "Рекорд: $bestScore", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(question.prompt, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    question.options.forEachIndexed { index, option ->
                        val isCorrect = index == question.answerIndex
                        val wasSelected = selectedAnswer == index
                        val answerColor = when {
                            selectedAnswer >= 0 && isCorrect -> MaterialTheme.colorScheme.primaryContainer
                            wasSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                        }
                        val answerTextColor = when {
                            selectedAnswer >= 0 && isCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
                            wasSelected && !isCorrect -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(modifier = Modifier.fillMaxWidth().clickable(enabled = selectedAnswer == -1) {
                            selectedAnswer = index
                            if (isCorrect) {
                                score += 1
                                correctStreak += 1
                            } else {
                                correctStreak = 0
                            }
                        }, shape = RoundedCornerShape(16.dp), color = answerColor) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(when { selectedAnswer >= 0 && isCorrect -> "✓"; wasSelected && !isCorrect -> "×"; else -> "•" }, color = answerTextColor, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(12.dp))
                                Text(option, color = answerTextColor, fontWeight = if (selectedAnswer >= 0 && (isCorrect || wasSelected)) FontWeight.SemiBold else FontWeight.Normal)
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = selectedAnswer >= 0,
                        enter = fadeIn(tween(160)) + expandVertically(animationSpec = tween(180)),
                        exit = fadeOut(tween(100)) + shrinkVertically(animationSpec = tween(140))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                if (selectedAnswer == question.answerIndex) "Верно!"
                                else "Правильный ответ: ${question.options[question.answerIndex]}",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Button(
                                onClick = {
                                    if (questionIndex == questions.lastIndex) finished = true
                                    else questionIndex += 1
                                    selectedAnswer = -1
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (questionIndex == questions.lastIndex) "Результат" else "Следующий вопрос")
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun QuizLandingScreen(
    mathRecord: Int,
    englishRecord: Int,
    onChooseSubject: (QuizSubject) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ТВОЯ УЧЕБНАЯ ИГРА", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("Учись играя ✨", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("Выбирай предмет и открывай новые знания",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("📚", style = MaterialTheme.typography.displayMedium)
        }
        Text("ВЫБЕРИ ПРЕДМЕТ", color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SubjectChoiceCard(
                emoji = "🧮",
                title = "Математика",
                subtitle = "Примеры и уровни",
                modifier = Modifier.weight(1f),
                onClick = { onChooseSubject(QuizSubject.MATH) }
            )
            SubjectChoiceCard(
                emoji = "🇬🇧",
                title = "Английский",
                subtitle = "Слова и перевод",
                modifier = Modifier.weight(1f),
                onClick = { onChooseSubject(QuizSubject.ENGLISH) }
            )
        }
        Text("ТВОИ РЕЗУЛЬТАТЫ", color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🏆", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Математика  ·  $mathRecord очков",
                        color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    Text("Английский  ·  $englishRecord очков",
                        color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SubjectChoiceCard(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(170.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
