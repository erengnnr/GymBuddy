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

class CustomProgramDaySelectorActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", false)

        // --- PREMIUM RENK PALETİ ---
        val bgColor = Color.parseColor(if (isDarkMode) "#121212" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1E1E1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A0" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#00E5FF" else "#2196F3")

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            setPadding(24.dpToPx(), 48.dpToPx(), 24.dpToPx(), 24.dpToPx())
        }

        // Başlık
        val titleText = TextView(this).apply {
            text = "Programı Kaç Güne Bölelim?"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32.dpToPx())
        }
        rootLayout.addView(titleText)

        // Açıklama
        val descText = TextView(this).apply {
            text = "Haftada kaç gün antrenman yapacağınızı seçin (1-7 arası)"
            textSize = 14f
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 48.dpToPx())
        }
        rootLayout.addView(descText)

        // Gün seçim kartları için container
        val daysContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        // 1-7 arası gün butonları
        for (dayCount in 1..7) {
            val dayCard = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                background = createRoundedBg(cardColor, 16f)
                elevation = 8f
                gravity = Gravity.CENTER_VERTICAL
                setPadding(24.dpToPx(), 20.dpToPx(), 24.dpToPx(), 20.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 16.dpToPx())
                }

                val dayIcon = TextView(this@CustomProgramDaySelectorActivity).apply {
                    text = "📅"
                    textSize = 32f
                    setPadding(0, 0, 24.dpToPx(), 0)
                }

                val textContainer = LinearLayout(this@CustomProgramDaySelectorActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val dayTitle = TextView(this@CustomProgramDaySelectorActivity).apply {
                    text = "$dayCount Günlük Program"
                    textSize = 18f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(textColor)
                }

                val daySubtitle = TextView(this@CustomProgramDaySelectorActivity).apply {
                    text = "Haftada $dayCount gün antrenman"
                    textSize = 13f
                    setTextColor(subTextColor)
                }

                textContainer.addView(dayTitle)
                textContainer.addView(daySubtitle)

                val arrowIcon = TextView(this@CustomProgramDaySelectorActivity).apply {
                    text = "→"
                    textSize = 24f
                    setTextColor(accentColor)
                }

                addView(dayIcon)
                addView(textContainer)
                addView(arrowIcon)

                setOnClickListener {
                    // Seçilen gün sayısını CustomProgramActivity'ye gönder
                    val intent = Intent(this@CustomProgramDaySelectorActivity, CustomProgramActivity::class.java)
                    intent.putExtra("DAY_COUNT", dayCount)
                    startActivity(intent)
                }
            }

            daysContainer.addView(dayCard)
        }

        rootLayout.addView(daysContainer)
        setContentView(rootLayout)
    }

    private fun createRoundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp * resources.displayMetrics.density
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}