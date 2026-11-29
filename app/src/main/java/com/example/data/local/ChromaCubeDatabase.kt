package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CubeSessionEntity::class,
        CubeSolveEntity::class,
        AlgProgressEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ChromaCubeDatabase : RoomDatabase() {
    abstract fun cubeDao(): CubeDao

    companion object {
        @Volatile
        private var instance: ChromaCubeDatabase? = null

        fun getInstance(context: Context): ChromaCubeDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChromaCubeDatabase::class.java,
                    "chromacube.db",
                ).build().also { instance = it }
            }
        }
    }
}
