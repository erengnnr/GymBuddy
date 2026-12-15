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

class DiscoverActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", true)

        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor("#0A84FF")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
        }

        // --- ÜST BAŞLIK ---
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 16.dpToPx())
            gravity = Gravity.CENTER_VERTICAL

            val titleText = TextView(context).apply { text = "Keşfet"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            addView(titleText)
        }
        mainContainer.addView(headerRow)

        // --- İÇERİK (Şimdilik Yapım Aşamasında Mesajı) ---
        val scrollView = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        val scrollContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(16.dpToPx(), 32.dpToPx(), 16.dpToPx(), 16.dpToPx()); gravity = Gravity.CENTER
        }

        val wipIcon = TextView(this).apply { text = "🚀"; textSize = 64f; gravity = Gravity.CENTER; setPadding(0, 0, 0, 16.dpToPx()) }
        val wipText = TextView(this).apply { text = "Keşfet Ekranı Çok Yakında!"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); gravity = Gravity.CENTER }
        val wipSub = TextView(this).apply { text = "Yeni antrenman programları ve fitness makaleleri burada olacak."; textSize = 14f; setTextColor(subTextColor); gravity = Gravity.CENTER; setPadding(32.dpToPx(), 8.dpToPx(), 32.dpToPx(), 0) }

        scrollContent.addView(wipIcon); scrollContent.addView(wipText); scrollContent.addView(wipSub)
        scrollView.addView(scrollContent)
        mainContainer.addView(scrollView)

        // --- YÜZEN ALT NAVİGASYON BARI (FLOATING BOTTOM NAV) ---
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = createRoundedBg(cardColor, 100f)
            setPadding(8.dpToPx(), 16.dpToPx(), 8.dpToPx(), 16.dpToPx())
            elevation = 16f; weightSum = 5f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(24.dpToPx(), 8.dpToPx(), 24.dpToPx(), 24.dpToPx())
            }
        }

        fun createNavTab(icon: String, title: String, isActive: Boolean): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(context).apply { text = icon; textSize = 20f; setTextColor(if (isActive) accentColor else subTextColor) })
                addView(TextView(context).apply { text = title; textSize = 10f; setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL); setTextColor(if (isActive) accentColor else subTextColor); setPadding(0, 4.dpToPx(), 0, 0) })
            }
        }

        bottomNav.addView(createNavTab("🏋️", "Programım", false).apply { setOnClickListener { startActivity(Intent(this@DiscoverActivity, RoutineActivity::class.java)); finish() } })
        bottomNav.addView(createNavTab("🧭", "Keşfet", true)) // Keşfet Aktif
        bottomNav.addView(createNavTab("✨", "Sihirbaz", false).apply { setOnClickListener { startActivity(Intent(this@DiscoverActivity, MainActivity::class.java)); finish() } })
        bottomNav.addView(createNavTab("🏃", "Antrenman", false).apply { setOnClickListener { startActivity(Intent(this@DiscoverActivity, HomeActivity::class.java)); finish() } })
        bottomNav.addView(createNavTab("⚙️", "Ayarlar", false).apply { setOnClickListener { startActivity(Intent(this@DiscoverActivity, SettingsActivity::class.java)); finish() } })

        mainContainer.addView(bottomNav)
        setContentView(mainContainer)
    }

    private fun createRoundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density }
    }
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}