package com.example.ychet.ui.activities

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ychet.R
import com.example.ychet.ui.adapters.TransactionAdapter
import com.example.ychet.viewmodel.FinanceViewModel
import com.example.ychet.viewmodel.FinanceViewModelFactory
import com.google.android.material.chip.ChipGroup

class AllTransactionsActivity : AppCompatActivity() {

    private lateinit var viewModel: FinanceViewModel
    private lateinit var adapter: TransactionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS)
        setContentView(R.layout.activity_all_transactions)
        makeFullscreen()

        // инициализация ViewModel
        val repository = (application as FinanceApp).repository
        val factory = FinanceViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[FinanceViewModel::class.java]

        // настройка списка
        val rvAllTransactions = findViewById<RecyclerView>(R.id.rvAllTransactions)
        adapter = TransactionAdapter(emptyList())
        rvAllTransactions.layoutManager = LinearLayoutManager(this)
        rvAllTransactions.adapter = adapter

        // свайпы
        val swipeHandler = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                val transaction = adapter.getTransactionAt(position)

                if (direction == ItemTouchHelper.LEFT) {
                    viewModel.deleteTransaction(transaction)
                    Toast.makeText(this@AllTransactionsActivity, "Удалено", Toast.LENGTH_SHORT).show()
                } else {
                    val intent = Intent(this@AllTransactionsActivity, AddTransactionActivity::class.java)
                    intent.putExtra("TRANSACTION_ID", transaction.id)
                    startActivity(intent)
                    adapter.notifyItemChanged(position)
                }
            }

            override fun onChildDraw(
                c: Canvas, recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder,
                dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean
            ) {
                val itemView = viewHolder.itemView
                val paint = Paint()
                val iconMargin = (itemView.height - 48) / 2

                if (dX > 0) { //вправо редактирование
                    paint.color = Color.parseColor("#6200EE")
                    c.drawRect(itemView.left.toFloat(), itemView.top.toFloat(), dX, itemView.bottom.toFloat(), paint)
                    val icon = ContextCompat.getDrawable(this@AllTransactionsActivity, R.drawable.ic_edit)
                    icon?.let {
                        val top = itemView.top + (itemView.height - it.intrinsicHeight) / 2
                        val left = itemView.left + iconMargin
                        it.setBounds(left, top, left + it.intrinsicWidth, top + it.intrinsicHeight)
                        it.draw(c)
                    }
                } else if (dX < 0) { //влево удаление
                    paint.color = Color.parseColor("#FF5252")
                    c.drawRect(itemView.right.toFloat() + dX, itemView.top.toFloat(), itemView.right.toFloat(), itemView.bottom.toFloat(), paint)
                    val icon = ContextCompat.getDrawable(this@AllTransactionsActivity, R.drawable.ic_delete)
                    icon?.let {
                        val top = itemView.top + (itemView.height - it.intrinsicHeight) / 2
                        val right = itemView.right - iconMargin
                        it.setBounds(right - it.intrinsicWidth, top, right, top + it.intrinsicHeight)
                        it.draw(c)
                    }
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }
        ItemTouchHelper(swipeHandler).attachToRecyclerView(rvAllTransactions)

        viewModel.allTransactions.observe(this) { transactions ->
            adapter.updateData(transactions)
        }

        // поиск
        val etSearchAll = findViewById<EditText>(R.id.etSearchAll)
        etSearchAll.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                viewModel.setSearchQuery(s.toString())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // кнопки все,неделя,месяц
        val chipGroup = findViewById<ChipGroup>(R.id.chipGroupFilters)
        chipGroup.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.chipAll -> viewModel.setDateFilter(0)
                R.id.chipWeek -> viewModel.setDateFilter(7)
                R.id.chipMonth -> viewModel.setDateFilter(30)
            }
        }

        // типы транзакций
        val spinnerTypeFilter = findViewById<Spinner>(R.id.spinnerTypeFilter)
        val typeOptions = arrayOf("Все операции", "Доходы", "Расходы")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, typeOptions)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerTypeFilter.adapter = spinnerAdapter

        spinnerTypeFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (position) {
                    0 -> viewModel.setTypeFilter("Все")
                    1 -> viewModel.setTypeFilter("Доход")
                    2 -> viewModel.setTypeFilter("Расход")
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        //сортировка

        findViewById<ImageView>(R.id.ivSortAll).setOnClickListener { view ->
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
        findViewById<ImageView>(R.id.ivFilterAll).setOnClickListener { view ->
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

        findViewById<ImageView>(R.id.ivBackAll).setOnClickListener { supportFinishAfterTransition() }

        findViewById<ImageView>(R.id.btnAddTransactionAll).setOnClickListener {
            val intent = Intent(this, AddTransactionActivity::class.java)
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
    }

}