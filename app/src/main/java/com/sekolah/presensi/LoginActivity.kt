package com.sekolah.presensi

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

class LoginActivity : AppCompatActivity() {

    private val loginUrl =
        "https://script.google.com/macros/s/AKfycbze-lZvP00C_FcjdW_0gruomWPO7Td8pZvQgCx8GzmH1-aaGPc_Vh1AuyomFBXvxmw/exec"

    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etNis = findViewById<EditText>(R.id.etNis)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val ivToggle = findViewById<ImageView>(R.id.ivTogglePassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val loading = findViewById<View>(R.id.loginLoading)

        // 👁 TOGGLE PASSWORD
        ivToggle.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.transformationMethod =
                    HideReturnsTransformationMethod.getInstance()
                ivToggle.setImageResource(R.drawable.ic_eye_open)
            } else {
                etPassword.transformationMethod =
                    PasswordTransformationMethod.getInstance()
                ivToggle.setImageResource(R.drawable.ic_eye_closed)
            }
            etPassword.setSelection(etPassword.text.length)
        }

        btnLogin.setOnClickListener {

            val nis = etNis.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (nis.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "NIS dan Password wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            loading.visibility = View.VISIBLE
            btnLogin.isEnabled = false

            val url = "$loginUrl?nis=$nis&password=$password"

            val request = StringRequest(
                Request.Method.GET, url,
                { response ->

                    loading.visibility = View.GONE
                    btnLogin.isEnabled = true

                    try {
                        val json = JSONObject(response)

                        if (json.optString("status") == "success") {

                            // ✅ SIMPAN SEMUA DATA KE SESSION
                            val pref = getSharedPreferences("session", MODE_PRIVATE)
                            pref.edit()
                                .putString("nis", json.optString("nis"))
                                .putString("nama", json.optString("nama"))
                                .putString("kelas", json.optString("kelas"))
                                .putString("jenis_akun", json.optString("jenis_akun"))
                                .apply()

                            startActivity(Intent(this, HomeActivity::class.java))
                            finish()

                        } else {
                            Toast.makeText(
                                this,
                                json.optString("message", "Login gagal"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } catch (e: Exception) {
                        Toast.makeText(
                            this,
                            "Response server tidak valid",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                {
                    loading.visibility = View.GONE
                    btnLogin.isEnabled = true
                    Toast.makeText(this, "Koneksi ke server gagal", Toast.LENGTH_SHORT).show()
                }
            )

            Volley.newRequestQueue(this).add(request)
        }
    }
}
