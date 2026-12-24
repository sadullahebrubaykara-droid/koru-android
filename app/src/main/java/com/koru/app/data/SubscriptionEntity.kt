package com.koru.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val provider: String,
    val amount: String,
    val currency: String,
    val renewalDate: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
