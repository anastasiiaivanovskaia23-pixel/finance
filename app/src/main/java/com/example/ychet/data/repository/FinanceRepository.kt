package com.example.ychet.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.ychet.data.local.TransactionDao
import com.example.ychet.data.local.Transaction
import com.example.ychet.data.local.User
import com.example.ychet.data.local.UserDao
import kotlinx.coroutines.tasks.await

class FinanceRepository(
    private val transactionDao: TransactionDao,
    private val userDao: UserDao,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val currentUserId: String
        get() = auth.currentUser?.uid ?:""

    // запоминаем, проверяем аккаунт пользователя
    suspend fun saveUserLocally(email: String, pass: String) {
        userDao.insertUser(User(email, pass))
    }

    suspend fun checkLocalUser(email: String, pass: String): Boolean {
        val user = userDao.getUserByEmail(email)
        return user != null && user.password == pass
    }

    // запись транзакции
    suspend fun addTransaction(transaction: Transaction) {
        val uid = currentUserId
        if (uid.isEmpty()) {
            Log.e("REPO", "Ошибка: UID пуст. Пользователь не вошел!")
            return
        }

        try {
            val newDocRef = firestore.collection("users").document(uid).collection("transactions").document()
            val finalTx = transaction.copy(
                userId = uid,
                firestoreId = newDocRef.id
            )
            transactionDao.insertTransaction(finalTx)
            Log.d("REPO", "Успешно сохранено в Room!")

            newDocRef.set(finalTx)

        } catch (e: Exception) {
            Log.e("REPO", "Критическая ошибка: ${e.message}")
        }
    }
    //изменение транзакции
    suspend fun updateTransaction(transaction: Transaction) {
        val uid = currentUserId
        val docId = transaction.firestoreId
        transactionDao.updateTransaction(transaction)
        if (uid.isNotEmpty() && docId != null) {
            try {
                firestore.collection("users")
                    .document(uid)
                    .collection("transactions")
                    .document(docId)
                    .set(transaction)
                    .await()
            } catch (e: Exception) {
            }
        }
    }
    //загрузка из базы firebase
    suspend fun syncFromFirestore(forceRefresh: Boolean = false) {
        val uid = currentUserId
        if (uid.isEmpty()) return
        val localCount = transactionDao.getTransactionCount(uid)
        if (localCount == 0 || forceRefresh) {
            try {
                val snapshot = firestore.collection("users")
                    .document(uid)
                    .collection("transactions")
                    .get()
                    .await()

                val remoteTransactions = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Transaction::class.java)?.copy(firestoreId = doc.id)
                }
                Log.d("SYNC_DEBUG", "Скачано из облака: ${remoteTransactions.size} записей")

                remoteTransactions.forEach { transaction ->
                    transactionDao.insertTransaction(transaction)
                }
            } catch (e: Exception) {
                Log.e("Sync", "Ошибка загрузки: ${e.message}")
            }
        }
    }
    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.deleteTransaction(transaction)
        val uid = currentUserId
        val docId = transaction.firestoreId
        if (uid.isNotEmpty() && docId != null) {
            firestore.collection("users")
                .document(uid)
                .collection("transactions")
                .document(docId)
                .delete()
        }
    }

    fun getFilteredTransactions(query: String, minDate: Long) =
        transactionDao.getFilteredTransactions(currentUserId, query, minDate)

    // получение одной конкретной транзакции для редактирования
    suspend fun getTransactionById(id: Long) = transactionDao.getTransactionById(id)

    suspend fun logout() {
        auth.signOut()
        transactionDao.clearAllData()
    }
}