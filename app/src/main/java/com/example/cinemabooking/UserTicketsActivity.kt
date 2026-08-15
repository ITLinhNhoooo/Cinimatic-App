package com.example.cinemabooking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class UserTicketsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_tickets)

        val db = DatabaseHelper(this)

        // Nhận dữ liệu user được gửi sang
        val userId = intent.getIntExtra("USER_ID", -1)
        val username = intent.getStringExtra("USERNAME") ?: "Người dùng"

        // Hiển thị tiêu đề
        findViewById<TextView>(R.id.tvHeaderTitle).text = "Vé của: $username"
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val rvTickets = findViewById<RecyclerView>(R.id.rvUserTickets)
        rvTickets.layoutManager = LinearLayoutManager(this)

        // Load danh sách vé của user đó
        if (userId != -1) {
            val tickets = db.getUserBookings(userId)
            rvTickets.adapter = TicketAdapter(tickets)
        }
    }

    // Adapter hiển thị vé (Tái sử dụng item_ticket.xml)
    inner class TicketAdapter(private val list: List<Ticket>) : RecyclerView.Adapter<TicketAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val title = v.findViewById<TextView>(R.id.tvTicketTitle)
            val seats = v.findViewById<TextView>(R.id.tvTicketSeats)
            val total = v.findViewById<TextView>(R.id.tvTicketTotal)
            val img = v.findViewById<ImageView>(R.id.imgTicketPoster)
        }
        override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_ticket, p, false))
        override fun onBindViewHolder(h: VH, i: Int) {
            val t = list[i]
            h.title.text = t.movieTitle
            h.seats.text = "Ghế: ${t.seats}"
            h.total.text = "${String.format("%,d", t.total)}đ"
            if (t.movieImage.isNotEmpty()) Glide.with(h.itemView).load(t.movieImage).into(h.img)
        }
        override fun getItemCount() = list.size
    }
}