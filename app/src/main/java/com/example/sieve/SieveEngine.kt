package com.example.sieve

import kotlin.math.abs

object SieveEngine {

    /**
     * Examines a rolling queue of 50 ticks, compiling frequencies, parity indexes,
     * starvation lifecycles, and outputting actionable high-conviction signals.
     */
    fun analyzeTicks(indexId: String, ticks: List<TickData>, cushionOriginal: Int = 2): SieveMetrics {
        val total = ticks.size
        val cushion = cushionOriginal.coerceIn(1, 3)
        if (total == 0) {
            return SieveMetrics(
                indexId = indexId,
                totalTicks = 0,
                evenPercentage = 50.0,
                oddPercentage = 50.0,
                isEvenDominant = true,
                frequencies = emptyMap(),
                starvedDigits = emptyList(),
                starvedEvenGaps = emptyList(),
                starvedOddGaps = emptyList(),
                accumulationTensionScore = 0.0,
                frictionRatio = 1.0,
                phase = SievePhase.ROTATIONAL,
                candidatePool = emptyList(),
                span = 0,
                recommendation = null
            )
        }

        // 1. Compile Frequencies 0..9
        val freqs = mutableMapOf<Int, Int>().apply {
            for (i in 0..9) this[i] = 0
        }
        for (tick in ticks) {
            val d = tick.digit
            freqs[d] = (freqs[d] ?: 0) + 1
        }

        // 2. Parity Volume baseline
        val evenCount = (0..9 step 2).sumOf { freqs[it] ?: 0 }
        val oddCount = (1..9 step 2).sumOf { freqs[it] ?: 0 }
        
        val evenPercentage = (evenCount.toDouble() / total) * 100.0
        val oddPercentage = (oddCount.toDouble() / total) * 100.0
        val isEvenDominant = evenPercentage >= 50.0

        // 3. Deep Starvation (frequency < 3)
        val starvedEvens = (0..9 step 2).filter { (freqs[it] ?: 0) < 3 }
        val starvedOdds = (1..9 step 2).filter { (freqs[it] ?: 0) < 3 }
        val starvedTotal = starvedEvens + starvedOdds

        // 4. Accumulation Tension Score & Focus Counter-Side Space
        // Median baseline is 5 (since 50 total ticks / 10 digits = 5 fits uniform distribution)
        val counterParityList = if (isEvenDominant) starvedOdds else starvedEvens
        val tensionScore = counterParityList.sumOf { digit ->
            val freq = freqs[digit] ?: 0
            val deficiency = 5.0 - freq
            // Non-linear weight: a colder starving digit adds more potential tension energy
            deficiency * (1.0 + deficiency / 2.0)
        }

        // 5. Structural Friction Ratio (Rf = Starved Dominant / Starved Counter)
        val starvedDominantCount = if (isEvenDominant) starvedEvens.size else starvedOdds.size
        val starvedCounterCount = if (isEvenDominant) starvedOdds.size else starvedEvens.size
        
        val frictionRatio = if (starvedCounterCount == 0) {
            if (starvedDominantCount > 0) 9.99 else 1.0
        } else {
            starvedDominantCount.toDouble() / starvedCounterCount.toDouble()
        }

        // 6. State Lifecycle Mapping
        val phase = if (isEvenDominant) {
            when {
                starvedOdds.size >= 3 && starvedEvens.size <= 1 -> SievePhase.ODD_STARTING
                oddPercentage in 50.0..52.0 -> SievePhase.ODD_ACTIVE
                starvedOdds.size <= 1 && starvedEvens.size >= 2 -> SievePhase.ODD_ENDING
                else -> SievePhase.ROTATIONAL
            }
        } else {
            when {
                starvedEvens.size >= 3 && starvedOdds.size <= 1 -> SievePhase.EVEN_STARTING
                evenPercentage in 50.0..52.0 -> SievePhase.EVEN_ACTIVE
                starvedEvens.size <= 1 && starvedOdds.size >= 2 -> SievePhase.EVEN_ENDING
                else -> SievePhase.ROTATIONAL
            }
        }

        // 7. Strict 3-Digit Sieve Protocol Candidate Extraction
        // Sort counter digits by frequency to grab the coldest
        val counterDigitsSorted = (if (isEvenDominant) (1..9 step 2) else (0..8 step 2))
            .sortedWith(compareBy({ freqs[it] ?: 0 }, { it }))

        val digit1 = counterDigitsSorted.getOrElse(0) { if (isEvenDominant) 1 else 0 } // Primary Anchor
        val digit2 = counterDigitsSorted.getOrElse(1) { if (isEvenDominant) 3 else 2 } // Volatility Boundary

        // Coldest trend guard from the dominant side
        val dominantDigitsSorted = (if (isEvenDominant) (0..8 step 2) else (1..9 step 2))
            .sortedWith(compareBy({ freqs[it] ?: 0 }, { it }))
        val digit3 = dominantDigitsSorted.getOrElse(0) { if (isEvenDominant) 0 else 1 } // Trend Noise Guard

        val candidates = listOf(digit1, digit2, digit3)
        val minDigit = candidates.minOrNull() ?: 0
        val maxDigit = candidates.maxOrNull() ?: 9
        val span = maxDigit - minDigit

        // 8. Strategy Compiler Routing
        var recommendation: TradingSignal? = null

        if (span <= 4) {
            // Safe cushioned trends
            when (digit1) {
                0, 1, 2, 3 -> {
                    // Lows Division Lock -> DIGITUNDER
                    val barrierValue = maxDigit + cushion
                    if (barrierValue in 0..9) {
                        recommendation = TradingSignal(
                            indexId = indexId,
                            contractType = "DIGITUNDER",
                            anchorDigit = digit1,
                            barrier = barrierValue.toString(),
                            calculationDetails = "Anchor $digit1 is LOWS. Span $span <= 4. Barrier = Max($maxDigit) + $cushion."
                        )
                    } else {
                        // Boundary overflow fallback routes to sniper DIFF
                        recommendation = compileSniperSignal(indexId, digit1, candidates)
                    }
                }
                7, 8, 9 -> {
                    // Highs Division Lock -> DIGITOVER
                    val barrierValue = minDigit - cushion
                    if (barrierValue in 0..9) {
                        recommendation = TradingSignal(
                            indexId = indexId,
                            contractType = "DIGITOVER",
                            anchorDigit = digit1,
                            barrier = barrierValue.toString(),
                            calculationDetails = "Anchor $digit1 is HIGHS. Span $span <= 4. Barrier = Min($minDigit) - $cushion."
                        )
                    } else {
                        // Boundary overflow fallback routes to sniper DIFF
                        recommendation = compileSniperSignal(indexId, digit1, candidates)
                    }
                }
                4, 5, 6 -> {
                    // --- The Spring Elasticity Matrix & Core Rule ---
                    val totalTicks = ticks.size
                    val recentSize = 15
                    val recentTicks = ticks.takeLast(recentSize)
                    val olderTicks = ticks.dropLast(recentTicks.size)

                    val recentEvensCount = recentTicks.count { it.digit % 2 == 0 }
                    val recentOddsCount = recentTicks.size - recentEvensCount
                    val olderEvensCount = olderTicks.count { it.digit % 2 == 0 }
                    val olderOddsCount = olderTicks.size - olderEvensCount

                    val recentEvenRatio = if (recentTicks.isNotEmpty()) recentEvensCount.toDouble() / recentTicks.size else 0.5
                    val olderEvenRatio = if (olderTicks.isNotEmpty()) olderEvensCount.toDouble() / olderTicks.size else 0.5

                    val isSwitchingToEven = recentEvenRatio > olderEvenRatio
                    val isSwitchingToOdd = (1.0 - recentEvenRatio) > (1.0 - olderEvenRatio)

                    val overallOddsAreMany = oddPercentage > 50.0
                    val overallEvensAreMany = evenPercentage > 50.0

                    val (targetParity, explanation) = when {
                        isSwitchingToEven && overallOddsAreMany -> {
                            "DIGITODD" to "Switching to Even with overall Odds dominant. High accumulative tension -> Snaps back to ODD."
                        }
                        isSwitchingToOdd && overallEvensAreMany -> {
                            "DIGITEVEN" to "Switching to Odd with overall Evens dominant. High accumulative tension -> Snaps back to EVEN."
                        }
                        else -> {
                            val fallBackParity = if (isEvenDominant) "DIGITODD" else "DIGITEVEN"
                            fallBackParity to "Parity rotation channel active. Expected counter reversion: $fallBackParity."
                        }
                    }

                    recommendation = TradingSignal(
                        indexId = indexId,
                        contractType = targetParity,
                        anchorDigit = digit1,
                        barrier = "N/A",
                        calculationDetails = "Anchor $digit1 is MIDS. $explanation"
                    )
                }
            }
        } else {
            // Volatile high dispersion zone -> Deploy High-Span Sniper Pivot
            recommendation = compileSniperSignal(indexId, digit1, candidates)
        }

        return SieveMetrics(
            indexId = indexId,
            totalTicks = total,
            evenPercentage = evenPercentage,
            oddPercentage = oddPercentage,
            isEvenDominant = isEvenDominant,
            frequencies = freqs,
            starvedDigits = starvedTotal,
            starvedEvenGaps = starvedEvens,
            starvedOddGaps = starvedOdds,
            accumulationTensionScore = tensionScore,
            frictionRatio = frictionRatio,
            phase = phase,
            candidatePool = candidates,
            span = span,
            recommendation = recommendation
        )
    }

    private fun compileSniperSignal(indexId: String, anchor: Int, candidates: List<Int>): TradingSignal {
        // Evaluate digits 0..9 outside of the candidate pool, maximizing distance to the primary anchor
        val candidatesSet = candidates.toSet()
        val bestSniper = (0..9)
            .filter { it !in candidatesSet }
            .maxByOrNull { abs(it - anchor) } ?: 0

        return TradingSignal(
            indexId = indexId,
            contractType = "DIGITDIFF",
            anchorDigit = anchor,
            barrier = bestSniper.toString(),
            calculationDetails = "Span > 4 or barrier overflow. Sniper Pivot DIGITDIFF selected targeting furthest cold $bestSniper."
        )
    }
}
