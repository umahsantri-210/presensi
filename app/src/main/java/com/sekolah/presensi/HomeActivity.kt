package com.sekolah.presensi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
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

        val pref = getSharedPreferences("session", MODE_PRIVATE)
        val nis = pref.getString("nis", null)

        if (nis.isNullOrEmpty()) {
            logout()
            return
        }

        val url = "$profileUrl?action=profile&nis=$nis"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@HomeActivity, "Gagal terhubung server", Toast.LENGTH_SHORT).show()
                    loading.visibility = View.GONE
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string()

                runOnUiThread {
                    try {
                        val json = JSONObject(result ?: "")
                        if (json.optString("status") == "success") {

                            val jk = json.optString("jk", "-")

                            when (jk.lowercase()) {
                                "l", "laki-laki" -> imgAvatar.setImageResource(android.R.drawable.sym_def_app_icon)
                                "p", "perempuan" -> imgAvatar.setImageResource(android.R.drawable.sym_def_app_icon)
                                else -> imgAvatar.setImageResource(android.R.drawable.sym_def_app_icon)
                            }

                            // ===== ISI UI =====
                            tvNama.text = json.optString("nama", "-")
                            tvNis.text = json.optString("nis", "-")
                            tvNisn.text = json.optString("nisn", "-")
                            tvTtl.text = json.optString("ttl", "-")
                            tvJk.text = jk
                            tvKelas.text = json.optString("kelas", "-")
                            tvJenisAkun.text = json.optString("jenis_akun", "-")

                            // ===== 🔥 SIMPAN KE SESSION =====
                            pref.edit()
                                .putString("nama", json.optString("nama"))
                                .putString("jenis_akun", json.optString("jenis_akun"))
                                .apply()

                            loading.visibility = View.GONE
                            content.visibility = View.VISIBLE

                        } else {
                            logout()
                        }
                    } catch (e: Exception) {
                        logout()
                    }
                }
            }
        })

        btnPresensiMasuk.setOnClickListener {
            startActivity(Intent(this, PresensiMasukActivity::class.java))
        }

        btnLogout.setOnClickListener { logout() }
    }

    private fun logout() {
        getSharedPreferences("session", MODE_PRIVATE).edit().clear().apply()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
