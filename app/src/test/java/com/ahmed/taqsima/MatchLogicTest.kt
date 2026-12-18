package com.ahmed.taqsima

import com.ahmed.taqsima.data.PayerState
import com.ahmed.taqsima.data.Rotation
import com.ahmed.taqsima.data.TeamPlayer
import com.ahmed.taqsima.data.computeShares
import com.ahmed.taqsima.data.decodeMatchRecord
import com.ahmed.taqsima.data.encodeMatchRecord
import com.ahmed.taqsima.data.MatchRecord
import com.ahmed.taqsima.data.generateBalanced
import com.ahmed.taqsima.data.isThreeNil
import com.ahmed.taqsima.data.nextRotation
import com.ahmed.taqsima.data.summarizePayments
import com.ahmed.taqsima.data.decodeRoster
import com.ahmed.taqsima.data.distributePastedNames
import com.ahmed.taqsima.data.duplicatePlayerSlots
import com.ahmed.taqsima.data.encodeRoster
import com.ahmed.taqsima.data.decodeManualTeams
import com.ahmed.taqsima.data.encodeManualTeams
import com.ahmed.taqsima.data.manualAssign
import com.ahmed.taqsima.data.manualMove
import com.ahmed.taqsima.data.manualRemove
import com.ahmed.taqsima.data.manualResize
import com.ahmed.taqsima.data.manualTeamOf
import com.ahmed.taqsima.data.manualUnassigned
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

    @Test
    fun pasteBeyond12DropsNobody() {
        val names15 = (1..15).map { "لاعب$it" }
        val levels15 = distributePastedNames(names15)
        assertEquals(listOf(4, 4, 4, 3), levels15.map { it.size })
        assertEquals(names15.toSet(), levels15.flatten().toSet())

        val names18 = (1..18).map { "لاعب$it" }
        val levels18 = distributePastedNames(names18)
        assertEquals(listOf(5, 5, 4, 4), levels18.map { it.size })
        assertEquals(18, levels18.flatten().count { it.isNotBlank() })
        assertEquals(names18.toSet(), levels18.flatten().toSet())
    }

    @Test
    fun variableRosterRoundTrip() {
        val levels = listOf(
            listOf("أ", "ب", "ج", "د", "هـ"),
            listOf("و", "ز"),
            listOf("ح", "ط", "ي", "ك"),
            listOf("ل"),
        )
        assertEquals(levels, decodeRoster(encodeRoster(levels)))
    }

    @Test
    fun splitAndPaymentsBeyond12() {
        for (total in listOf(15, 18)) {
            val players = (0 until total).map { i ->
                TeamPlayer(name = "لاعب$i", levelIndex = i % 4)
            }
            val suggestions = generateBalanced(players, teamCount = 3, count = 3)
            assertTrue(suggestions.isNotEmpty())
            suggestions.forEach { teams ->
                assertEquals(total, teams.sumOf { it.size })
                assertEquals(total, teams.flatten().map { it.name }.distinct().size)
                val sizes = teams.map { it.size }
                assertTrue(sizes.max() - sizes.min() <= 1)
            }
            val payers = players.map { PayerState(it.name) }
            val summary = summarizePayments(60_000L, payers)
            assertEquals(total, summary.payerCount)
            assertEquals(60_000L, summary.results.sumOf { it.sharePiasters })
        }
    }

    @Test
    fun duplicatesDetectedAcrossLevels() {
        val levels = listOf(
            listOf("أحمد", "كريم", "عمر", "حسن"),
            listOf("أحمد", "سامي", "طارق"),
            listOf("يوسف", "خالد", "مصطفى"),
            listOf("علي", "حسين", "إبراهيم"),
        )
        assertEquals(setOf(0 to 0, 1 to 0), duplicatePlayerSlots(levels))
    }

    @Test
    fun manualAssignRejectsDuplicatesAcrossTeams() {
        var teams = listOf(emptyList<String>(), emptyList(), emptyList())
        teams = manualAssign(teams, "أحمد", 0)!!
        teams = manualAssign(teams, "كريم", 1)!!
        // Same player into another team (or the same team) is refused.
        assertEquals(null, manualAssign(teams, "أحمد", 1))
        assertEquals(null, manualAssign(teams, "أحمد", 0))
        assertEquals(null, manualAssign(teams, "  ", 2))
        assertEquals(null, manualAssign(teams, "عمر", 5))
        assertEquals(0, manualTeamOf(teams, "أحمد"))
        assertEquals(1, manualTeamOf(teams, "كريم"))
        assertEquals(-1, manualTeamOf(teams, "عمر"))
        // Unequal sizes are allowed.
        teams = manualAssign(teams, "عمر", 0)!!
        teams = manualAssign(teams, "حسن", 0)!!
        assertEquals(listOf(3, 1, 0), teams.map { it.size })
    }

    @Test
    fun manualMoveAndRemove() {
        var teams = listOf(listOf("أحمد", "عمر"), listOf("كريم"), emptyList())
        teams = manualMove(teams, "عمر", 2)!!
        assertEquals(listOf(listOf("أحمد"), listOf("كريم"), listOf("عمر")), teams)
        // Moving an unassigned player assigns them; same-team move is a no-op.
        teams = manualMove(teams, "حسن", 1)!!
        assertEquals(listOf("كريم", "حسن"), teams[1])
        assertEquals(teams, manualMove(teams, "حسن", 1))
        assertEquals(null, manualMove(teams, "حسن", 9))
        teams = manualRemove(teams, "كريم")
        assertEquals(listOf("حسن"), teams[1])
        assertEquals(-1, manualTeamOf(teams, "كريم"))
        // Nobody ends up in two teams after moves.
        val all = teams.flatten()
        assertEquals(all.size, all.distinct().size)
    }

    @Test
    fun manualUnassignedListsForgottenPresentPlayers() {
        val present = listOf("أحمد", "كريم", "عمر", "حسن", "سامي")
        val teams = listOf(listOf("أحمد", "عمر"), listOf("كريم"), emptyList())
        assertEquals(listOf("حسن", "سامي"), manualUnassigned(present, teams))
        val full = listOf(listOf("أحمد", "عمر", "حسن"), listOf("كريم", "سامي"))
        assertEquals(emptyList<String>(), manualUnassigned(present, full))
    }

    @Test
    fun manualResizeAndPersistenceRoundTrip() {
        val teams = listOf(listOf("أحمد"), listOf("كريم", "عمر"), listOf("حسن"))
        assertEquals(2, manualResize(teams, 2).size)
        assertEquals(listOf("أحمد"), manualResize(teams, 2)[0])
        assertEquals(4, manualResize(teams, 4).size)
        assertEquals(emptyList<String>(), manualResize(teams, 4)[3])
        // Round-trip keeps empty teams and player order.
        val withEmpty = listOf(listOf("أحمد", "عمر"), emptyList(), listOf("كريم"))
        assertEquals(withEmpty, decodeManualTeams(encodeManualTeams(withEmpty), 3))
        assertEquals(
            listOf(emptyList<String>(), emptyList()),
            decodeManualTeams("", 2),
        )
        // A duplicated stored name keeps only its first team.
        val dupRaw = encodeManualTeams(listOf(listOf("أحمد"), listOf("أحمد", "كريم")))
        assertEquals(
            listOf(listOf("أحمد"), listOf("كريم")),
            decodeManualTeams(dupRaw, 2),
        )
    }

    @Test
    fun threeNilEndsMatchButThreeOnePlaysOn() {
        assertTrue(isThreeNil(3, 0))
        assertTrue(isThreeNil(0, 3))
        assertTrue(!isThreeNil(3, 1))
        assertTrue(!isThreeNil(1, 3))
        assertTrue(!isThreeNil(2, 0))
        assertTrue(!isThreeNil(4, 0))
    }
}
