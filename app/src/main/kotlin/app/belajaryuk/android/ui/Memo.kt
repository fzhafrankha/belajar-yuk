package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Store
import java.time.LocalDate
import java.time.ZoneId

/** Remembers only the last key and value: [compute] runs again whenever the key differs (by ==) from the previous one. */
fun <K, V> memoizeLast(compute: (K) -> V): (K) -> V {
    var has = false
    var lastKey: K? = null
    var lastValue: V? = null
    return { key ->
        if (!has || lastKey != key) {
            lastValue = compute(key)
            lastKey = key
            has = true
        }
        @Suppress("UNCHECKED_CAST")
        lastValue as V
    }
}

/** What a dashboard depends on: the stored data as raw strings, the day and the zone. */
internal fun dashboardKey(store: Store, today: LocalDate, zone: ZoneId): List<Any?> = store.rawKey() + today + zone.id
