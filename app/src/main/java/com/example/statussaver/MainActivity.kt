package com.example.statussaver

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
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
    private lateinit var chooseButton: Button
    private var pickerOpenedThisSession = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoreSavedFolder()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 30, 28, 20)
            setBackgroundColor(0xFFF3F8F4.toInt())
        }

        root.addView(TextView(this).apply {
            text = "Status Saver"
            textSize = 30f
            setTextColor(0xFF14532D.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Simpan foto dan video status WhatsApp"
            textSize = 14f
            setTextColor(0xFF52645A.toInt())
            setPadding(0, 4, 0, 18)
        })

        chooseButton = Button(this).apply {
            text = "SAMBUNGKAN FOLDER STATUS"
            isAllCaps = false
            setOnClickListener { openFolderPicker() }
        }
        root.addView(chooseButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        root.addView(Button(this).apply {
            text = "MUAT ULANG STATUS"
            isAllCaps = false
            setOnClickListener { refresh() }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 8 })

        info = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF52645A.toInt())
            setPadding(0, 16, 0, 12)
        }
        root.addView(info)

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
        refresh()

        // Android requires the user to grant folder access once.
        // The persisted permission is reused automatically on later launches.
        if (statusFolder == null && !pickerOpenedThisSession) {
            root.post { openFolderPicker() }
        }
    }

    private fun restoreSavedFolder() {
        val saved = getSharedPreferences("status_saver", MODE_PRIVATE)
            .getString("folder_uri", null) ?: return
        statusFolder = runCatching {
            DocumentFile.fromTreeUri(this, Uri.parse(saved))
        }.getOrNull()
    }

    private fun openFolderPicker() {
        pickerOpenedThisSession = true
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        startActivityForResult(intent, folderRequest)
    }

    @Deprecated("Deprecated in Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != folderRequest || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val flags = data.flags and (
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            contentResolver.takePersistableUriPermission(uri, flags)
            getSharedPreferences("status_saver", MODE_PRIVATE).edit()
                .putString("folder_uri", uri.toString())
                .apply()
            statusFolder = DocumentFile.fromTreeUri(this, uri)
            refresh()
            Toast.makeText(this, "Folder status berhasil disambungkan.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            statusFolder = null
            info.text = "Izin folder tidak berhasil disimpan. Coba sambungkan ulang."
            Toast.makeText(this, "Gagal menyambungkan folder: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun refresh() {
        list.removeAllViews()
        val folder = statusFolder
        if (folder == null || !folder.isDirectory) {
            info.text = "Folder status belum tersambung. Pilih folder .Statuses satu kali; setelah itu aplikasi akan mengingat aksesnya."
            chooseButton.visibility = View.VISIBLE
            return
        }

        chooseButton.text = "GANTI FOLDER STATUS"
        val files = runCatching { folder.listFiles().filter { file ->
            file.isFile && (
                file.type?.startsWith("image/") == true ||
                file.type?.startsWith("video/") == true ||
                file.name?.endsWith(".jpg", true) == true ||
                file.name?.endsWith(".jpeg", true) == true ||
                file.name?.endsWith(".png", true) == true ||
                file.name?.endsWith(".mp4", true) == true
            )
        }.sortedByDescending { it.lastModified() } }.getOrElse {
            statusFolder = null
            info.text = "Akses folder tidak tersedia. Sambungkan ulang folder .Statuses."
            chooseButton.visibility = View.VISIBLE
            return
        }

        info.text = "${files.size} status ditemukan"
        if (files.isEmpty()) {
            info.text = "Belum ada status terbaca. Lihat status di WhatsApp, lalu tekan MUAT ULANG STATUS."
        }

        files.forEach { file ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(12, 6, 4, 6)
                setBackgroundColor(0xFFFFFFFF.toInt())
            }
            row.addView(TextView(this).apply {
                text = file.name ?: "Status"
                textSize = 14f
                setTextColor(0xFF20382B.toInt())
                maxLines = 2
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(Button(this).apply {
                text = "SIMPAN"
                isAllCaps = false
                setOnClickListener { save(file) }
            })
            list.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 8 })
        }
    }

    private fun save(file: DocumentFile) {
        var destination: Uri? = null
        try {
            val mime = file.type ?: when {
                file.name?.endsWith(".mp4", true) == true -> "video/mp4"
                file.name?.endsWith(".png", true) == true -> "image/png"
                else -> "image/jpeg"
            }
            val isVideo = mime.startsWith("video/")
            val collection = if (isVideo)
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name ?: "status_${System.currentTimeMillis()}")
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH,
                    if (isVideo) "Movies/StatusSaver" else "Pictures/StatusSaver")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            destination = contentResolver.insert(collection, values)
                ?: error("Tidak dapat membuat file tujuan")

            contentResolver.openInputStream(file.uri).use { input ->
                contentResolver.openOutputStream(destination!!).use { output ->
                    requireNotNull(input).copyTo(requireNotNull(output))
                }
            }
            contentResolver.update(destination!!, ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }, null, null)

            Toast.makeText(this, "Status berhasil disimpan.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            destination?.let { runCatching { contentResolver.delete(it, null, null) } }
            Toast.makeText(this, "Gagal menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
