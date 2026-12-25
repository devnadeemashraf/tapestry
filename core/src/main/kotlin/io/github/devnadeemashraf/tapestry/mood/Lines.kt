package io.github.devnadeemashraf.tapestry.mood

import java.time.LocalDate

/** What the kite says. One line a day, so it has something new to say but never flickers. */
object Lines {
    const val LONGEST = 46

    private val said = mapOf(
        Mood.SOARING to listOf(
            "Good wind today.",
            "Plenty of string left.",
            "Up here, all is well.",
            "Nothing to worry about. Yet.",
        ),
        Mood.NERVOUS to listOf(
            "The string's getting short.",
            "{trips} left. Just saying.",
            "I can see the end of my string.",
            "Shall we top up? Soon?",
        ),
        Mood.ANGRY to listOf(
            "{trips}. I'm not laughing.",
            "Top up. I won't ask nicely again.",
            "Do you enjoy long queues?",
            "I'm hanging by a thread here.",
        ),
        Mood.GROUNDED to listOf(
            "I'm stuck in a tree. Top up.",
            "No string, no sky.",
            "I can see the station from up here.",
            "This is what no string looks like.",
        ),
        Mood.DOZING to listOf(
            "Scan your card to wake me.",
            "Zzz. Tap me with a card.",
            "It's been a while. Scan me?",
        ),
    )

    fun of(mood: Mood, tripsLeft: Int, day: LocalDate): String = said.getValue(mood)
        .let { it[Math.floorMod(day.toEpochDay(), it.size)] }
        .replace("{trips}", if (tripsLeft == 1) "About 1 trip" else "About $tripsLeft trips")
}
