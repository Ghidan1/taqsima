package com.ahmed.taqsima.data

// ---------------------------------------------------------------------------
// Manual teams (أدخل الفرق بنفسي) — Ahmed builds the teams himself instead
// of the random split. Teams are plain name lists; sizes may be unequal.
// A player can never be in two teams at once.
// ---------------------------------------------------------------------------

/** Index of the team containing [name], or -1 if not assigned anywhere. */
fun manualTeamOf(teams: List<List<String>>, name: String): Int {
    val clean = name.trim()
    return teams.indexOfFirst { team -> team.any { it.trim() == clean } }
}

/**
 * Add [name] to team [teamIndex]. Returns the updated teams, or null when
 * the name is blank, the team index is invalid, or the player is already
 * in some team (duplicate across teams is never allowed).
 */
fun manualAssign(
    teams: List<List<String>>,
    name: String,
    teamIndex: Int,
): List<List<String>>? {
    val clean = name.trim()
    if (clean.isEmpty() || teamIndex !in teams.indices) return null
    if (manualTeamOf(teams, clean) >= 0) return null
    return teams.mapIndexed { i, team -> if (i == teamIndex) team + clean else team }
}

/** Remove [name] from whichever team holds them. No-op if not assigned. */
fun manualRemove(teams: List<List<String>>, name: String): List<List<String>> {
    val clean = name.trim()
    return teams.map { team -> team.filter { it.trim() != clean } }
}

/**
 * Move [name] to team [toTeamIndex] (from wherever they are, or from
 * unassigned). Returns null on blank name / invalid team. Moving within
 * the same team keeps the order unchanged.
 */
fun manualMove(
    teams: List<List<String>>,
    name: String,
    toTeamIndex: Int,
): List<List<String>>? {
    val clean = name.trim()
    if (clean.isEmpty() || toTeamIndex !in teams.indices) return null
    if (manualTeamOf(teams, clean) == toTeamIndex) return teams
    return manualAssign(manualRemove(teams, clean), clean, toTeamIndex)
}

/** Present players not assigned to any manual team yet, in present order. */
fun manualUnassigned(
    presentNames: List<String>,
    teams: List<List<String>>,
): List<String> {
    val assigned = teams.flatten().map { it.trim() }.toSet()
    return presentNames.map { it.trim() }.filter { it.isNotEmpty() && it !in assigned }
}

/**
 * Resize to [count] teams (2..4): extra teams are dropped (their players
 * become unassigned), missing teams are padded empty.
 */
fun manualResize(teams: List<List<String>>, count: Int): List<List<String>> {
    val n = count.coerceIn(2, 4)
    return List(n) { i -> teams.getOrElse(i) { emptyList() } }
}

// Persistence: teams joined by \u001D, names by \u001E. Empty teams survive
// the round-trip because Kotlin's split keeps empty segments.
private const val TEAM_SEP = "\u001D"
private const val MANUAL_NAME_SEP = "\u001E"

fun encodeManualTeams(teams: List<List<String>>): String =
    teams.joinToString(TEAM_SEP) { it.joinToString(MANUAL_NAME_SEP) }

fun decodeManualTeams(raw: String, teamCount: Int): List<List<String>> {
    if (raw.isEmpty()) return List(teamCount.coerceIn(2, 4)) { emptyList() }
    val teams = raw.split(TEAM_SEP).map { segment ->
        segment.split(MANUAL_NAME_SEP).map { it.trim() }.filter { it.isNotEmpty() }
    }
    // Defensive: a name stored twice keeps only its first team.
    val seen = mutableSetOf<String>()
    val deduped = teams.map { team -> team.filter { seen.add(it) } }
    return manualResize(deduped, teamCount)
}
