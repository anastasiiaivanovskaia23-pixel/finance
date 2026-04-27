package com.example.ychet.ui.activities

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.ychet.R
import com.example.ychet.data.local.Transaction
import com.example.ychet.viewmodel.FinanceViewModel
import com.example.ychet.viewmodel.FinanceViewModelFactory
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StatisticsActivity : AppCompatActivity() {

    private lateinit var viewModel: FinanceViewModel

    private lateinit var pieChartStats: PieChart
    private lateinit var lineChartStats: LineChart

    private lateinit var tvTotalIncome: TextView
    private lateinit var tvTotalExpense: TextView
    private lateinit var tvTotalBalance: TextView
    private lateinit var tvPeriod: TextView
    private var isPieChartVisible = true
    private val periodNames = arrayOf("Все время", "Неделя", "Месяц", "Год")
    private val periodDays = arrayOf(0, 7, 30, 365)
    private var currentPeriodIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistics)
        makeFullscreen()

        val repository = (application as FinanceApp).repository
        val factory = FinanceViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[FinanceViewModel::class.java]

        // Элементы
        pieChartStats = findViewById(R.id.pieChartStats)
        lineChartStats = findViewById(R.id.lineChartStats)
        tvTotalIncome = findViewById(R.id.tvTotalIncome)
        tvTotalExpense = findViewById(R.id.tvTotalExpense)
        tvTotalBalance = findViewById(R.id.tvTotalBalance)
        tvPeriod = findViewById(R.id.tvPeriod)

        val ivBackStats = findViewById<ImageView>(R.id.ivBackStats)
        val ivToggleChart = findViewById<ImageView>(R.id.ivToggleChart)
        val ivFilterStats = findViewById<ImageView>(R.id.ivFilterStats)
        val tvPrevPeriod = findViewById<TextView>(R.id.tvPrevPeriod)
        val tvNextPeriod = findViewById<TextView>(R.id.tvNextPeriod)

        ivBackStats.setOnClickListener { finish() }

        ivToggleChart.setOnClickListener {
            isPieChartVisible = !isPieChartVisible
            if (isPieChartVisible) {
                pieChartStats.visibility = View.VISIBLE
                lineChartStats.visibility = View.GONE
            } else {
                pieChartStats.visibility = View.GONE
                lineChartStats.visibility = View.VISIBLE
            }
            viewModel.allTransactions.value?.let { updateCharts(it) }
        }

        // выбор периода
        tvPrevPeriod.setOnClickListener {
            currentPeriodIndex = if (currentPeriodIndex - 1 < 0) periodNames.size - 1 else currentPeriodIndex - 1
            applyPeriodFilter()
        }

        tvNextPeriod.setOnClickListener {
            currentPeriodIndex = (currentPeriodIndex + 1) % periodNames.size
            applyPeriodFilter()
        }

        // фильтр по типу
        ivFilterStats.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menu.add("Все операции")
            popup.menu.add("Доходы")
            popup.menu.add("Расходы")

            popup.setOnMenuItemClickListener { item ->
                when (item.title) {
                    "Все операции" -> viewModel.setTypeFilter("Все")
                    "Доходы" -> viewModel.setTypeFilter("Доход")
                    "Расходы" -> viewModel.setTypeFilter("Расход")
                }
                true
            }
            popup.show()
        }
        viewModel.allTransactions.observe(this) { transactions ->
            updateStatistics(transactions)
            updateCharts(transactions)
        }
    }

    private fun applyPeriodFilter() {
        tvPeriod.text = periodNames[currentPeriodIndex]
        viewModel.setDateFilter(periodDays[currentPeriodIndex])
    }

    private fun updateStatistics(transactions: List<Transaction>) {
        val sharedPreferences = getSharedPreferences("AppSettings", Context.MODE_PRIVATE)
        val currencySymbol = sharedPreferences.getString("CURRENCY_SYMBOL", "$")

        var totalIncome = 0.0
        var totalExpense = 0.0
        for (t in transactions) {
            if (t.type == "Доход") totalIncome += t.amount
            else if (t.type == "Расход") totalExpense += t.amount
        }
        val totalBalance = totalIncome - totalExpense
        tvTotalIncome.text = "+ ${formatAmount(totalIncome)} $currencySymbol"
        tvTotalExpense.text = "- ${formatAmount(totalExpense)} $currencySymbol"
        tvTotalBalance.text = "${formatAmount(totalBalance)} $currencySymbol"
    }

    private fun formatAmount(amount: Double): String {
        return if (amount % 1.0 == 0.0) amount.toInt().toString() else String.format("%.2f", amount)
    }

    private fun updateCharts(transactions: List<Transaction>) {
        if (isPieChartVisible) {
            updatePieChart(transactions)
        } else {
            updateLineChart(transactions)
        }
    }

    //круговая диаграмма
    private fun updatePieChart(transactions: List<Transaction>) {
        if (transactions.isEmpty()) {
            pieChartStats.clear()
            return
        }

        val isNightMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val textColor = if (isNightMode) Color.WHITE else Color.BLACK

        val categoryMap = HashMap<String, Float>()
        for (t in transactions) {
            val currentAmount = categoryMap[t.category] ?: 0f
            categoryMap[t.category] = currentAmount + t.amount.toFloat()
        }

        val entries = ArrayList<PieEntry>()
        for ((category, amount) in categoryMap) entries.add(PieEntry(amount, category))

        val dataSet = PieDataSet(entries, "")
        dataSet.colors = listOf(
            Color.parseColor("#B39DDB"), Color.parseColor("#9575CD"),
            Color.parseColor("#7E57C2"), Color.parseColor("#512DA8"),
            Color.parseColor("#D1C4E9")
        )

        dataSet.valueTextColor = Color.WHITE
        dataSet.valueTextSize = 14f

        pieChartStats.data = PieData(dataSet)
        pieChartStats.description.isEnabled = false
        pieChartStats.isDrawHoleEnabled = true
        pieChartStats.holeRadius = 45f
        pieChartStats.setHoleColor(Color.TRANSPARENT)

        pieChartStats.legend.isEnabled = true
        pieChartStats.legend.isWordWrapEnabled = true
        pieChartStats.legend.textColor = textColor

        pieChartStats.animateY(800)
        pieChartStats.invalidate()
    }

    // линейный график
    private fun updateLineChart(transactions: List<Transaction>) {
        if (transactions.isEmpty()) {
            lineChartStats.clear()
            return
        }

        val isNightMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val textColor = if (isNightMode) Color.WHITE else Color.BLACK

        val sorted = transactions.sortedBy { it.date }

        val sdf = SimpleDateFormat("dd.MM", Locale.getDefault())
        val dailyData = linkedMapOf<String, Pair<Float, Float>>()

        for (t in sorted) {
            val dateStr = sdf.format(Date(t.date))
            val current = dailyData[dateStr] ?: Pair(0f, 0f)
            if (t.type == "Доход") {
                dailyData[dateStr] = Pair(current.first + t.amount.toFloat(), current.second)
            } else {
                dailyData[dateStr] = Pair(current.first, current.second + t.amount.toFloat())
            }
        }

        val incomeEntries = ArrayList<Entry>()
        val expenseEntries = ArrayList<Entry>()
        val labels = ArrayList<String>()

        var index = 0f
        for ((dateStr, amounts) in dailyData) {
            labels.add(dateStr)
            incomeEntries.add(Entry(index, amounts.first))
            expenseEntries.add(Entry(index, amounts.second))
            index += 1f
        }

        val incomeSet = LineDataSet(incomeEntries, "Доходы").apply {
            color = Color.parseColor("#4CAF50")
            setCircleColor(Color.parseColor("#4CAF50"))
            lineWidth = 3f
            valueTextSize = 10f
            valueTextColor = textColor
        }

        val expenseSet = LineDataSet(expenseEntries, "Расходы").apply {
            color = Color.parseColor("#FF5252")
            setCircleColor(Color.parseColor("#FF5252"))
            lineWidth = 3f
            valueTextSize = 10f
            valueTextColor = textColor
        }

        val data = LineData()
        if (incomeEntries.isNotEmpty()) data.addDataSet(incomeSet)
        if (expenseEntries.isNotEmpty()) data.addDataSet(expenseSet)

        lineChartStats.data = data

        val xAxis = lineChartStats.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        xAxis.granularity = 1f
        xAxis.isGranularityEnabled = true
        xAxis.setDrawGridLines(false)

        xAxis.textColor = textColor
        lineChartStats.axisLeft.textColor = textColor
        lineChartStats.legend.textColor = textColor

        lineChartStats.axisRight.isEnabled = false
        lineChartStats.description.isEnabled = false
        lineChartStats.animateX(800)
        lineChartStats.invalidate()
    }
}