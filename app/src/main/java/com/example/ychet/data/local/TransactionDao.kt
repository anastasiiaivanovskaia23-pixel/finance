package com.example.ychet.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions WHERE userId = :userId AND comment LIKE :query ORDER BY date DESC")
    fun getAllTransactions(userId: String, query: String): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE userId = :userId AND comment LIKE :query AND date >= :minDate ORDER BY date DESC")
    fun getFilteredTransactions(userId: String, query: String, minDate: Long): Flow<List<Transaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions")
    suspend fun clearAllData()

    @Query("SELECT COUNT(*) FROM transactions WHERE userId = :userId")
    suspend fun getTransactionCount(userId: String): Int
}