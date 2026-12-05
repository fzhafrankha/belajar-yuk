package app.belajaryuk.android.sound

import app.belajaryuk.core.AudioPick

internal data class PickChange(val picks: List<AudioPick>, val refused: List<AudioPick>)

/** Keeps order; a uri already there is not added again; past [limit] goes to refused. */
internal fun addPicks(current: List<AudioPick>, added: List<AudioPick>, limit: Int): PickChange {
    val fresh = added.distinctBy { it.uri }.filter { new -> current.none { it.uri == new.uri } }
    val room = (limit - current.size).coerceAtLeast(0)
    return PickChange(current + fresh.take(room), fresh.drop(room))
}

/** Persisted grants that no pick uses any more. */
internal fun grantsToRelease(persisted: List<String>, picks: List<AudioPick>): List<String> =
    persisted - picks.map { it.uri }.toSet()
