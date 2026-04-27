package com.example.ychet.ui.activities

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ychet.R

//убирает стандартные кнопки телефона и строку состояния
fun AppCompatActivity.makeFullscreen() {
    val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
    windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
    windowInsetsController.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
}
fun AppCompatActivity.goToMain(){
    startActivity(Intent(this, MainActivity::class.java))
    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
    finish()
}
