package com.example.ychet.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val firestoreId: String? = null,
    val userId: String = "",
    val type: String = "",
    val category: String = "",
    val amount: Double= 0.0,
    val date: Long = 0L,
    val comment: String? = null
)