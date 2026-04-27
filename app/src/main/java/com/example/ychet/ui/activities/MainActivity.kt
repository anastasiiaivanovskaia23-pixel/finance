package com.example.ychet.ui.activities

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ychet.R
import com.example.ychet.data.local.Transaction
import com.example.ychet.ui.adapters.TransactionAdapter
import com.example.ychet.viewmodel.FinanceViewModel
import com.example.ychet.viewmodel.FinanceViewModelFactory
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: FinanceViewModel
    private lateinit var transactionAdapter: TransactionAdapter
    private lateinit var pieChart: PieChart
    private lateinit var tvBalanceAmount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS)
        setContentView(R.layout.activity_main)
        makeFullscreen()

        // инициализация ViewModel
        val syncProgressBar = findViewById<ProgressBar>(R.id.syncProgressBar)
        val repository = (application as FinanceApp).repository
        lifecycleScope.launch {
            syncProgressBar.visibility = View.VISIBLE
            repository.syncFromFirestore()
            syncProgressBar.visibility = View.GONE
        }
        val factory = FinanceViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[FinanceViewModel::class.java]

        tvBalanceAmount = findViewById(R.id.tvBalanceAmount)
        pieChart = findViewById(R.id.pieChart)
        val rvTransactions = findViewById<RecyclerView>(R.id.rvTransactions)
        val ivSettings = findViewById<ImageView>(R.id.ivSettings)
        val btnAddTransaction = findViewById<ImageView>(R.id.btnAddTransaction)
        val btnDetails = findViewById<android.widget.Button>(R.id.btnDetails)
        val tvTransactionsTitle = findViewById<TextView>(R.id.tvTransactionsTitle)

        val etSearchMain = findViewById<EditText>(R.id.etSearchMain)
        val ivSortMain = findViewById<ImageView>(R.id.ivSortMain)
        val ivFilterMain = findViewById<ImageView>(R.id.ivFilterMain)

        transactionAdapter = TransactionAdapter(emptyList())
        rvTransactions.layoutManager = LinearLayoutManager(this)
        rvTransactions.adapter = transactionAdapter

        viewModel.allTransactions.observe(this) { transactions ->
            transactionAdapter.updateData(transactions.take(10))
            calculateBalance(transactions)
            updatePieChart(transactions)
        }

        //поиск транзакций
        etSearchMain.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                viewModel.setSearchQuery(s.toString())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        //сортировка
        ivSortMain.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menuInflater.inflate(R.menu.sort_menu, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.sort_date_desc -> viewModel.setSortOrder("DATE_DESC")
                    R.id.sort_date_asc -> viewModel.setSortOrder("DATE_ASC")
                    R.id.sort_amount_desc -> viewModel.setSortOrder("AMOUNT_DESC")
                    R.id.sort_amount_asc -> viewModel.setSortOrder("AMOUNT_ASC")
                }
                true
            }
            popup.show()
        }

        //фильтр по категориям
        ivFilterMain.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menu.add("Все категории")
            val categories = arrayOf("Еда", "Одежда", "Транспорт", "Товары для дома", "Стипендия", "Зарплата", "Другое")
            categories.forEach { popup.menu.add(it) }
            popup.setOnMenuItemClickListener { item ->
                val title = item.title.toString()
                viewModel.setCategoryFilter(if (title == "Все категории") "Все" else title)
                true
            }
            popup.show()
        }

        ivSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        btnAddTransaction.setOnClickListener {
            startActivity(Intent(this, AddTransactionActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        btnDetails.setOnClickListener {
            startActivity(Intent(this, StatisticsActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        tvTransactionsTitle.setOnClickListener {
            val intent = Intent(this, AllTransactionsActivity::class.java)
            val options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                this,
                findViewById(R.id.transactionContainer),
                "transition_transactions"
            )

            startActivity(intent, options.toBundle())
        }
    }

    //общий баланс
    private fun calculateBalance(transactions: List<Transaction>) {
        val sharedPreferences = getSharedPreferences("AppSettings", Context.MODE_PRIVATE)
        val currencySymbol = sharedPreferences.getString("CURRENCY_SYMBOL", "$")

        var totalBalance = 0.0
        for (t in transactions) {
            if (t.type == "Доход") totalBalance += t.amount else totalBalance -= t.amount
        }
        val formattedBalance = if (totalBalance % 1.0 == 0.0) totalBalance.toInt().toString() else totalBalance.toString()
        tvBalanceAmount.text = "$formattedBalance $currencySymbol"
    }

    //график
    private fun updatePieChart(transactions: List<Transaction>) {
        val expenses = transactions.filter { it.type == "Расход" }
        if (expenses.isEmpty()) {
            pieChart.clear()
            return
        }
        val categoryMap = HashMap<String, Float>()
        for (t in expenses) {
            val currentAmount = categoryMap[t.category] ?: 0f
            categoryMap[t.category] = currentAmount + t.amount.toFloat()
        }
        val entries = ArrayList<PieEntry>()
        for ((category, amount) in categoryMap) entries.add(PieEntry(amount, category))
        val dataSet = PieDataSet(entries, "Расходы")
        dataSet.colors = arrayListOf(
            Color.parseColor("#B39DDB"), Color.parseColor("#9575CD"),
            Color.parseColor("#7E57C2"), Color.parseColor("#512DA8")
        )
        dataSet.valueTextColor = Color.WHITE
        dataSet.valueTextSize = 12f
        pieChart.data = PieData(dataSet)
        pieChart.description.isEnabled = false
        pieChart.legend.isEnabled = false
        pieChart.isDrawHoleEnabled = true
        pieChart.holeRadius = 50f
        pieChart.setHoleColor(Color.TRANSPARENT)
        pieChart.animateY(1000)
        pieChart.invalidate()
    }
}