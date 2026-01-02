package com.sekolah.presensi

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import okhttp3.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class PresensiMasukActivity : AppCompatActivity() {

    // ===== VIEW =====
    private lateinit var tvNama: TextView
    private lateinit var tvJenisAkun: TextView
    private lateinit var tvTanggal: TextView
    private lateinit var tvJam: TextView
    private lateinit var tvLokasi: TextView
    private lateinit var btnPresensiMasuk: Button
    private lateinit var previewView: PreviewView
    private lateinit var btnBack: ImageView

    // ===== CAMERA & LOKASI =====
    private lateinit var imageCapture: ImageCapture
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    // ===== DATA =====
    private var latitude = 0.0
    private var longitude = 0.0
    private var jamMasuk = "-"
    private var nama = "-"
    private var jenisAkun = "-"

    private val profileUrl =
        "https://script.google.com/macros/s/AKfycbze-lZvP00C_FcjdW_0gruomWPO7Td8pZvQgCx8GzmH1-aaGPc_Vh1AuyomFBXvxmw/exec"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_presensi_masuk)

        // ===== VIEW =====
        tvNama = findViewById(R.id.tvNama)
        tvJenisAkun = findViewById(R.id.tvJenisAkun)
        tvTanggal = findViewById(R.id.tvTanggal)
        tvJam = findViewById(R.id.tvJam)
        tvLokasi = findViewById(R.id.tvLokasi)
        btnPresensiMasuk = findViewById(R.id.btnPresensiMasuk)
        previewView = findViewById(R.id.previewView)
        btnBack = findViewById(R.id.btnBack)

        // ===== SESSION =====
        val pref = getSharedPreferences("session", MODE_PRIVATE)
        val nis = pref.getString("nis", null)

        if (nis.isNullOrEmpty()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // ===== AMBIL DATA PROFIL =====
        ambilProfil(nis)

        // ===== LOKASI & KAMERA =====
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        tampilkanTanggal()
        tampilkanJamRealtime()
        cekIzinLokasi()
        cekIzinKamera()

        // ===== BACK =====
        btnBack.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        // ===== PRESENSI =====
        btnPresensiMasuk.setOnClickListener {
            Toast.makeText(
                this,
                "Presensi Masuk\n" +
                        "Nama: $nama\n" +
                        "Akun: $jenisAkun\n" +
                        "Jam: $jamMasuk\n" +
                        "Lat: $latitude\n" +
                        "Lng: $longitude",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // =========================
    // AMBIL PROFIL SISWA
    // =========================
    private fun ambilProfil(nis: String) {
        val url = "$profileUrl?action=profile&nis=$nis"

        val request = Request.Builder().url(url).get().build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: java.io.IOException) {
                runOnUiThread {
                    Toast.makeText(this@PresensiMasukActivity,
                        "Gagal ambil data profil", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string()

                runOnUiThread {
                    val json = JSONObject(result ?: "{}")
                    if (json.optString("status") == "success") {
                        nama = json.optString("nama", "-")
                        jenisAkun = json.optString("jenis_akun", "-")

                        tvNama.text = "Nama: $nama"
                        tvJenisAkun.text = "Jenis Akun: $jenisAkun"
                    }
                }
            }
        })
    }

    private fun tampilkanTanggal() {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
        tvTanggal.text = "Tanggal: ${sdf.format(Date())}"
    }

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

    private fun cekIzinLokasi() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101
            )
        } else ambilLokasi()
    }

    private fun cekIzinKamera() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.CAMERA), 102
            )
        } else startCamera()
    }

    @SuppressLint("MissingPermission")
    private fun ambilLokasi() {
        fusedLocationClient.lastLocation.addOnSuccessListener {
            if (it != null) {
                latitude = it.latitude
                longitude = it.longitude
                tvLokasi.text = "Lat: $latitude\nLng: $longitude"
            }
        }
    }

    private fun startCamera() {
        val provider = ProcessCameraProvider.getInstance(this)
        provider.addListener({
            val cameraProvider = provider.get()
            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)
            imageCapture = ImageCapture.Builder().build()

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                imageCapture
            )
        }, ContextCompat.getMainExecutor(this))
    }
}
