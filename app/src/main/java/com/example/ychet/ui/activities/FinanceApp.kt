package com.example.ychet.ui.activities

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.example.ychet.data.local.AppDatabase
import com.example.ychet.data.repository.FinanceRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FinanceApp : Application() {

    val database by lazy { AppDatabase.getDatabase(this) }

    val repository by lazy {
        FinanceRepository(
            auth = FirebaseAuth.getInstance(),
            firestore = FirebaseFirestore.getInstance(),
            userDao = database.userDao(),
            transactionDao = database.transactionDao()
        )
    }

    override fun onCreate() {
        super.onCreate()

        val sharedPreferences = getSharedPreferences("AppSettings", Context.MODE_PRIVATE)

        val savedTheme = sharedPreferences.getString("THEME", "Светлая")

        when (savedTheme) {
            "Светлая" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            "Темная" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) {
            CoroutineScope(Dispatchers.IO).launch {
                repository.syncFromFirestore()
            }
        }
    }
}