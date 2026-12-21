package com.github.ahatem.qtranslate.core.history

internal data class HistorySelection(val index: Int, val snapshot: HistorySnapshot?)

internal fun previousHistory(history: List<HistorySnapshot>, index: Int): HistorySelection? =
    if (index > 0) HistorySelection(index - 1, history[index - 1]) else null

internal fun nextHistory(history: List<HistorySnapshot>, index: Int): HistorySelection? =
    if (index < history.size) {
        val next = index + 1
        HistorySelection(next, history.getOrNull(next))
    } else null

internal fun restoredHistoryIndex(history: List<HistorySnapshot>, index: Int, snapshot: HistorySnapshot): Int =
    history.indexOf(snapshot).let { if (it >= 0) it + 1 else index }

internal data class HistoryRemoval(val history: List<HistorySnapshot>, val index: Int)

/**
 * Removes the first entry equal to [snapshot], keeping the cursor on the same neighbour: an entry
 * removed from before the cursor shifts it back by one. Null when [snapshot] is not in [history].
 */
internal fun removeHistoryEntry(history: List<HistorySnapshot>, index: Int, snapshot: HistorySnapshot): HistoryRemoval? {
    val position = history.indexOf(snapshot)
    if (position < 0) return null
    val remaining = history.filterIndexed { i, _ -> i != position }
    val shifted = if (position < index) index - 1 else index
    return HistoryRemoval(remaining, shifted.coerceIn(0, remaining.size))
}
