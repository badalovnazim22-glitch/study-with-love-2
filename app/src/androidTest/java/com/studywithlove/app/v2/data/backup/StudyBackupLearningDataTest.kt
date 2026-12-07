package com.studywithlove.app.v2.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studywithlove.app.v2.data.database.ExamGoalEntity
import com.studywithlove.app.v2.data.database.ExamTopicEntity
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.QuizExperienceEntity
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.StudyLessonEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyBackupLearningDataTest {
    @Test
    fun jsonBackupRestoresLessonsExamDataAndExperienceFromRoom() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = StudyDatabase.get(context)
        LegacyDataStoreMigrator(context, database).migrateIfNeeded()

        database.withTransaction {
            database.studyLessonDao().clearAll()
            database.studyLessonDao().insertAll(listOf(StudyLessonEntity(101L, "Математика", "[\"Алгебра\"]")))
            database.examGoalDao().clearAll()
            database.examGoalDao().insertAll(listOf(ExamGoalEntity(202L, "Экзамен", 21000L, 20900L, 0.4f, true)))
            database.examTopicDao().clearAll()
            database.examTopicDao().insertAll(listOf(ExamTopicEntity(title = "Интегралы", completed = true)))
            database.quizExperienceDao().save(QuizExperienceEntity("TOTAL", 450))
            database.quizExperienceDao().save(QuizExperienceEntity("MATH", 300))
            database.quizExperienceDao().save(QuizExperienceEntity("ENGLISH", 150))
        }

        val uri = Uri.parse("content://com.studywithlove.app.v2.testbackup/backup.json")
        val manager = StudyBackupManager(context)
        manager.export(uri)

        val exported = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { JSONObject(it.readText()) }
        val learningData = exported.getJSONObject("learningData")
        assertEquals("Математика", learningData.getJSONArray("lessons").getJSONObject(0).getString("title"))
        assertEquals("Экзамен", learningData.getJSONArray("examGoals").getJSONObject(0).getString("title"))
        assertEquals("Интегралы", learningData.getJSONArray("examTopics").getJSONObject(0).getString("title"))
        assertEquals(450, learningData.getJSONArray("experience").getJSONObject(0).getInt("points"))

        database.withTransaction {
            database.studyLessonDao().clearAll()
            database.examGoalDao().clearAll()
            database.examTopicDao().clearAll()
            database.quizExperienceDao().save(QuizExperienceEntity("TOTAL", 0))
            database.quizExperienceDao().save(QuizExperienceEntity("MATH", 0))
            database.quizExperienceDao().save(QuizExperienceEntity("ENGLISH", 0))
        }
        manager.import(uri)

        assertEquals("Математика", database.studyLessonDao().observeAll().first().single().title)
        assertEquals("Экзамен", database.examGoalDao().observeAll().first().single().title)
        assertEquals("Интегралы", database.examTopicDao().observeAll().first().single().title)
        assertEquals(450, database.quizExperienceDao().getPoints("TOTAL"))
        assertEquals(300, database.quizExperienceDao().getPoints("MATH"))
        assertEquals(150, database.quizExperienceDao().getPoints("ENGLISH"))
    }
}
