package com.azimulkabir.actua.tile

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.preferences.BudgetDisplayFormats
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.EffectiveDisplayFormats
import com.azimulkabir.actua.widget.WidgetUpdater
import java.util.concurrent.Executors

/**
 * The "Hide balances" Quick Settings tile (#2410), a switch for the device's Balances setting that works from
 * any screen. It is on while balances are hidden, including when the setting follows a budget that hides them.
 * It never writes to the budget. Hiding works on a locked device; showing asks for the device unlock first.
 */
class HideBalancesTileService : TileService() {
    private val main = Handler(Looper.getMainLooper())

    override fun onStartListening() {
        super.onStartListening()
        withHidden(::show)
    }

    override fun onClick() {
        super.onClick()
        withHidden { hidden ->
            if (hidden && isLocked) unlockAndRun { switchFrom(hidden) } else switchFrom(hidden)
        }
    }

    private fun switchFrom(hidden: Boolean) {
        // An open app hears the change through DisplayPreferences.observePrivacyMode.
        DisplayPreferences(this).privacyMode = privacyModeAfterTap(hidden)
        WidgetUpdater.requestAllAsync(this)
        show(!hidden)
    }

    private fun show(hidden: Boolean) {
        qsTile?.apply {
            state = if (hidden) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    /** Works out off the main thread whether balances are hidden, as that can read the budget, then calls [then] on it. */
    private fun withHidden(then: (Boolean) -> Unit) {
        val app = applicationContext
        executor.execute {
            val hidden = balancesHidden(app)
            main.post { then(hidden) }
        }
    }

    internal companion object {
        private val executor = Executors.newSingleThreadExecutor()

        fun privacyModeAfterTap(hidden: Boolean): String =
            if (hidden) EffectiveDisplayFormats.SHOW else EffectiveDisplayFormats.HIDE

        /** The budget is opened only when the device setting defers to it. */
        fun balancesHidden(
            context: Context,
            budgetFormats: () -> BudgetDisplayFormats = { readBudgetFormats(context) },
        ): Boolean {
            val preferences = DisplayPreferences(context)
            val budget = if (preferences.privacyMode == EffectiveDisplayFormats.FOLLOW_BUDGET) budgetFormats()
            else BudgetDisplayFormats()
            return preferences.resolve(budget).hideBalances
        }

        private fun readBudgetFormats(context: Context): BudgetDisplayFormats {
            val repository = ActuaRepository(context)
            return try {
                repository.budgetDisplayFormats()
            } finally {
                repository.close()
            }
        }
    }
}
