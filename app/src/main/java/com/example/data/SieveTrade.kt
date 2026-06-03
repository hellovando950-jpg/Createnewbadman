package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sieve_trades")
data class SieveTrade(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val indexId: String,          // e.g., "1HZ10V" (V10), "1HZ100V" (V100)
    val contractType: String,      // e.g., "DIGITUNDER", "DIGITOVER", "DIGITDIFF", "DIGITEVEN", "DIGITODD"
    val anchorDigit: Int,          // primary coldest starved digit (Anchor)
    val barrier: String,           // dynamic barrier parameter
    val calculatedSpan: Int,       // Span = maxDigit - minDigit
    val frictionRatio: Double,     // Rf ratio
    val accumulationScore: Double, // local accumulation tension score
    val lifecyclePhase: String,   // ODD_STARTING, etc.
    val signalTimestamp: Long,     // UTC epoch ms when trade triggered
    val rtt: Long,                 // network round-trip time in ms
    val isPaper: Boolean,          // true if locally simulates purchase against live ticks
    val startingPrice: Double,     // entry price
    val endingPrice: Double = 0.0,
    val result: String = "PENDING" // WIN, LOSS, PENDING
)
