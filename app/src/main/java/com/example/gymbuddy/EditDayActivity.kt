package com.example.gymbuddy

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class EditDayActivity : AppCompatActivity() {

    private lateinit var currentExercises: MutableList<String>
    private lateinit var container: LinearLayout
    private lateinit var dayName: String
    private var isDarkMode = false
    private val activeRegions = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        dayName = intent.getStringExtra("DAY_NAME") ?: "Antrenman"
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", false)

        val savedSet = sharedPref.getStringSet("${dayName}_secilen_hareketler", emptySet()) ?: emptySet()
        currentExercises = savedSet.toMutableList()

        for (ex in currentExercises) { activeRegions.add(getCategoryInfo(ex).first) }

        val bgColor = Color.parseColor(if (isDarkMode) "#121212" else "#F8F9FA")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
        }

        // --- ÜST BAR VE KAYDET BUTONU ---
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(Color.parseColor("#333333")); setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx()); elevation = 8f; weightSum = 2f

            val backIcon = TextView(context).apply { text = "İptal"; textSize = 16f; setTextColor(Color.parseColor("#FF5252")); setTypeface(null, Typeface.BOLD); setOnClickListener { finish() } }
            val titleText = TextView(context).apply { text = "Düzenle: $dayName"; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }

            val saveIcon = TextView(context).apply {
                text = "KAYDET"; textSize = 16f; setTextColor(Color.parseColor("#4CAF50")); setTypeface(null, Typeface.BOLD); gravity = Gravity.END
                setOnClickListener {
                    sharedPref.edit().putStringSet("${dayName}_secilen_hareketler", currentExercises.toSet()).apply()
                    Toast.makeText(this@EditDayActivity, "Program Başarıyla Güncellendi!", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            addView(backIcon); addView(titleText); addView(saveIcon)
        }
        mainContainer.addView(toolbar)

        val scrollView = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 32.dpToPx()) }
        scrollView.addView(container)
        mainContainer.addView(scrollView)

        renderGroupedExercises()
        setContentView(mainContainer)
    }

    private fun renderGroupedExercises() {
        container.removeAllViews()

        val cardColor = Color.parseColor(if (isDarkMode) "#1E1E1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A0" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#00E5FF" else "#2196F3")

        val hierarchy = mutableMapOf<String, MutableMap<String, MutableList<String>>>()
        for (region in activeRegions) { hierarchy[region] = mutableMapOf() }

        for (ex in currentExercises) {
            val (mainRegion, subRegion) = getCategoryInfo(ex)
            if (!hierarchy.containsKey(mainRegion)) {
                hierarchy[mainRegion] = mutableMapOf()
                activeRegions.add(mainRegion)
            }
            if (!hierarchy[mainRegion]!!.containsKey(subRegion)) {
                hierarchy[mainRegion]!![subRegion] = mutableListOf()
            }
            hierarchy[mainRegion]!![subRegion]!!.add(ex)
        }

        // --- KAS GRUBU KARTLARI ÇİZİMİ ---
        for ((region, subMap) in hierarchy) {
            val groupCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = createRoundedBg(cardColor, 32f); elevation = 8f
                setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 24.dpToPx()) }
            }

            // BÖLGE BAŞLIĞI VE AKSİYON İKONLARI (DÜZENLE / SİL)
            val headerRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, 16.dpToPx()) }
            val regionTitle = TextView(this).apply { text = region.uppercase(); textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(accentColor); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }

            // Düzenleme İkonu (Hareket Seçim Ekranını Açar)
            val editIcon = TextView(this).apply {
                text = "✏️"; textSize = 20f; setPadding(0, 0, 32.dpToPx(), 0)
                setOnClickListener { showExerciseSelectionDialog(region) }
            }

            // Çarpı İkonu (Bölgeyi Siler)
            val deleteRegionIcon = TextView(this).apply {
                text = "❌"; textSize = 18f
                setOnClickListener {
                    AlertDialog.Builder(this@EditDayActivity)
                        .setTitle("Bölgeyi Kaldır")
                        .setMessage("Bu bölgeyi bu antrenmandan kaldırmak istediğinize emin misiniz?")
                        .setPositiveButton("Evet, Kaldır") { _, _ ->
                            val exercisesToRemove = mutableListOf<String>()
                            for (subList in subMap.values) exercisesToRemove.addAll(subList)
                            currentExercises.removeAll(exercisesToRemove)
                            activeRegions.remove(region)
                            renderGroupedExercises()
                        }.setNegativeButton("İptal", null).show()
                }
            }

            headerRow.addView(regionTitle); headerRow.addView(editIcon); headerRow.addView(deleteRegionIcon)
            groupCard.addView(headerRow)
            groupCard.addView(android.view.View(this).apply { setBackgroundColor(Color.parseColor(if (isDarkMode) "#333333" else "#E0E0E0")); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1.dpToPx()).apply { setMargins(0, 8.dpToPx(), 0, 16.dpToPx()) } })

            if (subMap.isEmpty()) {
                groupCard.addView(TextView(this).apply { text = "Hareket eklemek için ✏️ butonuna basın."; setTextColor(subTextColor); textSize = 14f; setTypeface(null, Typeface.ITALIC) })
            } else {
                for ((subRegion, exercises) in subMap) {
                    groupCard.addView(TextView(this).apply { text = subRegion.uppercase(); textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(subTextColor); setPadding(0, 16.dpToPx(), 0, 8.dpToPx()) })

                    for (ex in exercises) {
                        val exRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 8.dpToPx(), 0, 8.dpToPx()) }
                        val dot = TextView(this).apply { text = "•"; setTextColor(accentColor); textSize = 18f; setPadding(0, 0, 12.dpToPx(), 0) }
                        val exNameText = TextView(this).apply { text = ex; textSize = 15f; setTextColor(textColor); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
                        val removeExIcon = TextView(this).apply {
                            text = "❌"; textSize = 14f; setPadding(16.dpToPx(), 0, 0, 0)
                            setOnClickListener { currentExercises.remove(ex); renderGroupedExercises() }
                        }
                        exRow.addView(dot); exRow.addView(exNameText); exRow.addView(removeExIcon)
                        groupCard.addView(exRow)
                    }
                }
            }
            container.addView(groupCard)
        }

        // --- EN ALTTA KAS GRUBU EKLE BUTONU ---
        val addRegionBtn = Button(this).apply {
            text = "➕ KAS GRUBU EKLE"
            setBackgroundColor(Color.parseColor(if (isDarkMode) "#333333" else "#E0E0E0"))
            setTextColor(textColor); setTypeface(null, Typeface.BOLD)
            background = createRoundedBg(Color.parseColor(if (isDarkMode) "#333333" else "#E0E0E0"), 100f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 60.dpToPx()).apply { setMargins(0, 16.dpToPx(), 0, 32.dpToPx()) }
            elevation = 4f
            setOnClickListener { showAddRegionDialog() }
        }
        container.addView(addRegionBtn)
    }

    // --- PREMIUM HAREKET SEÇİM DİYALOĞU ---
    private fun showExerciseSelectionDialog(regionName: String) {
        val targetEnum = MuscleGroup.values().find { it.displayName == regionName }

        val availableExercises = if (targetEnum != null) {
            WorkoutRepository.allExercises.filter { it.muscleGroup == targetEnum }
        } else {
            emptyList()
        }

        if (availableExercises.isEmpty()) {
            Toast.makeText(this, "Bu kategori için hazır hareket bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogBg = Color.parseColor(if (isDarkMode) "#1A1A1A" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2A2A2A" else "#F4F5F7")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A0" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#00E5FF" else "#2196F3")
        val starColor = Color.parseColor("#FFC107")

        val scrollView = ScrollView(this)
        val listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48.dpToPx(), 64.dpToPx(), 48.dpToPx(), 64.dpToPx())
            background = createRoundedBg(dialogBg, 48f)
        }

        listContainer.addView(TextView(this).apply {
            text = "$regionName Kütüphanesi".uppercase()
            textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(textColor)
            gravity = Gravity.CENTER; setPadding(0, 0, 0, 16.dpToPx())
        })
        listContainer.addView(TextView(this).apply {
            text = "Hangi alt bölgeyi hedeflemek istiyorsun?"
            textSize = 14f; setTextColor(subTextColor)
            gravity = Gravity.CENTER; setPadding(0, 0, 0, 48.dpToPx())
        })

        val groupedExercises = availableExercises.groupBy { it.subGroup.displayName }
        val dialog = AlertDialog.Builder(this).setView(scrollView).create()

        for ((subRegion, exercises) in groupedExercises) {
            val headerRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 24.dpToPx(), 0, 16.dpToPx()) }
            headerRow.addView(TextView(this).apply { text = "▪ "; setTextColor(accentColor); textSize = 18f; setTypeface(null, Typeface.BOLD) })
            headerRow.addView(TextView(this).apply { text = subRegion.uppercase(); textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(accentColor) })
            listContainer.addView(headerRow)

            for (ex in exercises) {
                val exCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; background = createRoundedBg(cardBg, 32f); elevation = 2f
                    setPadding(32.dpToPx(), 32.dpToPx(), 32.dpToPx(), 32.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16.dpToPx()) }
                }

                val titleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                val nameText = TextView(this).apply { text = ex.name; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
                val starText = TextView(this).apply { text = ex.recommendation.replace("Tavsiye: ", ""); textSize = 14f; setTextColor(starColor); setPadding(16.dpToPx(), 0, 0, 0) }
                titleRow.addView(nameText); titleRow.addView(starText)

                // Zorluk Derecesine Göre Renkli Etiket (DÜŞÜK de eklendi)
                val difficultyColor = when {
                    ex.difficulty.contains("Düşük") || ex.difficulty.contains("Kolay") -> Color.parseColor("#4CAF50") // Yeşil
                    ex.difficulty.contains("Orta") -> Color.parseColor("#FF9800")  // Turuncu
                    else -> Color.parseColor("#F44336")                            // Kırmızı
                }

                val detailsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 16.dpToPx(), 0, 0); gravity = Gravity.CENTER_VERTICAL }
                val difficultyBadge = TextView(this).apply {
                    text = ex.difficulty
                    textSize = 10f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                    background = createRoundedBg(difficultyColor, 50f)
                    setPadding(16.dpToPx(), 6.dpToPx(), 16.dpToPx(), 6.dpToPx())
                }
                detailsRow.addView(difficultyBadge)

                exCard.addView(titleRow); exCard.addView(detailsRow)

                exCard.setOnClickListener {
                    if (!currentExercises.contains(ex.name)) {
                        currentExercises.add(ex.name)
                        renderGroupedExercises()
                        dialog.dismiss()
                    } else {
                        Toast.makeText(this@EditDayActivity, "Bu hareket zaten ekli!", Toast.LENGTH_SHORT).show()
                    }
                }
                listContainer.addView(exCard)
            }
        }

        scrollView.addView(listContainer)
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun showAddRegionDialog() {
        val regions = MuscleGroup.values().map { it.displayName }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Hangi Kas Grubunu Eklemek İstiyorsun?")
            .setItems(regions) { _, which ->
                val selectedRegion = regions[which]
                if (!activeRegions.contains(selectedRegion)) {
                    activeRegions.add(selectedRegion)
                    renderGroupedExercises()
                } else {
                    Toast.makeText(this, "Bu kas grubu zaten mevcut!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun getCategoryInfo(exName: String): Pair<String, String> {
        val found = WorkoutRepository.allExercises.find { it.name.equals(exName, ignoreCase = true) }
        if (found != null) {
            return Pair(found.muscleGroup.displayName, found.subGroup.displayName)
        }
        return Pair("Diğer Hareketler", "Genel")
    }

    private fun createRoundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density }
    }
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}