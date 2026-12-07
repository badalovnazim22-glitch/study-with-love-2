package com.studywithlove.app.v2.presentation.quiz

import androidx.compose.ui.graphics.Color

/** Quiz content and presentation-independent question helpers. */
enum class QuizSubject { MATH, ENGLISH }
enum class QuizDifficulty { EASY, MEDIUM, HARD }
enum class QuizMode(val title: String, val subtitle: String, val icon: String) {
    CLASSIC("Классика", "Обычный раунд", "🎯"), DAILY("Ежедневный вызов", "10 вопросов дня", "🌟"),
    SPEED("Скорость", "60 секунд на раунд", "⚡"), SURVIVAL("Выживание", "Три ошибки — конец", "❤️"),
    MARATHON("Марафон", "20 вопросов подряд", "🏁"), REVIEW("Повтор ошибок", "Работа над сложными вопросами", "↻")
}
data class DifficultyOption(val level: QuizDifficulty, val title: String, val time: String, val icon: String)

fun difficultyAccent(level: QuizDifficulty): Color = when (level) {
    QuizDifficulty.EASY -> Color(0xFF55C98A)
    QuizDifficulty.MEDIUM -> Color(0xFFFFC247)
    QuizDifficulty.HARD -> Color(0xFFFF5968)
}

fun quizModeAccent(mode: QuizMode): Color = when (mode) {
    QuizMode.CLASSIC -> Color(0xFF6387FF)
    QuizMode.DAILY -> Color(0xFFAA82FF)
    QuizMode.SPEED -> Color(0xFFFF963F)
    QuizMode.SURVIVAL -> Color(0xFFFF5368)
    QuizMode.MARATHON -> Color(0xFF69C9A7)
    QuizMode.REVIEW -> Color(0xFF54C6D8)
}

fun questionExplanation(subject: QuizSubject, prompt: String, answer: String): String {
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

data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val difficulty: QuizDifficulty? = null,
    val mistakeId: Long? = null
)

fun questionsFor(subject: QuizSubject, difficulty: QuizDifficulty): List<QuizQuestion> =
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

fun extraQuestionsFor(subject: QuizSubject, difficulty: QuizDifficulty): List<QuizQuestion> =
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

fun timedQuestionsFor(subject: QuizSubject, difficulty: QuizDifficulty): List<QuizQuestion> {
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
