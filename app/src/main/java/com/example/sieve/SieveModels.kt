package com.example.sieve

import com.example.data.SieveTrade

/**
 * Represents a single tick price data point.
 */
data class TickData(
    val quote: String,
    val doubleValue: Double,
    val digit: Int,
    val timestamp: Long
)

/**
 * Summary of calculated digital metrics for a given lookback window.
 */
data class SieveMetrics(
    val indexId: String,
    val totalTicks: Int,
    val evenPercentage: Double,
    val oddPercentage: Double,
    val isEvenDominant: Boolean,
    val frequencies: Map<Int, Int>, // digit 0-9 -> frequency
    val starvedDigits: List<Int>,   // frequency < 3
    val starvedEvenGaps: List<Int>,
    val starvedOddGaps: List<Int>,
    val accumulationTensionScore: Double,
    val frictionRatio: Double,
    val phase: SievePhase,
    val candidatePool: List<Int>,   // Primary Anchor, Boundary, local Trend guard
    val span: Int,
    val recommendation: TradingSignal?
)

enum class SievePhase {
    ODD_STARTING,
    ODD_ACTIVE,
    ODD_ENDING,
    EVEN_STARTING,
    EVEN_ACTIVE,
    EVEN_ENDING,
    ROTATIONAL;

    fun isStarting(): Boolean {
        return this == ODD_STARTING || this == EVEN_STARTING
    }
}

/**
 * Output recommendations mapped out by the Strategy Compiler.
 */
data class TradingSignal(
    val indexId: String,
    val contractType: String,      // DIGITUNDER, DIGITOVER, DIGITEVEN, DIGITODD, DIGITDIFF
    val anchorDigit: Int,
    val barrier: String,           // dynamic barrier parameter or sniper target
    val calculationDetails: String,
    val timestamp: Long = System.currentTimeMillis()
)
