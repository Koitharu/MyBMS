package org.koitharu.mybms.ui.scanner

import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.BmsProtocol

sealed interface ScannerIntent {

    data class Connect(
        val descriptor: BmsDescriptor,
        val protocolOverride: BmsProtocol,
    ) : ScannerIntent
}