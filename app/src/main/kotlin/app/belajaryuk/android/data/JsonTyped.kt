package app.belajaryuk.android.data

import org.json.JSONException
import org.json.JSONObject

// Read with get and type-checked, as in Codec: getString and getInt coerce.
internal inline fun <reified T> typed(o: JSONObject, key: String): T =
    o.get(key) as? T ?: throw JSONException("$key must be ${T::class.simpleName}")
