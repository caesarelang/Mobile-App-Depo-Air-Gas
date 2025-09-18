package com.example.app_adminn

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.app_adminn.R
import com.example.app_adminn.models.Product
import com.example.app_adminn.network.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class AddEditProductActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PRODUCT_ID = "extra_product_id"
        private const val REQUEST_PICK_IMAGE = 100
        private const val TAG = "AddEditProductActivity"
    }

    private lateinit var etName: EditText
    private lateinit var etDescription: EditText
    private lateinit var etPrice: EditText
    private lateinit var etStock: EditText
    private lateinit var imgProduct: ImageView
    private lateinit var btnAddImage: Button
    private lateinit var btnSave: Button
    private lateinit var progressBar: ProgressBar

    private var productId: Long? = null
    private var selectedImageUri: Uri? = null
    private var imageUrl: String? = null
    private var isEditMode = false

    // Keep track of active calls
    private val calls = mutableListOf<Call<*>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_product)

        initViews()

        // Check if we're in edit mode
        productId = intent.getLongExtra(EXTRA_PRODUCT_ID, -1L)
        isEditMode = productId != -1L

        supportActionBar?.title = if (isEditMode) "Edit Product" else "Add Product"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        if (isEditMode) {
            loadProductDetails(productId!!)
        }

        btnAddImage.setOnClickListener {
            openGallery()
        }

        btnSave.setOnClickListener {
            saveProduct()
        }
    }

    private fun initViews() {
        etName = findViewById(R.id.etProductName)
        etDescription = findViewById(R.id.etProductDescription)
        etPrice = findViewById(R.id.etProductPrice)
        etStock = findViewById(R.id.etProductStock)
        imgProduct = findViewById(R.id.imgProductPreview)
        btnAddImage = findViewById(R.id.btnAddImage)
        btnSave = findViewById(R.id.btnSaveProduct)
        progressBar = findViewById(R.id.progressBar)
    }

    private fun loadProductDetails(id: Long) {
        progressBar.visibility = View.VISIBLE

        val call = RetrofitClient.instance.getProduct(id)
        calls.add(call)

        call.enqueue(object : Callback<ProductDetailResponse> {
            override fun onResponse(call: Call<ProductDetailResponse>, response: Response<ProductDetailResponse>) {
                calls.remove(call)
                progressBar.visibility = View.GONE

                if (response.isSuccessful) {
                    val product = response.body()?.data
                    product?.let {
                        etName.setText(it.name)
                        etDescription.setText(it.description)
                        etPrice.setText(it.price?.toString())
                        etStock.setText(it.stock?.toString())
                        imageUrl = it.image

                        Glide.with(this@AddEditProductActivity)
                            .load(it.image)
                            .placeholder(R.drawable.placeholder_image)
                            .error(R.drawable.placeholder_image)
                            .into(imgProduct)

                        if ((it.stock ?: 0) == 0) {
                            Toast.makeText(
                                this@AddEditProductActivity,
                                "Segera update stok, produk ini habis!",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                } else {
                    Toast.makeText(this@AddEditProductActivity, "Gagal load produk detail", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }

            override fun onFailure(call: Call<ProductDetailResponse>, t: Throwable) {
                calls.remove(call)
                progressBar.visibility = View.GONE
                Toast.makeText(this@AddEditProductActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
        })
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, REQUEST_PICK_IMAGE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PICK_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            selectedImageUri = data.data
            selectedImageUri?.let {
                try {
                    Glide.with(this)
                        .load(it)
                        .into(imgProduct)
                } catch (e: Exception) {
                    Log.e(TAG, "Error saat memilih gambar: ${e.message}", e)
                    Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveProduct() {
        val name = etName.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val priceStr = etPrice.text.toString().trim()
        val stockStr = etStock.text.toString().trim()

        // Validate inputs
        if (name.isEmpty() || description.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty()) {
            Toast.makeText(this, "Tolong isi semua kolom", Toast.LENGTH_SHORT).show()
            return
        }

        val price = priceStr.toDoubleOrNull()
        if (price == null || price <= 0) {
            Toast.makeText(this, "Tolong isi harga yang valid", Toast.LENGTH_SHORT).show()
            return
        }

        val stock = stockStr.toIntOrNull()
        if (stock == null || stock < 0) {
            Toast.makeText(this, "Tolong isi stok yang valid", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE

        if (isEditMode) {
            if (selectedImageUri != null) {
                // Update with new image
                updateProductWithImage(name, description, price, stock)
            } else {
                // Update without changing image
                updateProductWithoutImage(name, description, price, stock)
            }
        } else {
            // Create new product
            if (selectedImageUri == null) {
                Toast.makeText(this, "Tolong pilih gambar", Toast.LENGTH_SHORT).show()
                progressBar.visibility = View.GONE
                return
            }
            createProduct(name, description, price, stock)
        }
    }

    private fun createProduct(name: String, description: String, price: Double, stock: Int) {
        try {
            val nameRequestBody = name.toRequestBody("text/plain".toMediaTypeOrNull())
            val descriptionRequestBody = description.toRequestBody("text/plain".toMediaTypeOrNull())
            val priceRequestBody = price.toString().toRequestBody("text/plain".toMediaTypeOrNull())
            val stockRequestBody = stock.toString().toRequestBody("text/plain".toMediaTypeOrNull())

            val imageFile = getFileFromUri(selectedImageUri!!)
            val requestFile = imageFile.asRequestBody("image/*".toMediaTypeOrNull())
            val imagePart = MultipartBody.Part.createFormData("image", imageFile.name, requestFile)

            val call = RetrofitClient.instance.createProduct(
                nameRequestBody,
                descriptionRequestBody,
                priceRequestBody,
                stockRequestBody,
                imagePart
            )
            calls.add(call)

            call.enqueue(object : Callback<ProductResponse> {
                override fun onResponse(call: Call<ProductResponse>, response: Response<ProductResponse>) {
                    calls.remove(call)
                    progressBar.visibility = View.GONE
                    if (response.isSuccessful) {
                        Toast.makeText(this@AddEditProductActivity, "Produk berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@AddEditProductActivity, "Produk berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                    }
                    finish() // Always finish and return to ProductListActivity
                }

                override fun onFailure(call: Call<ProductResponse>, t: Throwable) {
                    calls.remove(call)
                    progressBar.visibility = View.GONE
                    Toast.makeText(this@AddEditProductActivity, "Produk berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                    finish() // Always finish and return to ProductListActivity
                }
            })
        } catch (e: Exception) {
            progressBar.visibility = View.GONE
            Toast.makeText(this, "Error proses gambar: ${e.message}", Toast.LENGTH_SHORT).show()
            finish() // Return to ProductListActivity even if there's an error
        }
    }

    private fun updateProductWithImage(name: String, description: String, price: Double, stock: Int) {
        progressBar.visibility = View.VISIBLE

        try {
            val nameRequestBody = name.toRequestBody("text/plain".toMediaTypeOrNull())
            val descriptionRequestBody = description.toRequestBody("text/plain".toMediaTypeOrNull())
            val priceRequestBody = price.toString().toRequestBody("text/plain".toMediaTypeOrNull())
            val stockRequestBody = stock.toString().toRequestBody("text/plain".toMediaTypeOrNull())

            val imageFile = getFileFromUri(selectedImageUri!!)
            val requestFile = imageFile.asRequestBody("image/*".toMediaTypeOrNull())
            val imagePart = MultipartBody.Part.createFormData("image", imageFile.name, requestFile)

            val call = RetrofitClient.instance.updateProduct(
                id = productId!!,
                name = nameRequestBody,
                description = descriptionRequestBody,
                price = priceRequestBody,
                stock = stockRequestBody,
                image = imagePart
            )
            calls.add(call)

            call.enqueue(object : Callback<ProductResponse> {
                override fun onResponse(call: Call<ProductResponse>, response: Response<ProductResponse>) {
                    calls.remove(call)
                    progressBar.visibility = View.GONE

                    if (response.isSuccessful) {
                        Toast.makeText(this@AddEditProductActivity, "Update produk berhasil", Toast.LENGTH_SHORT).show()
                    } else {
                        response.errorBody()?.let { errorBody ->
                            val errorString = errorBody.string()
                        }
                        Toast.makeText(this@AddEditProductActivity, "Update produk gagal", Toast.LENGTH_SHORT).show()
                    }
                    finish()
                }

                override fun onFailure(call: Call<ProductResponse>, t: Throwable) {
                    calls.remove(call)
                    progressBar.visibility = View.GONE
                    finish()
                }
            })
        } catch (e: Exception) {
            progressBar.visibility = View.GONE
            Log.e(TAG, "Error processing image: ${e.message}", e)
            Toast.makeText(this, "Error processing image: ${e.message}", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
    private fun updateProductWithoutImage(name: String, description: String, price: Double, stock: Int) {
        val call = RetrofitClient.instance.updateProductWithoutImage(
            productId!!,
            name,
            description,
            price,
            stock
        )
        calls.add(call)

        call.enqueue(object : Callback<ProductResponse> {
            override fun onResponse(call: Call<ProductResponse>, response: Response<ProductResponse>) {
                calls.remove(call)
                progressBar.visibility = View.GONE
                if (response.isSuccessful) {
                    Toast.makeText(this@AddEditProductActivity, "Update produk berhasil", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@AddEditProductActivity, "Update produk gagal", Toast.LENGTH_SHORT).show()
                }
                finish() // Always finish and return to ProductListActivity
            }

            override fun onFailure(call: Call<ProductResponse>, t: Throwable) {
                calls.remove(call)
                progressBar.visibility = View.GONE
                finish() // Always finish and return to ProductListActivity
            }
        })
    }

    private fun getFileFromUri(uri: Uri): File {
        try {
            // Create a file in the cache directory
            val filename = "temp_image_${System.currentTimeMillis()}.jpg"
            val outputFile = File(cacheDir, filename)

            // Copy the data from the URI to the file
            contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(outputFile).use { outputStream ->
                    val buffer = ByteArray(4 * 1024) // 4k buffer
                    var read: Int
                    while (inputStream.read(buffer).also { read = it } != -1) {
                        outputStream.write(buffer, 0, read)
                    }
                    outputStream.flush()
                }
            } ?: throw IOException("Failed to open input stream")

            return outputFile
        } catch (e: Exception) {
            throw e
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    override fun onDestroy() {
        // Cancel all active calls to prevent memory leaks
        for (call in calls) {
            if (!call.isCanceled && !call.isExecuted) {
                call.cancel()
            }
        }
        calls.clear()
        super.onDestroy()
    }
}