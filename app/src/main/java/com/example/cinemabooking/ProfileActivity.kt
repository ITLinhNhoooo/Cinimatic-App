package com.example.cinemabooking

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import java.io.FileOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var imgAvatar: ImageView
    private var userId = -1

    // Bộ chọn ảnh
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            // Lưu ảnh vào máy
            val path = saveImageToInternalStorage(uri)
            if (path != null) {
                // Cập nhật DB
                db.updateUserAvatar(userId, path)
                // Hiển thị
                Glide.with(this).load(path).into(imgAvatar)
                Toast.makeText(this, "Đã đổi ảnh đại diện!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        db = DatabaseHelper(this)

        val prefs = getSharedPreferences("UserSession", MODE_PRIVATE)
        userId = prefs.getInt("USER_ID", -1)

        imgAvatar = findViewById(R.id.imgAvatar)
        val tvUsername = findViewById<TextView>(R.id.tvUsername)
        val tvRole = findViewById<TextView>(R.id.tvRole)
        val tvEmail = findViewById<TextView>(R.id.tvEmail)
        val tvPhone = findViewById<TextView>(R.id.tvPhone)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val btnBack = findViewById<ImageView>(R.id.btnBack)

        // Load thông tin
        if (userId != -1) {
            val user = db.getUser(userId)
            if (user != null) {
                tvUsername.text = user.username
                tvRole.text = user.role
                tvEmail.text = user.email
                tvPhone.text = user.phone

                // Load Avatar (Nếu có thì hiện, không thì hiện mặc định)
                if (user.avatar.isNotEmpty()) {
                    Glide.with(this)
                        .load(user.avatar)
                        .placeholder(R.drawable.ic_default_avatar)
                        .error(R.drawable.ic_default_avatar)
                        .into(imgAvatar)
                }
            }
        }

        // Sự kiện đổi ảnh
        imgAvatar.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Đăng xuất
        btnLogout.setOnClickListener {
            prefs.edit().clear().apply()
            // Chuyển về màn hình Login và xóa hết lịch sử activity trước đó
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        btnBack.setOnClickListener { finish() }
    }

    private fun saveImageToInternalStorage(uri: Uri): String? {
        return try {
            val fileName = "avatar_${userId}_${System.currentTimeMillis()}.jpg"
            val inputStream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val fileOutputStream: FileOutputStream = openFileOutput(fileName, Context.MODE_PRIVATE)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, fileOutputStream)
            fileOutputStream.close(); inputStream?.close()
            getFileStreamPath(fileName).absolutePath
        } catch (e: Exception) { e.printStackTrace(); null }
    }
}