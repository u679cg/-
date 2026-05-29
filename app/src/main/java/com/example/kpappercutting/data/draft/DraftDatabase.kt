package com.example.kpappercutting.data.draft

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DraftEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DraftDatabase : RoomDatabase() {
    abstract fun draftDao(): DraftDao

    companion object {
        @Volatile
        private var instance: DraftDatabase? = null

        fun getInstance(context: Context): DraftDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DraftDatabase::class.java,
                    "paper_drafts.db"
                ).build().also { instance = it }
            }
        }
    }
}
