package com.vipuljha.brim.designsystem.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.designsystem.theme.BrimTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var dismissed by mutableIntStateOf(0)
    private var open by mutableStateOf(true)

    private fun showSheet() = compose.setContent {
        BrimTheme(reducedMotion = false) {
            if (open) {
                BrimModalSheet(onDismiss = {
                    dismissed++
                    open = false
                }, title = "Wake-up time", closeLabel = "Close") { dismiss ->
                    BrimText("Done", BrimTheme.type.body, modifier = androidx.compose.ui.Modifier)
                    PrimaryButton("Save", dismiss)
                }
            }
        }
    }

    @Test
    fun closingTheSheetRemovesItsWindow() {
        showSheet()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()

        assertThat(dismissed).isEqualTo(1)
        assertThat(compose.onAllNodes(isDialog()).fetchSemanticsNodes()).isEmpty()
    }

    @Test
    fun anActionInsideTheSheetAlsoClosesIt() {
        showSheet()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(dismissed).isEqualTo(1)
    }
}
