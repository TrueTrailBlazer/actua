package com.azimulkabir.actua.tile

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.preferences.BudgetDisplayFormats
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.components.BalanceVisibility
import com.azimulkabir.actua.ui.components.formatMoneyCents
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HideBalancesTileTest {
    @get:Rule val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before @After fun reset() {
        context.getSharedPreferences("display_preferences", Context.MODE_PRIVATE).edit().clear().commit()
        BalanceVisibility.hidden = false
    }

    @Test fun theTileFollowsTheBudgetUntilTheDeviceChooses() {
        val hiddenByBudget = { BudgetDisplayFormats(privacyEnabled = true) }
        assertTrue(HideBalancesTileService.balancesHidden(context, hiddenByBudget))
        assertFalse(HideBalancesTileService.balancesHidden(context) { BudgetDisplayFormats() })

        DisplayPreferences(context).privacyMode = HideBalancesTileService.privacyModeAfterTap(hidden = true)
        assertFalse(HideBalancesTileService.balancesHidden(context) { error("the budget is not needed") })

        DisplayPreferences(context).privacyMode = HideBalancesTileService.privacyModeAfterTap(hidden = false)
        assertTrue(HideBalancesTileService.balancesHidden(context) { error("the budget is not needed") })
    }

    @Test fun anAmountAlreadyOnScreenIsMaskedAtOnce() {
        val shown = formatMoneyCents(12_345, hideDecimalPlaces = false)
        compose.setContent { Text(formatMoneyCents(12_345, hideDecimalPlaces = false)) }
        compose.onNodeWithText(shown).assertIsDisplayed()

        compose.runOnIdle { BalanceVisibility.hidden = true }

        compose.onNodeWithText("••••").assertIsDisplayed()
    }
}
