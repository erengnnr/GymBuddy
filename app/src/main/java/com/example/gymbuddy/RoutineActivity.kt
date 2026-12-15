package com.example.gymbuddy

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class RoutineActivity : AppCompatActivity() {

    private var isDarkMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderScreen()
    }

    override fun onResume() {
        super.onResume()
        renderScreen()
    }

    private fun renderScreen() {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", false)
        val kayitliProgram = sharedPref.getString("KAYITLI_PROGRAM", null)

        val bgColor = Color.parseColor(if (isDarkMode) "#121212" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1E1E1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A0" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#00E5FF" else "#2196F3")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(Color.parseColor("#333333")); setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx()); elevation = 8f; weightSum = 2f
            val backIcon = ImageView(context).apply {
                setImageResource(R.drawable.ic_back)
                setColorFilter(Color.WHITE)
                scaleType = ImageView.ScaleType.CENTER
                contentDescription = "Geri dön"
                background = createRoundedBg(Color.parseColor("#4A4A4A"), 100f)
                setPadding(10.dpToPx(), 10.dpToPx(), 10.dpToPx(), 10.dpToPx())
                layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply { setMargins(0, 0, 14.dpToPx(), 0) }
                setOnClickListener { finish() }
            }
            val titleText = TextView(context).apply { text = "Programım"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            val deleteIcon = TextView(context).apply {
                text = "🗑️"; textSize = 20f; gravity = Gravity.END; setPadding(16.dpToPx(), 0, 0, 0)
                setOnClickListener {
                    AlertDialog.Builder(this@RoutineActivity).setTitle("Programı Sil").setMessage("Aktif programını silmek istediğine emin misin?").setPositiveButton("Evet, Sil") { _, _ ->
                        sharedPref.edit().remove("KAYITLI_PROGRAM").apply()
                        startActivity(Intent(this@RoutineActivity, HomeActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK })
                        finish()
                    }.setNegativeButton("İptal", null).show()
                }
            }
            addView(backIcon); addView(titleText); addView(deleteIcon)
        }
        mainContainer.addView(toolbar)

        val scrollView = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 48.dpToPx()) }
        scrollView.addView(container)
        mainContainer.addView(scrollView)

        if (kayitliProgram == null) return

        container.addView(TextView(this).apply { text = "Haftalık Rutinin"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); setPadding(0, 0, 0, 8.dpToPx()) })
        container.addView(TextView(this).apply { text = "Antrenmana başlamak için günün üzerine tıkla. İsimleri değiştirmek için kaleme bas."; textSize = 14f; setTextColor(subTextColor); setPadding(0, 0, 0, 32.dpToPx()) })

        val days = kayitliProgram.split(",")

        for ((index, dayName) in days.withIndex()) {
            var exercisesList = sharedPref.getString("${dayName}_secilen_hareketler_liste", null)?.split(",")?.filter { it.isNotBlank() }
            if (exercisesList == null) {
                exercisesList = sharedPref.getStringSet("${dayName}_secilen_hareketler", emptySet())?.toList() ?: emptyList()
            }

            val dayCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = createRoundedBg(cardColor, 32f); elevation = 8f
                setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 32.dpToPx())
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 24.dpToPx()) }
            }

            val cardHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val dayNumber = TextView(this).apply { text = "${index + 1}"; textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(accentColor); setPadding(0, 0, 16.dpToPx(), 0) }

            val textsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            val dayTitleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val dayTitle = TextView(this).apply { text = dayName; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(textColor) }

            val editNameIcon = TextView(this).apply {
                text = "✏️"; textSize = 14f; setPadding(16.dpToPx(), 0, 0, 0)
                setOnClickListener { showRenameDialog(dayName) }
            }

            dayTitleRow.addView(dayTitle); dayTitleRow.addView(editNameIcon)

            val exerciseCountText = TextView(this).apply { text = if(exercisesList.isEmpty()) "Henüz hareket eklenmedi." else "${exercisesList.size} Hareket"; textSize = 12f; setTextColor(subTextColor); setPadding(0, 4.dpToPx(), 0, 0) }
            textsContainer.addView(dayTitleRow); textsContainer.addView(exerciseCountText)

            val playIcon = TextView(this).apply { text = "▶"; textSize = 24f; setTextColor(accentColor) }

            cardHeader.addView(dayNumber); cardHeader.addView(textsContainer); cardHeader.addView(playIcon)
            dayCard.addView(cardHeader)

            dayCard.setOnClickListener {
                val intent = Intent(this@RoutineActivity, DayDetailActivity::class.java)
                intent.putExtra("DAY_NAME", dayName)
                startActivity(intent)
            }
            container.addView(dayCard)
        }
        setContentView(mainContainer)
    }

    private fun showRenameDialog(oldName: String) {
        val input = EditText(this).apply {
            setText(oldName)
            setPadding(32, 32, 32, 32)
            setTextColor(Color.parseColor(if (isDarkMode) "#FFFFFF" else "#000000"))
        }

        AlertDialog.Builder(this)
            .setTitle("Gün Adını Değiştir")
            .setView(input)
            .setPositiveButton("Kaydet") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty() && newName != oldName) {
                    renameDayData(oldName, newName)
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun renameDayData(oldName: String, newName: String) {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val editor = sharedPref.edit()

        val currentProgram = sharedPref.getString("KAYITLI_PROGRAM", "") ?: ""
        val daysList = currentProgram.split(",").toMutableList()
        val index = daysList.indexOf(oldName)
        if (index != -1) {
            daysList[index] = newName
            editor.putString("KAYITLI_PROGRAM", daysList.joinToString(","))
        }

        val oldExercisesList = sharedPref.getString("${oldName}_secilen_hareketler_liste", null)
        if (oldExercisesList != null) {
            editor.putString("${newName}_secilen_hareketler_liste", oldExercisesList)
            editor.remove("${oldName}_secilen_hareketler_liste")
        }

        editor.apply()
        renderScreen()
    }

    private fun createRoundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density }
    }
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}