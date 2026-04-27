package com.example.ychet.ui.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.lifecycleScope
import com.example.ychet.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import kotlinx.coroutines.launch

class LoginActivity: AppCompatActivity() {
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        makeFullscreen()

        auth = FirebaseAuth.getInstance()

        //Если авторизированны, сразу переходим к главному экрану
        if (auth.currentUser != null) {
            goToMain()
        }

        val emailET = findViewById<EditText>(R.id.etLoginUsername)
        val passwordET = findViewById<EditText>(R.id.etLoginPassword)
        val loginBtn = findViewById<AppCompatButton>(R.id.btnLogin)
        val toRegisterTV = findViewById<TextView>(R.id.tvGoToRegister)
        val tvForgot = findViewById<TextView>(R.id.tvForgotPassword)

        //Кнопка входа
        loginBtn.setOnClickListener {
            val email = emailET.text.toString().trim()
            val password = passwordET.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show()
            }
            else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Некорректный формат email", Toast.LENGTH_SHORT).show()
            }
            else {
                auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this) { task ->
                        if (task.isSuccessful) {
                            val repository = (application as FinanceApp).repository
                            lifecycleScope.launch {
                                repository.syncFromFirestore(forceRefresh = true)
                                Toast.makeText(this@LoginActivity, "Вход выполнен!", Toast.LENGTH_SHORT).show()
                                goToMain()
                            }
                        } else {
                            // Если Firebase не смог войти, проверяем локальную базу
                            val repository = (application as FinanceApp).repository

                            lifecycleScope.launch {
                                val isLocalValid = repository.checkLocalUser(email, password)

                                if (isLocalValid) {
                                    Toast.makeText(this@LoginActivity, "Вход выполнен (офлайн)", Toast.LENGTH_SHORT).show()
                                    goToMain()
                                } else {
                                    val exception = task.exception
                                    if (exception is FirebaseAuthInvalidCredentialsException) {
                                        Toast.makeText(this@LoginActivity, "Неверный логин или пароль", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(this@LoginActivity, "Ошибка: ${exception?.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    }

            }
        }

        //Забыли пароль?
        tvForgot.setOnClickListener {
            val emailET = EditText(this)
            emailET.hint = "example@mail.com"

            val dialog = AlertDialog.Builder(this)
                .setTitle("Восстановление пароля")
                .setMessage("Введите ваш Email, и мы отправим ссылку для сброса пароля")
                .setView(emailET)
                .setPositiveButton("Отправить") { _, _ ->
                    val email = emailET.text.toString().trim()
                    if (email.isNotEmpty()) {
                        resetPassword(email)
                    } else {
                        Toast.makeText(this, "Введите Email", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Отмена", null)
                .create()

            dialog.show()
        }

        //Переход в окно регистрации
        toRegisterTV.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            finish()
        }
    }

    //Сообщение о сбросе пароля
    private fun resetPassword(email: String) {
        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Письмо отправлено на $email", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Ошибка: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }
}