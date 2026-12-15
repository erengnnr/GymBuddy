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
import androidx.appcompat.app.AppCompatDelegate

class SettingsActivity : AppCompatActivity() {

    private var isDarkMode = false
    private var cardColor = 0
    private var textColor = 0
    private var subTextColor = 0
    private var accentColor = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", false)

        // --- PREMIUM RENK PALETİ ---
        val bgColor = Color.parseColor(if (isDarkMode) "#121212" else "#F8F9FA")
        cardColor = Color.parseColor(if (isDarkMode) "#1E1E1E" else "#FFFFFF")
        textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A0" else "#6C757D")
        accentColor = Color.parseColor(if (isDarkMode) "#00E5FF" else "#2196F3")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
        }

        // --- ÜST BAR ---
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
            val titleText = TextView(context).apply { text = "Ayarlar"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE) }

            addView(backIcon); addView(titleText)
        }
        mainContainer.addView(toolbar)

        // --- İÇERİK ---
        val scrollView = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 32.dpToPx()) }
        scrollView.addView(container)
        mainContainer.addView(scrollView)

        container.addView(TextView(this).apply { text = "Uygulama Tercihleri"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); setPadding(0, 0, 0, 8.dpToPx()) })
        container.addView(TextView(this).apply { text = "GymBuddy deneyimini kişiselleştir."; textSize = 14f; setTextColor(subTextColor); setPadding(0, 0, 0, 32.dpToPx()) })

        // Tema Başlığı
        container.addView(TextView(this).apply { text = "TEMA SEÇİMİ"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(subTextColor); setPadding(8.dpToPx(), 0, 0, 16.dpToPx()) })

        // Tema Seçim Kartları
        val lightThemeCard = createThemeOptionCard("Açık Tema", "Temiz ve ferah görünüm", !isDarkMode) {
            if (isDarkMode) {
                sharedPref.edit().putBoolean("IS_DARK_MODE", false).apply()
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                recreate() // Ekranı anında yeni temayla yenile
            }
        }

        val darkThemeCard = createThemeOptionCard("Koyu Tema", "Mat ve profesyonel (Dark Mode)", isDarkMode) {
            if (!isDarkMode) {
                sharedPref.edit().putBoolean("IS_DARK_MODE", true).apply()
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                recreate() // Ekranı anında yeni temayla yenile
            }
        }

        container.addView(lightThemeCard)
        container.addView(darkThemeCard)

        setContentView(mainContainer)
    }

    // --- PREMIUM SEÇİM KARTI OLUŞTURUCU ---
    private fun createThemeOptionCard(title: String, desc: String, isSelected: Boolean, onClick: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(if (isSelected) Color.parseColor(if (isDarkMode) "#3300E5FF" else "#332196F3") else cardColor, 32f)
            elevation = if (isSelected) 0f else 4f
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16.dpToPx()) }

            if (isSelected) { (background as GradientDrawable).setStroke(4, accentColor) }

            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }

            texts.addView(TextView(context).apply { text = title; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(textColor) })
            texts.addView(TextView(context).apply { text = desc; textSize = 12f; setTextColor(subTextColor); setPadding(0, 4.dpToPx(), 0, 0) })

            val checkIcon = TextView(context).apply { text = if (isSelected) "✅" else "⚪"; textSize = 20f }

            row.addView(texts); row.addView(checkIcon)
            addView(row)

            setOnClickListener { onClick() }
        }
    }

    private fun createRoundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density }
    }
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}