package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SieveTrade::class], version = 1, exportSchema = false)
abstract class SieveDatabase : RoomDatabase() {
    abstract fun sieveTradeDao(): SieveTradeDao

    companion object {
        @Volatile
        private var INSTANCE: SieveDatabase? = null

        fun getDatabase(context: Context): SieveDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SieveDatabase::class.java,
                    "sieve_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
