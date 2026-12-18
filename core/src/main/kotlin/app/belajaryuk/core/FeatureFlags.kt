package app.belajaryuk.core

/** One place to switch whole features on or off; screens and services read [CURRENT]. */
data class FeatureFlags(val sound: Boolean, val practiceQuestions: Boolean, val pictureNote: Boolean) {
    companion object {
        val CURRENT = FeatureFlags(sound = false, practiceQuestions = false, pictureNote = true)
    }
}
