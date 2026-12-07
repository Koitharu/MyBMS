package org.koitharu.mybms.ui.scanner

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.koitharu.bmslib.model.BmsDescriptor

@Immutable
data class ScannerState(
    val isBluetoothDisabled: Boolean,
    val isScanning: Boolean,
    val foundDevices: ImmutableList<BmsDescriptor>,
) {

    constructor() : this(
        isScanning = false,
        isBluetoothDisabled = false,
        foundDevices = persistentListOf(),
    )
}