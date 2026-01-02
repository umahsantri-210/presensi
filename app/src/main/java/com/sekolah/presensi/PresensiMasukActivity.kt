package com.sekolah.presensi

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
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
    private lateinit var rgKondisi: RadioGroup

    // ===== CAMERA & LOCATION =====
    private lateinit var imageCapture: ImageCapture
    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    // ===== DATA =====
    private var latitude = 0.0
    private var longitude = 0.0
    private var jamMasuk = "-"
    private var kondisiPresensi = "Hadir"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_presensi_masuk)

        // ===== HUBUNGKAN VIEW =====
        tvNama = findViewById(R.id.tvNama)
        tvJenisAkun = findViewById(R.id.tvJenisAkun)
        tvTanggal = findViewById(R.id.tvTanggal)
        tvJam = findViewById(R.id.tvJam)
        tvLokasi = findViewById(R.id.tvLokasi)
        btnPresensiMasuk = findViewById(R.id.btnPresensiMasuk)
        previewView = findViewById(R.id.previewView)
        btnBack = findViewById(R.id.btnBack)
        rgKondisi = findViewById(R.id.rgKondisi)

        // ===== DATA SESSION (INSTANT, TANPA LOADING) =====
        val pref = getSharedPreferences("session", MODE_PRIVATE)
        val nama = pref.getString("nama", "-")
        val jenisAkun = pref.getString("jenis_akun", "-")

        tvNama.text = "Nama: $nama"
        tvJenisAkun.text = "Jenis Akun: $jenisAkun"

        // ===== PILIHAN KONDISI =====
        rgKondisi.setOnCheckedChangeListener { _, checkedId ->
            kondisiPresensi = when (checkedId) {
                R.id.rbHadir -> "Hadir"
                R.id.rbIzin -> "Izin"
                R.id.rbSakit -> "Sakit"
                else -> "Hadir"
            }
        }

        tampilkanTanggal()
        tampilkanJamRealtime()
        cekIzinLokasi()
        cekIzinKamera()

        // ===== BACK KE HOME =====
        btnBack.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        // ===== PRESENSI =====
        btnPresensiMasuk.setOnClickListener {
            Toast.makeText(
                this,
                """
                Presensi Masuk
                Nama: $nama
                Akun: $jenisAkun
                Kondisi: $kondisiPresensi
                Jam: $jamMasuk
                """.trimIndent(),
                Toast.LENGTH_LONG
            ).show()

            // 🔜 NANTI: kirim ke Spreadsheet
        }
    }

    // =====================
    // TANGGAL
    // =====================
    private fun tampilkanTanggal() {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
        tvTanggal.text = "Tanggal: ${sdf.format(Date())}"
    }

    // =====================
    // JAM REALTIME
    // =====================
    private fun tampilkanJamRealtime() {
        val handler = Handler(Looper.getMainLooper())
        handler.post(object : Runnable {
            override fun run() {
                jamMasuk = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                tvJam.text = "Jam: $jamMasuk"
                handler.postDelayed(this, 1000)
            }
        })
    }

    // =====================
    // IZIN LOKASI
    // =====================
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
        } else ambilLokasi()
    }

    // =====================
    // IZIN KAMERA
    // =====================
    private fun cekIzinKamera() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                102
            )
        } else startCamera()
    }

    // =====================
    // AMBIL LOKASI
    // =====================
    @SuppressLint("MissingPermission")
    private fun ambilLokasi() {
        fusedLocationClient.lastLocation.addOnSuccessListener {
            if (it != null) {
                latitude = it.latitude
                longitude = it.longitude
                tvLokasi.text = "Lat: $latitude\nLng: $longitude"
            } else {
                tvLokasi.text = "Lokasi tidak tersedia"
            }
        }
    }

    // =====================
    // CAMERA X (SELFIE)
    // =====================
    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()

            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            imageCapture = ImageCapture.Builder().build()

            provider.unbindAll()
            provider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                imageCapture
            )
        }, ContextCompat.getMainExecutor(this))
    }
}
