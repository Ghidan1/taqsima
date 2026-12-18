package com.ahmed.taqsima.data

import kotlin.math.roundToLong

// ---------------------------------------------------------------------------
// Payments (حساب الملعب) — all money in piasters (Long) to avoid float drift.
// ---------------------------------------------------------------------------

/** Total pitch cost in piasters: hourly rate (EGP) x exact hours played. */
fun totalPiasters(rateEgpPerHour: Double, hours: Double, extraMinutes: Double = 0.0): Long {
    if (rateEgpPerHour <= 0.0) return 0L
    val totalHours = (hours + extraMinutes / 60.0).coerceAtLeast(0.0)
    return (rateEgpPerHour * totalHours * 100.0).roundToLong()
}

/**
 * Split [totalPiasters] among [payerCount] people so the shares sum EXACTLY
 * to the total: everyone gets the floor share, the leftover piasters go one
 * each to the first payers.
 */
fun computeShares(totalPiasters: Long, payerCount: Int): List<Long> {
    if (payerCount <= 0) return emptyList()
    if (totalPiasters <= 0L) return List(payerCount) { 0L }
    val base = totalPiasters / payerCount
    val remainder = (totalPiasters % payerCount).toInt()
    return List(payerCount) { i -> base + if (i < remainder) 1L else 0L }
}

/** One person's payment state. [paidPiasters] allows partial payments. */
data class PayerState(
    val name: String,
    val excluded: Boolean = false,
    val paidPiasters: Long = 0L,
)

/** Per-person result after applying exclusions and partial payments. */
data class PayerResult(
    val name: String,
    val excluded: Boolean,
    val sharePiasters: Long,
    val paidPiasters: Long,
) {
    val owedPiasters: Long get() = (sharePiasters - paidPiasters).coerceAtLeast(0L)
    val isSettled: Boolean get() = excluded || owedPiasters == 0L
}

data class PaymentSummary(
    val totalPiasters: Long,
    val results: List<PayerResult>,
) {
    val collectedPiasters: Long get() = results.sumOf { it.paidPiasters }
    val remainingPiasters: Long get() = results.sumOf { it.owedPiasters }
    val payerCount: Int get() = results.count { !it.excluded }
}

/** Apply exclusions (share = 0) and partial payments to a payer list. */
fun summarizePayments(totalPiasters: Long, payers: List<PayerState>): PaymentSummary {
    val active = payers.filter { !it.excluded }
    val shares = computeShares(totalPiasters, active.size)
    var shareIdx = 0
    val results = payers.map { payer ->
        if (payer.excluded) {
            PayerResult(payer.name, excluded = true, sharePiasters = 0L, paidPiasters = 0L)
        } else {
            PayerResult(
                name = payer.name,
                excluded = false,
                sharePiasters = shares[shareIdx++],
                paidPiasters = payer.paidPiasters.coerceAtLeast(0L),
            )
        }
    }
    return PaymentSummary(totalPiasters = totalPiasters, results = results)
}

/** "125" / "125.50" style formatting from piasters, no trailing zeros. */
fun formatEgp(piasters: Long): String {
    val sign = if (piasters < 0) "-" else ""
    val abs = kotlin.math.abs(piasters)
    val pounds = abs / 100
    val rest = (abs % 100).toInt()
    return when {
        rest == 0 -> "$sign$pounds"
        rest % 10 == 0 -> "$sign$pounds.${rest / 10}"
        else -> "$sign$pounds.${rest.toString().padStart(2, '0')}"
    }
}

/** Parse an EGP amount typed by the user ("50", "50.5", "٥٠") into piasters. */
fun parseEgpToPiasters(text: String): Long {
    val normalized = text.trim()
        .map { ch -> if (ch in '٠'..'٩') ('0' + (ch - '٠')) else ch }
        .joinToString("")
        .replace(',', '.')
    val value = normalized.toDoubleOrNull() ?: return 0L
    return (value * 100.0).roundToLong().coerceAtLeast(0L)
}

/** Parse a decimal number accepting Arabic-Indic digits and comma decimal. */
fun parseDecimal(text: String): Double {
    val normalized = text.trim()
        .map { ch -> if (ch in '٠'..'٩') ('0' + (ch - '٠')) else ch }
        .joinToString("")
        .replace(',', '.')
    return normalized.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
}

/** Arabic share text: who paid, who still owes and how much. */
fun formatPaymentText(summary: PaymentSummary, rateEgp: Double, hoursLabel: String): String {
    val sb = StringBuilder()
    sb.append("حساب الملعب\n")
    sb.append("سعر الساعة: ${formatEgp((rateEgp * 100).roundToLong())} جنيه — لعبنا $hoursLabel\n")
    sb.append("الإجمالي: ${formatEgp(summary.totalPiasters)} جنيه على ${summary.payerCount} فرد\n")
    val settled = summary.results.filter { !it.excluded && it.isSettled }
    val owing = summary.results.filter { !it.excluded && !it.isSettled }
    if (settled.isNotEmpty()) {
        sb.append("\nدفع ✅: ")
        sb.append(settled.joinToString("، ") { it.name })
    }
    if (owing.isNotEmpty()) {
        sb.append("\nلسه عليه ⏳:\n")
        owing.forEach { sb.append("- ${it.name}: ${formatEgp(it.owedPiasters)} جنيه\n") }
    }
    sb.append("\nاتجمع: ${formatEgp(summary.collectedPiasters)} — الباقي: ${formatEgp(summary.remainingPiasters)} جنيه")
    sb.append("\n\nمن تطبيق تقسيمة")
    return sb.toString()
}

// ---------------------------------------------------------------------------
// Winner-stays rotation for 3 teams.
// ---------------------------------------------------------------------------

data class Rotation(val playingA: Int, val playingB: Int, val waiting: Int)

/**
 * After a match, the winner stays on, the loser rotates out and the waiting
 * team comes in. [winner] must be one of the two playing teams.
 */
fun nextRotation(current: Rotation, winner: Int): Rotation {
    require(winner == current.playingA || winner == current.playingB) {
        "Winner must be one of the playing teams"
    }
    val loser = if (winner == current.playingA) current.playingB else current.playingA
    return Rotation(playingA = winner, playingB = current.waiting, waiting = loser)
}

// ---------------------------------------------------------------------------
// History records (saved matches), encoded for SharedPreferences storage.
// ---------------------------------------------------------------------------

data class MatchRecord(
    val timestampMs: Long,
    val teamA: List<String>,
    val teamB: List<String>,
    val scoreA: Int,
    val scoreB: Int,
    val winnerTeamNames: List<String>,
    val mvp: String = "",
    val paymentNote: String = "",
)

private const val FIELD = "\u001F"
private const val NAME_SEP = "\u001E"

fun encodeMatchRecord(record: MatchRecord): String = listOf(
    record.timestampMs.toString(),
    record.teamA.joinToString(NAME_SEP),
    record.teamB.joinToString(NAME_SEP),
    record.scoreA.toString(),
    record.scoreB.toString(),
    record.winnerTeamNames.joinToString(NAME_SEP),
    record.mvp,
    record.paymentNote,
).joinToString(FIELD)

fun decodeMatchRecord(line: String): MatchRecord? {
    val parts = line.split(FIELD)
    if (parts.size < 6) return null
    fun names(s: String): List<String> =
        if (s.isEmpty()) emptyList() else s.split(NAME_SEP)
    return MatchRecord(
        timestampMs = parts[0].toLongOrNull() ?: return null,
        teamA = names(parts[1]),
        teamB = names(parts[2]),
        scoreA = parts[3].toIntOrNull() ?: 0,
        scoreB = parts[4].toIntOrNull() ?: 0,
        winnerTeamNames = names(parts[5]),
        mvp = parts.getOrElse(6) { "" },
        paymentNote = parts.getOrElse(7) { "" },
    )
}

/** MVP tally across saved matches, most votes first. */
fun mvpTally(records: List<MatchRecord>): List<Pair<String, Int>> =
    records.map { it.mvp }.filter { it.isNotBlank() }
        .groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }
        .map { it.key to it.value }

/** Ahmed's house rule: a 3-0 lead ends the match immediately. 3-1 plays on. */
fun isThreeNil(scoreA: Int, scoreB: Int): Boolean =
    (scoreA == 3 && scoreB == 0) || (scoreA == 0 && scoreB == 3)
