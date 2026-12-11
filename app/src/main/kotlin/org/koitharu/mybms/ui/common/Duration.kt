package org.koitharu.mybms.ui.common

import android.content.Context
import org.koitharu.mybms.R
import kotlin.math.roundToInt
import kotlin.time.Duration

fun Duration.formatLocalized(context: Context): String {
    val totalMinutes = (inWholeSeconds / 60.0).roundToInt()

    if (totalMinutes <= 0) {
        return context.getString(R.string.duration_less_than_minute)
    }

    val days = totalMinutes / 1440
    val hours = (totalMinutes / 60) % 24
    val minutes = totalMinutes % 60

    return when {
        days > 0 && hours > 0 -> context.getString(
            R.string.duration_days_hours,
            hours,
            minutes
        )

        days > 0 -> context.getString(R.string.duration_days_short, hours)

        hours > 0 && minutes > 0 -> context.getString(
            R.string.duration_hours_minutes,
            hours,
            minutes
        )

        hours > 0 -> context.getString(R.string.duration_hours_short, hours)
        else -> context.getString(R.string.duration_minutes_short, minutes)
    }
}