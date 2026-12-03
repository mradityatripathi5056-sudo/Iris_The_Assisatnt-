package com.softcode.irisadam

/** What the assistant is doing right now, for the animated avatar. */
object Now {
    enum class State { SLEEP, WAKE, CONNECTING, LISTENING, SPEAKING }

    @Volatile var state = State.SLEEP
    @Volatile var persona = "Iris"
    /** 0..1 loudness of whoever is talking, decays in the avatar. */
    @Volatile var level = 0f
}
