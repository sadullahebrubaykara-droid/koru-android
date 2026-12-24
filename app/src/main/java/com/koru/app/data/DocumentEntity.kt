package com.koru.app.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val issuer: String,
    val purchaseDate: String,
    val warrantyEndDate: String,
    @ColumnInfo(defaultValue = "''") val returnDeadlineDate: String = "",
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)
