package com.company.ussdenroller

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    private lateinit var edtStaffId: EditText
    private lateinit var edtPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var txtStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        edtStaffId = findViewById(R.id.edtStaffId)
        edtPassword = findViewById(R.id.edtPassword)
        btnLogin = findViewById(R.id.btnLogin)
        txtStatus = findViewById(R.id.txtLoginStatus)

        btnLogin.setOnClickListener {
            val staffId = edtStaffId.text.toString().trim()
            val password = edtPassword.text.toString().trim()

            if (staffId.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter both Staff ID and Password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Integration Note: 
            // Currently, this simulates a corporate authentication check.
            // To integrate with your company systems:
            // 1. You would call your internal Auth API (LDAP/Active Directory/OAuth) here.
            // 2. Pass the staffId and password to your server.
            // 3. Your server validates them against the Windows domain and returns a token.
            // 4. If valid, proceed to MainActivity; otherwise, show "Invalid Credentials".
            
            performLogin(staffId)
        }
    }

    private fun performLogin(staffId: String) {
        txtStatus.text = "Authenticating $staffId..."
        btnLogin.isEnabled = false
        edtStaffId.isEnabled = false
        edtPassword.isEnabled = false

        // Simulate corporate system verification delay
        btnLogin.postDelayed({
            // For now, any non-empty input is accepted for testing.
            // In the long run, this "if (true)" will be replaced by your API response check.
            if (staffId.isNotEmpty()) {
                Toast.makeText(this, "Welcome, $staffId", Toast.LENGTH_SHORT).show()
                
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                txtStatus.text = "Authentication failed"
                btnLogin.isEnabled = true
                edtStaffId.isEnabled = true
                edtPassword.isEnabled = true
            }
        }, 1500)
    }
}
