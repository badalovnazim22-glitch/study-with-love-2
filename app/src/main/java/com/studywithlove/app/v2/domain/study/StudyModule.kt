package com.studywithlove.app.v2.domain.study

/**
 * Functional destinations of Study with Love 2.0.
 * These describe capabilities, not the legacy app's screen layout or visual design.
 */
enum class StudyModule(
    val title: String,
    val shortDescription: String
) {
    QUIZ("Викторины", "Математика · English"),
    PLANNER("Планирование", "Задачи и расписание"),
    ACHIEVEMENTS("Достижения", "Твои награды и цели"),
    PROGRESS("Прогресс", "Уровень, XP и учебный рост"),
    ATMOSPHERE("Атмосфера", "Звуки для фокуса"),
    STUDY("Уроки", "Добавляй уроки и отмечай изученное"),
    EXAM("Мой экзамен", "Дата экзамена и обратный отсчёт")
}

object StudyModuleCatalog {
    val modules: List<StudyModule> = listOf(StudyModule.PROGRESS, StudyModule.ACHIEVEMENTS, StudyModule.ATMOSPHERE)
}
