package pt.weightwatcher.app

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class MainActivityTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun startsAndLogsWeight() {
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Astra").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Refeição"))
        rule.onAllNodesWithText("Peso", useUnmergedTree = true).onFirst().performClick()
        rule.waitUntil(10_000) { rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("80")
        rule.onAllNodesWithText("Guardar", useUnmergedTree = true).onFirst().performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("80,0 kg", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() ||
                runCatching { rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("80,0 kg", substring = true)) }.isSuccess
        }
    }
}
