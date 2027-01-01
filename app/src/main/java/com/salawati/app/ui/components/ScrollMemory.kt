package com.salawati.app.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Scroll positions that live for the whole app session (v4.25).
 *
 * Page navigation disposes the previous screen, so a plain
 * rememberScrollState() restarted every list at the top when the user
 * opened a sub-page and came back — in prayer settings above all, where
 * ALaa had to scroll down again after every detour. Keeping one state
 * per page key here means back (system button or the back arrow, both
 * just recompose the previous page) lands exactly where he left off,
 * while a fresh app start still opens every page at the top.
 */
private object ScrollMemory {
    val scrollStates = mutableMapOf<String, ScrollState>()
    val lazyListStates = mutableMapOf<String, LazyListState>()
}

@Composable
fun rememberSessionScrollState(key: String): ScrollState =
    remember(key) { ScrollMemory.scrollStates.getOrPut(key) { ScrollState(0) } }

@Composable
fun rememberSessionLazyListState(key: String): LazyListState =
    remember(key) { ScrollMemory.lazyListStates.getOrPut(key) { LazyListState() } }
