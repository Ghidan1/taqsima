package com.ahmed.taqsima

import com.ahmed.taqsima.data.PayerState
import com.ahmed.taqsima.data.Rotation
import com.ahmed.taqsima.data.TeamPlayer
import com.ahmed.taqsima.data.computeShares
import com.ahmed.taqsima.data.decodeMatchRecord
import com.ahmed.taqsima.data.encodeMatchRecord
import com.ahmed.taqsima.data.MatchRecord
import com.ahmed.taqsima.data.generateBalanced
import com.ahmed.taqsima.data.nextRotation
import com.ahmed.taqsima.data.summarizePayments
import com.ahmed.taqsima.data.totalPiasters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchLogicTest {

    @Test
    fun totalRateTimesExactHours() {
        // 300 EGP/hour x 1.5 hours = 450 EGP
        assertEquals(45_000L, totalPiasters(300.0, 1.5))
        // 250 x (2h + 30min) = 625 EGP
        assertEquals(62_500L, totalPiasters(250.0, 2.0, 30.0))
        assertEquals(0L, totalPiasters(0.0, 2.0))
    }

    @Test
    fun sharesSumExactlyWithRemainder() {
        val shares = computeShares(10_000L, 12) // 100 EGP / 12
        assertEquals(12, shares.size)
        assertEquals(10_000L, shares.sum())
        assertTrue(shares.max() - shares.min() <= 1L)
    }

    @Test
    fun excludedAndPartialPayments() {
        val payers = listOf(
            PayerState("أحمد", paidPiasters = 5_000),
            PayerState("كريم", paidPiasters = 2_000), // partial
            PayerState("ضيف", excluded = true),
            PayerState("عمر"), // owes all
        )
        val summary = summarizePayments(15_000L, payers) // 150 EGP / 3 payers = 50 each
        assertEquals(3, summary.payerCount)
        assertEquals(5_000L, summary.results[0].sharePiasters)
        assertEquals(0L, summary.results[0].owedPiasters)
        assertEquals(3_000L, summary.results[1].owedPiasters)
        assertEquals(0L, summary.results[2].sharePiasters)
        assertEquals(5_000L, summary.results[3].owedPiasters)
        assertEquals(7_000L, summary.collectedPiasters)
        assertEquals(8_000L, summary.remainingPiasters)
    }

    @Test
    fun winnerStaysRotation() {
        val start = Rotation(playingA = 0, playingB = 1, waiting = 2)
        val next = nextRotation(start, winner = 1)
        assertEquals(Rotation(playingA = 1, playingB = 2, waiting = 0), next)
        val next2 = nextRotation(next, winner = 2)
        assertEquals(Rotation(playingA = 2, playingB = 0, waiting = 1), next2)
    }

    @Test
    fun balancedSplitVariableCounts() {
        val players = (0 until 10).map { i ->
            TeamPlayer(name = "لاعب$i", levelIndex = i % 4)
        }
        val suggestions = generateBalanced(players, teamCount = 2, count = 3)
        assertEquals(3, suggestions.size)
        suggestions.forEach { teams ->
            assertEquals(2, teams.size)
            assertEquals(10, teams.sumOf { it.size })
            val sizes = teams.map { it.size }
            assertTrue(sizes.max() - sizes.min() <= 1)
        }
    }

    @Test
    fun constraintsRespected() {
        val players = (0 until 12).map { i ->
            TeamPlayer(name = "لاعب$i", levelIndex = i / 3)
        }
        val suggestions = generateBalanced(
            players,
            teamCount = 3,
            count = 3,
            together = setOf("لاعب0" to "لاعب11"),
            apart = setOf("لاعب1" to "لاعب2"),
        )
        suggestions.forEach { teams ->
            fun teamOf(name: String) = teams.indexOfFirst { t -> t.any { it.name == name } }
            assertEquals(teamOf("لاعب0"), teamOf("لاعب11"))
            assertTrue(teamOf("لاعب1") != teamOf("لاعب2"))
        }
    }

    @Test
    fun matchRecordRoundTrip() {
        val record = MatchRecord(
            timestampMs = 123456789L,
            teamA = listOf("أحمد", "كريم"),
            teamB = listOf("عمر", "حسن"),
            scoreA = 3,
            scoreB = 2,
            winnerTeamNames = listOf("أحمد", "كريم"),
            mvp = "أحمد",
            paymentNote = "الإجمالي 450",
        )
        assertEquals(record, decodeMatchRecord(encodeMatchRecord(record)))
    }
}
