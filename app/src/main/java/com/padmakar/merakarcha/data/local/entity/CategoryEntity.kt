package com.padmakar.merakarcha.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val colorStartHex: Long,
    val colorEndHex: Long,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)
