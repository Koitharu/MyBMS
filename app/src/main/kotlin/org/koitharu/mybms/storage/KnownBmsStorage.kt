package org.koitharu.mybms.storage

import dagger.Reusable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.mybms.storage.db.AppDatabase
import org.koitharu.mybms.storage.db.entity.BmsEntity
import javax.inject.Inject

@Reusable
class KnownBmsStorage @Inject constructor(
    private val database: AppDatabase,
) {

    fun observeAll(): Flow<ImmutableList<BmsDescriptor>> {
        return database.bmsDao.observeAll()
            .map {
                it.map { x -> x.toDescriptor() }.toPersistentList()
            }
    }

    suspend fun store(descriptor: BmsDescriptor, isAutoConnectEnabled: Boolean) {
        val entity = BmsEntity(
            address = descriptor.address,
            name = descriptor.name,
            protocol = descriptor.protocol ?: return,
            isAutoConnect = isAutoConnectEnabled
        )
        database.bmsDao.upsert(entity)
    }

    private fun BmsEntity.toDescriptor() = BmsDescriptor(
        name = name,
        address = address,
        rssi = 0,
        protocol = protocol
    )
}