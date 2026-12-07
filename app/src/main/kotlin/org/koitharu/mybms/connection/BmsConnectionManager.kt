package org.koitharu.mybms.connection

import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import org.koitharu.bmslib.client.BmsClient
import org.koitharu.bmslib.model.BmsDescriptor
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BmsConnectionManager @Inject constructor(
    private val bmsClientFactory: BmsClient.Factory,
    private val serviceController: BmsConnectionService.Controller,
) {

    val activeConnections: StateFlow<ImmutableMap<BmsDescriptor, BmsClient>>
        field = MutableStateFlow<PersistentMap<BmsDescriptor, BmsClient>>(persistentMapOf())

    private val lock = Any()

    fun getOrCreate(descriptor: BmsDescriptor): BmsClient {
        activeConnections.value[descriptor]?.let {
            return it
        }
        synchronized(lock) {
            activeConnections.value[descriptor]?.let {
                return it
            }
            val connection = newConnection(descriptor)
            activeConnections.value = activeConnections.value.putting(descriptor, connection)
            return connection
        }
    }

    fun getOrNull(descriptor: BmsDescriptor): BmsClient? {
        return activeConnections.value[descriptor]
    }

    fun disconnect(descriptor: BmsDescriptor) {
        activeConnections.getAndUpdate { it.removing(descriptor) }[descriptor]?.disconnect()
    }

    fun observeConnection(descriptor: BmsDescriptor, createIfMissing: Boolean): Flow<BmsClient?> =
        flow {
            val seed = if (createIfMissing) {
                getOrCreate(descriptor)
            } else {
                getOrNull(descriptor)
            }
            emit(seed)
            activeConnections
                .map { it[descriptor] }
                .drop(1)
                .collect { emit(it) }
        }

    private fun newConnection(descriptor: BmsDescriptor): BmsClient {
        val client = bmsClientFactory.create(descriptor)
        serviceController.start(descriptor)
        client.connect()
        return client
    }
}