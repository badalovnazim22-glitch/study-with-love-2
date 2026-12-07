package com.studywithlove.app.v2.data.study

internal const val LONG_BREAK_MINUTES = 15

internal fun focusBreakMinutes(completedCycles: Int): Int =
    if (completedCycles > 0 && completedCycles % 4 == 0) LONG_BREAK_MINUTES else 5
