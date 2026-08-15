package com.example.cinemabooking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AddCategoryActivity : AppCompatActivity() {
    private lateinit var db: DatabaseHelper
    private lateinit var rvCategories: RecyclerView
    private lateinit var edtName: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_category)

        db = DatabaseHelper(this)

        edtName = findViewById(R.id.edtCategoryName)
        rvCategories = findViewById(R.id.rvCategories)
        val btnAdd = findViewById<Button>(R.id.btnAddCategory)
        val btnBack = findViewById<Button>(R.id.btnBack)

        rvCategories.layoutManager = LinearLayoutManager(this)

        btnAdd.setOnClickListener {
            val name = edtName.text.toString().trim()
            if (name.isNotEmpty()) {
                if (db.addCategory(name)) {
                    Toast.makeText(this, "Đã thêm danh mục: $name", Toast.LENGTH_SHORT).show()
                    edtName.text.clear()
                    loadCategories()
                } else {
                    Toast.makeText(this, "Danh mục đã tồn tại hoặc lỗi!", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Vui lòng nhập tên danh mục!", Toast.LENGTH_SHORT).show()
            }
        }

        btnBack.setOnClickListener { finish() }

        loadCategories()
    }

    private fun loadCategories() {
        val list = db.getCategoriesList()
        rvCategories.adapter = CategoryAdapter(list)
    }

    inner class CategoryAdapter(private val list: List<Category>) : RecyclerView.Adapter<CategoryAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvName = v.findViewById<TextView>(R.id.tvCategoryName)
            val btnEdit = v.findViewById<ImageView>(R.id.btnEditCategory)
            val btnDelete = v.findViewById<ImageView>(R.id.btnDeleteCategory)
        }

        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH {
            val view = LayoutInflater.from(p.context).inflate(R.layout.item_category, p, false)
            return VH(view)
        }

        override fun onBindViewHolder(h: VH, i: Int) {
            val cat = list[i]
            h.tvName.text = cat.name

            h.btnDelete.setOnClickListener {
                AlertDialog.Builder(this@AddCategoryActivity)
                    .setTitle("Xóa danh mục?")
                    .setMessage("Bạn chắc chắn muốn xóa '${cat.name}'?")
                    .setPositiveButton("Xóa") { _, _ ->
                        if (db.deleteCategory(cat.id)) {
                            Toast.makeText(this@AddCategoryActivity, "Đã xóa", Toast.LENGTH_SHORT).show()
                            loadCategories()
                        }
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }

            h.btnEdit.setOnClickListener {
                val inputEdit = EditText(this@AddCategoryActivity)
                inputEdit.setText(cat.name)
                AlertDialog.Builder(this@AddCategoryActivity)
                    .setTitle("Sửa tên danh mục")
                    .setView(inputEdit)
                    .setPositiveButton("Lưu") { _, _ ->
                        val newName = inputEdit.text.toString().trim()
                        if (newName.isNotEmpty()) {
                            if (db.updateCategory(cat.id, newName)) {
                                Toast.makeText(this@AddCategoryActivity, "Đã cập nhật", Toast.LENGTH_SHORT).show()
                                loadCategories()
                            }
                        }
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }
        }
        override fun getItemCount() = list.size
    }
}