package com.example.ychet.ui.activities

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.os.Build
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.ViewModelProvider
import com.example.ychet.R
import com.example.ychet.data.local.Transaction
import com.example.ychet.viewmodel.FinanceViewModel
import com.example.ychet.viewmodel.FinanceViewModelFactory
import java.text.SimpleDateFormat
import java.util.*

class AddTransactionActivity : AppCompatActivity() {

    private lateinit var viewModel: FinanceViewModel
    private var selectedDateInMillis: Long = 0L
    private var transactionId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_transaction)
        makeFullscreen()

        // инициализация ViewModel
        val repository = (application as FinanceApp).repository
        val factory = FinanceViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[FinanceViewModel::class.java]

        // элементы экрана
        val rgType = findViewById<RadioGroup>(R.id.rgType)
        val rbIncome = findViewById<RadioButton>(R.id.rbIncome)
        val rbExpense = findViewById<RadioButton>(R.id.rbExpense)
        val etAmount = findViewById<EditText>(R.id.etAmount)
        val spinnerCategory = findViewById<Spinner>(R.id.spinnerCategory)
        val etDate = findViewById<EditText>(R.id.etDate)
        val etComment = findViewById<EditText>(R.id.etComment)
        val btnAdd = findViewById<AppCompatButton>(R.id.btnAddTransaction)
        val btnCancel = findViewById<AppCompatButton>(R.id.btnCancelTransaction)

        val tvTitleAdd = findViewById<TextView>(R.id.tvTitleAdd)

        // категории
        val categories = arrayOf("Еда", "Одежда", "Транспорт", "Товары для дома", "Стипендия", "Зарплата", "Другое")
        val adapterSpinner = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        adapterSpinner.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = adapterSpinner

        // определения режима (правка или добавление)
        transactionId = intent.getLongExtra("TRANSACTION_ID", -1L)

        if (transactionId != -1L) {
            tvTitleAdd.text = "Редактирование"
            btnAdd.text = "Сохранить"
            viewModel.loadTransaction(transactionId)
        } else {
            tvTitleAdd.text = "Добавление"
            btnAdd.text = "Добавить"
        }

        // подписка на данные для заполнения полей при редактировании
        viewModel.editingTransaction.observe(this) { transaction ->
            transaction?.let {
                etAmount.setText(it.amount.toString())
                etComment.setText(it.comment)
                selectedDateInMillis = it.date

                val cal = Calendar.getInstance().apply { timeInMillis = it.date }
                updateDateEditText(etDate, cal)

                if (it.type == "Доход") rbIncome.isChecked = true else rbExpense.isChecked = true

                val categoryIndex = categories.indexOf(it.category)
                if (categoryIndex != -1) spinnerCategory.setSelection(categoryIndex)
            }
        }

        // календарь
        val calendar = Calendar.getInstance()
        if (transactionId == -1L) {
            selectedDateInMillis = calendar.timeInMillis
            updateDateEditText(etDate, calendar)
        }

        etDate.setOnClickListener {
            DatePickerDialog(this, { _, year, month, day ->
                calendar.set(year, month, day)
                selectedDateInMillis = calendar.timeInMillis
                updateDateEditText(etDate, calendar)
            },
                calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnCancel.setOnClickListener { finish() }

        btnAdd.setOnClickListener {
            val amountStr = etAmount.text.toString().trim()
            val comment = etComment.text.toString().trim()
            val category = spinnerCategory.selectedItem.toString()
            val type = if (rgType.checkedRadioButtonId == R.id.rbIncome) "Доход" else "Расход"

            if (amountStr.isEmpty()) {
                Toast.makeText(this, "Введите сумму", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amount = amountStr.toDoubleOrNull() ?: 0.0

            if (transactionId != -1L) {
                val currentTx = viewModel.editingTransaction.value
                if (currentTx != null) {
                    val updatedTransaction = currentTx.copy(
                        type = type,
                        category = category,
                        amount = amount,
                        date = selectedDateInMillis,
                        comment = comment
                    )
                    viewModel.updateTransaction(updatedTransaction)
                    Toast.makeText(this, "Изменения сохранены", Toast.LENGTH_SHORT).show()
                }
            } else {
                viewModel.addTransaction(type, category, amount, selectedDateInMillis, comment)
                Toast.makeText(this, "Транзакция добавлена", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }

    private fun updateDateEditText(editText: EditText, calendar: Calendar) {
        val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        editText.setText(sdf.format(calendar.time))
    }
}