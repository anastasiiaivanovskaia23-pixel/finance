package com.example.ychet.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.example.ychet.R
import com.google.firebase.auth.FirebaseAuth

class StartActivity: AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        makeFullscreen()


        //если пользователь уже авторизировался, перекидываем на главный экран
        if (FirebaseAuth.getInstance().currentUser != null) {
            goToMain()
            return
        }

        setContentView(R.layout.activity_start)

        val btnLogin = findViewById<AppCompatButton>(R.id.btnStartLogin)
        val btnRegister = findViewById<AppCompatButton>(R.id.btnStartRegister)

        //переход в окно входа
        btnLogin.setOnClickListener {
                startActivity(Intent(this, LoginActivity::class.java))
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                finish()
        }

        //переход в окно регистрации
        btnRegister.setOnClickListener {
                startActivity(Intent(this, RegisterActivity::class.java))
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                finish()
        }
    }
}