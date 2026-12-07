package org.koitharu.mybms.storage.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import org.koitharu.mybms.storage.db.entity.BmsEntity

@Dao
abstract class BmsDao {

    @Query("SELECT * FROM bms")
    abstract fun observeAll(): Flow<List<BmsEntity>>

    @Upsert
    abstract suspend fun upsert(entity: BmsEntity)
}