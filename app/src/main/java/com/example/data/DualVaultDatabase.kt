package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ClonedSpace::class],
    version = 1,
    exportSchema = false
)
abstract class DualVaultDatabase : RoomDatabase() {
    abstract fun clonedSpaceDao(): ClonedSpaceDao

    companion object {
        @Volatile
        private var INSTANCE: DualVaultDatabase? = null

        fun getInstance(context: Context): DualVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DualVaultDatabase::class.java,
                    "dualvault.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
