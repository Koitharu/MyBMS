package org.koitharu.mybms.ui.common

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.koitharu.mybms.R

@Composable
fun EnableBluetoothButton(
    modifier: Modifier = Modifier
) {
    val activity = LocalActivity.current ?: return

    FilledTonalButton(
        modifier = modifier,
        onClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val hasPermission = ContextCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED

                if (hasPermission) {
                    requestEnableBluetooth(activity)
                } else {
                    ActivityCompat.requestPermissions(
                        activity,
                        arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                        1001
                    )
                }
            } else {
                requestEnableBluetooth(activity)
            }
        }
    ) {
        Text(text = stringResource(R.string.enable_bluetooth))
    }
}

@SuppressLint("MissingPermission")
private fun requestEnableBluetooth(context: Context) {
    val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
    try {
        context.startActivity(intent)
    } catch (e: SecurityException) {
        e.printStackTrace()
    }
}
