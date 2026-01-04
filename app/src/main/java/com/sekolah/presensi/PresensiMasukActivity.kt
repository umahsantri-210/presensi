package com.sekolah.presensi

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.*
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*

class PresensiMasukActivity : AppCompatActivity() {

    private lateinit var tvNama: TextView
    private lateinit var tvJenisAkun: TextView
    private lateinit var tvTanggal: TextView
    private lateinit var tvJam: TextView
    private lateinit var tvLokasi: TextView
    private lateinit var btnPresensiMasuk: Button
    private lateinit var previewView: PreviewView
    private lateinit var btnBack: ImageView
    private lateinit var rgKondisi: RadioGroup
    private lateinit var webMap: WebView

    private lateinit var imageCapture: ImageCapture

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    private var latitude = 0.0
    private var longitude = 0.0
    private var jamMasuk = "-"
    private var kondisiPresensi = "Hadir"

    private val scriptUrl =
        "https://script.google.com/macros/s/AKfycbyAHo8A8C09bB9OOECEtQg1wkRaxk5wpLmmzH4YQhezf7daSQj58HxNTC3rEcZ0FYzI/exec"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_presensi_masuk)

        tvNama = findViewById(R.id.tvNama)
        tvJenisAkun = findViewById(R.id.tvJenisAkun)
        tvTanggal = findViewById(R.id.tvTanggal)
        tvJam = findViewById(R.id.tvJam)
        tvLokasi = findViewById(R.id.tvLokasi)
        btnPresensiMasuk = findViewById(R.id.btnPresensiMasuk)
        previewView = findViewById(R.id.previewView)
        btnBack = findViewById(R.id.btnBack)
        rgKondisi = findViewById(R.id.rgKondisi)
        webMap = findViewById(R.id.webMap)

        webMap.settings.javaScriptEnabled = true
        webMap.webViewClient = WebViewClient()

        val pref = getSharedPreferences("session", MODE_PRIVATE)
        val nis = pref.getString("nis", "-") ?: "-"
        val nama = pref.getString("nama", "-") ?: "-"
        val kelas = pref.getString("kelas", "-") ?: "-"
        val jenisAkun = pref.getString("jenis_akun", "-") ?: "-"

        tvNama.text = "Nama: $nama"
        tvJenisAkun.text = "Jenis Akun: $jenisAkun"

        rgKondisi.setOnCheckedChangeListener { _, id ->
            kondisiPresensi = when (id) {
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

        btnBack.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        btnPresensiMasuk.setOnClickListener {
            kirimKeSpreadsheet(
                nis, nama, kelas, jenisAkun,
                jamMasuk, kondisiPresensi,
                latitude, longitude
            )
        }
    }

    private fun tampilkanTanggal() {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
        tvTanggal.text = "Tanggal: ${sdf.format(Date())}"
    }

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

    private fun cekIzinLokasi() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                101
            )
        } else ambilLokasi()
    }

    private fun cekIzinKamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                102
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
                tampilkanMapOSM(latitude, longitude)
            }
        }
    }

    private fun tampilkanMapOSM(lat: Double, lng: Double) {
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>html,body,#map{height:100%;margin:0;padding:0;}</style>
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            </head>
            <body>
                <div id="map"></div>
                <script>
                    var map = L.map('map').setView([$lat, $lng], 17);
                    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png').addTo(map);
                    L.marker([$lat, $lng]).addTo(map).bindPopup("Lokasi Presensi").openPopup();
                </script>
            </body>
            </html>
        """
        webMap.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)

        providerFuture.addListener({
            val provider = providerFuture.get()

            val preview = Preview.Builder()
                .setTargetResolution(android.util.Size(640, 480)) // ✅ BATASI RESOLUSI
                .build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            imageCapture = ImageCapture.Builder()
                .setTargetResolution(android.util.Size(640, 480)) // ✅ WAJIB
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            provider.unbindAll()
            provider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                imageCapture
            )

        }, ContextCompat.getMainExecutor(this))
    }


    private fun kirimKeSpreadsheet(
        nis: String,
        nama: String,
        kelas: String,
        jenisAkun: String,
        jamMasuk: String,
        status: String,
        lat: Double,
        lng: Double
    ) {
        Thread {
            try {
                val params =
                    "nis=${URLEncoder.encode(nis, "UTF-8")}" +
                            "&nama=${URLEncoder.encode(nama, "UTF-8")}" +
                            "&kelas=${URLEncoder.encode(kelas, "UTF-8")}" +
                            "&jenis_akun=${URLEncoder.encode(jenisAkun, "UTF-8")}" +
                            "&jam_masuk=${URLEncoder.encode(jamMasuk, "UTF-8")}" +
                            "&status=${URLEncoder.encode(status, "UTF-8")}" +
                            "&latitude=$lat" +
                            "&longitude=$lng" +
                            "&link_foto=-"

                val conn = URL(scriptUrl).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                conn.outputStream.use { it.write(params.toByteArray()) }

                val response = conn.inputStream.bufferedReader().readText()

                runOnUiThread {
                    if (response.contains("SUCCESS")) {
                        Toast.makeText(
                            this,
                            "Presensi sudah terekam",
                            Toast.LENGTH_LONG
                        ).show()

                        btnPresensiMasuk.isEnabled = false
                        btnPresensiMasuk.text = "SUDAH PRESENSI"
                    } else {
                        Toast.makeText(
                            this,
                            "Gagal presensi: $response",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "ERROR: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }.start()
    }
}
