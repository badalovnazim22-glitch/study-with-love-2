package com.studywithlove.app.v2.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyDatabaseMigrationTest {
    private val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        StudyDatabase::class.java.canonicalName!!,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migration8To9CreatesLearningTablesAndPreservesExistingRows() {
        val name = "study-with-love-migration-test"
        helper.createDatabase(name, 8).apply {
            execSQL("INSERT INTO study_stats (id, completedSessions, lastStudyDate) VALUES (1, 17, '2026-12-07')")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            name,
            9,
            true,
            StudyDatabase.MIGRATION_8_9
        )
        migrated.query("SELECT completedSessions FROM study_stats WHERE id = 1").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(17, cursor.getInt(0))
        }
        migrated.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name IN " +
                "('study_lessons', 'exam_goals', 'exam_topics', 'quiz_experience')"
        ).use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(4, cursor.getInt(0))
        }
        migrated.close()
    }
}
