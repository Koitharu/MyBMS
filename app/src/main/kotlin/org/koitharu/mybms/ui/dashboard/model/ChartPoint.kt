package org.koitharu.mybms.ui.dashboard.model

import androidx.compose.runtime.Immutable

@Immutable
data class ChartPoint(
    val timestamp: Long,
    val value: Double,
)
