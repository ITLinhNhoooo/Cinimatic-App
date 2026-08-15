package com.example.cinemabooking

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class DetailActivity : AppCompatActivity() {
    private lateinit var db: DatabaseHelper
    private var movieId = 0
    private var price = 0
    private var title = ""
    private var genre = ""
    private var desc = ""
    private var img = ""
    private val selectedSeats = ArrayList<String>()

    private var selectedTime = ""

    private lateinit var btnBook: Button
    private lateinit var btnEdit: Button
    private lateinit var btnDelete: Button
    private lateinit var rvSeats: RecyclerView
    private lateinit var rgTime: RadioGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        db = DatabaseHelper(this)

        movieId = intent.getIntExtra("ID", 0)
        price = intent.getIntExtra("PRICE", 0)
        title = intent.getStringExtra("TITLE") ?: ""
        desc = intent.getStringExtra("DESC") ?: ""
        img = intent.getStringExtra("IMG") ?: ""
        genre = intent.getStringExtra("GENRE") ?: ""

        rvSeats = findViewById(R.id.rvSeats)
        btnBook = findViewById(R.id.btnBook)
        btnEdit = findViewById(R.id.btnEditMovie)
        btnDelete = findViewById(R.id.btnDeleteMovie)
        rgTime = findViewById(R.id.rgTime)

        findViewById<TextView>(R.id.tvDetailTitle).text = title
        findViewById<TextView>(R.id.tvDetailPrice).text = "${String.format("%,d", price)}đ"
        findViewById<TextView>(R.id.tvDetailDesc).text = desc
        val imgPoster = findViewById<ImageView>(R.id.imgDetailPoster)
        if (img.isNotEmpty()) Glide.with(this).load(img).into(imgPoster)

        val prefs = getSharedPreferences("UserSession", MODE_PRIVATE)
        val role = prefs.getString("USER_ROLE", "USER")

        if (role == "ADMIN") {
            btnBook.visibility = View.GONE
            rvSeats.visibility = View.GONE
            btnEdit.visibility = View.VISIBLE
            btnDelete.visibility = View.VISIBLE
            findViewById<TextView>(R.id.tvSeatLabel)?.visibility = View.GONE
            rgTime.visibility = View.GONE
        } else {
            btnBook.visibility = View.VISIBLE
            rvSeats.visibility = View.VISIBLE
            btnEdit.visibility = View.GONE
            btnDelete.visibility = View.GONE

            // Lắng nghe sự kiện đổi giờ chiếu
            rgTime.setOnCheckedChangeListener { _, checkedId ->
                val rb = findViewById<RadioButton>(checkedId)
                if (rb != null && rb.isChecked) {
                    selectedTime = rb.text.toString()
                    loadSeats() // Tải lại ghế cho giờ mới
                }
            }

            // --- SỬA LỖI TẠI ĐÂY ---
            // Tự động chọn giờ đầu tiên nếu có
            if (rgTime.childCount > 0) {
                val firstRb = rgTime.getChildAt(0) as RadioButton
                firstRb.isChecked = true
                selectedTime = firstRb.text.toString()
            } else {
                selectedTime = "19:00" // Fallback nếu không có nút nào
            }

            loadSeats()
        }

        btnBook.setOnClickListener { handleBooking() }
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        btnDelete.setOnClickListener {
            AlertDialog.Builder(this).setTitle("Xóa phim?").setPositiveButton("Xóa") { _, _ -> if (db.deleteMovie(movieId)) finish() }.setNegativeButton("Hủy", null).show()
        }
        btnEdit.setOnClickListener {
            val intent = Intent(this, AddMovieActivity::class.java)
            intent.putExtra("IS_EDIT", true); intent.putExtra("ID", movieId); intent.putExtra("TITLE", title)
            intent.putExtra("DESC", desc); intent.putExtra("PRICE", price); intent.putExtra("IMG", img); intent.putExtra("GENRE", genre)
            startActivity(intent); finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (btnBook.visibility == View.VISIBLE) {
            checkFullTimes() // Kiểm tra các giờ đã đầy
            loadSeats() // Load ghế cho giờ đang chọn
        }
    }

    private fun checkFullTimes() {
        val totalSeats = 30 // 5 hàng x 6 cột
        for (i in 0 until rgTime.childCount) {
            val view = rgTime.getChildAt(i)
            if (view is RadioButton) {
                val time = view.text.toString().replace(" (Hết chỗ)", "") // Lấy giờ gốc
                val booked = db.getBookedSeats(movieId, time)

                if (booked.size >= totalSeats) {
                    view.isEnabled = false
                    view.alpha = 0.5f
                    view.text = "$time (Hết chỗ)"
                    view.setTextColor(Color.RED)
                } else {
                    view.isEnabled = true
                    view.alpha = 1.0f
                    view.text = time // Trả lại tên cũ nếu có chỗ
                    view.setTextColor(Color.WHITE)
                }
            }
        }
    }

    private fun loadSeats() {
        selectedSeats.clear()
        updateButtonText()

        val soldSeats = db.getBookedSeats(movieId, selectedTime.replace(" (Hết chỗ)", ""))
        val allSeats = ArrayList<SeatState>()
        val rows = listOf("A", "B", "C", "D", "E")
        for (r in rows) {
            for (i in 1..6) {
                val seatId = "$r$i"
                val status = if (soldSeats.contains(seatId)) 2 else 0
                allSeats.add(SeatState(seatId, status))
            }
        }
        rvSeats.layoutManager = GridLayoutManager(this, 6)
        rvSeats.adapter = SeatAdapter(allSeats)
    }

    private fun handleBooking() {
        if (selectedSeats.isEmpty()) { Toast.makeText(this, "Chưa chọn ghế!", Toast.LENGTH_SHORT).show(); return }

        val intent = Intent(this, PaymentActivity::class.java)
        intent.putExtra("MOVIE_ID", movieId)
        intent.putExtra("MOVIE_TITLE", "$title ($selectedTime)")
        intent.putExtra("SEATS", selectedSeats.joinToString(","))
        intent.putExtra("PRICE", price)
        intent.putExtra("TIME", selectedTime.replace(" (Hết chỗ)", ""))
        startActivity(intent)
    }

    private fun updateButtonText() {
        if (selectedSeats.isEmpty()) { btnBook.text = "Chọn ghế"; btnBook.setBackgroundColor(Color.GRAY) }
        else { val total = selectedSeats.size * price; btnBook.text = "Thanh Toán • ${String.format("%,d", total)}đ"; btnBook.setBackgroundColor(Color.parseColor("#DB2777")) }
    }

    data class SeatState(val id: String, var status: Int)
    inner class SeatAdapter(val list: List<SeatState>) : RecyclerView.Adapter<SeatAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) { val tv = v.findViewById<TextView>(R.id.tvSeat) }
        override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(layoutInflater.inflate(R.layout.item_seat, p, false))
        override fun onBindViewHolder(h: VH, i: Int) {
            val s = list[i]; h.tv.text = s.id
            when(s.status) {
                2 -> {
                    h.tv.setBackgroundColor(Color.parseColor("#334155"))
                    h.tv.setTextColor(Color.parseColor("#64748B"))
                    h.tv.isEnabled = false
                }
                1 -> { h.tv.setBackgroundColor(Color.parseColor("#DB2777")); h.tv.isEnabled = true }
                0 -> { h.tv.setBackgroundColor(Color.parseColor("#475569")); h.tv.isEnabled = true }
            }
            h.itemView.setOnClickListener {
                if (s.status == 0) { s.status = 1; selectedSeats.add(s.id) }
                else if (s.status == 1) { s.status = 0; selectedSeats.remove(s.id) }
                notifyItemChanged(i); updateButtonText()
            }
        }
        override fun getItemCount() = list.size
    }
}