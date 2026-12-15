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

class MainActivity : AppCompatActivity() {

    private var currentStep = 1
    private var tempSelectedDay = "Haftada 3 Gün"
    private var tempIsHypertrophy = true
    private var tempIsStrength = false
    private var tempIsFatLoss = false
    private var tempIsFemale = false
    private var tempIsThreeDayBeginner = true

    private var isDarkMode = false
    private lateinit var contentContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", true)

        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(Color.parseColor("#1C1C1E")); setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 16.dpToPx()); elevation = 8f
            val backIcon = TextView(context).apply { text = "İptal"; textSize = 16f; setTextColor(Color.parseColor("#FF5252")); setTypeface(null, Typeface.BOLD); setOnClickListener { startActivity(Intent(this@MainActivity, HomeActivity::class.java)); finish() } }
            val titleText = TextView(context).apply { text = "Sihirbaz"; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            addView(backIcon); addView(titleText); addView(TextView(context).apply { text = "      "; textSize = 16f }) // Dengeleyici boşluk
        }
        mainContainer.addView(toolbar)

        val scrollView = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        contentContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 48.dpToPx()) }
        scrollView.addView(contentContainer)
        mainContainer.addView(scrollView)

        setContentView(mainContainer)
        renderCurrentStep()
    }

    private fun renderCurrentStep() {
        contentContainer.removeAllViews()

        val accentColor = Color.parseColor("#0A84FF")
        val stepText = TextView(this).apply { text = "ADIM $currentStep / ${if (tempSelectedDay == "Haftada 3 Gün") 4 else 3}"; setTextColor(accentColor); textSize = 12f; setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, 8.dpToPx()) }
        contentContainer.addView(stepText)

        when (currentStep) {
            1 -> renderStep1Days()
            2 -> renderStep2Goals()
            3 -> renderStep3Gender()
            4 -> renderStep4ThreeDaySpecial()
        }

        val nextBtn = Button(this).apply {
            text = if (currentStep == 4 || (currentStep == 3 && tempSelectedDay != "Haftada 3 Gün")) "PROGRAMI OLUŞTUR" else "İLERİ"
            setBackgroundColor(accentColor); setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 60.dpToPx()).apply { setMargins(0, 48.dpToPx(), 0, 0) }

            setOnClickListener {
                if (currentStep == 2 && !tempIsHypertrophy && !tempIsStrength && !tempIsFatLoss) {
                    Toast.makeText(this@MainActivity, "Lütfen en az bir hedef seçin!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (currentStep == 3 && tempSelectedDay != "Haftada 3 Gün") generateAndSaveProgram()
                else if (currentStep == 4) generateAndSaveProgram()
                else { currentStep++; renderCurrentStep() }
            }
        }
        contentContainer.addView(nextBtn)
    }

    private fun createOptionCard(title: String, desc: String, isSelected: Boolean, onClick: () -> Unit): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor("#0A84FF")

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = createRoundedBg(if (isSelected) Color.parseColor(if (isDarkMode) "#330A84FF" else "#330A84FF") else cardColor, 32f)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16.dpToPx()) }
            if (isSelected) { (background as GradientDrawable).setStroke(4, accentColor) }

            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            texts.addView(TextView(context).apply { text = title; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(textColor) })
            if (desc.isNotEmpty()) texts.addView(TextView(context).apply { text = desc; textSize = 12f; setTextColor(subTextColor); setPadding(0, 4.dpToPx(), 0, 0) })

            val checkIcon = TextView(context).apply { text = if (isSelected) "✅" else "⚪"; textSize = 20f }
            row.addView(texts); row.addView(checkIcon); addView(row)
            setOnClickListener { onClick() }
        }
    }

    private fun renderStep1Days() {
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        contentContainer.addView(TextView(this).apply { text = "Antrenman Sıklığı"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); setPadding(0, 0, 0, 8.dpToPx()) })
        contentContainer.addView(TextView(this).apply { text = "Haftada kaç gün spor salonuna gideceksin?"; textSize = 14f; setTextColor(subTextColor); setPadding(0, 0, 0, 32.dpToPx()) })
        val days = listOf("Haftada 2 Gün", "Haftada 3 Gün", "Haftada 4 Gün", "Haftada 5 Gün", "Haftada 6 Gün")
        for (day in days) contentContainer.addView(createOptionCard(day, "", tempSelectedDay == day) { tempSelectedDay = day; renderCurrentStep() })
    }

    private fun renderStep2Goals() {
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        contentContainer.addView(TextView(this).apply { text = "Ana Hedefin"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); setPadding(0, 0, 0, 8.dpToPx()) })
        contentContainer.addView(TextView(this).apply { text = "Birden fazla seçim yapabilirsin."; textSize = 14f; setTextColor(subTextColor); setPadding(0, 0, 0, 32.dpToPx()) })
        contentContainer.addView(createOptionCard("Hipertrofi", "Kas kütlesini büyütmek.", tempIsHypertrophy) { tempIsHypertrophy = !tempIsHypertrophy; renderCurrentStep() })
        contentContainer.addView(createOptionCard("Güç Artışı", "Ağırlıkları maksimize etmek.", tempIsStrength) { tempIsStrength = !tempIsStrength; renderCurrentStep() })
        contentContainer.addView(createOptionCard("Yağ Yakımı", "Definasyon ve hatları belirginleştirme.", tempIsFatLoss) { tempIsFatLoss = !tempIsFatLoss; renderCurrentStep() })
    }

    private fun renderStep3Gender() {
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        contentContainer.addView(TextView(this).apply { text = "Cinsiyetiniz"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); setPadding(0, 0, 0, 8.dpToPx()) })
        contentContainer.addView(TextView(this).apply { text = "Antrenman hacmi ve dinlenme süreleri için önemlidir."; textSize = 14f; setTextColor(subTextColor); setPadding(0, 0, 0, 32.dpToPx()) })
        contentContainer.addView(createOptionCard("Erkek", "", !tempIsFemale) { tempIsFemale = false; renderCurrentStep() })
        contentContainer.addView(createOptionCard("Kadın", "", tempIsFemale) { tempIsFemale = true; renderCurrentStep() })
    }

    private fun renderStep4ThreeDaySpecial() {
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        contentContainer.addView(TextView(this).apply { text = "Tecrübe Seviyesi"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(textColor); setPadding(0, 0, 0, 8.dpToPx()) })
        contentContainer.addView(TextView(this).apply { text = "İlk 3 ayında olanlara Full Body önerilir. Daha tecrübeliysen parçalı sistem daha verimlidir."; textSize = 14f; setTextColor(subTextColor); setPadding(0, 0, 0, 32.dpToPx()) })
        contentContainer.addView(createOptionCard("Başlangıç Seviyesi", "3 Gün Full Body", tempIsThreeDayBeginner) { tempIsThreeDayBeginner = true; renderCurrentStep() })
        contentContainer.addView(createOptionCard("Tecrübeliyim", "Full + Upper + Lower Split", !tempIsThreeDayBeginner) { tempIsThreeDayBeginner = false; renderCurrentStep() })
    }

    private fun generateAndSaveProgram() {
        val routineDays = ArrayList<String>()
        when (tempSelectedDay) {
            "Haftada 2 Gün" -> routineDays.addAll(listOf("Full Body Day 1", "Full Body Day 2"))
            "Haftada 3 Gün" -> {
                if (tempIsThreeDayBeginner) routineDays.addAll(listOf("Full Body 1", "Full Body 2", "Full Body 3"))
                else routineDays.addAll(listOf("Upper Day", "Lower Day", "Full Body Day"))
            }
            "Haftada 4 Gün" -> routineDays.addAll(listOf("Upper 1", "Lower 1", "Upper 2", "Lower 2"))
            "Haftada 5 Gün" -> routineDays.addAll(listOf("Push", "Pull", "Legs", "Upper", "Lower"))
            "Haftada 6 Gün" -> routineDays.addAll(listOf("Push 1", "Pull 1", "Leg 1", "Push 2", "Pull 2", "Leg 2"))
        }

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val editor = sharedPref.edit()
        editor.putString("KAYITLI_PROGRAM", routineDays.joinToString(","))
        editor.apply()

        Toast.makeText(this, "Program Başarıyla Oluşturuldu!", Toast.LENGTH_LONG).show()
        startActivity(Intent(this, RoutineActivity::class.java))
        finish()
    }

    private fun createRoundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density }
    }
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}