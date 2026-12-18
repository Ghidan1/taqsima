package com.ahmed.taqsima.data

/** One player inside a team, with the level they came from. */
data class TeamPlayer(val name: String, val levelIndex: Int)

/** A suggestion = 3 teams; each team = 4 players, one per level. */
typealias Suggestion = List<List<TeamPlayer>>

/**
 * Generates [count] DIFFERENT suggested splits.
 * Per suggestion: shuffle the 3 players inside each level independently,
 * then team 1 gets the 1st player of every level, team 2 the 2nd,
 * team 3 the 3rd — so every team has exactly one player per level and
 * the teams are balanced.
 * Two suggestions that only permute the team labels count as the same
 * split (canonical signature), so all returned suggestions are truly distinct.
 */
fun generateSuggestions(
    levels: List<List<String>>,
    count: Int = 3,
): List<Suggestion> {
    require(levels.size == 4 && levels.all { it.size == 3 }) {
        "Taqsima needs exactly 4 levels of 3 players"
    }
    // Structural dedupe key: a set of teams, each team a sorted list of
    // (levelIndex, name) pairs — no string joining, so names containing
    // commas/pipes can never make two different splits collide.
    val seen = mutableSetOf<Set<List<Pair<Int, String>>>>()
    val out = mutableListOf<Suggestion>()
    var guard = 0
    while (out.size < count && guard < 500) {
        guard++
        val shuffled = levels.map { it.shuffled() }
        val teams: Suggestion = (0..2).map { t ->
            (0..3).map { l -> TeamPlayer(shuffled[l][t], l) }
        }
        val key = teams
            .map { team ->
                team.map { it.levelIndex to it.name }
                    .sortedWith(compareBy({ it.first }, { it.second }))
            }
            .toSet()
        if (seen.add(key)) out.add(teams)
    }
    return out
}

/** Formatted Arabic text for sharing one suggestion (e.g. to WhatsApp). */
fun formatSuggestionText(
    suggestion: Suggestion,
    index: Int,
    levelNames: List<String>,
): String {
    val sb = StringBuilder()
    sb.append("تقسيمة — الاقتراح ${index + 1}\n")
    suggestion.forEachIndexed { teamIdx, team ->
        sb.append("\nفرقة ${teamIdx + 1}: ")
        sb.append(team.joinToString("، ") { "${it.name} (${levelNames.getOrElse(it.levelIndex) { "" }})" })
    }
    sb.append("\n\nمن تطبيق تقسيمة")
    return sb.toString()
}

/** Rating points per level: level 1 strongest. */
fun ratingOf(levelIndex: Int): Int = (4 - levelIndex).coerceIn(1, 4)

/** Team strength score 0..100 from average player rating. */
fun teamStrength(team: List<TeamPlayer>): Int {
    if (team.isEmpty()) return 0
    val avg = team.sumOf { ratingOf(it.levelIndex) }.toDouble() / team.size
    return kotlin.math.round(avg / 4.0 * 100.0).toInt()
}

/**
 * General balanced split for a variable player count and 2..4 teams.
 * Randomised greedy assignment (strongest first, into the currently weakest
 * team with room), scored on strength balance + together/apart constraint
 * violations; the best distinct candidates win. Constraints are honoured
 * whenever a satisfying assignment is found in the search budget.
 */
fun generateBalanced(
    players: List<TeamPlayer>,
    teamCount: Int,
    count: Int = 3,
    together: Set<Pair<String, String>> = emptySet(),
    apart: Set<Pair<String, String>> = emptySet(),
): List<Suggestion> {
    if (players.size < teamCount || teamCount < 2) return emptyList()
    val maxSize = (players.size + teamCount - 1) / teamCount
    val minSize = players.size / teamCount

    fun violations(teams: List<List<TeamPlayer>>): Int {
        fun teamOf(name: String) = teams.indexOfFirst { t -> t.any { it.name == name } }
        var v = 0
        together.forEach { (a, b) ->
            val ta = teamOf(a); val tb = teamOf(b)
            if (ta >= 0 && tb >= 0 && ta != tb) v++
        }
        apart.forEach { (a, b) ->
            val ta = teamOf(a); val tb = teamOf(b)
            if (ta >= 0 && ta == tb) v++
        }
        return v
    }

    fun score(teams: List<List<TeamPlayer>>): Double {
        val strengths = teams.map { t -> t.sumOf { ratingOf(it.levelIndex) }.toDouble() }
        val avg = strengths.average()
        val variance = strengths.sumOf { (it - avg) * (it - avg) }
        val sizePenalty = teams.sumOf { t ->
            val d = t.size - minSize
            if (d < 0 || t.size > maxSize) 100.0 else 0.0
        }
        return violations(teams) * 10000.0 + variance + sizePenalty
    }

    val candidates = mutableListOf<Pair<Double, Suggestion>>()
    val seen = mutableSetOf<Set<Set<String>>>()
    repeat(600) {
        val ordered = players
            .groupBy { it.levelIndex }
            .entries.sortedBy { it.key }
            .flatMap { it.value.shuffled() }
        val teams = MutableList(teamCount) { mutableListOf<TeamPlayer>() }
        // Together-pairs first as units when possible: place the first member,
        // the partner is steered to the same team by the scoring search.
        for (player in ordered) {
            val partnerTeam = together.firstOrNull { it.first == player.name || it.second == player.name }
                ?.let { pair ->
                    val other = if (pair.first == player.name) pair.second else pair.first
                    teams.indexOfFirst { t -> t.any { it.name == other } }
                }?.takeIf { it >= 0 }
            val apartTeams = apart
                .filter { it.first == player.name || it.second == player.name }
                .map { pair ->
                    val other = if (pair.first == player.name) pair.second else pair.first
                    teams.indexOfFirst { t -> t.any { it.name == other } }
                }.filter { it >= 0 }.toSet()
            val eligible = teams.indices.filter { teams[it].size < maxSize }
            val target = when {
                partnerTeam != null && partnerTeam in eligible &&
                    kotlin.random.Random.nextFloat() < 0.9f -> partnerTeam
                else -> eligible
                    .filter { it !in apartTeams || kotlin.random.Random.nextFloat() < 0.1f }
                    .ifEmpty { eligible }
                    .minByOrNull { t ->
                        teams[t].sumOf { ratingOf(it.levelIndex) } +
                            kotlin.random.Random.nextDouble(0.0, 1.5)
                    } ?: eligible.first()
            }
            teams[target].add(player)
        }
        val suggestion: Suggestion = teams.map { it.toList() }
        val key = suggestion.map { t -> t.map { it.name }.toSet() }.toSet()
        if (seen.add(key)) candidates.add(score(suggestion) to suggestion)
    }
    return candidates.sortedBy { it.first }.take(count).map { it.second }
}
