package com.example.schedulewidget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ImportActivity : AppCompatActivity() {

    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private var picked: Bitmap? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val bmp = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            }
            picked = bmp
            preview.setImageBitmap(bmp)
            status.text = "Фото выбрано. Нажми «Распознать»"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_import)

        preview = findViewById(R.id.preview)
        status = findViewById(R.id.status)

        findViewById<Button>(R.id.btnPick).setOnClickListener {
            pickImage.launch("image/*")
        }

        findViewById<Button>(R.id.btnRecognize).setOnClickListener {
            val bmp = picked ?: run { status.text = "Сначала выбери фото"; return@setOnClickListener }
            val key = SettingsStore.getApiKey(this)
            if (key.isEmpty()) {
                status.text = "Введи API-ключ в настройках"
                return@setOnClickListener
            }
            status.text = "Отправляю нейросети…"
            lifecycleScope.launch {
                try {
                    val parsed = VisionImporter.import(key, bmp)
                    val current = ScheduleStore.getAll(this@ImportActivity).toMutableMap()
                    for ((day, list) in parsed) {
                        if (list.isNotEmpty()) current[day] = list
                    }
                    ScheduleStore.saveAll(this@ImportActivity, current)
                    status.text = "Готово! Расписание обновлено. Открой виджет."
                    Toast.makeText(this@ImportActivity, "Импорт завершён", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    status.text = "Ошибка: ${e.message?.take(200)}"
                }
            }
        }
    }
}