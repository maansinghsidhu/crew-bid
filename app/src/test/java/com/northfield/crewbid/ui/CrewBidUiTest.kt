package com.northfield.crewbid.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.northfield.crewbid.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-notnight")
class CrewBidUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldStart_rendersSeededRoomsAndAddsNewRoom() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("add_room_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Oakridge Medical & Office").assertIsDisplayed()
        composeRule.onNodeWithTag("live_bid_strip").assertIsDisplayed()

        composeRule.onNodeWithTag("add_room_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("room_name_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("room_name_input").performTextReplacement("Suite 305 Lab")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_room_button").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("save_room_button").fetchSemanticsNodes().isEmpty()
        }

        composeRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("5 rooms", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag("room_tree_list")
            .performScrollToNode(hasText("Suite 305 Lab"))
        composeRule.onNodeWithText("Suite 305 Lab", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun marginLedgerAndProPreviewSwitch_workEndToEnd() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("mode_tab_margin_ledger").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("mode_tab_margin_ledger").performClick()
        composeRule.onNodeWithTag("margin_waterfall_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("ledger_contract_price").assertIsDisplayed()

        composeRule.onNodeWithTag("open_settings_button").performClick()
        composeRule.onNodeWithTag("settings_pro_list")
            .performScrollToNode(hasTestTag("pro_preview_switch"))
        composeRule.onNodeWithTag("pro_preview_switch").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("CrewBid Pro Active")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_pro_list").performScrollToIndex(0)
        composeRule.onNodeWithText("CrewBid Pro Active").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_pro_list")
            .performScrollToNode(hasTestTag("pro_analytics_pipeline"))
        composeRule.onNodeWithTag("pro_analytics_pipeline").assertIsDisplayed()
    }
}
