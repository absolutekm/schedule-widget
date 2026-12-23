package com.example.schedulewidget

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    private val dayKeys = listOf("mon","tue","wed","thu","fri","sat","sun")
    private val dayNames = listOf("Пн","Вт","Ср","Чт","Пт","Сб","Вс")
    private var curDay = 0
    private lateinit var data: MutableMap<String, MutableList<Lesson>>
    private lateinit var listView: LinearLayout
    private lateinit var daySpinner: Spinner
    private lateinit var btnNotify: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            }
        }

        NotifyReceiver.scheduleNext(this)

        data = ScheduleStore.getAll(this).mapValues { it.value.toMutableList() }.toMutableMap()
        listView = findViewById(R.id.lessonsList)
        daySpinner = findViewById(R.id.daySpinner)
        btnNotify = findViewById(R.id.btnNotify)

        daySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, dayNames).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        daySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                curDay = pos
                renderList()
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btnAddLesson).setOnClickListener {
            val list = data[dayKeys[curDay]]!!
            val nextN = (list.maxOfOrNull { it.n } ?: 0) + 1
            list.add(Lesson(nextN, "08:00", "08:40", "", "Новый урок"))
            renderList()
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            ScheduleStore.saveAll(this, data)
            updateWidgetNow()
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnImport).setOnClickListener {
            startActivity(Intent(this, ImportActivity::class.java))
        }

        findViewById<Button>(R.id.btnApi).setOnClickListener {
            showApiDialog()
        }

        updateNotifyButton()
        btnNotify.setOnClickListener {
            val now = SettingsStore.isNotifyEnabled(this)
            SettingsStore.setNotifyEnabled(this, !now)
            updateNotifyButton()
            Toast.makeText(this,
                if (!now) "Уведомления включены" else "Уведомления выключены",
                Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnAddWidget).setOnClickListener {
            Toast.makeText(this,
                "Долгое нажатие на рабочий стол → Виджеты → Расписание. Можно добавить сколько угодно плиток.",
                Toast.LENGTH_LONG).show()
        }

        findViewById<Button>(R.id.btnSupport).setOnClickListener {
            openTelegram("aoswat")
        }

        renderList()
    }

    private fun updateNotifyButton() {
        val on = SettingsStore.isNotifyEnabled(this)
        btnNotify.text = if (on) "Уведомления: ВКЛ" else "Уведомления: ВЫКЛ"
    }

    private fun openTelegram(user: String) {
        val tgUri = Uri.parse("tg://resolve?domain=$user")
        val webUri = Uri.parse("https://t.me/$user")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, tgUri))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, webUri))
            } catch (e2: Exception) {
                Toast.makeText(this, "Не удалось открыть Telegram", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showApiDialog() {
        val et = EditText(this).apply {
            hint = "sk-... (OpenAI API key)"
            setText(SettingsStore.getApiKey(this@MainActivity))
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("API-ключ нейросети")
            .setMessage("Нужен для распознавания фото. Ключ хранится только на телефоне.")
            .setView(et)
            .setPositiveButton("Сохранить") { _, _ ->
                SettingsStore.setApiKey(this, et.text.toString().trim())
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun renderList() {
        listView.removeAllViews()
        val list = data[dayKeys[curDay]] ?: return

        for ((idx, l) in list.withIndex()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 8, 0, 8)
            }

            fun edit(text: String, hint: String, width: Float): EditText {
                val et = EditText(this).apply {
                    setText(text); this.hint = hint
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, width)
                    textSize = 13f
                }
                row.addView(et)
                return et
            }

            val etStart = edit(l.start, "08:00", 1f)
            val etEnd = edit(l.end, "08:40", 1f)
            val etRoom = edit(l.room, "каб.", 0.8f)
            val etSubj = edit(l.subject, "предмет", 2.2f)

            val btnDel = Button(this).apply {
                text = "✕"; textSize = 14f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            row.addView(btnDel)

            val upd = {
                list[idx] = l.copy(
                    start = etStart.text.toString().trim(),
                    end = etEnd.text.toString().trim(),
                    room = etRoom.text.toString().trim(),
                    subject = etSubj.text.toString().trim()
                )
            }
            etStart.setOnFocusChangeListener { _, has -> if (!has) upd() }
            etEnd.setOnFocusChangeListener { _, has -> if (!has) upd() }
            etRoom.setOnFocusChangeListener { _, has -> if (!has) upd() }
            etSubj.setOnFocusChangeListener { _, has -> if (!has) upd() }

            btnDel.setOnClickListener {
                list.removeAt(idx)
                renderList()
            }

            listView.addView(row)
        }
    }

    private fun updateWidgetNow() {
        val mgr = android.appwidget.AppWidgetManager.getInstance(this)
        val ids = mgr.getAppWidgetIds(android.content.ComponentName(this, ScheduleWidgetProvider::class.java))
        val intent = Intent(this, ScheduleWidgetProvider::class.java)
            .setAction(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        sendBroadcast(intent)
    }
}