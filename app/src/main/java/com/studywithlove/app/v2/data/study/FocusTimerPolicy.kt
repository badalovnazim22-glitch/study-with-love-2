package com.studywithlove.app.v2.data.study

internal fun focusBreakMinutes(completedCycles: Int): Int =
    if (completedCycles > 0 && completedCycles % 4 == 0) 15 else 5
