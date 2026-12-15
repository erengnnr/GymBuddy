package com.example.gymbuddy

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class CustomProgramActivity : AppCompatActivity() {

    private lateinit var tabContainer: LinearLayout
    private lateinit var contentContainer: FrameLayout
    private val dayNames = mutableListOf<String>()
    private val dayExercises = mutableMapOf<Int, MutableList<Exercise>>()
    private var currentDayIndex = 0
    private var dayCount = 3

    // Renk paletleri
    private var isDarkMode = false
    private var bgColor = 0
    private var cardColor = 0
    private var textColor = 0
    private var subTextColor = 0
    private var accentColor = 0

    data class Exercise(val name: String, val region: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Intent'ten gün sayısını al
        dayCount = intent.getIntExtra("DAY_COUNT", 3)

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", false)

        // Renkleri ayarla
        bgColor = Color.parseColor(if (isDarkMode) "#121212" else "#F8F9FA")
        cardColor = Color.parseColor(if (isDarkMode) "#1E1E1E" else "#FFFFFF")
        textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A0" else "#6C757D")
        accentColor = Color.parseColor(if (isDarkMode) "#00E5FF" else "#2196F3")

        // Günleri başlat
        for (i in 1..dayCount) {
            dayNames.add("Gün $i")
            dayExercises[i - 1] = mutableListOf()
        }

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
        }

        // Üst bar (Başlık + Geri butonu)
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16.dpToPx(), 24.dpToPx(), 16.dpToPx(), 16.dpToPx())
            background = createRoundedBg(cardColor, 0f)
            elevation = 8f
        }

        val backButton = ImageView(this).apply {
            setImageResource(R.drawable.ic_back)
            setColorFilter(textColor)
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = "Geri dön"
            background = createRoundedBg(if (isDarkMode) Color.parseColor("#2C2C2E") else Color.parseColor("#F1F3F5"), 100f)
            setPadding(10.dpToPx(), 10.dpToPx(), 10.dpToPx(), 10.dpToPx())
            layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                setMargins(0, 0, 14.dpToPx(), 0)
            }
            setOnClickListener { finish() }
        }

        val titleText = TextView(this).apply {
            text = "Kendi Programını Oluştur"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val saveButton = TextView(this).apply {
            text = "💾"
            textSize = 24f
            setPadding(16.dpToPx(), 8.dpToPx(), 8.dpToPx(), 8.dpToPx())
            setOnClickListener {
                Toast.makeText(this@CustomProgramActivity, "Program kaydedildi!", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        topBar.addView(backButton)
        topBar.addView(titleText)
        topBar.addView(saveButton)
        rootLayout.addView(topBar)

        // Sekmeler için yatay kaydırılabilir container
        val tabScrollView = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 8.dpToPx())
        }

        tabContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        // Sekmeleri oluştur
        for (i in 0 until dayCount) {
            val tabButton = createTabButton(i)
            tabContainer.addView(tabButton)
        }

        tabScrollView.addView(tabContainer)
        rootLayout.addView(tabScrollView)

        // İçerik container
        contentContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        rootLayout.addView(contentContainer)

        // İlk günü göster
        showDayContent(0)

        setContentView(rootLayout)
    }

    private fun createTabButton(dayIndex: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(
                if (dayIndex == currentDayIndex) accentColor else cardColor,
                24f
            )
            elevation = if (dayIndex == currentDayIndex) 12f else 4f
            setPadding(16.dpToPx(), 12.dpToPx(), 16.dpToPx(), 12.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 12.dpToPx(), 0)
            }

            val dayLabel = TextView(this@CustomProgramActivity).apply {
                text = dayNames[dayIndex]
                textSize = 15f
                setTypeface(null, if (dayIndex == currentDayIndex) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(
                    if (dayIndex == currentDayIndex) Color.WHITE else textColor
                )
            }

            val editIcon = TextView(this@CustomProgramActivity).apply {
                text = "✏️"
                textSize = 14f
                setPadding(8.dpToPx(), 0, 0, 0)
                setOnClickListener {
                    showEditDayNameDialog(dayIndex)
                }
            }

            addView(dayLabel)
            addView(editIcon)

            setOnClickListener {
                if (currentDayIndex != dayIndex) {
                    showDayContent(dayIndex)
                }
            }
        }
    }

    private fun showDayContent(dayIndex: Int) {
        currentDayIndex = dayIndex

        // Sekmeleri güncelle
        tabContainer.removeAllViews()
        for (i in 0 until dayCount) {
            tabContainer.addView(createTabButton(i))
        }

        // İçeriği oluştur
        contentContainer.removeAllViews()

        val dayContentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
        }

        val scrollView = ScrollView(this).apply {
            addView(dayContentLayout)
        }

        // Hareket listesi
        val exercises = dayExercises[dayIndex] ?: mutableListOf()

        if (exercises.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = "Bu güne henüz hareket eklenmedi\n\nAşağıdaki butonları kullanarak\nbölge ve hareket ekleyebilirsiniz"
                textSize = 16f
                setTextColor(subTextColor)
                gravity = Gravity.CENTER
                setPadding(0, 48.dpToPx(), 0, 48.dpToPx())
            }
            dayContentLayout.addView(emptyText)
        } else {
            exercises.forEach { exercise ->
                val exerciseCard = createExerciseCard(exercise, dayIndex)
                dayContentLayout.addView(exerciseCard)
            }
        }

        // Alt butonlar
        val buttonContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 24.dpToPx(), 0, 0)
        }

        val addRegionButton = createActionButton("🎯 Bölge Ekle") {
            showAddRegionDialog(dayIndex)
        }

        val addExerciseButton = createActionButton("💪 Hareket Ekle") {
            showAddExerciseDialog(dayIndex)
        }

        buttonContainer.addView(addRegionButton)
        buttonContainer.addView(addExerciseButton)
        dayContentLayout.addView(buttonContainer)

        contentContainer.addView(scrollView)
    }

    private fun createExerciseCard(exercise: Exercise, dayIndex: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 16f)
            elevation = 4f
            setPadding(20.dpToPx(), 16.dpToPx(), 20.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 12.dpToPx())
            }

            val headerRow = LinearLayout(this@CustomProgramActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val regionBadge = TextView(this@CustomProgramActivity).apply {
                text = exercise.region
                textSize = 11f
                setTextColor(accentColor)
                background = createRoundedBg(
                    Color.parseColor(if (isDarkMode) "#3300E5FF" else "#332196F3"),
                    12f
                )
                setPadding(12.dpToPx(), 4.dpToPx(), 12.dpToPx(), 4.dpToPx())
            }

            val spacer = View(this@CustomProgramActivity).apply {
                layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
            }

            val deleteButton = TextView(this@CustomProgramActivity).apply {
                text = "🗑️"
                textSize = 18f
                setOnClickListener {
                    dayExercises[dayIndex]?.remove(exercise)
                    showDayContent(dayIndex)
                }
            }

            headerRow.addView(regionBadge)
            headerRow.addView(spacer)
            headerRow.addView(deleteButton)

            val exerciseName = TextView(this@CustomProgramActivity).apply {
                text = exercise.name
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textColor)
                setPadding(0, 8.dpToPx(), 0, 0)
            }

            addView(headerRow)
            addView(exerciseName)
        }
    }

    private fun createActionButton(actionText: String, onClick: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = createRoundedBg(accentColor, 16f)
            elevation = 8f
            gravity = Gravity.CENTER
            setPadding(24.dpToPx(), 18.dpToPx(), 24.dpToPx(), 18.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 12.dpToPx())
            }

            val buttonTextView = TextView(this@CustomProgramActivity).apply {
                text = actionText
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            }

            addView(buttonTextView)
            setOnClickListener { onClick() }
        }
    }

    private fun showEditDayNameDialog(dayIndex: Int) {
        val input = EditText(this).apply {
            setText(dayNames[dayIndex])
            setTextColor(textColor)
            setHintTextColor(subTextColor)
        }

        AlertDialog.Builder(this)
            .setTitle("Gün Adını Düzenle")
            .setView(input)
            .setPositiveButton("Kaydet") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    dayNames[dayIndex] = newName
                    showDayContent(dayIndex)
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showAddRegionDialog(dayIndex: Int) {
        val regions = arrayOf("Göğüs", "Sırt", "Bacak", "Omuz", "Kol", "Karın", "Kardyo")

        AlertDialog.Builder(this)
            .setTitle("Bölge Seç")
            .setItems(regions) { _, which ->
                val selectedRegion = regions[which]
                Toast.makeText(this, "$selectedRegion bölgesi seçildi", Toast.LENGTH_SHORT).show()
                // Bölge eklendiğinde hareket ekleme dialogunu aç
                showAddExerciseDialog(dayIndex, selectedRegion)
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showAddExerciseDialog(dayIndex: Int, preSelectedRegion: String? = null) {
        val input = EditText(this).apply {
            hint = "Hareket adı girin"
            setTextColor(textColor)
            setHintTextColor(subTextColor)
        }

        val regions = arrayOf("Göğüs", "Sırt", "Bacak", "Omuz", "Kol", "Karın", "Kardyo")
        val regionSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@CustomProgramActivity, android.R.layout.simple_spinner_item, regions).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            if (preSelectedRegion != null) {
                setSelection(regions.indexOf(preSelectedRegion))
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dpToPx(), 8.dpToPx(), 16.dpToPx(), 8.dpToPx())
            addView(TextView(this@CustomProgramActivity).apply {
                text = "Bölge:"
                setTextColor(textColor)
                setPadding(0, 0, 0, 8.dpToPx())
            })
            addView(regionSpinner)
            addView(TextView(this@CustomProgramActivity).apply {
                text = "Hareket Adı:"
                setTextColor(textColor)
                setPadding(0, 16.dpToPx(), 0, 8.dpToPx())
            })
            addView(input)
        }

        AlertDialog.Builder(this)
            .setTitle("Hareket Ekle")
            .setView(layout)
            .setPositiveButton("Ekle") { _, _ ->
                val exerciseName = input.text.toString().trim()
                val selectedRegion = regionSpinner.selectedItem.toString()
                if (exerciseName.isNotEmpty()) {
                    dayExercises[dayIndex]?.add(Exercise(exerciseName, selectedRegion))
                    showDayContent(dayIndex)
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun createRoundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp * resources.displayMetrics.density
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}