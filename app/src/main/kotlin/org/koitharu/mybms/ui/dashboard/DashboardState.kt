package org.koitharu.mybms.ui.dashboard

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.BmsTelemetry
import org.koitharu.bmslib.model.ConnectionState

@Immutable
data class DashboardState(
    val bms: BmsDescriptor,
    val connectionState: ConnectionState,
    val telemetry: BmsTelemetry?,
) {

    constructor(bms: BmsDescriptor) : this(
        bms = bms,
        connectionState = ConnectionState.CONNECTING,
        telemetry = null,
    )

    @Stable
    val isLoading: Boolean
        get() = connectionState == ConnectionState.CONNECTING
}