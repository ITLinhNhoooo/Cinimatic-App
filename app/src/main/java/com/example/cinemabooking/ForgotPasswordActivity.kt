package com.example.cinemabooking

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ForgotPasswordActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        val db = DatabaseHelper(this)
        val edtUser = findViewById<EditText>(R.id.edtResetUser)
        val edtEmail = findViewById<EditText>(R.id.edtResetEmail)
        val edtPhone = findViewById<EditText>(R.id.edtResetPhone)
        val edtNewPass = findViewById<EditText>(R.id.edtNewPass)
        val btnSubmit = findViewById<Button>(R.id.btnResetSubmit)
        val btnBack = findViewById<Button>(R.id.btnBack)

        btnSubmit.setOnClickListener {
            val user = edtUser.text.toString().trim()
            val email = edtEmail.text.toString().trim()
            val phone = edtPhone.text.toString().trim()
            val newPass = edtNewPass.text.toString().trim()

            if (user.isEmpty() || email.isEmpty() || phone.isEmpty() || newPass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Gọi hàm reset trong Database
            if (db.resetPassword(user, email, phone, newPass)) {
                Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_LONG).show()
                finish() // Quay về màn hình đăng nhập
            } else {
                Toast.makeText(this, "Thông tin xác minh không chính xác!", Toast.LENGTH_LONG).show()
            }
        }

        btnBack.setOnClickListener { finish() }
    }
}