package org.koitharu.bmslib.model

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize

@Immutable
@Parcelize
data class BmsDescriptor(
    val name: String?,
    val address: String,
    val rssi: Int,
    val protocol: BmsProtocol?
) : Parcelable {

    val displayName: String
        get() = name ?: address
}