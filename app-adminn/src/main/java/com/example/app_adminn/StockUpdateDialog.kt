package com.example.app_adminn

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.example.app_adminn.R
import com.example.app_adminn.models.Product

class StockUpdateDialog(
    private val context: Context,
    private val product: Product,
    private val onStockAdd: (product: Product, addAmount: Int) -> Unit
) {

    fun show() {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_stock_update, null)

        val tvProductName: TextView = dialogView.findViewById(R.id.tvDialogProductName)
        val tvCurrentStock: TextView = dialogView.findViewById(R.id.tvCurrentStock)
        val etAddAmount: EditText = dialogView.findViewById(R.id.etAddAmount)
        val btnCancel: Button = dialogView.findViewById(R.id.btnCancel)
        val btnConfirm: Button = dialogView.findViewById(R.id.btnConfirm)

        tvProductName.text = product.name
        tvCurrentStock.text = "Stock saat ini: ${product.stock ?: 0}"
        etAddAmount.setText("0")

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirm.setOnClickListener {
            val addAmountStr = etAddAmount.text.toString().trim()

            if (addAmountStr.isEmpty()) {
                Toast.makeText(context, "Jumlah tambahan tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val addAmount = addAmountStr.toIntOrNull()
            if (addAmount == null || addAmount < 0) {
                Toast.makeText(context, "Jumlah tambahan harus berupa angka positif", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (addAmount == 0) {
                Toast.makeText(context, "Jumlah tambahan harus lebih dari 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            onStockAdd(product, addAmount)
            dialog.dismiss()
        }

        dialog.show()
    }
}