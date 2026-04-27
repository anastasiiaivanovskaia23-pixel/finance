package com.example.ychet.ui.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ychet.R
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.jvm.java

class RegisterActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        makeFullscreen()

        auth = FirebaseAuth.getInstance()

        val emailET = findViewById<EditText>(R.id.etRegisterLogin)
        val passwordET = findViewById<EditText>(R.id.etRegisterPassword)
        val confirmPasswordET = findViewById<EditText>(R.id.etRegisterConfirmPassword)
        val regBtn = findViewById<Button>(R.id.btnRegister)
        val toLoginTV = findViewById<TextView>(R.id.tvToLogin)

        //Кнопка регистрации
        regBtn.setOnClickListener {
            val email = emailET.text.toString().trim()
            val password = passwordET.text.toString().trim()
            val confirmPassword = confirmPasswordET.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(this, "Пароли не совпадают", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Некорректный формат email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(this, "Пароль должен быть не менее 6 символов", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            //Регистрация в Firebase
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser
                        user?.reload()?.addOnCompleteListener {
                            lifecycleScope.launch {
                                val repository = (application as FinanceApp).repository
                                repository.syncFromFirestore(forceRefresh = true)
                                goToMain()
                            }
                        }
                    } else {
                        Log.e("FIREBASE_LOG", "Ошибка: " + task.getException())
                        Toast.makeText(this, "Ошибка: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }
        //Переход на экран входа
        toLoginTV.setOnClickListener {
                startActivity(Intent(this, LoginActivity::class.java))
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                finish()
        }
    }
}