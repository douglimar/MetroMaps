package br.com.ddmsoftware.metromaps

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.theme.WorldMetroMapsTheme
import br.com.ddmsoftware.metromaps.navigation.WorldMetroMapsApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Navigates through every top-level section. Needs no network. */
@RunWith(AndroidJUnit4::class)
class NavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun opensEachTopLevelSection() {
        composeRule.setContent { WorldMetroMapsTheme { WorldMetroMapsApp(versionName = "test") } }

        composeRule.onNodeWithText(text(R.string.home_search_hint)).assertExists()

        composeRule.onNodeWithText(text(R.string.nav_explore)).performClick()
        composeRule.onNodeWithText(text(R.string.explore_filter_all)).assertExists()

        composeRule.onNodeWithText(text(R.string.nav_favorites)).performClick()
        composeRule.onNodeWithText(text(R.string.favorites_empty_title)).assertExists()

        composeRule.onNodeWithText(text(R.string.nav_settings)).performClick()
        composeRule.onNodeWithText(text(R.string.settings_language)).assertExists()
    }
}
