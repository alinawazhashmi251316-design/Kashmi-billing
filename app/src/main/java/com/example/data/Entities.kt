package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "draft")
data class DraftEntity(
    @PrimaryKey val id: Int = 1,
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billNo: String,
    val custName: String,
    val billDate: String,
    val grandTotal: Double,
    val payloadJson: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "preset_items")
data class PresetItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rate: Double,
    val createdAt: Long = System.currentTimeMillis()
)
