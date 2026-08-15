package com.example.cinemabooking

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class User(val id: Int, val username: String, val role: String, val email: String, val phone: String, val avatar: String)
data class Movie(val id: Int, val title: String, val description: String, val price: Int, val image: String, val genre: String, val bookingCount: Int)
data class Booking(val id: Int, val userId: Int, val movieId: Int, val seats: String, val total: Int, val showTime: String)
data class Category(val id: Int, val name: String)
data class Ticket(val bookingId: Int, val movieTitle: String, val movieImage: String, val seats: String, val total: Int, val showTime: String)

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "CinemaBooking.db"
        private const val DATABASE_VERSION = 13

        const val TABLE_USERS = "users"
        const val TABLE_MOVIES = "movies"
        const val TABLE_BOOKINGS = "bookings"
        const val TABLE_CATEGORIES = "categories"

        const val KEY_ID = "id"
        const val KEY_NAME = "name"

        const val KEY_USERNAME = "username"; const val KEY_PASSWORD = "password"; const val KEY_ROLE = "role"; const val KEY_EMAIL = "email"; const val KEY_PHONE = "phone"; const val KEY_AVATAR = "avatar"
        const val KEY_TITLE = "title"; const val KEY_DESC = "description"; const val KEY_PRICE = "price"; const val KEY_IMG = "image_url"; const val KEY_GENRE = "genre"; const val KEY_COUNT = "booking_count"

        const val KEY_SHOW_TIME = "show_time"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE $TABLE_USERS (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT UNIQUE, password TEXT, role TEXT, email TEXT, phone TEXT, avatar TEXT)")
        db.execSQL("CREATE TABLE $TABLE_MOVIES ($KEY_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_TITLE TEXT, $KEY_DESC TEXT, $KEY_PRICE INTEGER, $KEY_IMG TEXT, $KEY_GENRE TEXT, $KEY_COUNT INTEGER DEFAULT 0)")
        db.execSQL("CREATE TABLE $TABLE_BOOKINGS (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, movie_id INTEGER, seats TEXT, total INTEGER, $KEY_SHOW_TIME TEXT)")
        db.execSQL("CREATE TABLE $TABLE_CATEGORIES ($KEY_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_NAME TEXT UNIQUE)")

        db.execSQL("INSERT INTO $TABLE_USERS (username, password, role, email, phone, avatar) VALUES ('admin', '123', 'ADMIN', 'admin@cinema.com', '0000', '')")
        db.execSQL("INSERT INTO $TABLE_USERS (username, password, role, email, phone, avatar) VALUES ('user', '1', 'USER', 'user@gmail.com', '1111', '')")

        val cats = listOf("Hành Động", "Tình Cảm", "Hoạt Hình", "Kinh Dị", "Hài Hước")
        for (c in cats) db.execSQL("INSERT INTO $TABLE_CATEGORIES ($KEY_NAME) VALUES ('$c')")
        addSeedMovie(db, "Mai", "Phim Trấn Thành", 95000, "", "Tình Cảm", 500)
    }

    private fun addSeedMovie(db: SQLiteDatabase, title: String, desc: String, price: Int, img: String, genre: String, count: Int) {
        val values = ContentValues()
        values.put(KEY_TITLE, title); values.put(KEY_DESC, desc); values.put(KEY_PRICE, price); values.put(KEY_IMG, img); values.put(KEY_GENRE, genre); values.put(KEY_COUNT, count)
        db.insert(TABLE_MOVIES, null, values)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS"); db.execSQL("DROP TABLE IF EXISTS $TABLE_MOVIES"); db.execSQL("DROP TABLE IF EXISTS $TABLE_BOOKINGS"); db.execSQL("DROP TABLE IF EXISTS $TABLE_CATEGORIES")
        onCreate(db)
    }

    // --- CÁC HÀM ---
    fun getCategoriesList(): List<Category> {
        val list = ArrayList<Category>()
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_CATEGORIES", null)
        if (cursor.moveToFirst()) {
            do {
                list.add(Category(cursor.getInt(0), cursor.getString(1)))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    fun addCategory(name: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(KEY_NAME, name)
        return db.insert(TABLE_CATEGORIES, null, values) != -1L
    }

    fun deleteCategory(id: Int): Boolean {
        val db = this.writableDatabase
        return db.delete(TABLE_CATEGORIES, "$KEY_ID=?", arrayOf(id.toString())) > 0
    }

    fun updateCategory(id: Int, name: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(KEY_NAME, name)
        return db.update(TABLE_CATEGORIES, values, "$KEY_ID=?", arrayOf(id.toString())) > 0
    }

    // ... (Các hàm khác giữ nguyên để tránh lỗi ở MainActivity) ...
    fun getAllCategories(): List<String> { val l = ArrayList<String>(); val db = this.readableDatabase; val c = db.rawQuery("SELECT * FROM $TABLE_CATEGORIES", null); if(c.moveToFirst()){ do{l.add(c.getString(1))}while(c.moveToNext()) }; c.close(); return l }
    fun checkLogin(user: String, pass: String): User? { val db = this.readableDatabase; val c = db.rawQuery("SELECT * FROM $TABLE_USERS WHERE username=? AND password=?", arrayOf(user, pass)); if (c.moveToFirst()) { val u = User(c.getInt(0), c.getString(1), c.getString(3), c.getString(4)?:"", c.getString(5)?:"", c.getString(6)?:""); c.close(); return u }; c.close(); return null }
    fun registerUser(user: String, pass: String, email: String, phone: String): Boolean { val db = this.writableDatabase; val v = ContentValues(); v.put(KEY_USERNAME, user); v.put(KEY_PASSWORD, pass); v.put(KEY_ROLE, "USER"); v.put(KEY_EMAIL, email); v.put(KEY_PHONE, phone); v.put(KEY_AVATAR, ""); return db.insert(TABLE_USERS, null, v) != -1L }
    fun resetPassword(username: String, email: String, phone: String, newPass: String): Boolean { val db = this.writableDatabase; val c = db.rawQuery("SELECT * FROM $TABLE_USERS WHERE $KEY_USERNAME=? AND $KEY_EMAIL=? AND $KEY_PHONE=?", arrayOf(username, email, phone)); if (c.count > 0) { val v = ContentValues(); v.put(KEY_PASSWORD, newPass); db.update(TABLE_USERS, v, "$KEY_USERNAME=?", arrayOf(username)); c.close(); return true }; c.close(); return false }
    fun addBooking(userId: Int, movieId: Int, seats: String, total: Int, showTime: String): Boolean { val db = this.writableDatabase; val v = ContentValues(); v.put("user_id", userId); v.put("movie_id", movieId); v.put("seats", seats); v.put("total", total); v.put(KEY_SHOW_TIME, showTime); db.execSQL("UPDATE $TABLE_MOVIES SET $KEY_COUNT = $KEY_COUNT + 1 WHERE $KEY_ID = $movieId"); return db.insert(TABLE_BOOKINGS, null, v) != -1L }
    fun getBookedSeats(movieId: Int, showTime: String): List<String> { val list = ArrayList<String>(); val db = this.readableDatabase; val c = db.rawQuery("SELECT seats FROM $TABLE_BOOKINGS WHERE movie_id=? AND $KEY_SHOW_TIME=?", arrayOf(movieId.toString(), showTime)); if (c.moveToFirst()) { do { val s = c.getString(0); if (s.isNotEmpty()) list.addAll(s.split(",").map { it.trim() }) } while (c.moveToNext()) }; c.close(); return list }
    fun getUserBookings(userId: Int): List<Ticket> { val list = ArrayList<Ticket>(); val db = this.readableDatabase; val query = "SELECT b.id, m.title, m.image_url, b.seats, b.total, b.$KEY_SHOW_TIME FROM $TABLE_BOOKINGS b JOIN $TABLE_MOVIES m ON b.movie_id = m.id WHERE b.user_id = ? ORDER BY b.id DESC"; val cursor = db.rawQuery(query, arrayOf(userId.toString())); if (cursor.moveToFirst()) { do { list.add(Ticket(cursor.getInt(0), cursor.getString(1), cursor.getString(2), cursor.getString(3), cursor.getInt(4), cursor.getString(5))) } while (cursor.moveToNext()) }; cursor.close(); return list }
    fun getMovies(query: String = "", genre: String = "All", sortByHot: Boolean = false): List<Movie> { val list = ArrayList<Movie>(); val db = this.readableDatabase; var sql = "SELECT * FROM $TABLE_MOVIES WHERE 1=1"; val args = ArrayList<String>(); if (query.isNotEmpty()) { sql += " AND $KEY_TITLE LIKE ?"; args.add("%$query%") }; if (genre != "All" && genre != "Tất cả") { sql += " AND $KEY_GENRE = ?"; args.add(genre) }; sql += if (sortByHot) " ORDER BY $KEY_COUNT DESC" else " ORDER BY $KEY_ID DESC"; val c = db.rawQuery(sql, args.toTypedArray()); if (c.moveToFirst()) { do { list.add(Movie(c.getInt(0), c.getString(1), c.getString(2), c.getInt(3), c.getString(4), c.getString(5), c.getInt(6))) } while (c.moveToNext()) }; c.close(); return list }
    fun updateUserAvatar(userId: Int, path: String): Boolean { val db = this.writableDatabase; val v = ContentValues(); v.put(KEY_AVATAR, path); return db.update(TABLE_USERS, v, "$KEY_ID=?", arrayOf(userId.toString())) > 0 }
    fun getUser(userId: Int): User? { val db = this.readableDatabase; val c = db.rawQuery("SELECT * FROM $TABLE_USERS WHERE id=?", arrayOf(userId.toString())); if (c.moveToFirst()) { val u = User(c.getInt(0), c.getString(1), c.getString(3), c.getString(4)?:"", c.getString(5)?:"", c.getString(6)?:""); c.close(); return u }; c.close(); return null }
    fun getUsersWithBookings(): List<User> { val list = ArrayList<User>(); val db = this.readableDatabase; val query = "SELECT DISTINCT u.* FROM $TABLE_USERS u JOIN $TABLE_BOOKINGS b ON u.id = b.user_id"; val c = db.rawQuery(query, null); if (c.moveToFirst()) { do { list.add(User(c.getInt(0), c.getString(1), c.getString(3), c.getString(4)?:"", c.getString(5)?:"", c.getString(6)?:"")) } while (c.moveToNext()) }; c.close(); return list }
    fun addMovieReturnId(title: String, desc: String, price: Int, img: String, genre: String): Long { val db = this.writableDatabase; val v = ContentValues(); v.put(KEY_TITLE, title); v.put(KEY_DESC, desc); v.put(KEY_PRICE, price); v.put(KEY_IMG, img); v.put(KEY_GENRE, genre); v.put(KEY_COUNT, 0); return db.insert(TABLE_MOVIES, null, v) }
    fun updateMovie(id: Int, title: String, desc: String, price: Int, img: String, genre: String): Boolean { val db = this.writableDatabase; val v = ContentValues(); v.put(KEY_TITLE, title); v.put(KEY_DESC, desc); v.put(KEY_PRICE, price); v.put(KEY_GENRE, genre); if(img.isNotEmpty()) v.put(KEY_IMG, img); return db.update(TABLE_MOVIES, v, "$KEY_ID=?", arrayOf(id.toString())) > 0 }
    fun deleteMovie(id: Int): Boolean { val db = this.writableDatabase; return db.delete(TABLE_MOVIES, "$KEY_ID=?", arrayOf(id.toString())) > 0 }
    fun addMovie(title: String, desc: String, price: Int, img: String, genre: String): Boolean { return addMovieReturnId(title, desc, price, img, genre) != -1L }
    fun getAllMovies() = getMovies()
    fun getMoviesPaginated(offset: Int, limit: Int): List<Movie> { val list = ArrayList<Movie>(); val db = this.readableDatabase; val c = db.rawQuery("SELECT * FROM $TABLE_MOVIES ORDER BY $KEY_ID DESC LIMIT $limit OFFSET $offset", null); if (c.moveToFirst()) { do { list.add(Movie(c.getInt(0), c.getString(1), c.getString(2), c.getInt(3), c.getString(4), c.getString(5), c.getInt(6))) } while (c.moveToNext()) }; c.close(); return list }
    fun getMovieCount(): Int { val db = this.readableDatabase; val c = db.rawQuery("SELECT COUNT(*) FROM $TABLE_MOVIES", null); var count = 0; if (c.moveToFirst()) count = c.getInt(0); c.close(); return count }
    fun getNewestMovies(limit: Int): List<Movie> { return getMovies(sortByHot = false).take(limit) }
    fun getTopHotMovies(limit: Int): List<Movie> { return getMovies(sortByHot = true).take(limit) }
    fun getMoviesPaginatedWithFilter(offset: Int, limit: Int, genre: String): List<Movie> { val list = ArrayList<Movie>(); val db = this.readableDatabase; var sql = "SELECT * FROM $TABLE_MOVIES"; val args = ArrayList<String>(); if (genre != "All" && genre != "Tất cả") { sql += " WHERE $KEY_GENRE = ?"; args.add(genre) }; sql += " ORDER BY $KEY_ID DESC LIMIT $limit OFFSET $offset"; val c = db.rawQuery(sql, args.toTypedArray()); if (c.moveToFirst()) { do { list.add(Movie(c.getInt(0), c.getString(1), c.getString(2), c.getInt(3), c.getString(4), c.getString(5), c.getInt(6))) } while (c.moveToNext()) }; c.close(); return list }
    fun getMovieCountFiltered(genre: String): Int { val db = this.readableDatabase; var sql = "SELECT COUNT(*) FROM $TABLE_MOVIES"; val args = ArrayList<String>(); if (genre != "All" && genre != "Tất cả") { sql += " WHERE $KEY_GENRE = ?"; args.add(genre) }; val c = db.rawQuery(sql, args.toTypedArray()); var count = 0; if (c.moveToFirst()) count = c.getInt(0); c.close(); return count }
}