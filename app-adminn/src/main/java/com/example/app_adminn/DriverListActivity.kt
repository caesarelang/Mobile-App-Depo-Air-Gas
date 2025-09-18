package com.example.app_adminn

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.app_adminn.adapter.DriverAdapter
import com.example.app_adminn.adapter.SesiEntryAdapter
import com.example.app_adminn.databinding.ActivityDriverListBinding
import com.example.app_adminn.models.Driver
import com.example.app_adminn.models.SesiEntry
import com.example.app_adminn.network.ApiResponse
import com.example.app_adminn.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DriverListActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDriverListBinding
    private lateinit var adapterDrivers: DriverAdapter
    private lateinit var adapterSesi: SesiEntryAdapter
    private val drivers = mutableListOf<Driver>()
    private var selectedDriver: Driver? = null
    private lateinit var sesi: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sesi = intent.getStringExtra("sesi") ?: ""
        binding.tvSessionTitle.text = "Sesi: ${sesi.replaceFirstChar { it.uppercase() }}"

        // Setup Driver list
        adapterDrivers = DriverAdapter { driver ->
            selectedDriver = driver
        }
        binding.rvDrivers.layoutManager = LinearLayoutManager(this)
        binding.rvDrivers.adapter = adapterDrivers

        // Setup Sesi entries list
        adapterSesi = SesiEntryAdapter(
            onDelete = { entryId -> deleteFromSesi(entryId) }
        )
        binding.rvSesiEntries.layoutManager = LinearLayoutManager(this)
        binding.rvSesiEntries.adapter = adapterSesi

        loadDrivers()
        loadSesiEntries()

        binding.btnAdd.setOnClickListener {
            selectedDriver?.let { driver ->
                val daerah = driver.village ?: ""
                if (daerah.isBlank()) {
                    Toast.makeText(this, "Driver belum memiliki data village", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val body = mapOf(
                    "driver_id" to driver.id.toString(),
                    "sesi" to sesi,
                    "daerah" to daerah
                )
                RetrofitClient.instance.addToSesi(body)
                    .enqueue(object : Callback<ApiResponse<SesiEntry>> {
                        override fun onResponse(
                            call: Call<ApiResponse<SesiEntry>>,
                            response: Response<ApiResponse<SesiEntry>>
                        ) {
                            if (response.isSuccessful && response.body()?.success == true) {
                                Toast.makeText(
                                    this@DriverListActivity,
                                    "Driver & daerah berhasil ditambahkan",
                                    Toast.LENGTH_SHORT
                                ).show()
                                loadSesiEntries()
                            } else {
                                Toast.makeText(
                                    this@DriverListActivity,
                                    "Gagal menambahkan driver/daerah",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        override fun onFailure(call: Call<ApiResponse<SesiEntry>>, t: Throwable) {
                            Toast.makeText(
                                this@DriverListActivity,
                                "Error: ${t.localizedMessage}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    })
            } ?: Toast.makeText(this, "Pilih driver dulu", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadDrivers() {
        RetrofitClient.instance.listDrivers()
            .enqueue(object : Callback<ApiResponse<List<Driver>>> {
                override fun onResponse(
                    call: Call<ApiResponse<List<Driver>>>,
                    response: Response<ApiResponse<List<Driver>>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        drivers.clear()
                        response.body()?.data?.let { list ->
                            drivers.addAll(list)
                            adapterDrivers.submitList(list)
                        }
                    } else Toast.makeText(
                        this@DriverListActivity,
                        "Gagal memuat daftar driver",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onFailure(call: Call<ApiResponse<List<Driver>>>, t: Throwable) {
                    Toast.makeText(
                        this@DriverListActivity,
                        "Error: ${t.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun loadSesiEntries() {
        RetrofitClient.instance.getBySesi(sesi)
            .enqueue(object : Callback<ApiResponse<List<SesiEntry>>> {
                override fun onResponse(
                    call: Call<ApiResponse<List<SesiEntry>>>,
                    response: Response<ApiResponse<List<SesiEntry>>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        adapterSesi.submitList(response.body()?.data ?: emptyList())
                    } else Toast.makeText(
                        this@DriverListActivity,
                        "Gagal memuat sesi entries",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onFailure(call: Call<ApiResponse<List<SesiEntry>>>, t: Throwable) {
                    Toast.makeText(
                        this@DriverListActivity,
                        "Error: ${t.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun deleteFromSesi(entryId: Long) {
        RetrofitClient.instance.deleteFromSesi(entryId)
            .enqueue(object : Callback<ApiResponse<Any>> {
                override fun onResponse(
                    call: Call<ApiResponse<Any>>,
                    response: Response<ApiResponse<Any>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(
                            this@DriverListActivity,
                            "Driver dihapus dari sesi",
                            Toast.LENGTH_SHORT
                        ).show()
                        loadSesiEntries()
                    } else Toast.makeText(
                        this@DriverListActivity,
                        "Gagal menghapus entry",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onFailure(call: Call<ApiResponse<Any>>, t: Throwable) {
                    Toast.makeText(
                        this@DriverListActivity,
                        "Error: ${t.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }
}
