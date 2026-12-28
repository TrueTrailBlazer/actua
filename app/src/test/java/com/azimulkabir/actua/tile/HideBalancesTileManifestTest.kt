package com.azimulkabir.actua.tile

import com.azimulkabir.actua.data.preferences.EffectiveDisplayFormats
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The "Hide balances" Quick Settings tile (#2410) is a switch only System UI can bind. */
class HideBalancesTileManifestTest {
    @Test
    fun theTileIsASwitchBoundOnlyBySystemUi() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val start = manifest.indexOf("android:name=\".tile.HideBalancesTileService\"")
        assertTrue("the tile service is declared", start >= 0)
        val service = manifest.substring(manifest.lastIndexOf("<service", start), manifest.indexOf("</service>", start))
        assertTrue(service.contains("android:permission=\"android.permission.BIND_QUICK_SETTINGS_TILE\""))
        assertTrue(service.contains("<action android:name=\"android.service.quicksettings.action.QS_TILE\" />"))
        assertTrue(service.contains("android:name=\"android.service.quicksettings.TOGGLEABLE_TILE\" android:value=\"true\""))
    }

    @Test
    fun aTapSwitchesToTheOtherState() {
        assertEquals(EffectiveDisplayFormats.HIDE, HideBalancesTileService.privacyModeAfterTap(hidden = false))
        assertEquals(EffectiveDisplayFormats.SHOW, HideBalancesTileService.privacyModeAfterTap(hidden = true))
    }
}
