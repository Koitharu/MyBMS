package org.koitharu.bmslib.client

import android.content.Context
import androidx.lifecycle.LifecycleCoroutineScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.BmsProtocol
import org.koitharu.bmslib.model.BmsTelemetry
import org.koitharu.bmslib.model.ConnectionState
import javax.inject.Inject

sealed interface BmsClient {

    val descriptor: BmsDescriptor

    val telemetry: StateFlow<BmsTelemetry>

    val connectionState: StateFlow<ConnectionState>

    fun connect()

    fun disconnect()

    class Factory @Inject internal constructor(
        @ApplicationContext private val context: Context,
        private val processLifecycleScope: LifecycleCoroutineScope
    ) {

        fun create(descriptor: BmsDescriptor): BmsClient = when (descriptor.protocol) {
            BmsProtocol.JI_KONG -> JkBmsClient(descriptor, processLifecycleScope, context)
            null -> throw IllegalArgumentException("Cannot create BmsClient with null protocol")
        }
    }
}