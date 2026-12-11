package org.koitharu.mybms.connection

import android.app.Notification
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.BADGE_ICON_NONE
import androidx.core.app.NotificationCompat.CATEGORY_STATUS
import androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
import androidx.core.app.NotificationCompat.PRIORITY_LOW
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import org.koitharu.bmslib.math.TimeEstimationHelper
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.BmsTelemetry
import org.koitharu.bmslib.model.ConnectionState
import org.koitharu.bmslib.model.ConnectionState.CONNECTED
import org.koitharu.bmslib.model.ConnectionState.CONNECTING
import org.koitharu.bmslib.model.ConnectionState.DISCONNECTED
import org.koitharu.bmslib.model.ConnectionState.DISCONNECTED_BY_USER
import org.koitharu.bmslib.util.format
import org.koitharu.mybms.R
import org.koitharu.mybms.ui.MainActivity
import org.koitharu.mybms.ui.common.chargingState
import org.koitharu.mybms.ui.common.formatLocalized

class NotificationFactory(
    private val context: Context,
) {

    private val notificationManager = NotificationManagerCompat.from(context.applicationContext)
    private val timeEstimationHelper = TimeEstimationHelper()

    fun create(bms: BmsDescriptor): Notification {
        ensureChannelExist(bms)
        val builder = newBuilder(bms)

        return builder.build()
    }

    fun create(
        bms: BmsDescriptor,
        connectionState: ConnectionState,
        telemetry: BmsTelemetry,
    ): Notification {
        ensureChannelExist(bms)
        val builder = newBuilder(bms)
        when (connectionState) {
            CONNECTING -> {
                builder.setContentTitle(context.getString(R.string.connecting_))
            }

            CONNECTED -> {
                if (telemetry.socPercent > 0) {
                    val state = context.getString(chargingState(telemetry.currentAmps))
                    builder.setContentTitle(telemetry.socPercent.toString() + "% • $state")
                } else {
                    builder.setContentTitle(context.getString(R.string.loading_))
                }
                builder.setContentText(telemetry.buildSummary())
            }

            DISCONNECTED,
            DISCONNECTED_BY_USER -> builder.setContentTitle(context.getString(R.string.not_connected))
        }
        builder.setSmallIcon(telemetry.smallIcon())
        if (connectionState != DISCONNECTED_BY_USER) {
            builder.addAction(
                0,
                context.getString(R.string.disconnect),
                BmsActionReceiver.getDisconnectIntent(context, bms.address)
            )
        }
        return builder.build()
    }

    private fun newBuilder(bms: BmsDescriptor) =
        NotificationCompat.Builder(context, bms.channelId())
            .setSubText(bms.displayName)
            .setSmallIcon(R.drawable.ic_stat_battery_unknown)
            .setSilent(true)
            .setPriority(PRIORITY_LOW)
            .setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setCategory(CATEGORY_STATUS)
            .setShowWhen(false)
            .setBadgeIconType(BADGE_ICON_NONE)
            .setContentIntent(
                PendingIntentCompat.getActivity(
                    context, 0, Intent(
                        context,
                        MainActivity::class.java
                    ), 0, false
                )
            )

    private fun ensureChannelExist(bms: BmsDescriptor) {
        val channelId = bms.channelId()
        if (notificationManager.getNotificationChannel(channelId) != null) {
            return
        }
        val channel = NotificationChannelCompat.Builder(
            channelId,
            NotificationManagerCompat.IMPORTANCE_LOW
        ).setName(bms.displayName)
            .setShowBadge(false)
            .build()
        notificationManager.createNotificationChannel(channel)
    }

    private fun BmsDescriptor.channelId() = "bms_$address"

    private fun BmsTelemetry.buildSummary() = buildList {
        if (!voltageVolts.isNaN()) {
            add(context.getString(R.string.template_voltage, voltageVolts.format(decimals = 1)))
        }
        if (isCharging) {
            if (!currentAmps.isNaN()) {
                add(context.getString(R.string.template_current, currentAmps.format(decimals = 1)))
            }
        } else {
            if (!powerWatts.isNaN()) {
                add(context.getString(R.string.template_watts, powerWatts.format(decimals = 1)))
            }
        }
        if (!temp1Celsius.isNaN()) {
            add(context.getString(R.string.template_temperature, temp1Celsius.format(decimals = 1)))
        }
        if (isCharging) {
            val timeLeft = timeEstimationHelper.estimatedChargingTime(this@buildSummary)
            if (timeLeft != null) {
                add(
                    context.getString(
                        R.string.template_time_left,
                        timeLeft.formatLocalized(context)
                    )
                )
            }
        }
    }.joinToString(
        separator = " • ",
    )

    @DrawableRes
    private fun BmsTelemetry.smallIcon(): Int {
        return when {
            alarms.isNotEmpty() -> if (socPercent > 50) {
                R.drawable.ic_stat_battery_full_alert
            } else {
                R.drawable.ic_stat_battery_empty_alert
            }

            socPercent < 0 -> R.drawable.ic_stat_battery_unknown
            isCharging -> when (socPercent) {
                in 0..10 -> R.drawable.ic_stat_battery_empty_charge
                in 10..20 -> R.drawable.ic_stat_battery_1_charge
                in 20..36 -> R.drawable.ic_stat_battery_2_charge
                in 36..51 -> R.drawable.ic_stat_battery_3_charge
                in 51..72 -> R.drawable.ic_stat_battery_4_charge
                in 72..88 -> R.drawable.ic_stat_battery_5_charge
                in 88..100 -> R.drawable.ic_stat_battery_full_charge
                else -> R.drawable.ic_stat_battery_unknown
            }

            else -> when (socPercent) {
                in 0..5 -> R.drawable.ic_stat_battery_empty_alert
                in 5..10 -> R.drawable.ic_stat_battery_0
                in 10..20 -> R.drawable.ic_stat_battery_1
                in 20..36 -> R.drawable.ic_stat_battery_2
                in 36..51 -> R.drawable.ic_stat_battery_3
                in 51..72 -> R.drawable.ic_stat_battery_4
                in 72..86 -> R.drawable.ic_stat_battery_5
                in 86..90 -> R.drawable.ic_stat_battery_6
                in 90..100 -> R.drawable.ic_stat_battery_full
                else -> R.drawable.ic_stat_battery_unknown
            }
        }
    }
}