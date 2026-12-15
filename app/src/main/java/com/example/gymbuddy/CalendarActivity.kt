package com.example.gymbuddy

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class CalendarActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", false)
        val workoutDates = sharedPref.getStringSet("WORKOUT_DATES", emptySet()) ?: emptySet()

        // --- PREMIUM RENK PALETİ ---
        val bgColor = Color.parseColor(if (isDarkMode) "#121212" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1E1E1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A0" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#00E5FF" else "#2196F3")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
        }

        // --- ÜST BAR (Geri Dönüş) ---
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#333333"))
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
            elevation = 8f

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
            val titleText = TextView(context).apply { text = "GymBuddy"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE) }

            addView(backIcon); addView(titleText)
        }
        mainContainer.addView(toolbar)

        // --- SAYFA İÇERİĞİ ---
        val scrollView = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 32.dpToPx()) }
        scrollView.addView(container)
        mainContainer.addView(scrollView)

        // Başlıklar
        container.addView(TextView(this).apply {
            text = "Antrenman Takvimi"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); setPadding(0, 0, 0, 8.dpToPx())
        })
        container.addView(TextView(this).apply {
            text = "Gelişimini takip et ve zinciri kırma."; textSize = 14f; setTextColor(subTextColor); setPadding(0, 0, 0, 32.dpToPx())
        })

        // --- TAKVİM KARTI ---
        val calendarCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 32f)
            elevation = 8f
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 32.dpToPx()) }
        }

        val calendarView = CalendarView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        calendarCard.addView(calendarView)
        container.addView(calendarCard)

        // --- DİNAMİK SONUÇ KARTI ---
        val resultCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(cardColor, 24f)
            elevation = 8f
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val statusIcon = TextView(this).apply { text = "⏳"; textSize = 32f; setPadding(0, 0, 16.dpToPx(), 0) }
        val statusTextContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        val statusTitle = TextView(this).apply { text = "Günlük Durum"; textSize = 12f; setTextColor(subTextColor) }
        val statusValue = TextView(this).apply { text = "Tarih seçin."; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); setPadding(0, 4.dpToPx(), 0, 0) }

        statusTextContainer.addView(statusTitle); statusTextContainer.addView(statusValue)
        resultCard.addView(statusIcon); resultCard.addView(statusTextContainer)
        container.addView(resultCard)

        // Tıklama Algoritması
        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val selectedDate = sdf.format(cal.time)

            if (workoutDates.contains(selectedDate)) {
                statusIcon.text = "🔥"
                statusValue.text = "$selectedDate\nAntrenman başarıyla yapıldı!"
                statusValue.setTextColor(Color.parseColor("#4CAF50")) // Spor yapıldıysa yeşil
                resultCard.background = createRoundedBg(Color.parseColor(if (isDarkMode) "#1A4CAF50" else "#E8F5E9"), 24f)
            } else {
                statusIcon.text = "💤"
                statusValue.text = "$selectedDate\nDinlenme günü."
                statusValue.setTextColor(textColor)
                resultCard.background = createRoundedBg(cardColor, 24f)
            }
        }

        // --- BUGÜN SPOR YAPTIM BUTONU ---
        val logWorkoutBtn = Button(this).apply {
            text = "BUGÜN SPOR YAPTIM"; setBackgroundColor(accentColor); setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 60.dpToPx()).apply { setMargins(0, 32.dpToPx(), 0, 0) }
            elevation = 8f
            setOnClickListener {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val today = sdf.format(Date())
                val updatedDates = workoutDates.toMutableSet()
                updatedDates.add(today)
                sharedPref.edit().putStringSet("WORKOUT_DATES", updatedDates).apply()
                Toast.makeText(this@CalendarActivity, "Bugün listeye eklendi! Zinciri kırma 🔥", Toast.LENGTH_SHORT).show()
            }
        }
        container.addView(logWorkoutBtn)

        setContentView(mainContainer)
    }

    private fun createRoundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density }
    }
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}