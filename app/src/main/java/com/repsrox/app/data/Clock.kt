package com.repsrox.app.data

/** m:ss — the short clock, for a split or a session. */
fun formatMinutes(total: Int): String =
    "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
