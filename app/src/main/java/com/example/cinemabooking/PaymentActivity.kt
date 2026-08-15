package com.example.cinemabooking

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PaymentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)
        val db = DatabaseHelper(this)

        val movieId = intent.getIntExtra("MOVIE_ID", 0)
        val movieTitle = intent.getStringExtra("MOVIE_TITLE") ?: ""
        val seats = intent.getStringExtra("SEATS") ?: ""
        val price = intent.getIntExtra("PRICE", 0)
        // Nhận giờ chiếu
        val showTime = intent.getStringExtra("TIME") ?: "19:00"

        val seatList = if (seats.isNotEmpty()) seats.split(",") else emptyList()
        val total = seatList.size * price

        findViewById<TextView>(R.id.tvBillMovie).text = movieTitle
        findViewById<TextView>(R.id.tvBillSeats).text = seats.replace(",", ", ")
        findViewById<TextView>(R.id.tvBillPrice).text = "${String.format("%,d", price)}đ"
        findViewById<TextView>(R.id.tvBillTotal).text = "${String.format("%,d", total)}đ"

        findViewById<Button>(R.id.btnConfirmPayment).setOnClickListener {
            val prefs = getSharedPreferences("UserSession", MODE_PRIVATE)
            val userId = prefs.getInt("USER_ID", -1)

            if (userId != -1) {
                // Gọi hàm addBooking mới có tham số showTime
                if (db.addBooking(userId, movieId, seats, total, showTime)) {
                    showSuccessDialog()
                } else {
                    Toast.makeText(this, "Lỗi hệ thống!", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Vui lòng đăng nhập lại", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showSuccessDialog() {
        AlertDialog.Builder(this)
            .setTitle("Thanh toán thành công! 🎉")
            .setMessage("Vé đã được lưu.")
            .setCancelable(false)
            .setPositiveButton("Về Trang Chủ") { _, _ ->
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
                finish()
            }.show()
    }
}