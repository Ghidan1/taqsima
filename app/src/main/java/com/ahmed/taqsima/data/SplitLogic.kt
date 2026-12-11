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
