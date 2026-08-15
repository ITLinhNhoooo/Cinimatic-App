package com.example.cinemabooking

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val db = DatabaseHelper(this)

        // 1. Ánh xạ các ô nhập liệu (Đảm bảo file XML đã có các ID này)
        val edtUser = findViewById<EditText>(R.id.edtRegUser)
        val edtPass = findViewById<EditText>(R.id.edtRegPass)
        val edtEmail = findViewById<EditText>(R.id.edtRegEmail) // Mới
        val edtPhone = findViewById<EditText>(R.id.edtRegPhone) // Mới

        val btnReg = findViewById<Button>(R.id.btnRegSubmit)
        val tvBack = findViewById<TextView>(R.id.tvBackLogin)

        btnReg.setOnClickListener {
            // 2. Lấy dữ liệu từ ô nhập
            val user = edtUser.text.toString().trim()
            val pass = edtPass.text.toString().trim()
            val email = edtEmail.text.toString().trim() // Lấy Email
            val phone = edtPhone.text.toString().trim() // Lấy SĐT

            // 3. Kiểm tra dữ liệu trống
            if (user.isEmpty() || pass.isEmpty() || email.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 4. Gọi hàm đăng ký (Truyền đủ 4 tham số: user, pass, email, phone)
            // Lỗi cũ của bạn nằm ở dòng này do thiếu tham số
            if (db.registerUser(user, pass, email, phone)) {
                Toast.makeText(this, "Đăng ký thành công!", Toast.LENGTH_SHORT).show()
                finish() // Quay về màn hình đăng nhập
            } else {
                Toast.makeText(this, "Tên đăng nhập đã tồn tại!", Toast.LENGTH_SHORT).show()
            }
        }

        tvBack.setOnClickListener { finish() }
    }
}