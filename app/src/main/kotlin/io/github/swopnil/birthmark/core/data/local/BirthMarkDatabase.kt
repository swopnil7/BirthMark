package io.github.swopnil.birthmark.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PersonEntity::class],
    version = 9,
    exportSchema = true,
)
abstract class BirthMarkDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE people ADD COLUMN birthYearKnown INTEGER NOT NULL DEFAULT 1",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE people ADD COLUMN additionalEventsJson TEXT NOT NULL DEFAULT '[]'",
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE people ADD COLUMN contactId INTEGER")
                db.execSQL("ALTER TABLE people ADD COLUMN contactLookupKey TEXT")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE people ADD COLUMN remindersJson TEXT NOT NULL DEFAULT '$DEFAULT_REMINDERS_JSON'",
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE people ADD COLUMN birthdayLeapMonth INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "ALTER TABLE people ADD COLUMN birthdayLeapDay INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE people ADD COLUMN tagsJson TEXT NOT NULL DEFAULT '[]'",
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE people ADD COLUMN deletedAtEpochMillis INTEGER")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS people_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        birthdayYear INTEGER,
                        birthdayMonth INTEGER,
                        birthdayDay INTEGER,
                        birthYearKnown INTEGER NOT NULL,
                        calendarId TEXT NOT NULL,
                        relationship TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        remindMe INTEGER NOT NULL,
                        additionalEventsJson TEXT NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO people_new (
                        id, name, birthdayYear, birthdayMonth, birthdayDay,
                        birthYearKnown, calendarId, relationship, notes, remindMe,
                        additionalEventsJson, createdAtEpochMillis
                    )
                    SELECT
                        id, name,
                        CASE
                            WHEN birthdayYear > 0 AND birthdayMonth BETWEEN 1 AND 12
                                AND birthdayDay > 0
                            THEN birthdayYear
                            ELSE NULL
                        END,
                        CASE
                            WHEN birthdayYear > 0 AND birthdayMonth BETWEEN 1 AND 12
                                AND birthdayDay > 0
                            THEN birthdayMonth
                            ELSE NULL
                        END,
                        CASE
                            WHEN birthdayYear > 0 AND birthdayMonth BETWEEN 1 AND 12
                                AND birthdayDay > 0
                            THEN birthdayDay
                            ELSE NULL
                        END,
                        birthYearKnown, calendarId, relationship, notes, remindMe,
                        additionalEventsJson, createdAtEpochMillis
                    FROM people
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE people")
                db.execSQL("ALTER TABLE people_new RENAME TO people")
            }
        }
    }
}
