package com.example.ychet.ui.adapters

import android.content.Context // ДОБАВИЛИ ИМПОРТ
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ychet.R
import com.example.ychet.data.local.Transaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionAdapter(private var transactions: List<Transaction>) :
    RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    class TransactionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvAmount: TextView = view.findViewById(R.id.tvTransactionAmount)
        val tvCategory: TextView = view.findViewById(R.id.tvTransactionCategory)
        val ivExpand: ImageView = view.findViewById(R.id.ivExpand)
        val llDetails: LinearLayout = view.findViewById(R.id.llDetails)
        val tvFullDate: TextView = view.findViewById(R.id.tvFullDate)
        val tvFullComment: TextView = view.findViewById(R.id.tvFullComment)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactions[position]

        val sharedPreferences = holder.itemView.context.getSharedPreferences("AppSettings", Context.MODE_PRIVATE)
        val currencySymbol = sharedPreferences.getString("CURRENCY_SYMBOL", "$")

        val formattedAmount = if (transaction.amount % 1.0 == 0.0) {
            transaction.amount.toInt().toString()
        } else {
            transaction.amount.toString()
        }

        if (transaction.type == "Доход") {
            holder.tvAmount.text = "+ $formattedAmount $currencySymbol"
            holder.tvAmount.setTextColor(Color.parseColor("#4CAF50")) //зеленый для доходов
        } else {
            holder.tvAmount.text = "- $formattedAmount $currencySymbol"
            holder.tvAmount.setTextColor(Color.parseColor("#FF5252")) //красный для расходов
        }

        holder.tvCategory.text = transaction.category

        val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        holder.tvFullDate.text = sdf.format(Date(transaction.date))

        holder.tvFullComment.text = if (!transaction.comment.isNullOrEmpty()) transaction.comment else "Нет комментария"

        var isExpanded = false
        holder.llDetails.visibility = View.GONE
        holder.ivExpand.rotation = 0f

        holder.itemView.setOnClickListener {
            isExpanded = !isExpanded
            if (isExpanded) {
                holder.llDetails.visibility = View.VISIBLE
                holder.ivExpand.rotation = 180f
            } else {
                holder.llDetails.visibility = View.GONE
                holder.ivExpand.rotation = 0f
            }
        }
    }

    override fun getItemCount() = transactions.size

    fun getTransactionAt(position: Int): Transaction {
        return transactions[position]
    }

    fun updateData(newList: List<Transaction>) {
        this.transactions = newList
        notifyDataSetChanged()
    }
}