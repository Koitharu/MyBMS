package org.koitharu.mybms.ui.scanner

import org.koitharu.bmslib.model.BmsDescriptor

sealed interface ScannerEffect {

    data class OpenDashboard(
        val bms: BmsDescriptor,
    ) : ScannerEffect

    data class OnError(
        val error: Throwable
    ) : ScannerEffect
}