package com.vipuljha.brim.navigation

import androidx.navigation3.runtime.NavKey

fun initialBackStack(onboardingCompleted: Boolean): List<BrimKey> =
    if (onboardingCompleted) listOf(BrimKey.Home) else listOf(BrimKey.Onboarding)

fun backStackFor(destination: TopLevelDestination): List<BrimKey> =
    if (destination == TopLevelDestination.HOME) listOf(BrimKey.Home) else listOf(BrimKey.Home, destination.key)

fun List<NavKey>.currentTopLevel(): TopLevelDestination? {
    if (firstOrNull() != BrimKey.Home) return null
    val tab = getOrNull(1) ?: return TopLevelDestination.HOME
    return TopLevelDestination.entries.firstOrNull { it.key == tab } ?: TopLevelDestination.HOME
}

// Keeps the shared prefix in place so entries that stay (e.g. Home) keep their state.
fun MutableList<NavKey>.replaceWith(keys: List<NavKey>) {
    val shared = zip(keys).takeWhile { (current, target) -> current == target }.size
    while (size > shared) removeAt(lastIndex)
    addAll(keys.drop(shared))
}

/** The tab bar or rail shows on Home and the other tabs, not on pushed screens or onboarding. */
fun List<NavKey>.showsNavigation(): Boolean = currentTopLevel() != null && size <= 2

fun MutableList<NavKey>.push(key: NavKey) {
    if (lastOrNull() != key) add(key)
}
