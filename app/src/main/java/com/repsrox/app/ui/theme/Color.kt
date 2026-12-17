package com.repsrox.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The "bold athletic" palette: a true-black ground, dark-grey cards and one volt
 * accent. Volt is the fill of the one main action on a screen and the mark of
 * anything banked or done; text that sits on volt is [OnAccent], never white.
 */

/** #d7ff3c — the one accent. */
val Accent = Color(0xFFD7FF3C)
val OnAccent = Color(0xFF0A0A0A) // ink on a volt fill
val AccentTint = Color(0x24D7FF3C) // .14 — tinted action ground
val AccentWash = Color(0x14D7FF3C) // .08 — banner ground
val AccentSet = Color(0x29D7FF3C) // .16 — banked set chip
val AccentLine = Color(0x80D7FF3C) // .50
val AccentLineSoft = Color(0x59D7FF3C) // .35
val AccentLineFaint = Color(0x4DD7FF3C) // .30
val AccentRingNow = Color(0x66D7FF3C) // .40
val AccentArea = Color(0x1FD7FF3C) // weight chart fill

/** Grounds. */
val ScreenBg = Color(0xFF0A0A0A) // the app canvas
val SurfaceBg = Color(0xFF161616) // cards
val SurfaceRaised = Color(0xFF1F1F1F) // set chips, avatar, icon tiles
val NavBg = Color(0xFF111111) // bottom bar

/**
 * Text ramp — one warm ink at descending opacity. Every step clears 4.5:1 on
 * the card ground, so even the faintest caption stays readable.
 */
val TextPrimary = Color(0xFFF4F4EF)
val TextMuted = Color(0xB3F4F4EF) // .70
val TextSubtle = Color(0xB8F4F4EF) // .72
val TextSecondary = Color(0xA8F4F4EF) // .66
val TextMeta = Color(0x9EF4F4EF) // .62
val TextFaint = Color(0x94F4F4EF) // .58
val TextDim = Color(0x8AF4F4EF) // .54
val TextOnAction = Color(0xE0F4F4EF) // .88

/** Edges and rules. */
val Hairline = Color(0x14F4F4EF) // .08 — list row rules
val BorderSoft = Color(0x17F4F4EF) // .09 — card outlines
val BorderChip = Color(0x1FF4F4EF) // .12
val BorderAction = Color(0x38F4F4EF) // .22 — secondary buttons
val TrackFaint = Color(0x1AF4F4EF) // .10 — split bars
val TrackSoft = Color(0x1AF4F4EF) // .10 — macro bars
val Track = Color(0x1FF4F4EF) // .12 — protein bar
val RingTodo = Color(0x24F4F4EF) // .14
