package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SieveTradeDao {
    @Query("SELECT * FROM sieve_trades ORDER BY signalTimestamp DESC")
    fun getAllTrades(): Flow<List<SieveTrade>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: SieveTrade): Long

    @Update
    suspend fun updateTrade(trade: SieveTrade)

    @Query("DELETE FROM sieve_trades")
    suspend fun clearAllTrades()
}
