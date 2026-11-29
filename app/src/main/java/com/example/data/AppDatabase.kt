package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        ProofHashEntity::class,
        CharacterPackEntity::class,
        DailyActivityEntity::class,
        BadgeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StrideDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun proofHashDao(): ProofHashDao
    abstract fun characterPackDao(): CharacterPackDao
    abstract fun dailyActivityDao(): DailyActivityDao
    abstract fun badgeDao(): BadgeDao

    companion object {
        @Volatile
        private var INSTANCE: StrideDatabase? = null

        fun getInstance(context: Context): StrideDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StrideDatabase::class.java,
                    "stride_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
