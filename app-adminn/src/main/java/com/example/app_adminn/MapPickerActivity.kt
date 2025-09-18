package com.example.app_adminn

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.app.Activity
import android.content.Intent
import android.widget.Button
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class MapPickerActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var map: GoogleMap
    private var selectedLatLng: LatLng? = null

    // Koordinat Kediri, Jawa Timur
    private val kediriLatLng = LatLng(-7.820925585457527, 112.0050906510443)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map_picker)

        val mapFrag = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFrag.getMapAsync(this)

        findViewById<Button>(R.id.btnConfirm).setOnClickListener {
            selectedLatLng?.let {
                val intent = Intent().apply {
                    putExtra("lat", it.latitude)
                    putExtra("lng", it.longitude)
                }
                setResult(Activity.RESULT_OK, intent)
                finish()
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap

        // Langsung fokus ke Kediri dengan animasi smooth
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(kediriLatLng, 15f),
            2000, // durasi animasi 2 detik
            object : GoogleMap.CancelableCallback {
                override fun onFinish() {
                    // Tambahkan marker default di Kediri setelah animasi selesai
                    map.addMarker(
                        MarkerOptions()
                            .position(kediriLatLng)
                            .title("Kediri, Jawa Timur")
                    )
                    // Set sebagai lokasi terpilih default
                    selectedLatLng = kediriLatLng
                }

                override fun onCancel() {
                    // Jika animasi dibatalkan, tetap set marker
                    map.addMarker(
                        MarkerOptions()
                            .position(kediriLatLng)
                            .title("Kediri, Jawa Timur")
                    )
                    selectedLatLng = kediriLatLng
                }
            }
        )

        // Tangkap klik peta untuk memilih lokasi lain
        map.setOnMapClickListener { latLng ->
            map.clear()
            map.addMarker(MarkerOptions().position(latLng))
            selectedLatLng = latLng
        }
    }
}