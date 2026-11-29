package com.vipuljha.brim.navigation

import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BackStackRulesTest {
    private object NestedKey : NavKey

    @Test
    fun firstLaunch_startsAtOnboarding() {
        assertThat(initialBackStack(onboardingCompleted = false)).containsExactly(BrimKey.Onboarding)
    }

    @Test
    fun afterOnboarding_startsAtHome() {
        assertThat(initialBackStack(onboardingCompleted = true)).containsExactly(BrimKey.Home)
    }

    @Test
    fun selectingHome_resetsToHomeOnly() {
        assertThat(backStackFor(TopLevelDestination.HOME)).containsExactly(BrimKey.Home)
    }

    @Test
    fun selectingAnotherTab_putsItAboveHome() {
        assertThat(backStackFor(TopLevelDestination.HISTORY))
            .containsExactly(BrimKey.Home, BrimKey.History).inOrder()
    }

    @Test
    fun currentTopLevel_isHomeAtTheRoot() {
        assertThat(listOf(BrimKey.Home).currentTopLevel()).isEqualTo(TopLevelDestination.HOME)
    }

    @Test
    fun currentTopLevel_isTheTabAboveHome() {
        assertThat(listOf(BrimKey.Home, BrimKey.Dashboard).currentTopLevel()).isEqualTo(TopLevelDestination.DASHBOARD)
    }

    @Test
    fun currentTopLevel_staysOnTheTabWhileANestedScreenIsOpen() {
        assertThat(listOf(BrimKey.Home, BrimKey.Settings, NestedKey).currentTopLevel())
            .isEqualTo(TopLevelDestination.SETTINGS)
    }

    @Test
    fun currentTopLevel_isNullDuringOnboarding() {
        assertThat(listOf(BrimKey.Onboarding).currentTopLevel()).isNull()
    }

    @Test
    fun replaceWith_swapsTheTabAndKeepsHome() {
        val stack = mutableListOf<NavKey>(BrimKey.Home, BrimKey.Dashboard)
        val home = stack.first()

        stack.replaceWith(listOf(BrimKey.Home, BrimKey.History))

        assertThat(stack).containsExactly(BrimKey.Home, BrimKey.History).inOrder()
        assertThat(stack.first()).isSameInstanceAs(home)
    }

    @Test
    fun replaceWith_dropsNestedScreens() {
        val stack = mutableListOf(BrimKey.Home, BrimKey.Settings, NestedKey)

        stack.replaceWith(listOf(BrimKey.Home, BrimKey.Settings))

        assertThat(stack).containsExactly(BrimKey.Home, BrimKey.Settings).inOrder()
    }

    @Test
    fun replaceWith_replacesAnUnrelatedStack() {
        val stack = mutableListOf<NavKey>(BrimKey.Onboarding)

        stack.replaceWith(listOf(BrimKey.Home))

        assertThat(stack).containsExactly(BrimKey.Home)
    }

    @Test
    fun navigationShowsOnTabsOnly() {
        assertThat(listOf(BrimKey.Home).showsNavigation()).isTrue()
        assertThat(listOf(BrimKey.Home, BrimKey.Settings).showsNavigation()).isTrue()
        assertThat(listOf(BrimKey.Home, BrimKey.Settings, BrimKey.Reminders).showsNavigation()).isFalse()
        assertThat(listOf(BrimKey.Onboarding).showsNavigation()).isFalse()
    }

    @Test
    fun pushingAScreenStacksItOnTop() {
        val stack = mutableListOf<NavKey>(BrimKey.Home, BrimKey.Settings)

        stack.push(BrimKey.Reminders)
        stack.push(BrimKey.ReminderStyle)

        assertThat(
            stack
        ).containsExactly(BrimKey.Home, BrimKey.Settings, BrimKey.Reminders, BrimKey.ReminderStyle).inOrder()
    }

    @Test
    fun pushingTheScreenAlreadyOnTopDoesNothing() {
        val stack = mutableListOf<NavKey>(BrimKey.Home, BrimKey.Settings, BrimKey.Reliability)

        stack.push(BrimKey.Reliability)

        assertThat(stack).hasSize(3)
    }
}
