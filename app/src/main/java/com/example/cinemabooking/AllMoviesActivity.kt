package com.example.cinemabooking

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import kotlin.math.ceil
import kotlin.random.Random

class AllMoviesActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var rvMovies: RecyclerView
    private lateinit var layoutPagination: LinearLayout
    private lateinit var spinnerFilter: Spinner

    private var currentPage = 1
    private val PAGE_SIZE = 8
    private var currentGenre = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_movies)
        db = DatabaseHelper(this)

        rvMovies = findViewById(R.id.rvAllMovies)
        layoutPagination = findViewById(R.id.layoutPagination)
        spinnerFilter = findViewById(R.id.spinnerFilter)

        rvMovies.layoutManager = LinearLayoutManager(this)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        // 1. Setup Spinner với giao diện Custom (Chữ trắng)
        setupFilterSpinner()

        // 2. Load dữ liệu
        loadMovies()
    }

    private fun setupFilterSpinner() {
        val categories = ArrayList<String>()
        categories.add("All")
        categories.addAll(db.getAllCategories())

        // SỬ DỤNG FILE spinner_item.xml ĐỂ CHỮ CÓ MÀU TRẮNG
        val adapter = ArrayAdapter(this, R.layout.spinner_item, categories)

        // Áp dụng cho cả dòng hiển thị khi chưa bấm và danh sách khi xổ xuống
        adapter.setDropDownViewResource(R.layout.spinner_item)

        spinnerFilter.adapter = adapter

        spinnerFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = categories[position]
                // Logic lọc: Nếu chọn "All" hoặc "Tất cả" thì coi như không lọc
                val filterVal = if (selected == "All" || selected == "Tất cả") "All" else selected

                if (currentGenre != filterVal) {
                    currentGenre = filterVal
                    currentPage = 1
                    loadMovies()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun loadMovies() {
        val offset = (currentPage - 1) * PAGE_SIZE
        // Gọi hàm lấy phim có phân trang và lọc
        val movies = db.getMoviesPaginatedWithFilter(offset, PAGE_SIZE, currentGenre)

        rvMovies.adapter = AllMoviesAdapter(movies)
        setupPagination()
    }

    private fun setupPagination() {
        layoutPagination.removeAllViews()
        val totalItems = db.getMovieCountFiltered(currentGenre)
        val totalPages = ceil(totalItems.toDouble() / PAGE_SIZE).toInt()

        if (totalPages <= 1) {
            layoutPagination.visibility = View.GONE
            return
        }
        layoutPagination.visibility = View.VISIBLE

        for (i in 1..totalPages) {
            val btn = Button(this)
            btn.text = "$i"
            val params = LinearLayout.LayoutParams(120, 120)
            params.setMargins(8, 0, 8, 0)
            btn.layoutParams = params

            if (i == currentPage) {
                btn.setBackgroundColor(Color.parseColor("#EC4899"))
                btn.setTextColor(Color.WHITE)
            } else {
                btn.setBackgroundColor(Color.parseColor("#334155"))
                btn.setTextColor(Color.WHITE)
            }

            btn.setOnClickListener {
                currentPage = i
                loadMovies()
            }
            layoutPagination.addView(btn)
        }
    }

    // Adapter hiển thị phim (Dạng danh sách dọc)
    inner class AllMoviesAdapter(private val list: List<Movie>) : RecyclerView.Adapter<AllMoviesAdapter.VH>() {

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val img = v.findViewById<ImageView>(R.id.imgSearchPoster)
            val title = v.findViewById<TextView>(R.id.tvSearchTitle)
            val genre = v.findViewById<TextView>(R.id.tvSearchGenre)
            val price = v.findViewById<TextView>(R.id.tvSearchPrice)
            val desc = v.findViewById<TextView>(R.id.tvSearchDesc)
        }

        override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_movie_search, p, false))

        override fun onBindViewHolder(h: VH, i: Int) {
            val m = list[i]
            h.title.text = m.title
            h.genre.text = m.genre
            h.desc.text = m.description
            if (m.image.isNotEmpty()) Glide.with(h.itemView).load(m.image).into(h.img)

            // Random điểm đánh giá từ 7.0 - 10.0
            val randomRating = Random.nextDouble(7.0, 10.0)
            h.price.text = "${String.format("%,d", m.price)}đ  |  ⭐ ${String.format("%.1f", randomRating)}"
            h.price.setTextColor(Color.parseColor("#F5C518")) // Màu vàng

            h.itemView.setOnClickListener {
                val intent = Intent(this@AllMoviesActivity, DetailActivity::class.java)
                intent.putExtra("ID", m.id); intent.putExtra("TITLE", m.title)
                intent.putExtra("PRICE", m.price); intent.putExtra("IMG", m.image)
                intent.putExtra("DESC", m.description); intent.putExtra("GENRE", m.genre)
                startActivity(intent)
            }
        }
        override fun getItemCount() = list.size
    }
}