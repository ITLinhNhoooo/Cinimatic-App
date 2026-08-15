package com.example.cinemabooking

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.io.FileOutputStream
import kotlin.math.ceil

class MainActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper

    // RecyclerViews
    private lateinit var rvNew: RecyclerView; private lateinit var rvHot: RecyclerView; private lateinit var rvAll: RecyclerView; private lateinit var rvCatDropdown: RecyclerView; private lateinit var rvMyTickets: RecyclerView; private lateinit var vpSlider: ViewPager2
    private lateinit var tvHeaderNew: TextView; private lateinit var tvHeaderHot: TextView; private lateinit var tvHeaderAll: TextView
    private lateinit var layoutPagination: LinearLayout; private lateinit var layoutSearch: LinearLayout; private lateinit var layoutCatDropdown: LinearLayout

    // Containers (QUAN TRỌNG: Dùng để chuyển tab)
    private lateinit var layoutHomeContainer: View
    private lateinit var layoutMyTickets: View
    private lateinit var layoutProfileContainer: View
    private lateinit var layoutHeader: View

    private lateinit var edtSearch: EditText; private lateinit var tvCurrentCatName: TextView; private lateinit var tvAdminAddCat: TextView
    private lateinit var iconHome: ImageView; private lateinit var textHome: TextView; private lateinit var iconTicket: ImageView; private lateinit var textTicket: TextView; private lateinit var iconUser: ImageView; private lateinit var textUser: TextView
    private lateinit var imgHeaderAvatar: ImageView; private lateinit var cvHeaderAvatar: CardView

    // Profile Elements
    private lateinit var imgAvatar: ImageView
    private lateinit var tvUsername: TextView; private lateinit var tvRole: TextView; private lateinit var tvEmail: TextView; private lateinit var tvPhone: TextView

    private var currentPage = 1; private val PAGE_SIZE = 15; private var currentGenre = "All"
    private var userId = -1

    private val sliderHandler = Handler(Looper.getMainLooper())
    private val sliderRunnable = Runnable { val currentItem = vpSlider.currentItem; val count = vpSlider.adapter?.itemCount ?: 0; if (count > 0) { vpSlider.currentItem = if (currentItem < count - 1) currentItem + 1 else 0 } }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            saveImageToInternalStorage(uri)?.let { path ->
                db.updateUserAvatar(userId, path)
                Glide.with(this).load(path).placeholder(R.drawable.ic_default_avatar).into(imgAvatar)
                Glide.with(this).load(path).placeholder(R.drawable.ic_default_avatar).into(imgHeaderAvatar)
                Toast.makeText(this, "Đã đổi ảnh!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        try {
            db = DatabaseHelper(this)
            val prefs = getSharedPreferences("UserSession", MODE_PRIVATE)
            userId = prefs.getInt("USER_ID", -1)
            val role = prefs.getString("USER_ROLE", "USER")

            // Ánh xạ View
            rvNew = findViewById(R.id.rvNewMovies); rvHot = findViewById(R.id.rvHotMovies); rvAll = findViewById(R.id.rvAllMovies); rvCatDropdown = findViewById(R.id.rvCategoryDropdown); rvMyTickets = findViewById(R.id.rvMyTickets); vpSlider = findViewById(R.id.viewPagerSlider)
            tvHeaderNew = findViewById(R.id.tvHeaderNew); tvHeaderHot = findViewById(R.id.tvHeaderHot); tvHeaderAll = findViewById(R.id.tvHeaderAll)
            layoutPagination = findViewById(R.id.layoutPagination); layoutSearch = findViewById(R.id.layoutSearchBar); layoutCatDropdown = findViewById(R.id.layoutCategoryDropdown)

            // Ánh xạ các màn hình con
            layoutHomeContainer = findViewById(R.id.layoutHomeContainer)
            layoutMyTickets = findViewById(R.id.layoutMyTickets)
            layoutProfileContainer = findViewById(R.id.layoutProfileContainer) // Màn hình Profile nhúng
            layoutHeader = findViewById(R.id.layoutHeader)

            edtSearch = findViewById(R.id.edtSearch); tvCurrentCatName = findViewById(R.id.tvCurrentCatName); tvAdminAddCat = findViewById(R.id.tvAdminAddCat) ?: TextView(this)
            imgHeaderAvatar = findViewById(R.id.imgHeaderAvatar); cvHeaderAvatar = findViewById(R.id.cvHeaderAvatar)

            // Bottom Nav
            iconHome = findViewById(R.id.iconHome); textHome = findViewById(R.id.textHome)
            iconTicket = findViewById(R.id.iconTicket); textTicket = findViewById(R.id.textTicket)
            iconUser = findViewById(R.id.iconUser); textUser = findViewById(R.id.textUser)

            // Profile Elements (Ánh xạ trực tiếp vì đã nhúng vào Main)
            imgAvatar = findViewById(R.id.imgAvatar)
            tvUsername = findViewById(R.id.tvUsername)
            tvRole = findViewById(R.id.tvRole)
            tvEmail = findViewById(R.id.tvEmail)
            tvPhone = findViewById(R.id.tvPhone)
            val btnLogout = findViewById<Button>(R.id.btnLogout)

            val btnToggleSearch = findViewById<ImageView>(R.id.btnToggleSearch); val btnCategoryToggle = findViewById<LinearLayout>(R.id.btnCategoryToggle); val fabAdd = findViewById<FloatingActionButton>(R.id.fabAddMovie); val btnShowAll = findViewById<Button>(R.id.btnShowAllMovies)
            val btnSeeMoreNew = findViewById<TextView>(R.id.btnSeeMoreNew); val btnFilter = findViewById<TextView>(R.id.btnFilter)

            // Config
            rvNew.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
            rvHot.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
            rvAll.layoutManager = GridLayoutManager(this, 3)
            rvCatDropdown.layoutManager = GridLayoutManager(this, 2)
            rvMyTickets.layoutManager = LinearLayoutManager(this)

            vpSlider.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) { super.onPageSelected(position); sliderHandler.removeCallbacks(sliderRunnable); sliderHandler.postDelayed(sliderRunnable, 3000) }
            })

            if (role == "ADMIN") { fabAdd.visibility = View.VISIBLE; if (tvAdminAddCat.parent != null) tvAdminAddCat.visibility = View.VISIBLE } else { fabAdd.visibility = View.GONE; if (tvAdminAddCat.parent != null) tvAdminAddCat.visibility = View.GONE }

            // Events
            fabAdd.setOnClickListener { startActivity(Intent(this, AddMovieActivity::class.java)) }
            tvAdminAddCat.setOnClickListener { startActivity(Intent(this, AddCategoryActivity::class.java)); layoutCatDropdown.visibility = View.GONE }

            // Avatar click -> Chuyển Tab PROFILE (Thay vì mở Activity mới)
            cvHeaderAvatar.setOnClickListener { switchTab("PROFILE") }

            // Click đổi ảnh (Chỉ hoạt động ở Tab Profile)
            imgAvatar.setOnClickListener { pickImageLauncher.launch("image/*") }

            // Nút Xem thêm -> Mở trang AllMoviesActivity
            btnSeeMoreNew?.setOnClickListener {
                startActivity(Intent(this, AllMoviesActivity::class.java))
            }

            btnFilter?.setOnClickListener { toggleCategoryMenu() }
            btnCategoryToggle.setOnClickListener { toggleCategoryMenu() }
            btnShowAll.setOnClickListener { currentGenre = "All"; tvCurrentCatName.text = "Thể loại"; loadDefaultLayout(); layoutCatDropdown.visibility = View.GONE }
            btnToggleSearch.setOnClickListener { if (layoutSearch.visibility == View.VISIBLE) { layoutSearch.visibility = View.GONE; edtSearch.text.clear(); loadDefaultLayout() } else { layoutSearch.visibility = View.VISIBLE; layoutCatDropdown.visibility = View.GONE; edtSearch.requestFocus() } }

            // Logout
            btnLogout.setOnClickListener {
                prefs.edit().clear().apply()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }

            edtSearch.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { val query = s.toString(); if (query.isNotEmpty()) { findViewById<View>(R.id.rvNewMovies).visibility = View.GONE; findViewById<View>(R.id.rvHotMovies).visibility = View.GONE; vpSlider.visibility = View.GONE; tvHeaderNew.visibility = View.GONE; tvHeaderHot.visibility = View.GONE; tvHeaderAll.visibility = View.GONE; layoutPagination.visibility = View.GONE; rvAll.layoutManager = LinearLayoutManager(this@MainActivity); rvAll.adapter = SearchMovieAdapter(db.getMovies(query = query)) } else { loadDefaultLayout() } }
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}; override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            })

            // 5. BOTTOM NAV LOGIC (ĐÃ SỬA ĐỂ XỬ LÝ TAB PROFILE)
            findViewById<View>(R.id.navHome).setOnClickListener { switchTab("HOME") }
            findViewById<View>(R.id.navTicket).setOnClickListener { switchTab("TICKET") }
            findViewById<View>(R.id.navUser).setOnClickListener { switchTab("PROFILE") }

            switchTab("HOME")
            loadUserAvatar()

        } catch (e: Exception) { e.printStackTrace(); Toast.makeText(this, "Lỗi Main: ${e.message}", Toast.LENGTH_LONG).show() }
    }

    // HÀM CHUYỂN TAB VÀ ĐỔI MÀU
    private fun switchTab(tab: String) {
        val colorInactive = Color.parseColor("#94A3B8")
        val colorActive = Color.parseColor("#EC4899")

        // Reset màu icon
        if (::iconHome.isInitialized) {
            iconHome.setColorFilter(colorInactive); textHome.setTextColor(colorInactive)
            iconTicket.setColorFilter(colorInactive); textTicket.setTextColor(colorInactive)
            iconUser.setColorFilter(colorInactive); textUser.setTextColor(colorInactive)
        }

        // Ẩn tất cả các màn hình
        layoutHomeContainer.visibility = View.GONE
        layoutMyTickets.visibility = View.GONE
        layoutProfileContainer.visibility = View.GONE
        layoutHeader.visibility = View.GONE // Mặc định ẩn Header

        when(tab) {
            "HOME" -> {
                layoutHomeContainer.visibility = View.VISIBLE
                layoutHeader.visibility = View.VISIBLE // Hiện lại Header
                if (::iconHome.isInitialized) { iconHome.setColorFilter(colorActive); textHome.setTextColor(colorActive) }
                loadDefaultLayout()
            }
            "TICKET" -> {
                layoutMyTickets.visibility = View.VISIBLE
                layoutHeader.visibility = View.VISIBLE // Hiện Header (nếu muốn)
                if (::iconTicket.isInitialized) { iconTicket.setColorFilter(colorActive); textTicket.setTextColor(colorActive) }
                loadMyTickets()
            }
            "PROFILE" -> {
                layoutProfileContainer.visibility = View.VISIBLE
                // Header ẩn đi để dùng Header riêng của Profile
                if (::iconUser.isInitialized) { iconUser.setColorFilter(colorActive); textUser.setTextColor(colorActive) }
                loadProfile()
            }
        }
    }

    private fun loadProfile() {
        if (userId != -1) {
            val user = db.getUser(userId)
            if (user != null) {
                tvUsername.text = user.username
                tvRole.text = user.role
                tvEmail.text = user.email
                tvPhone.text = user.phone
                if (user.avatar.isNotEmpty()) {
                    Glide.with(this).load(user.avatar).placeholder(R.drawable.ic_default_avatar).into(imgAvatar)
                }
            }
        }
    }

    // ... (Các hàm phụ trợ và Adapter giữ nguyên)
    private fun loadUserAvatar() { val prefs = getSharedPreferences("UserSession", MODE_PRIVATE); val uid = prefs.getInt("USER_ID", -1); if (uid != -1) { val u = db.getUser(uid); if (u != null && u.avatar.isNotEmpty()) Glide.with(this).load(u.avatar).placeholder(R.drawable.ic_default_avatar).into(imgHeaderAvatar) } }
    private fun toggleCategoryMenu() { if (layoutCatDropdown.visibility == View.VISIBLE) layoutCatDropdown.visibility = View.GONE else { layoutCatDropdown.visibility = View.VISIBLE; loadCategoryDropdown(); layoutSearch.visibility = View.GONE } }
    override fun onResume() { super.onResume(); if (::layoutHomeContainer.isInitialized && layoutHomeContainer.visibility == View.VISIBLE) loadDefaultLayout() else if (::layoutMyTickets.isInitialized && layoutMyTickets.visibility == View.VISIBLE) loadMyTickets() else if (::layoutProfileContainer.isInitialized && layoutProfileContainer.visibility == View.VISIBLE) loadProfile(); loadUserAvatar() }
    override fun onPause() { super.onPause(); sliderHandler.removeCallbacks(sliderRunnable) }
    private fun loadDefaultLayout() { try { rvAll.layoutManager = GridLayoutManager(this, 3); findViewById<View>(R.id.rvNewMovies).visibility = View.VISIBLE; findViewById<View>(R.id.rvHotMovies).visibility = View.VISIBLE; vpSlider.visibility = View.VISIBLE; tvHeaderNew.visibility = View.VISIBLE; tvHeaderHot.visibility = View.VISIBLE; tvHeaderAll.visibility = View.VISIBLE; layoutPagination.visibility = View.VISIBLE; val sliderMovies = db.getTopHotMovies(5); vpSlider.adapter = SliderAdapter(sliderMovies); val newMovies = db.getMovies(genre = if(currentGenre == "All") "All" else currentGenre, sortByHot = false); rvNew.adapter = MovieAdapter(newMovies.take(9)); val hotMovies = db.getMovies(genre = if(currentGenre == "All") "All" else currentGenre, sortByHot = true); rvHot.adapter = MovieAdapter(hotMovies.take(9)); loadMoviesPage(1) } catch (e: Exception) { e.printStackTrace() } }
    private fun loadMyTickets() { val prefs = getSharedPreferences("UserSession", MODE_PRIVATE); val uid = prefs.getInt("USER_ID", -1); val role = prefs.getString("USER_ROLE", "USER"); if (uid != -1) { if (role == "ADMIN") rvMyTickets.adapter = UserBookingAdapter(db.getUsersWithBookings()) else rvMyTickets.adapter = TicketAdapter(db.getUserBookings(uid)) } }
    private fun loadCategoryDropdown() { rvCatDropdown.adapter = CategoryAdapter(db.getAllCategories()) }
    private fun loadMoviesPage(page: Int) { currentPage = page; val allMovies = db.getMovies(genre = if(currentGenre == "All") "All" else currentGenre); val fromIndex = (page - 1) * PAGE_SIZE; val toIndex = minOf(fromIndex + PAGE_SIZE, allMovies.size); if (fromIndex < allMovies.size) rvAll.adapter = MovieAdapter(allMovies.subList(fromIndex, toIndex)) else rvAll.adapter = MovieAdapter(emptyList()); setupPagination(allMovies.size) }
    private fun setupPagination(totalItems: Int) { layoutPagination.removeAllViews(); val totalPages = ceil(totalItems.toDouble() / PAGE_SIZE).toInt(); if (totalPages <= 1) { layoutPagination.visibility = View.GONE; return }; layoutPagination.visibility = View.VISIBLE; for (i in 1..totalPages) { val btn = Button(this); btn.text = "$i"; val params = LinearLayout.LayoutParams(120, 120); params.setMargins(8, 0, 8, 0); btn.layoutParams = params; if (i == currentPage) { btn.setBackgroundColor(Color.parseColor("#EC4899")); btn.setTextColor(Color.WHITE) } else { btn.setBackgroundColor(Color.parseColor("#334155")); btn.setTextColor(Color.WHITE) }; btn.setOnClickListener { loadMoviesPage(i) }; layoutPagination.addView(btn) } }
    private fun saveImageToInternalStorage(uri: android.net.Uri): String? { return try { val fileName = "avatar_${userId}_${System.currentTimeMillis()}.jpg"; val inputStream = contentResolver.openInputStream(uri); val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream); val fileOutputStream = openFileOutput(fileName, android.content.Context.MODE_PRIVATE); bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 50, fileOutputStream); fileOutputStream.close(); inputStream?.close(); getFileStreamPath(fileName).absolutePath } catch (e: Exception) { e.printStackTrace(); null } }

    // ADAPTERS
    inner class MovieAdapter(private val list: List<Movie>) : RecyclerView.Adapter<MovieAdapter.VH>() { inner class VH(v: View) : RecyclerView.ViewHolder(v) { val img = v.findViewById<ImageView>(R.id.imgMoviePoster); val title = v.findViewById<TextView>(R.id.tvMovieTitle); val genre = v.findViewById<TextView>(R.id.tvMovieGenre) }; override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_movie, p, false)); override fun onBindViewHolder(h: VH, i: Int) { val m = list[i]; h.title.text = m.title; if (h.genre != null) h.genre.text = m.genre; if (m.image.isNotEmpty()) Glide.with(h.itemView).load(m.image).into(h.img); h.itemView.setOnClickListener { openDetail(m) } }; override fun getItemCount() = list.size }
    inner class SearchMovieAdapter(private val list: List<Movie>) : RecyclerView.Adapter<SearchMovieAdapter.VH>() { inner class VH(v: View) : RecyclerView.ViewHolder(v) { val img = v.findViewById<ImageView>(R.id.imgSearchPoster); val title = v.findViewById<TextView>(R.id.tvSearchTitle); val genre = v.findViewById<TextView>(R.id.tvSearchGenre); val price = v.findViewById<TextView>(R.id.tvSearchPrice); val desc = v.findViewById<TextView>(R.id.tvSearchDesc) }; override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_movie_search, p, false)); override fun onBindViewHolder(h: VH, i: Int) { val m = list[i]; h.title.text = m.title; h.genre.text = m.genre; h.price.text = "${String.format("%,d", m.price)}đ"; h.desc.text = m.description; if (m.image.isNotEmpty()) Glide.with(h.itemView).load(m.image).into(h.img); h.itemView.setOnClickListener { openDetail(m) } }; override fun getItemCount() = list.size }
    private fun openDetail(m: Movie) { val intent = Intent(this@MainActivity, DetailActivity::class.java); intent.putExtra("ID", m.id); intent.putExtra("TITLE", m.title); intent.putExtra("PRICE", m.price); intent.putExtra("IMG", m.image); intent.putExtra("DESC", m.description); intent.putExtra("GENRE", m.genre); startActivity(intent) }
    inner class SliderAdapter(private val list: List<Movie>) : RecyclerView.Adapter<SliderAdapter.VH>() { inner class VH(v: View) : RecyclerView.ViewHolder(v) { val img = v.findViewById<ImageView>(R.id.imgSlider); val title = v.findViewById<TextView>(R.id.tvSliderTitle) }; override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_slider, p, false)); override fun onBindViewHolder(h: VH, i: Int) { val m = list[i]; h.title.text = m.title; if (m.image.isNotEmpty()) Glide.with(h.itemView).load(m.image).into(h.img); h.itemView.setOnClickListener { openDetail(m) } }; override fun getItemCount() = list.size }
    inner class CategoryAdapter(private val list: List<String>) : RecyclerView.Adapter<CategoryAdapter.VH>() { inner class VH(v: View) : RecyclerView.ViewHolder(v) { val btn = v as Button }; override fun onCreateViewHolder(p: ViewGroup, t: Int): VH { val btn = Button(p.context); btn.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); btn.setTextColor(Color.WHITE); btn.setBackgroundColor(Color.TRANSPARENT); return VH(btn) }; override fun onBindViewHolder(h: VH, i: Int) { h.btn.text = list[i]; h.btn.setOnClickListener { currentGenre = list[i]; tvCurrentCatName.text = list[i]; loadDefaultLayout(); layoutCatDropdown.visibility = View.GONE } }; override fun getItemCount() = list.size }
    inner class TicketAdapter(private val list: List<Ticket>) : RecyclerView.Adapter<TicketAdapter.VH>() { inner class VH(v: View) : RecyclerView.ViewHolder(v) { val title = v.findViewById<TextView>(R.id.tvTicketTitle); val seats = v.findViewById<TextView>(R.id.tvTicketSeats); val total = v.findViewById<TextView>(R.id.tvTicketTotal); val img = v.findViewById<ImageView>(R.id.imgTicketPoster); val time = v.findViewById<TextView>(R.id.tvTicketTime) }; override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_ticket, p, false)); override fun onBindViewHolder(h: VH, i: Int) { val t = list[i]; h.title.text = t.movieTitle; h.seats.text = "Ghế: ${t.seats}"; h.total.text = "${String.format("%,d", t.total)}đ"; if (h.time != null) h.time.text = "Suất: ${t.showTime}"; if (t.movieImage.isNotEmpty()) Glide.with(h.itemView).load(t.movieImage).into(h.img) }; override fun getItemCount() = list.size }
    inner class UserBookingAdapter(private val list: List<User>) : RecyclerView.Adapter<UserBookingAdapter.VH>() { inner class VH(v: View) : RecyclerView.ViewHolder(v) { val name = v.findViewById<TextView>(R.id.tvUsername); val email = v.findViewById<TextView>(R.id.tvUserEmail); val avatar = v.findViewById<ImageView>(R.id.imgUserAvatar) }; override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_user_history, p, false)); override fun onBindViewHolder(h: VH, i: Int) { val u = list[i]; h.name.text = u.username; h.email.text = u.email; if (u.avatar.isNotEmpty()) Glide.with(h.itemView).load(u.avatar).into(h.avatar); h.itemView.setOnClickListener { val intent = Intent(this@MainActivity, UserTicketsActivity::class.java); intent.putExtra("USER_ID", u.id); intent.putExtra("USERNAME", u.username); startActivity(intent) } }; override fun getItemCount() = list.size }
    private fun minOf(a: Int, b: Int): Int { return if (a <= b) a else b }
}