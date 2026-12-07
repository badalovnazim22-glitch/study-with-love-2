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

import com.studywithlove.app.v2.data.database.QuizHistoryEntity
import com.studywithlove.app.v2.data.database.QuizMistakeEntity
import org.json.JSONArray
import com.studywithlove.app.v2.presentation.dashboard.StudyDashboardViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity

private enum class QuizSubject { MATH, ENGLISH }
private enum class QuizDifficulty { EASY, MEDIUM, HARD }
private enum class QuizMode(val title: String, val subtitle: String, val icon: String) {
    CLASSIC("Классика", "Обычный раунд", "🎯"), DAILY("Ежедневный вызов", "10 вопросов дня", "🌟"),
    SPEED("Скорость", "60 секунд на раунд", "⚡"), SURVIVAL("Выживание", "Три ошибки — конец", "❤️"),
    MARATHON("Марафон", "20 вопросов подряд", "🏁"), REVIEW("Повтор ошибок", "Работа над сложными вопросами", "↻")
}
private data class DifficultyOption(val level: QuizDifficulty, val title: String, val time: String, val icon: String)

private fun difficultyAccent(level: QuizDifficulty): Color = when (level) {
    QuizDifficulty.EASY -> Color(0xFF55C98A)
    QuizDifficulty.MEDIUM -> Color(0xFFFFC247)
    QuizDifficulty.HARD -> Color(0xFFFF5968)
}

private fun quizModeAccent(mode: QuizMode): Color = when (mode) {
    QuizMode.CLASSIC -> Color(0xFF6387FF)
    QuizMode.DAILY -> Color(0xFFAA82FF)
    QuizMode.SPEED -> Color(0xFFFF963F)
    QuizMode.SURVIVAL -> Color(0xFFFF5368)
    QuizMode.MARATHON -> Color(0xFF69C9A7)
    QuizMode.REVIEW -> Color(0xFF54C6D8)
}

private fun questionExplanation(subject: QuizSubject, prompt: String, answer: String): String {
    if (subject == QuizSubject.MATH) {
        Regex("""(-?\d+)\s*\+\s*(-?\d+)""").find(prompt)?.let {
            return "Сложи два числа: ${it.groupValues[1]} + ${it.groupValues[2]} = $answer."
        }
        Regex("""(-?\d+)\s*[−-]\s*(-?\d+)""").find(prompt)?.let {
            return "Вычти второе число из первого: ${it.groupValues[1]} − ${it.groupValues[2]} = $answer."
        }
        Regex("""(-?\d+)\s*[×x]\s*(-?\d+)""").find(prompt)?.let {
            return "Умножь ${it.groupValues[1]} на ${it.groupValues[2]} — получится $answer."
        }
        Regex("""(-?\d+)\s*[÷/]\s*(-?\d+)""").find(prompt)?.let {
            return "Раздели ${it.groupValues[1]} на ${it.groupValues[2]}: результат $answer."
        }
        Regex("""(\d+)%\s*от\s*(\d+)""").find(prompt)?.let {
            return "Чтобы найти процент, умножь ${it.groupValues[2]} на ${it.groupValues[1]} и раздели на 100. Получится $answer."
        }
        Regex("""√(\d+)""").find(prompt)?.let {
            return "Квадратный корень — число, которое при умножении само на себя даёт ${it.groupValues[1]}. Здесь это $answer."
        }
        Regex("""(\d+)²""").find(prompt)?.let {
            return "Квадрат числа — это число, умноженное само на себя: ${it.groupValues[1]} × ${it.groupValues[1]} = $answer."
        }
        Regex("""(\d+)³""").find(prompt)?.let {
            return "Куб числа — это число, умноженное само на себя три раза. Результат: $answer."
        }
        if (prompt.contains("2⁵ × 2²")) {
            return "При умножении степеней с одинаковым основанием показатели складываются: 5 + 2 = 7, поэтому 2⁷ = $answer."
        }
        if (prompt.contains("3x + 7 = 22")) {
            return "Перенеси 7 вправо: 3x = 15. Раздели обе части на 3 — x = $answer."
        }
        if (prompt.contains("5x − 9 = 26")) {
            return "Прибавь 9 к обеим частям: 5x = 35. Раздели на 5 — x = $answer."
        }
        if (prompt.contains("x² − 5x + 6")) {
            return "Разложи выражение на множители: (x − 2)(x − 3) = 0. Поэтому корни — 2 и 3."
        }
        if (prompt.contains("96 ÷ 8 + 7")) {
            return "Сначала выполни деление: 96 ÷ 8 = 12. Затем прибавь 7: получится $answer."
        }
        if (prompt.contains("2/5 от 150")) {
            return "Найди одну пятую: 150 ÷ 5 = 30. Умножь на 2 — получится $answer."
        }
        if (prompt.contains("3/4 от 40")) {
            return "Раздели 40 на 4, затем умножь на 3: 10 × 3 = $answer."
        }
        return "Проверь вычисление и порядок действий: правильный результат — $answer."
    }

    return when {
        prompt == "I ___ a student." ->
            "С местоимением I в настоящем времени используется форма глагола to be — am."
        prompt == "She ___ my sister." ->
            "С he, she и it используется форма is: She is."
        prompt == "Choose the correct form: They ___ football." ->
            "С местоимением they в Present Simple используется начальная форма глагола без окончания -s: play."
        prompt == "She ___ to school every day." ->
            "В Present Simple после she, he или it к глаголу обычно добавляется -s: go → goes."
        prompt == "Plural of «book»" ->
            "У большинства существительных для множественного числа добавляется окончание -s: book → books."
        prompt == "Plural of «child»" ->
            "Child — исключение: это неправильное множественное число, поэтому child → children."
        prompt == "Past form of «write»" ->
            "Write — неправильный глагол. Его форма Past Simple — wrote, а не writed."
        prompt == "Past participle of «break»" ->
            "У неправильного глагола break три формы: break — broke — broken. После have или be нужна третья форма."
        prompt == "I have lived here ___ 2020." ->
            "Since указывает на начальную точку периода. For используют с его продолжительностью."
        prompt.startsWith("If she ___ earlier") || prompt.startsWith("If I ___ more time") ->
            "Это Second Conditional: после if используется Past Simple, а в главной части — would + глагол."
        prompt == "Neither of the answers ___ correct." ->
            "Neither означает «ни один» и в таком предложении обычно согласуется с глаголом в единственном числе: is."
        prompt.startsWith("Hardly ___ the station") ->
            "После Hardly в начале предложения используется обратный порядок слов: вспомогательный глагол ставится перед подлежащим."
        prompt.startsWith("The proposal, ___ carefully") ->
            "Предложение одобрили после того, как его проверили. Нужна пассивная форма причастия: having been reviewed."
        prompt == "Choose the correct form: I wish I ___ taller." ->
            "После I wish для описания нереальной ситуации в настоящем часто используют were, даже с I."
        prompt == "Choose the correct phrase." && answer == "There are many" ->
            "There are используется с существительными во множественном числе. Many people — исчисляемое существительное во множественном числе."
        prompt == "Choose the correct phrase." && answer == "Many people" ->
            "People — исчисляемое существительное во множественном числе, поэтому используем many, а не much."
        prompt.contains("depend ___") ->
            "Устойчивое сочетание — depend on: этот предлог запоминается вместе с глаголом."
        prompt.contains("insisted ___ seeing") ->
            "После глагола insist используется предлог on, а после предлога — форма глагола с окончанием -ing."
        prompt.contains("Synonym of") ->
            "Синоним — слово с близким значением. Вариант «$answer» наиболее близок по смыслу к слову из вопроса."
        prompt.contains("Opposite of") ->
            "Нужно выбрать антоним — слово с противоположным значением. Здесь это «$answer»."
        prompt.startsWith("Meaning of") || prompt.startsWith("Choose the translation") ||
            prompt.startsWith("«") || prompt.startsWith("Choose the correct translation") ->
            "«$answer» — правильное значение или перевод слова в этом контексте."
        else -> "«$answer» подходит по грамматике и смыслу. Обрати внимание на это сочетание и запомни его."
    }
}

private data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val difficulty: QuizDifficulty? = null,
    val mistakeId: Long? = null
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
                QuizQuestion("81 ÷ 9 = ?", listOf("7", "8", "9", "10"), 2),
                QuizQuestion("16 + 27 = ?", listOf("41", "42", "43", "44"), 2),
                QuizQuestion("90 − 36 = ?", listOf("52", "53", "54", "55"), 2),
                QuizQuestion("6 × 8 = ?", listOf("42", "46", "48", "54"), 2),
                QuizQuestion("72 ÷ 8 = ?", listOf("7", "8", "9", "10"), 2),
                QuizQuestion("25 + 38 = ?", listOf("61", "62", "63", "64"), 2),
                QuizQuestion("100 − 47 = ?", listOf("51", "52", "53", "54"), 2),
                QuizQuestion("9 × 6 = ?", listOf("45", "48", "54", "56"), 2),
                QuizQuestion("63 ÷ 7 = ?", listOf("7", "8", "9", "10"), 2),
                QuizQuestion("18 + 24 = ?", listOf("40", "41", "42", "43"), 2),
                QuizQuestion("5 × 9 = ?", listOf("40", "45", "50", "55"), 1),
                QuizQuestion("84 ÷ 7 = ?", listOf("10", "11", "12", "13"), 2),
                QuizQuestion("70 − 28 = ?", listOf("40", "41", "42", "43"), 2)
            )
            QuizDifficulty.MEDIUM -> listOf(
                QuizQuestion("12 × 8 = ?", listOf("86", "92", "96", "108"), 2),
                QuizQuestion("144 ÷ 12 = ?", listOf("10", "11", "12", "14"), 2),
                QuizQuestion("15² = ?", listOf("125", "200", "225", "250"), 2),
                QuizQuestion("3/4 от 40 = ?", listOf("20", "25", "30", "35"), 2),
                QuizQuestion("18 × 14 = ?", listOf("242", "252", "262", "272"), 1),
                QuizQuestion("√625 = ?", listOf("15", "20", "25", "30"), 2),
                QuizQuestion("2/5 от 150 = ?", listOf("50", "55", "60", "65"), 2),
                QuizQuestion("96 ÷ 8 + 7 = ?", listOf("17", "18", "19", "20"), 2),
                QuizQuestion("24 × 6 = ?", listOf("124", "134", "144", "154"), 2),
                QuizQuestion("225 ÷ 15 = ?", listOf("12", "13", "14", "15"), 3),
                QuizQuestion("18² = ?", listOf("284", "314", "324", "344"), 2),
                QuizQuestion("5/8 от 64 = ?", listOf("32", "36", "40", "48"), 2),
                QuizQuestion("35% от 200 = ?", listOf("60", "65", "70", "75"), 2),
                QuizQuestion("Реши: 4x = 52", listOf("11", "12", "13", "14"), 2),
                QuizQuestion("√729 = ?", listOf("25", "26", "27", "28"), 2),
                QuizQuestion("17 × 12 = ?", listOf("194", "204", "214", "224"), 1),
                QuizQuestion("Упрости: 3(4 + 5)", listOf("21", "24", "27", "30"), 2),
                QuizQuestion("1,5 × 8 = ?", listOf("10", "11", "12", "13"), 2),
                QuizQuestion("Периметр квадрата со стороной 7", listOf("14", "21", "28", "49"), 2),
                QuizQuestion("2,4 + 3,75 = ?", listOf("5,15", "6,05", "6,15", "6,25"), 2)
            )
            QuizDifficulty.HARD -> listOf(
                QuizQuestion("Реши: 3x + 7 = 22", listOf("3", "4", "5", "6"), 2),
                QuizQuestion("√196 = ?", listOf("12", "13", "14", "16"), 2),
                QuizQuestion("2⁵ × 2² = ?", listOf("64", "96", "128", "256"), 2),
                QuizQuestion("Если x² = 81 и x > 0, то x = ?", listOf("7", "8", "9", "10"), 2),
                QuizQuestion("Реши: 5x − 9 = 26", listOf("5", "6", "7", "8"), 2),
                QuizQuestion("Упрости: (2³)²", listOf("16", "32", "64", "128"), 2),
                QuizQuestion("Корни уравнения x² − 5x + 6 = 0", listOf("1 и 6", "2 и 3", "−2 и −3", "0 и 5"), 1),
                QuizQuestion("15% от 240 = ?", listOf("24", "30", "36", "42"), 2),
                QuizQuestion("Реши: 7x + 4 = 39", listOf("4", "5", "6", "7"), 1),
                QuizQuestion("√441 = ?", listOf("19", "20", "21", "22"), 2),
                QuizQuestion("3⁴ ÷ 3² = ?", listOf("3", "6", "9", "27"), 2),
                QuizQuestion("Если 2x − 5 = 17, x = ?", listOf("9", "10", "11", "12"), 2),
                QuizQuestion("Разложи: x² − 9", listOf("(x − 3)(x + 3)", "(x − 9)(x + 1)", "(x − 3)²", "(x + 9)(x − 1)"), 0),
                QuizQuestion("Сумма углов треугольника", listOf("90°", "180°", "270°", "360°"), 1),
                QuizQuestion("2/3 + 1/6 = ?", listOf("1/2", "2/3", "5/6", "1"), 2),
                QuizQuestion("Если f(x) = 2x + 1, f(6) = ?", listOf("11", "12", "13", "14"), 2),
                QuizQuestion("Реши: x/4 = 7", listOf("21", "24", "28", "32"), 2),
                QuizQuestion("Площадь круга радиуса 3", listOf("3π", "6π", "9π", "12π"), 2),
                QuizQuestion("Упрости: 2(3x − 4) + x", listOf("5x − 4", "7x − 8", "6x − 8", "7x + 8"), 1),
                QuizQuestion("Дискриминант x² − 6x + 9", listOf("0", "9", "18", "36"), 0)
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
                QuizQuestion("Opposite of «noisy»", listOf("Loud", "Quiet", "Busy", "Crowded"), 1),
                QuizQuestion("«Книга» по-английски", listOf("Pen", "Book", "Paper", "Desk"), 1),
                QuizQuestion("Choose the correct word: We ___ at home.", listOf("am", "is", "are", "be"), 2),
                QuizQuestion("Opposite of «hot»", listOf("Warm", "Cold", "Dry", "Soft"), 1),
                QuizQuestion("«Семья» по-английски", listOf("Family", "Friend", "Country", "School"), 0),
                QuizQuestion("Choose the plural of «city».", listOf("citys", "cities", "cityes", "city"), 1),
                QuizQuestion("He ___ TV every evening.", listOf("watch", "watching", "watches", "watched"), 2),
                QuizQuestion("«Вчера» по-английски", listOf("Tomorrow", "Today", "Yesterday", "Tonight"), 2),
                QuizQuestion("Choose the correct article: ___ orange.", listOf("A", "An", "Thee", "No article"), 1),
                QuizQuestion("Opposite of «young»", listOf("Old", "New", "Tall", "Short"), 0),
                QuizQuestion("We ___ from Azerbaijan.", listOf("is", "am", "are", "be"), 2),
                QuizQuestion("Choose the correct pronoun: ___ are my keys.", listOf("This", "That", "These", "It"), 2),
                QuizQuestion("My brother ___ two bicycles.", listOf("have", "has", "having", "is have"), 1),
                QuizQuestion("Can you ___ the window, please?", listOf("opens", "opening", "open", "opened"), 2),
                QuizQuestion("The cat is ___ the table.", listOf("under", "between", "during", "through"), 0),
                QuizQuestion("Look! The children ___ in the garden.", listOf("play", "plays", "are playing", "played"), 2),
                QuizQuestion("This is Anna. ___ surname is Brown.", listOf("Her", "She", "Hers", "He"), 0),
                QuizQuestion("There ___ a supermarket near my house.", listOf("are", "is", "be", "am"), 1),
                QuizQuestion("Choose the correct question: You like music.", listOf("Do you like music?", "Are you like music?", "Does you like music?", "Like you music?"), 0)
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
                QuizQuestion("The instructions were so ___ that nobody made a mistake.", listOf("clear", "clearly", "clarity", "clearing"), 0),
                QuizQuestion("Choose the correct preposition: depend ___", listOf("at", "on", "in", "by"), 1),
                QuizQuestion("Past participle of «break»", listOf("Breaked", "Broke", "Broken", "Breaking"), 2),
                QuizQuestion("Synonym of «purchase»", listOf("Borrow", "Buy", "Lend", "Waste"), 1),
                QuizQuestion("Meaning of «expand»", listOf("Become larger", "Become weaker", "Disappear", "Move backward"), 0),
                QuizQuestion("Choose the correct form: I wish I ___ taller.", listOf("am", "were", "will be", "be"), 1),
                QuizQuestion("Opposite of «temporary»", listOf("Brief", "Permanent", "Recent", "Limited"), 1),
                QuizQuestion("Synonym of «assist»", listOf("Refuse", "Help", "Prevent", "Delay"), 1),
                QuizQuestion("Choose the correct phrase.", listOf("Much people", "Many people", "A people", "People is"), 1),
                QuizQuestion("Meaning of «scarce»", listOf("Rare or insufficient", "Plentiful", "Ordinary", "Accurate"), 0),
                QuizQuestion("The manager insisted ___ seeing the report.", listOf("on", "at", "for", "to"), 0),
                QuizQuestion("By the time we arrived, the film ___.", listOf("starts", "had started", "has start", "starting"), 1),
                QuizQuestion("Choose the correct form: She suggested ___ a break.", listOf("take", "to take", "taking", "taken"), 2),
                QuizQuestion("Synonym of «relieve»", listOf("Ease", "Increase", "Refuse", "Divide"), 0),
                QuizQuestion("Opposite of «generous»", listOf("Kind", "Selfish", "Helpful", "Patient"), 1),
                QuizQuestion("He is responsible ___ the final decision.", listOf("to", "of", "for", "with"), 2),
                QuizQuestion("Neither John nor his friends ___ ready.", listOf("is", "are", "was", "be"), 1),
                QuizQuestion("Meaning of « reluctant »", listOf("Unwilling", "Excited", "Certain", "Careless"), 0),
                QuizQuestion("If I had known, I ___ you.", listOf("will tell", "would have told", "told", "would tell"), 1),
                QuizQuestion("Choose the correct phrase.", listOf("Despite of the rain", "Despite the rain", "Although the rain", "In spite the rain"), 1),
                QuizQuestion("The book is worth ___.", listOf("read", "to read", "reading", "to reading"), 2),
                QuizQuestion("This is the town ___ I grew up.", listOf("which", "where", "who", "whose"), 1),
                QuizQuestion("The new task is ___ than the previous one.", listOf("difficult", "most difficult", "more difficult", "the more difficult"), 2),
                QuizQuestion("I ___ this film twice.", listOf("saw", "have seen", "am seeing", "see"), 1),
                QuizQuestion("He said that he ___ tired.", listOf("is", "has", "was", "will"), 2),
                QuizQuestion("You ___ wear a seat belt; it is the law.", listOf("might", "must", "would", "could"), 1),
                QuizQuestion("We ran ___ milk, so I went to the shop.", listOf("out of", "away", "over", "into"), 0),
                QuizQuestion("The letters ___ every morning.", listOf("deliver", "are delivered", "delivered", "are delivering"), 1),
                QuizQuestion("It was ___ cold that we stayed indoors.", listOf("such", "so", "too much", "enough"), 1)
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
                QuizQuestion("Synonym of «vindicate»", listOf("Clear from blame", "Accuse publicly", "Delay a decision", "Hide evidence"), 0),
                QuizQuestion("No sooner ___ than the lights went out.", listOf("we arrived", "had we arrived", "we had arrive", "did we arrived"), 1),
                QuizQuestion("The findings are consistent ___ earlier research.", listOf("to", "with", "for", "at"), 1),
                QuizQuestion("Meaning of «ambiguous»", listOf("Open to more than one interpretation", "Completely accurate", "Easy to predict", "Highly valuable"), 0),
                QuizQuestion("Synonym of «contemplate»", listOf("Consider", "Dismiss", "Announce", "Compete"), 0),
                QuizQuestion("Her argument was persuasive, ___?", listOf("wasn't it", "isn't she", "didn't it", "was it"), 0),
                QuizQuestion("Had they ___ the warning, the error might have been avoided.", listOf("heed", "heeded", "heeding", "to heed"), 1),
                QuizQuestion("Meaning of «ephemeral»", listOf("Lasting a very short time", "Extremely common", "Difficult to change", "Clearly expressed"), 0),
                QuizQuestion("The committee demanded that he ___ present.", listOf("is", "was", "be", "being"), 2),
                QuizQuestion("Synonym of « corroborate »", listOf("Confirm", "Contradict", "Conceal", "Complicate"), 0),
                QuizQuestion("The policy aims to ___ the impact of rising costs.", listOf("exacerbate", "mitigate", "neglect", "provoke"), 1),
                QuizQuestion("Not until the meeting ended ___ the decision.", listOf("they announced", "did they announce", "they had announce", "announced they"), 1),
                QuizQuestion("If she had taken the earlier train, she ___ here by now.", listOf("would be", "will be", "would have been", "had been"), 0),
                QuizQuestion("The director insisted that the figures ___ checked again.", listOf("are", "were", "be", "being"), 2),
                QuizQuestion("Rarely ___ such a convincing explanation.", listOf("we hear", "do we hear", "we do hear", "hear we"), 1),
                QuizQuestion("His account was dismissed because it lacked ___.", listOf("credibility", "credulous", "credible", "credibly"), 0),
                QuizQuestion("The results are inconclusive; further research is ___.", listOf("warranted", "warranting", "warranty", "warrant"), 0),
                QuizQuestion("She spoke as though she ___ the entire incident.", listOf("witnesses", "has witnessed", "had witnessed", "would witness"), 2),
                QuizQuestion("The contract, ___ by both parties, takes effect today.", listOf("having signed", "signed", "signing", "to sign"), 1)
            )
        }
    }

private fun extraQuestionsFor(subject: QuizSubject, difficulty: QuizDifficulty): List<QuizQuestion> =
    when (subject) {
        QuizSubject.MATH -> when (difficulty) {
            QuizDifficulty.EASY -> listOf(
                QuizQuestion("15 + 8 = ?", listOf("21", "22", "23", "24"), 2),
                QuizQuestion("30 − 12 = ?", listOf("16", "17", "18", "19"), 2),
                QuizQuestion("6 × 4 = ?", listOf("20", "22", "24", "26"), 2),
                QuizQuestion("45 ÷ 5 = ?", listOf("8", "9", "10", "11"), 1),
                QuizQuestion("17 + 6 = ?", listOf("22", "23", "24", "25"), 1),
                QuizQuestion("50 − 23 = ?", listOf("25", "26", "27", "28"), 2)
            )
            QuizDifficulty.MEDIUM -> listOf(
                QuizQuestion("125 + 75 = ?", listOf("180", "190", "200", "210"), 2),
                QuizQuestion("16 × 5 = ?", listOf("70", "75", "80", "85"), 2),
                QuizQuestion("180 ÷ 12 = ?", listOf("12", "14", "15", "16"), 2),
                QuizQuestion("25% от 80 = ?", listOf("15", "20", "25", "30"), 1),
                QuizQuestion("2,5 + 3,5 = ?", listOf("5", "6", "7", "8"), 1),
                QuizQuestion("7 × 14 = ?", listOf("88", "96", "98", "108"), 2)
            )
            QuizDifficulty.HARD -> listOf(
                QuizQuestion("18 × 25 = ?", listOf("350", "400", "450", "500"), 2),
                QuizQuestion("15% от 300 = ?", listOf("35", "40", "45", "50"), 2),
                QuizQuestion("3/5 от 100 = ?", listOf("50", "55", "60", "65"), 2),
                QuizQuestion("144 ÷ 9 = ?", listOf("14", "15", "16", "18"), 2),
                QuizQuestion("32 × 12 = ?", listOf("364", "374", "384", "394"), 2),
                QuizQuestion("Среднее чисел 12, 18 и 24", listOf("16", "18", "20", "22"), 1)
            )
        }
        QuizSubject.ENGLISH -> when (difficulty) {
            QuizDifficulty.EASY -> listOf(
                QuizQuestion("Choose the opposite of «happy».", listOf("Sad", "Glad", "Kind", "Funny"), 0),
                QuizQuestion("«Молоко» по-английски", listOf("Juice", "Milk", "Bread", "Cheese"), 1),
                QuizQuestion("We ___ friends.", listOf("am", "is", "are", "be"), 2),
                QuizQuestion("Choose the plural of «box».", listOf("boxs", "boxes", "boxies", "box"), 1),
                QuizQuestion("«Синий» по-английски", listOf("Green", "Black", "Blue", "White"), 2),
                QuizQuestion("She ___ a dog.", listOf("have", "has", "having", "haves"), 1)
            )
            QuizDifficulty.MEDIUM -> listOf(
                QuizQuestion("I have known him ___ five years.", listOf("since", "for", "from", "during"), 1),
                QuizQuestion("They ___ watching a film now.", listOf("is", "am", "are", "be"), 2),
                QuizQuestion("Choose the synonym of «quick».", listOf("Slow", "Fast", "Weak", "Late"), 1),
                QuizQuestion("She is interested ___ music.", listOf("on", "at", "in", "for"), 2),
                QuizQuestion("We ___ to the cinema yesterday.", listOf("go", "went", "gone", "going"), 1),
                QuizQuestion("This test is ___ than the last one.", listOf("easy", "easier", "easiest", "more easy"), 1)
            )
            QuizDifficulty.HARD -> listOf(
                QuizQuestion("Choose the synonym of «accurate».", listOf("Precise", "Vague", "Rough", "Random"), 0),
                QuizQuestion("She would have called if she ___ my number.", listOf("knows", "knew", "had known", "has known"), 2),
                QuizQuestion("The results ___ announced tomorrow.", listOf("will be", "will", "are be", "have"), 0),
                QuizQuestion("He insisted ___ paying for dinner.", listOf("in", "on", "at", "to"), 1),
                QuizQuestion("Choose the opposite of « scarce ».", listOf("Rare", "Limited", "Plentiful", "Empty"), 2),
                QuizQuestion("By next June, I ___ here for two years.", listOf("work", "worked", "will have worked", "am working"), 2)
            )
        }
    }

private fun timedQuestionsFor(subject: QuizSubject, difficulty: QuizDifficulty): List<QuizQuestion> {
    val quickMath = when (difficulty) {
        QuizDifficulty.EASY -> listOf(
            QuizQuestion("8 + 7 = ?", listOf("14", "15", "16", "17"), 1),
            QuizQuestion("19 − 6 = ?", listOf("11", "12", "13", "14"), 2),
            QuizQuestion("4 × 6 = ?", listOf("20", "22", "24", "26"), 2),
            QuizQuestion("42 ÷ 7 = ?", listOf("5", "6", "7", "8"), 1),
            QuizQuestion("13 + 9 = ?", listOf("21", "22", "23", "24"), 1),
            QuizQuestion("25 − 8 = ?", listOf("15", "16", "17", "18"), 2),
            QuizQuestion("5 × 8 = ?", listOf("35", "40", "45", "50"), 1),
            QuizQuestion("54 ÷ 6 = ?", listOf("7", "8", "9", "10"), 2),
            QuizQuestion("16 + 7 = ?", listOf("22", "23", "24", "25"), 1),
            QuizQuestion("40 − 15 = ?", listOf("20", "25", "30", "35"), 1)
        )
        QuizDifficulty.MEDIUM -> listOf(
            QuizQuestion("24 × 3 = ?", listOf("62", "68", "72", "78"), 2),
            QuizQuestion("96 ÷ 8 = ?", listOf("10", "11", "12", "13"), 2),
            QuizQuestion("35 + 48 = ?", listOf("73", "78", "83", "88"), 2),
            QuizQuestion("100 − 37 = ?", listOf("53", "63", "67", "73"), 1),
            QuizQuestion("15 × 6 = ?", listOf("80", "85", "90", "95"), 2),
            QuizQuestion("144 ÷ 12 = ?", listOf("10", "11", "12", "14"), 2),
            QuizQuestion("20% от 50 = ?", listOf("5", "10", "15", "20"), 1),
            QuizQuestion("18 + 27 = ?", listOf("43", "44", "45", "46"), 2),
            QuizQuestion("12 × 7 = ?", listOf("72", "78", "84", "88"), 2),
            QuizQuestion("81 ÷ 9 = ?", listOf("7", "8", "9", "10"), 2)
        )
        QuizDifficulty.HARD -> listOf(
            QuizQuestion("18 × 12 = ?", listOf("196", "206", "216", "226"), 2),
            QuizQuestion("240 ÷ 16 = ?", listOf("12", "14", "15", "16"), 2),
            QuizQuestion("25% от 360 = ?", listOf("80", "85", "90", "95"), 2),
            QuizQuestion("32 × 15 = ?", listOf("460", "470", "480", "490"), 2),
            QuizQuestion("3/4 от 120 = ?", listOf("80", "85", "90", "95"), 2),
            QuizQuestion("17 × 14 = ?", listOf("228", "238", "248", "258"), 1),
            QuizQuestion("420 ÷ 14 = ?", listOf("25", "28", "30", "32"), 2),
            QuizQuestion("15% от 200 = ?", listOf("20", "25", "30", "35"), 2),
            QuizQuestion("48 × 5 = ?", listOf("220", "230", "240", "250"), 2),
            QuizQuestion("360 ÷ 12 = ?", listOf("20", "25", "30", "35"), 2)
        )
    }
    val quickEnglish = when (difficulty) {
        QuizDifficulty.EASY -> listOf(
            QuizQuestion("Opposite of «cold».", listOf("Hot", "Wet", "Dark", "Slow"), 0),
            QuizQuestion("«Собака» по-английски", listOf("Cat", "Bird", "Dog", "Fish"), 2),
            QuizQuestion("I ___ happy.", listOf("am", "is", "are", "be"), 0),
            QuizQuestion("Plural of «apple».", listOf("apples", "applees", "apple", "applis"), 0),
            QuizQuestion("«Красный» по-английски", listOf("Blue", "Red", "Green", "Grey"), 1),
            QuizQuestion("He ___ my friend.", listOf("am", "are", "is", "be"), 2),
            QuizQuestion("Opposite of «big».", listOf("Small", "Long", "Tall", "Wide"), 0),
            QuizQuestion("«Вода» по-английски", listOf("Milk", "Juice", "Water", "Tea"), 2),
            QuizQuestion("They ___ students.", listOf("is", "am", "are", "be"), 2),
            QuizQuestion("Past of «go».", listOf("goed", "went", "gone", "goes"), 1)
        )
        QuizDifficulty.MEDIUM -> listOf(
            QuizQuestion("Past of «buy».", listOf("buyed", "bought", "buying", "buys"), 1),
            QuizQuestion("She ___ already eaten.", listOf("have", "has", "is", "was"), 1),
            QuizQuestion("Opposite of «increase».", listOf("Grow", "Improve", "Decrease", "Raise"), 2),
            QuizQuestion("I am good ___ maths.", listOf("at", "in", "on", "for"), 0),
            QuizQuestion("They ___ arrive soon.", listOf("will", "was", "has", "did"), 0),
            QuizQuestion("Synonym of «begin».", listOf("End", "Start", "Stop", "Close"), 1),
            QuizQuestion("There ___ two chairs.", listOf("is", "are", "am", "be"), 1),
            QuizQuestion("Past of «take».", listOf("taked", "taken", "took", "takes"), 2),
            QuizQuestion("She has worked here ___ 2022.", listOf("for", "since", "at", "during"), 1),
            QuizQuestion("Opposite of «careful».", listOf("Safe", "Cautious", "Careless", "Quiet"), 2)
        )
        QuizDifficulty.HARD -> listOf(
            QuizQuestion("Synonym of «brief».", listOf("Concise", "Lengthy", "Unclear", "Rare"), 0),
            QuizQuestion("If I had time, I ___ help.", listOf("will", "would", "am", "have"), 1),
            QuizQuestion("The room ___ cleaned daily.", listOf("is", "are", "be", "has"), 0),
            QuizQuestion("Opposite of «generous».", listOf("Kind", "Selfish", "Helpful", "Patient"), 1),
            QuizQuestion("She succeeded ___ passing the exam.", listOf("at", "in", "on", "for"), 1),
            QuizQuestion("Synonym of «obtain».", listOf("Lose", "Acquire", "Reject", "Avoid"), 1),
            QuizQuestion("Neither answer ___ correct.", listOf("are", "is", "were", "be"), 1),
            QuizQuestion("Opposite of «temporary».", listOf("Brief", "Permanent", "Recent", "Limited"), 1),
            QuizQuestion("He apologized ___ being late.", listOf("for", "to", "at", "with"), 0),
            QuizQuestion("Synonym of «accurate».", listOf("Precise", "Vague", "Rough", "Random"), 0)
        )
    }
    return if (subject == QuizSubject.MATH) quickMath else quickEnglish
}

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
    val todayDay = System.currentTimeMillis() / 86_400_000L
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
        if (mode == QuizMode.DAILY) shuffleSeed = (System.currentTimeMillis() / 86_400_000L).toInt()
        else shuffleSeed += 1
    }

    val startMistakeReview: (QuizSubject) -> Unit = { selectedSubject ->
        val saved = if (selectedSubject == QuizSubject.MATH) mathMistakes else englishMistakes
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
                    mistakeCount = if (subject == QuizSubject.MATH) mathMistakes.size else englishMistakes.size,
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
                    val saved = if (subject == QuizSubject.MATH) mathMistakes else englishMistakes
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
                .background(Brush.verticalGradient(listOf(Color(0xFF101326), quizModeAccent(mode).copy(alpha = 0.18f), Color(0xFF19152E))))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(onClick = {
                    quizStarted = false
                    selectedAnswer = -1
                    onResultScreenChange(false)
                }, shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.09f)) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = Color.White, modifier = Modifier.padding(11.dp))
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(if (reviewMode) "ПОВТОР ОШИБОК" else mode.title.uppercase(), color = quizModeAccent(mode), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("Раунд · " + (answeredQuestions + 1), color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            if (finished) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = Color(0xFF27233D), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF9D83E8).copy(alpha = 0.35f))) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("✨", fontSize = 34.sp)
                        Text("Викторина завершена", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text("$correctAnswers из $answeredQuestions", color = Color(0xFFBCA8FF), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Личный рекорд: " + maxOf(bestScore, score) + " очков", color = Color.White)
                        Text(if (answeredQuestions > 0 && mistakes == 0) "Прекрасно! Все ответы правильные." else "Хорошая работа. Попробуй улучшить результат.", color = Color(0xFFC9C5D8))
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
                Surface(modifier = Modifier.fillMaxWidth().animateContentSize(), shape = RoundedCornerShape(28.dp), color = Color(0xFF25233A), border = androidx.compose.foundation.BorderStroke(1.dp, quizModeAccent(mode).copy(alpha = 0.42f))) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ВОПРОС ${answeredQuestions + 1} · ${questions.size}", modifier = Modifier.weight(1f), color = quizModeAccent(mode), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("🔥 $correctStreak", color = Color(0xFFFFC77D), fontWeight = FontWeight.Bold)
                        }
                        Text(question.prompt, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ТВОИ ОЧКИ", color = Color(0xFFC7B7FF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("$score XP", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                        }
                    }
                }
            }
            if (mode == QuizMode.SPEED) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp),
                    color = Color.White.copy(alpha = 0.055f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.07f))) {
                    Column(Modifier.padding(horizontal = 15.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("◷", color = quizModeAccent(mode), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("  ВРЕМЯ РАУНДА", color = Color(0xFFB9B3D2), style = MaterialTheme.typography.labelSmall,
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

                Text("ВЫБЕРИ ОТВЕТ", color = Color(0xFFB9B3D2), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                question.options.withIndex().toList().chunked(2).forEach { answerPair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        answerPair.forEach { (index, option) ->
                    val isCorrect = index == question.answerIndex
                    val wasSelected = selectedAnswer == index
                    val answered = selectedAnswer >= 0
                    val accentColor = quizModeAccent(mode)
                    val answerColor = when {
                        answered && isCorrect -> accentColor.copy(alpha = 0.34f)
                        wasSelected && !isCorrect -> Color(0xFF642D3B)
                        answered -> Color(0xFF242437).copy(alpha = 0.72f)
                        else -> Color(0xFF28283F)
                    }
                    val borderColor = when {
                        answered && isCorrect -> accentColor
                        wasSelected && !isCorrect -> Color(0xFFFF778A)
                        else -> Color.White.copy(alpha = 0.10f)
                    }
                    val answerInteraction = remember(index, questionIndex) { MutableInteractionSource() }
                    val answerPressed by answerInteraction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (answerPressed) 0.94f else if (wasSelected) 1.015f else 1f,
                        animationSpec = tween(150, easing = FastOutSlowInEasing),
                        label = "answer-scale-$index"
                    )
                    Surface(modifier = Modifier.weight(1f).heightIn(min = 76.dp).scale(scale).clickable(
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
                            if (reviewMode && question.mistakeId != null) dashboardViewModel.resolveQuizMistake(question.mistakeId)
                        } else {
                            correctStreak = 0
                            mistakes += 1
                            dashboardViewModel.saveQuizMistake(QuizMistakeEntity(subject = subject.name, difficulty = activeDifficulty.name, prompt = question.prompt, optionsJson = JSONArray(question.options).toString(), correctAnswer = question.options[question.answerIndex], chosenAnswer = question.options[index], lastWrongAtEpochMillis = System.currentTimeMillis()))
                        }
                    }, shape = RoundedCornerShape(17.dp), color = answerColor, border = androidx.compose.foundation.BorderStroke(if (answered && isCorrect) 2.dp else 1.dp, borderColor), shadowElevation = if (!answered) 4.dp else 1.dp) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(option, modifier = Modifier.weight(1f), color = Color.White, fontSize = 16.sp, fontWeight = if (answered && isCorrect || wasSelected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                    }
                }
                }
                AnimatedVisibility(visible = selectedAnswer >= 0, enter = fadeIn(tween(180)) + expandVertically(animationSpec = tween(220)), exit = fadeOut(tween(120)) + shrinkVertically(animationSpec = tween(160))) {
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = if (selectedAnswer == question.answerIndex) Color(0xFF174C43) else Color(0xFF492B39), border = androidx.compose.foundation.BorderStroke(1.dp, if (selectedAnswer == question.answerIndex) Color(0xFF5CE0B4) else Color(0xFFFF778A))) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(if (selectedAnswer == question.answerIndex) "✓  Отлично! Верный ответ." else "Правильный ответ: " + question.options[question.answerIndex], color = Color.White, fontWeight = FontWeight.Bold)
                                if (selectedAnswer != question.answerIndex) {
                                    Text("ПОЧЕМУ ЭТО ПРАВИЛЬНО", color = Color(0xFFC6B5FF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(questionExplanation(subject, question.prompt, question.options[question.answerIndex]), color = Color(0xFFE0DCEC), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        Text("Следующий вопрос появится автоматически", color = Color(0xFFAAA4BE), style = MaterialTheme.typography.bodySmall)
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
    val background = Color(0xFF211D32)
    val cardColor = Color(0xFF2D2840)
    val cardBorder = Color(0xFF403952)
    val accent = Color(0xFFB7A4F4)
    val secondary = Color(0xFFBDB7CB)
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
        QuizMode.MARATHON -> "Дистанция: 20 вопросов"
        QuizMode.CLASSIC -> "Свободная тренировка"
        QuizMode.REVIEW -> "Работа над сохранёнными ошибками"
    }
    val progressDescription = when (mode) {
        QuizMode.DAILY -> "Прогресс дня: ${totalQuestions.coerceAtMost(10)} / 10 вопросов"
        QuizMode.SPEED -> "Отвечено за 60 секунд: $totalQuestions вопросов"
        QuizMode.SURVIVAL -> "Пройдено вопросов: $totalQuestions · Ошибки: ${mistakes.coerceAtMost(3)} / 3"
        QuizMode.MARATHON -> if (totalQuestions >= 20) "Дистанция пройдена: 20 / 20" else "Пройдено: $totalQuestions / 20 вопросов"
        QuizMode.CLASSIC -> "Пройдено вопросов: $totalQuestions"
        QuizMode.REVIEW -> "Разобрано ошибок: $totalQuestions"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = background) {
        Column(
            modifier = Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Text("🏆", fontSize = 58.sp)
            Text(
                title,
                color = Color(0xFFF5F3FA),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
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
                    Text("$correctAnswers из $totalQuestions", color = Color.White,
                        fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
                    Text("правильных ответов", color = secondary, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text(description, color = secondary, style = MaterialTheme.typography.bodyMedium)
            Text(progressDescription, color = Color(0xFFE5E1EF),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)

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
                Text(
                    achievement,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    color = Color(0xFFE5E1EF),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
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
                        color = Color.White, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                }
            }
            Text(
                when {
                    totalQuestions > 0 && correctAnswers == totalQuestions ->
                        "Отличный результат! Продолжай в том же духе."
                    correctAnswers * 2 >= totalQuestions ->
                        "Хорошая работа! Каждый раунд помогает стать увереннее."
                    else -> "Не останавливайся: практика шаг за шагом приближает тебя к цели."
                },
                color = secondary,
                style = MaterialTheme.typography.bodyLarge
            )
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
            Text(label, color = Color(0xFFBDB7CB), style = MaterialTheme.typography.bodySmall)
            Text(value, color = Color.White, style = MaterialTheme.typography.titleLarge,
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 12.dp),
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
            modifier = Modifier.fillMaxWidth().height(188.dp),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("ТВОЙ УЧЕБНЫЙ ВЫЗОВ",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold)
                    Text("Проверь свои знания",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    Text("Выбирай предмет, проходи уровни и улучшай личный рекорд",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodySmall)
                }
                Text("🏆", style = MaterialTheme.typography.displayLarge)
            }
        }
        Text("Выбери предмет", style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
        SubjectChoiceCard("🧮", "Математика", "Примеры и логика", mathRecord,
            Modifier.fillMaxWidth()) { onChooseSubject(QuizSubject.MATH) }
        SubjectChoiceCard("🇬🇧", "Английский", "Слова и грамматика", englishRecord,
            Modifier.fillMaxWidth()) { onChooseSubject(QuizSubject.ENGLISH) }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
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
                if (mistakeCount > 0) "↻  Повторить ошибки · $mistakeCount" else "Повторить ошибки · пока нет ошибок",
                style = MaterialTheme.typography.labelLarge
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 2.dp, bottom = 10.dp),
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
                Color(0xFF101326),
                Color(0xFF19152E).copy(alpha = 0.96f),
                modeAccent.copy(alpha = glow).compositeOver(Color(0xFF19152E)),
                Color(0xFF101326)
            )))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = Color.White)
            }
            Text("Выберите сложность", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(scrollState),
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
                        else -> Color(0xFF242438)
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
                            Text(option.title, color = Color.White, fontSize = if (selected) 21.sp else 18.sp, fontWeight = FontWeight.Bold)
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
