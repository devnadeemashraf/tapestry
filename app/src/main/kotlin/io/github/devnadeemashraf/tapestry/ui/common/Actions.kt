package io.github.devnadeemashraf.tapestry.ui.common

import io.github.devnadeemashraf.tapestry.domain.Gate

/** Everything the screens can ask for, so they can be drawn in tests without a view model. */
data class Actions(
    val select: (String) -> Unit = {},
    val scan: () -> Unit = {},
    val closeScan: () -> Unit = {},
    val openNfcSettings: () -> Unit = {},
    val addSamples: () -> Unit = {},
    val removeSamples: () -> Unit = {},
    val removeCard: (String) -> Unit = {},
    val restyle: (String, String, Int) -> Unit = { _, _, _ -> },
    val setDiscount: (Int) -> Unit = {},
    val nameStation: (Gate, String) -> Unit = { _, _ -> },
    val setAlerts: (Boolean) -> Unit = {},
    val setWarnAt: (Int) -> Unit = {},
    /** Null when the launcher can't add widgets for apps. */
    val addWidget: (() -> Unit)? = null,
    val setUpdateChecks: (Boolean) -> Unit = {},
    val checkForUpdate: () -> Unit = {},
    val downloadUpdate: () -> Unit = {},
    val installUpdate: () -> Unit = {},
    val restart: () -> Unit = {},
)
