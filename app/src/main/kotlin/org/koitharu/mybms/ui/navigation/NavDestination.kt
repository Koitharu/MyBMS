package org.koitharu.mybms.ui.navigation

import androidx.compose.runtime.Immutable
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.koitharu.bmslib.model.BmsDescriptor

@Immutable
@Serializable
sealed interface NavDestination : NavKey {

    @Serializable
    data object Scanner : NavDestination

    @Serializable
    data class Dashboard(
        val bms: BmsDescriptor,
    ): NavDestination
}