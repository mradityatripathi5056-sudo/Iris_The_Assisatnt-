package com.softcode.irisadam

/** What the assistant is doing right now, for the animated avatar. */
object Now {
    enum class State { SLEEP, WAKE, CONNECTING, LISTENING, THINKING, SPEAKING }

    @Volatile var state = State.SLEEP
    @Volatile var persona = "Nova"
    /** 0..1 loudness of whoever is talking, decays in the avatar. */
    @Volatile var level = 0f
    /** Mic loudness after gain, for the test meter. */
    @Volatile var mic = 0f
    /** Last words the wake word engine heard. */
    @Volatile var heard = ""
}
