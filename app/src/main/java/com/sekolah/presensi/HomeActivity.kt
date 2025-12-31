package com.sekolah.presensi

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val loading = findViewById<View>(R.id.loadingLayout)
        val content = findViewById<View>(R.id.homeContent)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        // SIMULASI PROSES (bisa ganti ambil data, gps, map, dll)
        Handler(Looper.getMainLooper()).postDelayed({
            loading.visibility = View.GONE
            content.visibility = View.VISIBLE
        }, 1500)

        btnLogout.setOnClickListener {
            // HAPUS SESSION
            val pref = getSharedPreferences("session", MODE_PRIVATE)
            pref.edit().clear().apply()

            // KEMBALI KE LOGIN
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}
