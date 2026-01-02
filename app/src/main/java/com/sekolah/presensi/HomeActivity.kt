package com.sekolah.presensi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

class HomeActivity : AppCompatActivity() {

    private val profileUrl =
        "https://script.google.com/macros/s/AKfycbze-lZvP00C_FcjdW_0gruomWPO7Td8pZvQgCx8GzmH1-aaGPc_Vh1AuyomFBXvxmw/exec"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // =====================
        // VIEW
        // =====================
        val loading = findViewById<View>(R.id.loadingLayout)
        val content = findViewById<View>(R.id.homeContent)

        val imgAvatar = findViewById<ImageView>(R.id.imgAvatar)

        val tvNama = findViewById<TextView>(R.id.tvNama)
        val tvNis = findViewById<TextView>(R.id.tvNis)
        val tvNisn = findViewById<TextView>(R.id.tvNisn)
        val tvTtl = findViewById<TextView>(R.id.tvTtl)
        val tvJk = findViewById<TextView>(R.id.tvJk)
        val tvKelas = findViewById<TextView>(R.id.tvKelas)
        val tvJenisAkun = findViewById<TextView>(R.id.tvJenisAkun)

        val btnPresensiMasuk = findViewById<Button>(R.id.btnPresensiMasuk)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        loading.visibility = View.VISIBLE
        content.visibility = View.GONE

        // =====================
        // 🔐 CEK SESSION
        // =====================
        val pref = getSharedPreferences("session", MODE_PRIVATE)
        val nis = pref.getString("nis", null)

        if (nis.isNullOrEmpty()) {
            logout()
            return
        }

        // =====================
        // 🔥 AMBIL DATA PROFIL
        // =====================
        val url = "$profileUrl?action=profile&nis=$nis"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(
                        this@HomeActivity,
                        "Gagal terhubung ke server",
                        Toast.LENGTH_SHORT
                    ).show()
                    loading.visibility = View.GONE
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string()

                runOnUiThread {
                    try {
                        if (result.isNullOrEmpty()) {
                            Toast.makeText(
                                this@HomeActivity,
                                "Response kosong",
                                Toast.LENGTH_SHORT
                            ).show()
                            loading.visibility = View.GONE
                            return@runOnUiThread
                        }

                        val json = JSONObject(result)

                        if (json.optString("status") == "success") {

                            val jkValue = json.optString("jk", "-")

                            // =====================
                            // 🖼️ AVATAR BERDASARKAN JK
                            // =====================
                            when (jkValue.lowercase()) {
                                "l", "laki-laki", "laki laki" ->
                                    imgAvatar.setImageResource(R.drawable.avatar_pa)
                                "p", "perempuan" ->
                                    imgAvatar.setImageResource(R.drawable.avatar_pi)
                                else ->
                                    imgAvatar.setImageResource(R.drawable.avatar_default)
                            }

                            // =====================
                            // 📄 ISI DATA PROFIL
                            // =====================
                            tvNama.text = json.optString("nama", "-")
                            tvNis.text = json.optString("nis", "-")
                            tvNisn.text = json.optString("nisn", "-")
                            tvTtl.text = json.optString("ttl", "-")
                            tvJk.text = jkValue
                            tvKelas.text = json.optString("kelas", "-")
                            tvJenisAkun.text = json.optString("jenis_akun", "-")

                            loading.visibility = View.GONE
                            content.visibility = View.VISIBLE

                        } else {
                            Toast.makeText(
                                this@HomeActivity,
                                json.optString("message", "Data profil tidak valid"),
                                Toast.LENGTH_SHORT
                            ).show()
                            logout()
                        }

                    } catch (e: Exception) {
                        Toast.makeText(
                            this@HomeActivity,
                            "Gagal membaca data",
                            Toast.LENGTH_SHORT
                        ).show()
                        logout()
                    }
                }
            }
        })

        // =====================
        // 👉 PRESENSI MASUK
        // =====================
        btnPresensiMasuk.setOnClickListener {
            startActivity(Intent(this, PresensiMasukActivity::class.java))
        }

        // =====================
        // LOGOUT
        // =====================
        btnLogout.setOnClickListener {
            logout()
        }
    }

    private fun logout() {
        getSharedPreferences("session", MODE_PRIVATE)
            .edit()
            .clear()
            .apply()

        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
