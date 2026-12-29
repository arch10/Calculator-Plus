package com.gigaworks.tech.calculator.ui.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import com.gigaworks.tech.calculator.ui.main.MainActivity
import com.gigaworks.tech.calculator.util.CLICK_TILE
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics

/** The Quick Settings tile that opens the calculator. */
class CalculatorTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        // tiles start as active, which looks like something that is switched on
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        Firebase.analytics.logEvent(CLICK_TILE, null)
        // like the app icon, so a calculator that is already open comes back as it was
        val intent = Intent.makeMainActivity(ComponentName(this, MainActivity::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = PendingIntentActivityWrapper(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT, false
        )
        TileServiceCompat.startActivityAndCollapse(this, activity)
    }
}
