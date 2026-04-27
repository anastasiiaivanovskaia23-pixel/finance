package com.example.ychet.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.ychet.R
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private var isThemeSpinnerInitialized = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        makeFullscreen()

        auth = FirebaseAuth.getInstance()

        val ivBack = findViewById<ImageView>(R.id.ivBack)
        val spinnerTheme = findViewById<Spinner>(R.id.spinnerTheme)
        val spinnerCurrency = findViewById<Spinner>(R.id.spinnerCurrency)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val tvAbout = findViewById<TextView>(R.id.tvAbout)

        val sharedPreferences = getSharedPreferences("AppSettings", Context.MODE_PRIVATE)

        // выбор темы
        val themes = arrayOf("Светлая", "Темная")
        val themeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, themes)
        themeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerTheme.adapter = themeAdapter

        val savedTheme = sharedPreferences.getString("THEME", "Светлая")
        spinnerTheme.setSelection(themeAdapter.getPosition(savedTheme))

        spinnerTheme.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!isThemeSpinnerInitialized) {
                    isThemeSpinnerInitialized = true
                    return
                }

                val selectedTheme = themes[position]
                sharedPreferences.edit().putString("THEME", selectedTheme).apply()

                when (selectedTheme) {
                    "Светлая" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                    "Темная" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // выбор валюты
        val currencies = arrayOf("Доллар ($)", "Рубль (₽)", "Тенге (₸)", "Евро (€)")
        val currencyAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, currencies)
        currencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCurrency.adapter = currencyAdapter

        val savedCurrency = sharedPreferences.getString("CURRENCY", "Доллар ($)")
        spinnerCurrency.setSelection(currencyAdapter.getPosition(savedCurrency))

        spinnerCurrency.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedCurrency = currencies[position]

                val symbol = selectedCurrency.substringAfter("(").replace(")", "")

                sharedPreferences.edit()
                    .putString("CURRENCY", selectedCurrency)
                    .putString("CURRENCY_SYMBOL", symbol)
                    .apply()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // выход из аккаунта
        btnLogout.setOnClickListener {
            val repository = (application as FinanceApp).repository

            lifecycleScope.launch {
                repository.logout()
                val intent = Intent(this@SettingsActivity, StartActivity::class.java)
                // Очищаем историю экранов
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                finish()
            }
        }

        // о приложении
        tvAbout.setOnClickListener {
            val builder = AlertDialog.Builder(this)
            builder.setTitle("О приложении")

            val message = """
        Версия: 1.1.1
        Разработчики: Ивановская А.А., Павлова А.Н.
    """.trimIndent()

            builder.setMessage(message)

            builder.setPositiveButton("Закрыть") { dialog, _ ->
                dialog.dismiss()
            }
            val dialog = builder.create()
            dialog.show()
        }

        ivBack.setOnClickListener {
            goToMain()
        }
    }
}