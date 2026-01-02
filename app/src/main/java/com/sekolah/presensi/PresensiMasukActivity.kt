package com.sekolah.presensi

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PresensiMasukActivity : AppCompatActivity() {

    // ===== VIEW =====
    private lateinit var tvTanggal: TextView
    private lateinit var tvJam: TextView
    private lateinit var tvLokasi: TextView
    private lateinit var btnPresensiMasuk: Button
    private lateinit var previewView: PreviewView

    // ===== CAMERA X =====
    private lateinit var imageCapture: ImageCapture

    // ===== LOKASI =====
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var latitude: Double = 0.0
    private var longitude: Double = 0.0

    // ===== WAKTU =====
    private var jamMasuk: String = "-"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_presensi_masuk)

        // 1️⃣ HUBUNGKAN VIEW DARI XML
        tvTanggal = findViewById(R.id.tvTanggal)
        tvJam = findViewById(R.id.tvJam)
        tvLokasi = findViewById(R.id.tvLokasi)
        btnPresensiMasuk = findViewById(R.id.btnPresensiMasuk)
        previewView = findViewById(R.id.previewView)

        // 2️⃣ INISIALISASI GPS
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // 3️⃣ TAMPILKAN TANGGAL & JAM
        tampilkanTanggal()
        tampilkanJamRealtime()

        // 4️⃣ CEK IZIN LOKASI
        cekIzinLokasi()

        // 5️⃣ NYALAKAN KAMERA DEPAN
        startCamera()

        // 6️⃣ AKSI TOMBOL PRESENSI (sementara)
        btnPresensiMasuk.setOnClickListener {
            Toast.makeText(
                this,
                "Presensi Masuk\n" +
                        "Jam: $jamMasuk\n" +
                        "Latitude: $latitude\n" +
                        "Longitude: $longitude",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // =========================
    // TAMPILKAN TANGGAL
    // =========================
    private fun tampilkanTanggal() {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
        tvTanggal.text = "Tanggal: ${sdf.format(Date())}"
    }

    // =========================
    // JAM REALTIME
    // =========================
    private fun tampilkanJamRealtime() {
        val handler = Handler(Looper.getMainLooper())
        handler.post(object : Runnable {
            override fun run() {
                val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                jamMasuk = sdf.format(Date())
                tvJam.text = "Jam: $jamMasuk"
                handler.postDelayed(this, 1000)
            }
        })
    }

    // =========================
    // CEK IZIN GPS
    // =========================
    private fun cekIzinLokasi() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                101
            )
        } else {
            ambilLokasi()
        }
    }

    // =========================
    // HASIL IZIN GPS
    // =========================
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            ambilLokasi()
        } else {
            tvLokasi.text = "Izin lokasi ditolak"
        }
    }

    // =========================
    // AMBIL LOKASI
    // =========================
    @SuppressLint("MissingPermission")
    private fun ambilLokasi() {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                latitude = location.latitude
                longitude = location.longitude
                tvLokasi.text = "Lat: $latitude\nLng: $longitude"
            } else {
                tvLokasi.text = "Lokasi tidak tersedia"
            }
        }
    }

    // =========================
    // CAMERA X - KAMERA DEPAN
    // =========================
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            imageCapture = ImageCapture.Builder().build()

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                Toast.makeText(this, "Kamera gagal dibuka", Toast.LENGTH_SHORT).show()
            }

        }, ContextCompat.getMainExecutor(this))
    }
}
