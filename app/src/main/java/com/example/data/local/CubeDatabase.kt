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
abstract class CubeDatabase : RoomDatabase() {
    abstract fun cubeDao(): CubeDao

    companion object {
        @Volatile
        private var INSTANCE: CubeDatabase? = null

        fun getInstance(context: Context): CubeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CubeDatabase::class.java,
                    "chromacube_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
