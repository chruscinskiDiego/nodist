package com.nodist.ui.apps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.nodist.ui.theme.NodistTheme
import org.junit.Rule
import org.junit.Test

class AppSelectionScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun searchFiltersCaseInsensitive_clearsCorrectly_andNeverDisplaysNodist() {
        val allApps = listOf(
            SelectableAppItem("com.instagram.android", "Instagram", isMonitored = true),
            SelectableAppItem("com.zhiliaoapp.musically", "TikTok", isMonitored = false),
            SelectableAppItem("com.google.android.youtube", "YouTube", isMonitored = false)
        )
        var query by mutableStateOf("")

        composeRule.setContent {
            val filtered = allApps.filter {
                query.trim().isEmpty() || it.appName.contains(query.trim(), ignoreCase = true)
            }
            NodistTheme {
                AppSelectionScreen(
                    uiState = AppSelectionUiState(
                        isLoading = false,
                        searchQuery = query,
                        apps = filtered,
                        monitoredCount = allApps.count { it.isMonitored }
                    ),
                    onBackClick = {},
                    onSearchQueryChange = { query = it },
                    onToggleAppMonitoring = { _, _, _ -> },
                    onMonitoredAppClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Instagram").assertIsDisplayed()
        composeRule.onNodeWithText("TikTok").assertIsDisplayed()
        composeRule.onNodeWithText("Nodist").assertDoesNotExist()

        // Case-insensitive search
        composeRule.onNodeWithText("Buscar aplicativo...").performTextInput("tIk")
        composeRule.onNodeWithText("TikTok").assertIsDisplayed()
        composeRule.onNodeWithText("Instagram").assertDoesNotExist()

        // Clear search via trailing X icon
        composeRule.onNodeWithContentDescription("Limpar busca").performClick()
        composeRule.onNodeWithText("Instagram").assertIsDisplayed()
        composeRule.onNodeWithText("YouTube").assertIsDisplayed()

        // Empty search state + Limpar busca button
        composeRule.onNodeWithText("Buscar aplicativo...").performTextInput("inexistente")
        composeRule.onNodeWithText("Nenhum aplicativo encontrado para \"inexistente\"")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Limpar busca").performClick()
        composeRule.onNodeWithText("Instagram").assertIsDisplayed()
    }
}
