package org.koitharu.mybms.connection

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.mybms.storage.memory.BatteryUsageStorage
import javax.inject.Inject

@AndroidEntryPoint
class BmsConnectionService : LifecycleService() {

    @Inject
    lateinit var connectionManager: BmsConnectionManager

    @Inject
    lateinit var usageStorage: BatteryUsageStorage

    private lateinit var notificationFactory: NotificationFactory
    private lateinit var notificationManager: NotificationManagerCompat
    private lateinit var actionReceiver: BmsActionReceiver

    override fun onCreate() {
        super.onCreate()
        notificationFactory = NotificationFactory(this)
        notificationManager = NotificationManagerCompat.from(this)
        actionReceiver = BmsActionReceiver(connectionManager)
        ContextCompat.registerReceiver(
            this,
            actionReceiver,
            BmsActionReceiver.createIntentFilter(),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onDestroy() {
        unregisterReceiver(actionReceiver)
        super.onDestroy()
    }

    @SuppressLint("InlinedApi")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val bms = intent?.run {
            IntentCompat.getParcelableExtra(this, EXTRA_BMS, BmsDescriptor::class.java)
        }
        if (bms == null) {
            stopSelf(startId)
            return super.onStartCommand(intent, flags, startId)
        }
        ServiceCompat.startForeground(
            this,
            bms.address.hashCode(),
            notificationFactory.create(bms),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        )
        startWatcher(bms, startId)
        return super.onStartCommand(intent, flags, startId)
    }

    @RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    private fun startWatcher(bms: BmsDescriptor, startId: Int) {
        lifecycleScope.launch(Dispatchers.Default) {
            val usageCollection = usageStorage[bms.address]
            connectionManager.observeConnection(bms, createIfMissing = true)
                .flatMapLatest { client ->
                    if (client == null) {
                        flowOf(null)
                    } else {
                        combine(
                            client.connectionState,
                            client.telemetry
                        ) { connectionState, telemetry ->
                            usageCollection.add(telemetry)
                            notificationFactory.create(
                                bms = bms,
                                connectionState = connectionState,
                                telemetry = telemetry
                            )
                        }
                    }
                }.collect { notification ->
                    if (notification == null) {
                        stopService(bms, startId)
                    } else {
                        notificationManager.notify(bms.address.hashCode(), notification)
                    }
                }
        }
    }

    private fun stopService(bms: BmsDescriptor, startId: Int) {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(bms.address.hashCode())
        stopSelf(startId)
    }

    class Controller @Inject constructor(
        @ApplicationContext private val context: Context
    ) {

        fun start(bms: BmsDescriptor) {
            val intent = Intent(context, BmsConnectionService::class.java)
            intent.putExtra(EXTRA_BMS, bms)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private companion object {

        const val EXTRA_BMS = "bms"
    }
}