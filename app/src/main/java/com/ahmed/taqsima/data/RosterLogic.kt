package com.ahmed.taqsima.data

/** Encode a variable-size roster: levels by newline, names by unit separator. */
fun encodeRoster(levels: List<List<String>>): String =
    levels.joinToString("\n") { level ->
        level.joinToString("\u001F") { it.trim().replace("\n", " ").replace("\u001F", " ") }
    }

/** Decode [encodeRoster]; returns null when nothing usable is stored. */
fun decodeRoster(raw: String): List<List<String>>? {
    if (raw.isBlank()) return null
    val levels = raw.split("\n").map { line ->
        if (line.isEmpty()) emptyList() else line.split("\u001F")
    }
    if (levels.isEmpty()) return null
    // Always exactly 4 levels; extra stored lines fold into the last level.
    val out = MutableList(4) { mutableListOf<String>() }
    levels.forEachIndexed { i, names -> out[minOf(i, 3)].addAll(names) }
    return out.map { it.toList() }
}

/**
 * Distribute a pasted list over the 4 levels without dropping anyone:
 * the first 12 fill 3 per level in order (old behaviour), every extra name
 * is appended round-robin (level 1, 2, 3, 4, 1, ...). Each level keeps at
 * least 3 slots so the edit screen stays familiar.
 */
fun distributePastedNames(names: List<String>): List<List<String>> {
    val clean = names.map { it.trim() }.filter { it.isNotEmpty() }
    val levels = MutableList(4) { mutableListOf<String>() }
    clean.forEachIndexed { index, name ->
        if (index < 12) levels[index / 3].add(name)
        else levels[(index - 12) % 4].add(name)
    }
    return levels.map { level ->
        if (level.size >= 3) level.toList() else level + List(3 - level.size) { "" }
    }
}

/** (level, slot) pairs whose trimmed name repeats anywhere in the roster. */
fun duplicatePlayerSlots(levels: List<List<String>>): Set<Pair<Int, Int>> {
    val counts = levels.flatten().map { it.trim() }.filter { it.isNotEmpty() }
        .groupingBy { it }.eachCount()
    val result = mutableSetOf<Pair<Int, Int>>()
    levels.forEachIndexed { level, names ->
        names.forEachIndexed { slot, name ->
            val clean = name.trim()
            if (clean.isNotEmpty() && (counts[clean] ?: 0) > 1) result += level to slot
        }
    }
    return result
}
