package com.example.statussaver

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {
    private val folderRequest = 1001
    private var statusFolder: DocumentFile? = null
    private lateinit var list: LinearLayout
    private lateinit var info: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        getSharedPreferences("status_saver", MODE_PRIVATE).getString("folder_uri", null)?.let {
            runCatching { statusFolder = DocumentFile.fromTreeUri(this, Uri.parse(it)) }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 36, 32, 24)
            setBackgroundColor(0xFFF4F8F5.toInt())
        }
        root.addView(TextView(this).apply {
            text = "Status Saver"; textSize = 28f; setTextColor(0xFF14532D.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Simpan status foto dan video yang dapat kamu akses."
            textSize = 14f; setTextColor(0xFF52645A.toInt())
        })
        root.addView(Button(this).apply {
            text = "Pilih folder .Statuses"
            setOnClickListener {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(i, folderRequest)
            }
        })
        root.addView(Button(this).apply { text = "Muat ulang"; setOnClickListener { refresh() } })
        root.addView(Button(this).apply { text = "Bersihkan cache"; setOnClickListener { cleanCache() } })
        info = TextView(this).apply { textSize = 13f; setTextColor(0xFF52645A.toInt()); setPadding(0, 12, 0, 8) }
        root.addView(info)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        refresh()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == folderRequest && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            contentResolver.takePersistableUriPermission(uri, flags)
            getSharedPreferences("status_saver", MODE_PRIVATE).edit().putString("folder_uri", uri.toString()).apply()
            statusFolder = DocumentFile.fromTreeUri(this, uri)
            refresh()
        }
    }

    private fun refresh() {
        list.removeAllViews()
        val folder = statusFolder
        if (folder == null || !folder.isDirectory) {
            info.text = "Pilih folder .Statuses terlebih dahulu melalui tombol di atas."
            return
        }
        val files = folder.listFiles().filter { f ->
            f.isFile && (f.type?.startsWith("image/") == true || f.type?.startsWith("video/") == true)
        }.sortedByDescending { it.lastModified() }
        info.text = "${files.size} status ditemukan"
        files.forEach { file ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(TextView(this).apply {
                text = file.name ?: "Status"; textSize = 13f; setTextColor(0xFF20382B.toInt())
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(Button(this).apply { text = "Simpan"; setOnClickListener { save(file) } })
            list.addView(row)
        }
        if (files.isEmpty()) info.text = "Belum ada status terbaca. Buka status di WhatsApp lalu muat ulang."
    }

    private fun save(file: DocumentFile) {
        try {
            val mime = file.type ?: "image/jpeg"
            val video = mime.startsWith("video/")
            val collection = if (video) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                else MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name ?: "status_${System.currentTimeMillis()}")
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, if (video) "Movies/StatusSaver" else "Pictures/StatusSaver")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val dest = contentResolver.insert(collection, values) ?: error("Tidak dapat membuat file tujuan")
            contentResolver.openInputStream(file.uri).use { input ->
                contentResolver.openOutputStream(dest).use { output ->
                    requireNotNull(input).copyTo(requireNotNull(output))
                }
            }
            contentResolver.update(dest, ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }, null, null)
            cleanCache()
            Toast.makeText(this, "Berhasil disimpan. Cache sementara dibersihkan.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun cleanCache() {
        cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
    }
}
