package com.example.cinemabooking

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import java.io.FileOutputStream

class AddMovieActivity : AppCompatActivity() {

    private var selectedImageUri: Uri? = null
    private lateinit var imgPreview: ImageView
    private lateinit var tvStatus: TextView
    private lateinit var spinnerGenre: Spinner // Khai báo Spinner
    private lateinit var db: DatabaseHelper

    private var currentImgPath = ""
    private var isEditMode = false
    private var movieId = 0

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            imgPreview.setImageURI(uri)
            tvStatus.text = "Đã chọn ảnh mới!"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_movie)

        db = DatabaseHelper(this)

        val edtTitle = findViewById<EditText>(R.id.edtTitle)
        val edtDesc = findViewById<EditText>(R.id.edtDesc)
        val edtPrice = findViewById<EditText>(R.id.edtPrice)

        // Ánh xạ Spinner thay vì EditText
        spinnerGenre = findViewById(R.id.spinnerGenre)
        val btnAddCat = findViewById<Button>(R.id.btnAddCategoryMini) // Nút thêm nhanh

        imgPreview = findViewById(R.id.imgPreview)
        tvStatus = findViewById(R.id.tvImgStatus)
        val btnChoose = findViewById<Button>(R.id.btnChooseImg)
        val btnAdd = findViewById<Button>(R.id.btnAdd)
        val tvHeader = findViewById<TextView>(R.id.tvHeader)

        // 1. TẢI DANH MỤC VÀO SPINNER
        loadCategoriesToSpinner()

        // Nút thêm danh mục nhanh (chuyển sang màn hình thêm danh mục)
        btnAddCat.setOnClickListener {
            startActivity(Intent(this, AddCategoryActivity::class.java))
        }

        // 2. KIỂM TRA CHẾ ĐỘ SỬA
        isEditMode = intent.getBooleanExtra("IS_EDIT", false)
        if (isEditMode) {
            tvHeader.text = "Cập Nhật Phim"
            btnAdd.text = "Lưu Thay Đổi"

            movieId = intent.getIntExtra("ID", 0)
            edtTitle.setText(intent.getStringExtra("TITLE"))
            edtDesc.setText(intent.getStringExtra("DESC"))
            edtPrice.setText(intent.getIntExtra("PRICE", 0).toString())

            // Chọn đúng thể loại cũ trong Spinner
            val oldGenre = intent.getStringExtra("GENRE")
            if (oldGenre != null) {
                val adapter = spinnerGenre.adapter as ArrayAdapter<String>
                val position = adapter.getPosition(oldGenre)
                if (position >= 0) spinnerGenre.setSelection(position)
            }

            currentImgPath = intent.getStringExtra("IMG") ?: ""
            if (currentImgPath.isNotEmpty()) {
                Glide.with(this).load(currentImgPath).into(imgPreview)
                tvStatus.text = "Đang dùng ảnh cũ"
            }
        }

        btnChoose.setOnClickListener { pickImageLauncher.launch("image/*") }

        btnAdd.setOnClickListener {
            val title = edtTitle.text.toString().trim()
            val desc = edtDesc.text.toString().trim()
            val priceStr = edtPrice.text.toString().trim()

            // Lấy giá trị từ Spinner
            val genre = if (spinnerGenre.selectedItem != null) spinnerGenre.selectedItem.toString() else ""

            if (title.isEmpty() || desc.isEmpty() || priceStr.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (genre.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn hoặc thêm danh mục!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            var finalImgPath = currentImgPath
            if (selectedImageUri != null) {
                finalImgPath = saveImageToInternalStorage(selectedImageUri!!) ?: ""
            }

            if (!isEditMode && finalImgPath.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn ảnh!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val price = priceStr.toIntOrNull() ?: 0

            if (isEditMode) {
                if (db.updateMovie(movieId, title, desc, price, finalImgPath, genre)) {
                    Toast.makeText(this, "Cập nhật thành công!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, "Lỗi cập nhật!", Toast.LENGTH_SHORT).show()
                }
            } else {
                val newId = db.addMovieReturnId(title, desc, price, finalImgPath, genre)
                if (newId != -1L) {
                    Toast.makeText(this, "Thêm thành công!", Toast.LENGTH_SHORT).show()
                    // Chuyển thẳng tới trang chi tiết phim vừa thêm
                    val intent = Intent(this, DetailActivity::class.java)
                    intent.putExtra("ID", newId.toInt())
                    intent.putExtra("TITLE", title)
                    intent.putExtra("PRICE", price)
                    intent.putExtra("DESC", desc)
                    intent.putExtra("IMG", finalImgPath)
                    intent.putExtra("GENRE", genre)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this, "Lỗi thêm phim!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Hàm tải danh mục mỗi khi quay lại màn hình (để cập nhật nếu vừa thêm mới)
    override fun onResume() {
        super.onResume()
        loadCategoriesToSpinner()
    }

    private fun loadCategoriesToSpinner() {
        val categories = db.getAllCategories()
        // Nếu chưa có danh mục nào, thêm mục mặc định
        if (categories.isEmpty()) {
            val emptyList = listOf("Chưa có danh mục")
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, emptyList)
            spinnerGenre.adapter = adapter
        } else {
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)
            spinnerGenre.adapter = adapter
        }
    }

    private fun saveImageToInternalStorage(uri: Uri): String? {
        return try {
            val fileName = "movie_${System.currentTimeMillis()}.jpg"
            val inputStream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val fileOutputStream: FileOutputStream = openFileOutput(fileName, Context.MODE_PRIVATE)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, fileOutputStream)
            fileOutputStream.close()
            inputStream?.close()
            getFileStreamPath(fileName).absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}