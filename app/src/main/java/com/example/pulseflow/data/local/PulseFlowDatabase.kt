package com.example.pulseflow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [TaskEntity::class, FocusSessionEntity::class],
  version = 2,
  exportSchema = false,
)
@TypeConverters(PulseFlowConverters::class)
abstract class PulseFlowDatabase : RoomDatabase() {
  abstract fun taskDao(): TaskDao

  abstract fun focusSessionDao(): FocusSessionDao

  @Transaction
  open suspend fun replaceAllData(
    tasks: List<TaskEntity>,
    sessions: List<FocusSessionEntity>,
  ) {
    focusSessionDao().deleteAllSessions()
    taskDao().deleteAllTasks()
    if (tasks.isNotEmpty()) {
      taskDao().upsertTasks(tasks)
    }
    if (sessions.isNotEmpty()) {
      focusSessionDao().insertSessions(sessions)
    }
  }

  companion object {
    @Volatile private var instance: PulseFlowDatabase? = null

    val MIGRATION_1_2: Migration =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `focus_sessions` (
              `id` TEXT NOT NULL,
              `taskId` TEXT NOT NULL,
              `plannedMinutes` INTEGER NOT NULL,
              `actualMinutes` INTEGER NOT NULL,
              `startedAtMillis` INTEGER NOT NULL,
              `endedAtMillis` INTEGER NOT NULL,
              `outcome` TEXT NOT NULL,
              `energyBandAtStart` TEXT NOT NULL,
              PRIMARY KEY(`id`),
              FOREIGN KEY(`taskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_focus_sessions_taskId` ON `focus_sessions` (`taskId`)"
          )
        }
      }

    fun getInstance(context: Context): PulseFlowDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                PulseFlowDatabase::class.java,
                "pulseflow_local.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { instance = it }
        }
  }
}
