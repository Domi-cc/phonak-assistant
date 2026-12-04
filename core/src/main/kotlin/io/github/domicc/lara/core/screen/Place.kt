package io.github.domicc.lara.core.screen

/**
 * The four places of the app, in the order of the menu at the foot of the screen. The number
 * is the address of a place: the menu shows it above the name, and the eyebrow of the place
 * carries it again.
 *
 * @param label the name in the menu
 * @param about what the place is for, the second half of its eyebrow
 */
enum class Place(val number: String, val label: String, val about: String) {
    /** The start screen: what Lara is doing, and what she says next. */
    LARA("01", "Lara", "Jetzt"),

    /** Everything that is spoken into the hearing aid unprompted, and how loud. */
    ANSAGEN("02", "Ansagen", "Ins Hörgerät"),

    /** What the app is connected to, and what it needs from Android. */
    EINSTELLUNGEN("03", "Einstellungen", "Geräte und Einrichtung"),

    /** The measuring instrument: starting by hand, counters, live test, journal. */
    DEBUG("04", "Debug", "Messen und prüfen"),
    ;

    /** "03 / Geräte und Einrichtung". The screen sets the capitals. */
    val eyebrow: String get() = "$number / $about"
}

/**
 * What a dot, a word or a line says about its subject apart from its text. The screen turns
 * it into a colour; a level is never the only carrier of a state.
 */
enum class Level {
    /** In order. */
    OK,

    /** Worth a look, nothing is broken: skipped, waiting, the hearing aid in its charger. */
    ATTENTION,

    /** Broken: the app cannot do its job. */
    FAULT,

    /** Not in use, neither good nor bad. */
    OFF,
}
