package com.stevecorner65.miro.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MediaEntity::class,
        DownloadRecordEntity::class,
        HistoryEntryEntity::class,
        BookmarkEntity::class,
        ExtensionRepoEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MiroDatabase : RoomDatabase() {
    abstract fun miroDao(): MiroDao

    companion object {
        @Volatile
        private var instance: MiroDatabase? = null

        fun getInstance(context: Context): MiroDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MiroDatabase::class.java,
                    "miro_next.db",
                ).build().also { instance = it }
            }
    }
}
