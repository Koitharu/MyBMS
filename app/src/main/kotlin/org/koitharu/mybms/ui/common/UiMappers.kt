package org.koitharu.mybms.ui.common

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import org.koitharu.mybms.R
import kotlin.math.absoluteValue

@DrawableRes
fun batteryIcon(percent: Int): Int = when (percent) {
    in 0..5 -> R.drawable.ic_battery_alert
    in 5..10 -> R.drawable.ic_battery_0
    in 10..20 -> R.drawable.ic_battery_1
    in 20..36 -> R.drawable.ic_battery_2
    in 36..51 -> R.drawable.ic_battery_3
    in 51..72 -> R.drawable.ic_battery_4
    in 72..86 -> R.drawable.ic_battery_5
    in 86..90 -> R.drawable.ic_battery_6
    in 90..100 -> R.drawable.ic_battery_full
    else -> R.drawable.ic_battery_unknown
}

@ColorRes
fun batteryColor(percent: Int) = when (percent) {
    in 0..15 -> R.color.level_red
    in 20..40 -> R.color.level_orange
    in 40..70 -> R.color.level_yellow
    in 70..100 -> R.color.level_green
    else -> R.color.level_unknown
}

@StringRes
fun chargingState(amps: Double) = when {
    amps.isNaN() -> R.string.unknown
    amps.absoluteValue <= Math.ulp(amps) -> R.string.idle
    amps > 0.0 -> R.string.charging
    amps < 0.0 -> R.string.discharging
    else -> R.string.unknown
}