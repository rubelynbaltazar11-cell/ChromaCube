package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CubeSessionEntity::class,
        CubeSolveEntity::class,
        AlgProgressEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class CubeDatabase : RoomDatabase() {
    abstract fun cubeDao(): CubeDao

    companion object {
        @Volatile
        private var INSTANCE: CubeDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE solves ADD COLUMN moveLog TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): CubeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CubeDatabase::class.java,
                    "chromacube_local.db",
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
