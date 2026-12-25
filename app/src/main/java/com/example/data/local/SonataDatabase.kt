package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        PlayHistoryEntity::class,
        ImportedTrackEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SonataDatabase : RoomDatabase() {
    abstract fun sonataDao(): SonataDao

    companion object {
        @Volatile
        private var instance: SonataDatabase? = null

        fun getInstance(context: Context): SonataDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonataDatabase::class.java,
                    "sonata_local.db",
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
    }
}
