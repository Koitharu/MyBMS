package org.koitharu.mybms.connection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import androidx.core.app.PendingIntentCompat

class BmsActionReceiver(
    private val manager: BmsConnectionManager,
) : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
            ACTION_DISCONNECT -> disconnect(intent.data ?: return)
        }
    }

    private fun disconnect(uri: Uri) {
        val address = uri.schemeSpecificPart
        manager.findByAddress(address)?.disconnect()
    }

    companion object {

        private const val SCHEME_BMS = "bms"
        private const val ACTION_DISCONNECT = "org.koitharu.mybms.ACTION_DISCONNECT"

        fun createIntentFilter() = IntentFilter().apply {
            addAction(ACTION_DISCONNECT)
            addDataScheme(SCHEME_BMS)
        }

        fun getDisconnectIntent(context: Context, bmsAddress: String) =
            PendingIntentCompat.getBroadcast(
                context,
                0,
                Intent(ACTION_DISCONNECT).setData(Uri.fromParts(SCHEME_BMS, bmsAddress, null)),
                0,
                false
            )
    }
}