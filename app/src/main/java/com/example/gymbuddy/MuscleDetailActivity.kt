package com.example.gymbuddy

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.gymbuddy.databinding.ActivityMuscleDetailBinding

class MuscleDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMuscleDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMuscleDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val dayName = intent.getStringExtra("DAY_NAME") ?: ""
        val muscleName = intent.getStringExtra("MUSCLE_NAME") ?: ""

        val enumMuscle = MuscleGroup.valueOf(muscleName)
        binding.tvMuscleTitle.text = enumMuscle.displayName

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val hafizaAnahtari = "${dayName}_secilen_hareketler"
        val secilenHareketler = sharedPref.getStringSet(hafizaAnahtari, emptySet())?.toMutableSet() ?: mutableSetOf()

        val exercisesForMuscle = WorkoutRepository.allExercises.filter { it.muscleGroup == enumMuscle }
        val subGroups = exercisesForMuscle.map { it.subGroup }.distinct()

        val container = binding.containerSubGroups

        for (subGroup in subGroups) {
            val subCard = LinearLayout(this)
            subCard.orientation = LinearLayout.VERTICAL
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            params.setMargins(0, 0, 0, 16)
            subCard.layoutParams = params
            subCard.setBackgroundResource(R.drawable.rounded_box)
            subCard.setPadding(24, 24, 24, 24)

            val titleText = TextView(this)
            titleText.text = "${subGroup.displayName} Hareketleri ▼"
            titleText.textSize = 20f
            titleText.setTypeface(null, Typeface.BOLD)
            titleText.setTextColor(Color.BLACK)
            subCard.addView(titleText)

            // --- YENİ: ARKA OMUZ İÇİN BİLGİLENDİRME MESAJI ---
            if (enumMuscle == MuscleGroup.SHOULDERS && subGroup == SubMuscleGroup.REAR_DELTS) {
                val warningText = TextView(this)
                warningText.text = "💡 Tavsiye: Arka omuz, çekiş egzersizlerinde aktif olduğu için genellikle Sırt günlerinde çalıştırılması önerilir."
                warningText.setTextColor(Color.parseColor("#D35400")) // Şık bir turuncu/uyarı rengi
                warningText.textSize = 14f
                warningText.setTypeface(null, Typeface.ITALIC)
                warningText.setPadding(0, 8, 0, 8)
                subCard.addView(warningText)
            }

            val exercisesLayout = LinearLayout(this)
            exercisesLayout.orientation = LinearLayout.VERTICAL
            exercisesLayout.visibility = View.GONE
            exercisesLayout.setPadding(0, 16, 0, 0)

            val exercisesInSub = exercisesForMuscle.filter { it.subGroup == subGroup }

            for (exercise in exercisesInSub) {
                val itemLayout = LinearLayout(this)
                itemLayout.orientation = LinearLayout.VERTICAL
                itemLayout.setPadding(0, 24, 0, 24)

                val topRow = LinearLayout(this)
                topRow.orientation = LinearLayout.HORIZONTAL
                topRow.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                topRow.gravity = Gravity.CENTER_VERTICAL

                val checkBox = CheckBox(this)
                checkBox.text = exercise.name
                checkBox.textSize = 18f
                checkBox.setTypeface(null, Typeface.BOLD)
                checkBox.isChecked = secilenHareketler.contains(exercise.name)
                checkBox.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                val infoIcon = TextView(this)
                infoIcon.text = "ⓘ"
                infoIcon.textSize = 24f
                infoIcon.setTextColor(Color.parseColor("#007BFF"))
                infoIcon.setPadding(16, 0, 16, 0)

                topRow.addView(checkBox)
                topRow.addView(infoIcon)

                val recommendationText = TextView(this)
                recommendationText.text = exercise.recommendation
                recommendationText.textSize = 14f
                recommendationText.setPadding(80, 0, 0, 8)

                val hiddenInfoBox = LinearLayout(this)
                hiddenInfoBox.orientation = LinearLayout.VERTICAL
                hiddenInfoBox.visibility = View.GONE
                hiddenInfoBox.setBackgroundColor(Color.parseColor("#EAEAEA"))
                hiddenInfoBox.setPadding(32, 24, 32, 24)
                val boxParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                boxParams.setMargins(80, 8, 0, 8)
                hiddenInfoBox.layoutParams = boxParams

                val difficultyText = TextView(this)
                difficultyText.text = exercise.difficulty
                difficultyText.setTypeface(null, Typeface.BOLD)
                difficultyText.setTextColor(Color.DKGRAY)

                val descText = TextView(this)
                descText.text = exercise.description
                descText.textSize = 14f
                descText.setPadding(0, 8, 0, 16)

                val ytButton = Button(this)
                ytButton.text = "▶ YouTube'da İzle"
                ytButton.setBackgroundColor(Color.parseColor("#FF0000"))
                ytButton.setTextColor(Color.WHITE)

                ytButton.setOnClickListener {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(exercise.videoUrl))
                    startActivity(intent)
                }

                hiddenInfoBox.addView(difficultyText)
                hiddenInfoBox.addView(descText)
                hiddenInfoBox.addView(ytButton)

                infoIcon.setOnClickListener {
                    if (hiddenInfoBox.visibility == View.GONE) {
                        hiddenInfoBox.visibility = View.VISIBLE
                        infoIcon.setTextColor(Color.parseColor("#333333"))
                    } else {
                        hiddenInfoBox.visibility = View.GONE
                        infoIcon.setTextColor(Color.parseColor("#007BFF"))
                    }
                }

                checkBox.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) secilenHareketler.add(exercise.name)
                    else secilenHareketler.remove(exercise.name)
                    sharedPref.edit().putStringSet(hafizaAnahtari, secilenHareketler).apply()
                }

                itemLayout.addView(topRow)
                itemLayout.addView(recommendationText)
                itemLayout.addView(hiddenInfoBox)

                exercisesLayout.addView(itemLayout)
            }

            subCard.addView(exercisesLayout)

            titleText.setOnClickListener {
                if (exercisesLayout.visibility == View.GONE) {
                    exercisesLayout.visibility = View.VISIBLE
                    titleText.text = "${subGroup.displayName} Hareketleri ▲"
                } else {
                    exercisesLayout.visibility = View.GONE
                    titleText.text = "${subGroup.displayName} Hareketleri ▼"
                }
            }

            container.addView(subCard)
        }
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}