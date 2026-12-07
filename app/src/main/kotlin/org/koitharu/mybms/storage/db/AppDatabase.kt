package org.koitharu.mybms.storage.db

import androidx.room3.Database
import androidx.room3.RoomDatabase
import org.koitharu.mybms.storage.db.dao.BmsDao
import org.koitharu.mybms.storage.db.entity.BmsEntity

@Database(
    entities = [
        BmsEntity::class
    ],
    version = 1
)
abstract class AppDatabase : RoomDatabase() {

    abstract val bmsDao: BmsDao
}