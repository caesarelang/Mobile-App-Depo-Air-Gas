package com.example.app_adminn

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.R
import com.example.app_adminn.adapter.ProductAdapter
import com.example.app_adminn.models.Product
import com.example.app_adminn.network.MessageResponse
import com.example.app_adminn.network.ProductResponse
import com.example.app_adminn.network.RetrofitClient
import com.example.app_adminn.network.StockResponse
import com.google.android.material.floatingactionbutton.FloatingActionButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProductListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var productAdapter: ProductAdapter
    private lateinit var fabAddProduct: FloatingActionButton
    private lateinit var progressBar: View

    // Keep track of active calls
    private val calls = mutableListOf<Call<*>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_list)

        supportActionBar?.title = "Products"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        recyclerView = findViewById(R.id.recyclerViewProducts)
        fabAddProduct = findViewById(R.id.fabAddProduct)
        progressBar = findViewById(R.id.progressBar)

        setupRecyclerView()

        fabAddProduct.setOnClickListener {
            startActivity(Intent(this, AddEditProductActivity::class.java))
        }

        loadProducts()
    }

    override fun onResume() {
        super.onResume()
        loadProducts()
    }

    private fun setupRecyclerView() {
        productAdapter = ProductAdapter(arrayListOf(), object : ProductAdapter.OnItemClickListener {
            override fun onItemClick(product: Product) {
                val intent = Intent(this@ProductListActivity, AddEditProductActivity::class.java)
                intent.putExtra(AddEditProductActivity.EXTRA_PRODUCT_ID, product.id)
                startActivity(intent)
            }

            override fun onDeleteClick(product: Product) {
                deleteProduct(product.id ?: return)
            }

            override fun onAddStockClick(product: Product) {
                val stockDialog = StockUpdateDialog(this@ProductListActivity, product) { updatedProduct, addAmount ->
                    addProductStock(updatedProduct.id ?: return@StockUpdateDialog, addAmount)
                }
                stockDialog.show()
            }
        })

        recyclerView.apply {
            layoutManager = LinearLayoutManager(this@ProductListActivity)
            adapter = productAdapter
        }
    }

    private fun loadProducts() {
        progressBar.visibility = View.VISIBLE

        val call = RetrofitClient.instance.getAllProducts()
        calls.add(call)

        call.enqueue(object : Callback<ProductResponse> {
            override fun onResponse(call: Call<ProductResponse>, response: Response<ProductResponse>) {
                calls.remove(call)
                progressBar.visibility = View.GONE

                if (response.isSuccessful) {
                    val products = response.body()?.data ?: emptyList()
                    productAdapter.setProducts(products)

                    if (products.isEmpty()) {
                        findViewById<View>(R.id.tvNoProducts).visibility = View.VISIBLE
                    } else {
                        findViewById<View>(R.id.tvNoProducts).visibility = View.GONE
                    }
                } else {
                    Toast.makeText(this@ProductListActivity, "Failed to load products", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ProductResponse>, t: Throwable) {
                calls.remove(call)
                progressBar.visibility = View.GONE
                Toast.makeText(this@ProductListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun deleteProduct(id: Long) {
        progressBar.visibility = View.VISIBLE

        val call = RetrofitClient.instance.deleteProduct(id)
        calls.add(call)

        call.enqueue(object : Callback<MessageResponse> {
            override fun onResponse(call: Call<MessageResponse>, response: Response<MessageResponse>) {
                calls.remove(call)
                progressBar.visibility = View.GONE

                if (response.isSuccessful) {
                    Toast.makeText(this@ProductListActivity, "Product deleted successfully", Toast.LENGTH_SHORT).show()
                    loadProducts()
                } else {
                    Toast.makeText(this@ProductListActivity, "Failed to delete product", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<MessageResponse>, t: Throwable) {
                calls.remove(call)
                progressBar.visibility = View.GONE
                Toast.makeText(this@ProductListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun addProductStock(productId: Long, addAmount: Int) {
        // Show loading
        progressBar.visibility = View.VISIBLE

        // Log the request for debugging
        Log.d("ProductListActivity", "Adding stock - ProductId: $productId, AddAmount: $addAmount")

        val call = RetrofitClient.instance.addProductStock(productId, addAmount)
        calls.add(call)

        call.enqueue(object : Callback<StockResponse> {
            override fun onResponse(call: Call<StockResponse>, response: Response<StockResponse>) {
                calls.remove(call)
                progressBar.visibility = View.GONE

                Log.d("ProductListActivity", "Stock response received - Code: ${response.code()}")

                if (response.isSuccessful) {
                    val stockResponse = response.body()
                    Log.d("ProductListActivity", "Stock response body: $stockResponse")

                    if (stockResponse?.success == true) {
                        val stockData = stockResponse.data
                        Toast.makeText(
                            this@ProductListActivity,
                            "Stock berhasil ditambahkan! Stock baru: ${stockData.newStock}",
                            Toast.LENGTH_SHORT
                        ).show()
                        loadProducts() // Refresh the product list
                    } else {
                        val errorMessage = stockResponse?.message ?: "Gagal menambah stock"
                        Log.e("ProductListActivity", "Stock addition failed: $errorMessage")
                        Toast.makeText(
                            this@ProductListActivity,
                            errorMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("ProductListActivity", "HTTP Error ${response.code()}: $errorBody")
                    Toast.makeText(
                        this@ProductListActivity,
                        "Gagal menambah stock (HTTP ${response.code()})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onFailure(call: Call<StockResponse>, t: Throwable) {
                calls.remove(call)
                progressBar.visibility = View.GONE

                Log.e("ProductListActivity", "Network error adding stock", t)
                Toast.makeText(
                    this@ProductListActivity,
                    "Error jaringan: ${t.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    override fun onDestroy() {
        for (call in calls) {
            if (!call.isCanceled && !call.isExecuted) {
                call.cancel()
            }
        }
        calls.clear()
        super.onDestroy()
    }
}