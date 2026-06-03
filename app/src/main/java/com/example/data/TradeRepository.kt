package com.example.data

import kotlinx.coroutines.flow.Flow

class TradeRepository(private val db: SieveDatabase) {
    private val dao = db.sieveTradeDao()

    val allTrades: Flow<List<SieveTrade>> = dao.getAllTrades()

    suspend fun insert(trade: SieveTrade): Long {
        return dao.insertTrade(trade)
    }

    suspend fun update(trade: SieveTrade) {
        dao.updateTrade(trade)
    }

    suspend fun clearAll() {
        dao.clearAllTrades()
    }
}
