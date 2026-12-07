package org.koitharu.mybms.storage.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import org.koitharu.bmslib.model.BmsProtocol

@Entity(
    tableName = "bms",
)
data class BmsEntity(
    @PrimaryKey
    @ColumnInfo(name = "address")
    val address: String,
    @ColumnInfo(name = "name")
    val name: String?,
    @ColumnInfo(name = "protocol")
    val protocol: BmsProtocol,
    @ColumnInfo(name = "auto_connect")
    val isAutoConnect: Boolean,
)
