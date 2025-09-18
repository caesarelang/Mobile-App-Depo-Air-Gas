package com.example.depoairgas.user

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.example.depoairgas.R
import com.example.depoairgas.user.models.AddressEntry
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class AddressMapDialog : DialogFragment(), OnMapReadyCallback {

    private lateinit var etAddressName: EditText
    private lateinit var tvSelectedLocation: TextView
    private lateinit var btnConfirm: Button
    private lateinit var btnCancel: Button
    private var mMap: GoogleMap? = null // Ubah menjadi nullable

    private var selectedLocation: LatLng? = null
    private var listener: OnAddressSelectedListener? = null
    private var editingAddress: AddressEntry? = null

    interface OnAddressSelectedListener {
        fun onAddressSelected(address: AddressEntry)
        fun onAddressUpdated(oldAddress: AddressEntry, newAddress: AddressEntry)
    }

    companion object {
        fun newInstance(listener: OnAddressSelectedListener): AddressMapDialog {
            return AddressMapDialog().apply {
                this.listener = listener
            }
        }

        fun newInstanceForEdit(address: AddressEntry, listener: OnAddressSelectedListener): AddressMapDialog {
            return AddressMapDialog().apply {
                this.listener = listener
                this.editingAddress = address
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_address_map, null)

        etAddressName = view.findViewById(R.id.etAddressName)
        tvSelectedLocation = view.findViewById(R.id.tvSelectedLocation)
        btnConfirm = view.findViewById(R.id.btnConfirm)
        btnCancel = view.findViewById(R.id.btnCancel)

        // Setup editing mode
        editingAddress?.let { address ->
            etAddressName.setText(address.name)
            selectedLocation = LatLng(address.lat, address.lng)
            updateLocationDisplay()
        }

        // Setup text change listener
        etAddressName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateConfirmButtonState()
            }
        })

        btnCancel.setOnClickListener { dismiss() }
        btnConfirm.setOnClickListener { confirmAddress() }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(if (editingAddress != null) "Edit Alamat" else "Tambah Alamat")
            .setView(view)
            .create()

        return dialog
    }

    override fun onStart() {
        super.onStart()
        // Setup map setelah dialog ditampilkan
        setupMapFragment()
    }

    private fun setupMapFragment() {
        // buang dulu fragment lama kalau ada
        childFragmentManager.findFragmentById(R.id.mapContainer)?.let {
            childFragmentManager.beginTransaction().remove(it).commitNow()
        }

        // langsung commitNow agar fragment benar‑benar dibuat sebelum lanjut
        val mapFragment = SupportMapFragment.newInstance()
        childFragmentManager.beginTransaction()
            .replace(R.id.mapContainer, mapFragment)
            .commitNow()

        // sekarang fragment sudah attached, langsung panggil getMapAsync tanpa delay
        mapFragment.getMapAsync(this)
    }


    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        // Setup map UI
        mMap?.uiSettings?.apply {
            isZoomControlsEnabled = true
            isZoomGesturesEnabled = true
            isScrollGesturesEnabled = true
            isRotateGesturesEnabled = true
            isMyLocationButtonEnabled = false
        }

        // Set initial location
        val defaultLocation = selectedLocation ?: LatLng(-7.82, 112.010834)
        mMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLocation, 15f))

        // Add marker if editing
        selectedLocation?.let { location ->
            mMap?.addMarker(MarkerOptions().position(location).title("Lokasi Terpilih"))
        }

        // Setup click listener
        mMap?.setOnMapClickListener { latLng ->
            selectedLocation = latLng
            updateLocationDisplay()
            updateMapMarker()
        }
    }

    private fun updateLocationDisplay() {
        selectedLocation?.let { location ->
            tvSelectedLocation.apply {
                visibility = View.VISIBLE
                text = "Lokasi: ${String.format("%.6f", location.latitude)}, ${String.format("%.6f", location.longitude)}"
            }
            updateConfirmButtonState()
        }
    }

    private fun updateConfirmButtonState() {
        btnConfirm.isEnabled = etAddressName.text.toString().trim().isNotEmpty() && selectedLocation != null
    }

    private fun updateMapMarker() {
        selectedLocation?.let { location ->
            mMap?.clear()
            mMap?.addMarker(MarkerOptions().position(location).title("Lokasi Terpilih"))
            mMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(location, 16f))
        }
    }

    private fun confirmAddress() {
        val name = etAddressName.text.toString().trim()
        val location = selectedLocation

        when {
            name.isEmpty() -> {
                Toast.makeText(context, "Masukkan nama alamat", Toast.LENGTH_SHORT).show()
                return
            }
            location == null -> {
                Toast.makeText(context, "Pilih lokasi di peta", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // Menggunakan let untuk safe handling
        location?.let { loc ->
            val newAddress = AddressEntry(name, loc.latitude, loc.longitude)

            if (editingAddress != null) {
                listener?.onAddressUpdated(editingAddress!!, newAddress)
            } else {
                listener?.onAddressSelected(newAddress)
            }

            dismiss()
        } ?: run {
            // Fallback jika somehow location masih null
            Toast.makeText(context, "Pilih lokasi di peta", Toast.LENGTH_SHORT).show()
        }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        mMap = null
    }
}