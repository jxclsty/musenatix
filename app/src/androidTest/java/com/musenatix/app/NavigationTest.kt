package com.musenatix.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bottom_navigation_switches_between_main_screens() {
        rule.onNodeWithTag("screen_dashboard").assertIsDisplayed()

        rule.onNodeWithTag("nav_accounts").performClick()
        rule.onNodeWithTag("screen_accounts").assertIsDisplayed()

        rule.onNodeWithTag("nav_settings").performClick()
        rule.onNodeWithTag("screen_settings").assertIsDisplayed()

        rule.onNodeWithTag("nav_dashboard").performClick()
        rule.onNodeWithTag("screen_dashboard").assertIsDisplayed()
    }
}
