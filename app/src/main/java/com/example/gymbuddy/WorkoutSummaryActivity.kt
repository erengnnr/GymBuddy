package com.example.gymbuddy

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class WorkoutSummaryActivity : AppCompatActivity() {

    private var isDarkMode = true

    private data class ExerciseLogEntry(
        var sets: String = "",
        var reps: String = "",
        var weight: String = "",
        var note: String = ""
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", true)

        val dayName = intent.getStringExtra("DAY_NAME")
            ?: sharedPref.getString("LAST_WORKOUT_NAME", "Antreman").orEmpty().ifBlank { "Antreman" }
        val workoutSeconds = intent.getLongExtra("WORKOUT_SECONDS", sharedPref.getLong("LAST_WORKOUT_SECONDS", 0L))
        val exercises = intent.getStringArrayListExtra("EXERCISE_LIST")
            ?.filter { it.isNotBlank() }
            ?: sharedPref.getString("${dayName}_secilen_hareketler_liste", null)
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
            ?: emptyList()
        val completedExercises = intent.getStringArrayListExtra("COMPLETED_EXERCISES")
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
        val exerciseInputs = parseExerciseLogEntries(intent.getStringExtra("EXERCISE_INPUTS"))
        val workoutNote = intent.getStringExtra("WORKOUT_NOTE").orEmpty()
        val workoutDetails = intent.getStringExtra("WORKOUT_DETAILS").orEmpty()

        setContentView(
            buildScreen(
                dayName = dayName,
                workoutSeconds = workoutSeconds,
                exercises = exercises,
                completedExercises = completedExercises,
                exerciseInputs = exerciseInputs,
                workoutNote = workoutNote,
                workoutDetails = workoutDetails
            )
        )
    }

    private fun buildScreen(
        dayName: String,
        workoutSeconds: Long,
        exercises: List<String>,
        completedExercises: Set<String>,
        exerciseInputs: Map<String, ExerciseLogEntry>,
        workoutNote: String,
        workoutDetails: String
    ): View {
        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softCardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#333333" else "#E5E5EA")
        val successColor = Color.parseColor("#4CAF50")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        root.addView(createToolbar(cardColor, softCardColor, textColor, subTextColor, accentColor))

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            clipToPadding = false
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dpToPx(), 22.dpToPx(), 20.dpToPx(), 24.dpToPx())
        }
        scrollView.addView(content)
        root.addView(scrollView)

        content.addView(createCongratsCard(dayName, cardColor, textColor, subTextColor, accentColor, strokeColor))

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }

            addView(createStatCard("Süre", formatDuration(workoutSeconds), cardColor, textColor, subTextColor, strokeColor, 1f))
            addView(createStatCard("Hareket", exercises.size.toString(), cardColor, textColor, subTextColor, strokeColor, 1f).apply {
                (layoutParams as LinearLayout.LayoutParams).setMargins(10.dpToPx(), 0, 10.dpToPx(), 0)
            })
            addView(createStatCard("Tamamlanan", completedExercises.size.toString(), cardColor, textColor, subTextColor, strokeColor, 1f))
        })

        content.addView(createNoteSummaryCard(
            workoutNote = workoutNote,
            workoutDetails = workoutDetails,
            cardColor = cardColor,
            softCardColor = softCardColor,
            textColor = textColor,
            subTextColor = subTextColor,
            accentColor = accentColor,
            strokeColor = strokeColor
        ))

        content.addView(createExerciseSummaryCard(
            exercises = exercises,
            completedExercises = completedExercises,
            exerciseInputs = exerciseInputs,
            cardColor = cardColor,
            softCardColor = softCardColor,
            textColor = textColor,
            subTextColor = subTextColor,
            accentColor = accentColor,
            successColor = successColor,
            strokeColor = strokeColor
        ))

        val bottomButton = TextView(this).apply {
            text = "ANA EKRANA DÖN"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            setPremiumFont(isBold = true)
            background = createRoundedBg(accentColor, 100f)
            elevation = 16f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                58.dpToPx()
            ).apply { setMargins(20.dpToPx(), 8.dpToPx(), 20.dpToPx(), 22.dpToPx()) }
            addBounceEffect()
            setOnClickListener {
                startActivity(Intent(this@WorkoutSummaryActivity, HomeActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra("START_TAB", 2)
                })
                finish()
            }
        }
        root.addView(bottomButton)

        return root
    }

    private fun createCongratsCard(
        dayName: String,
        cardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int,
        strokeColor: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = createRoundedBg(cardColor, 38f, 2, strokeColor)
            elevation = 18f
            setPadding(24.dpToPx(), 26.dpToPx(), 24.dpToPx(), 26.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }

            addView(TextView(context).apply {
                text = "🏆"
                textSize = 52f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 8.dpToPx())
            })

            addView(TextView(context).apply {
                text = "Tebrikler!"
                textSize = 28f
                gravity = Gravity.CENTER
                setTextColor(accentColor)
                setPremiumFont(isBold = true, isItalic = true)
            })

            addView(TextView(context).apply {
                text = "$dayName antremanını tamamladın."
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(subTextColor)
                setPremiumFont()
                setPadding(0, 8.dpToPx(), 0, 0)
            })

            addView(TextView(context).apply {
                text = "Set, tekrar, ağırlık ve notların takvime kaydedildi."
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = false)
                setPadding(0, 12.dpToPx(), 0, 0)
            })
        }
    }

    private fun createNoteSummaryCard(
        workoutNote: String,
        workoutDetails: String,
        cardColor: Int,
        softCardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int,
        strokeColor: Int
    ): LinearLayout {
        val noteText = when {
            workoutNote.isNotBlank() -> workoutNote.trim()
            workoutDetails.isNotBlank() -> workoutDetails.trim()
            else -> "Bu antreman için not eklenmedi."
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            elevation = 12f
            setPadding(20.dpToPx(), 20.dpToPx(), 20.dpToPx(), 20.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }

            addView(TextView(context).apply {
                text = "Antreman Notu"
                textSize = 20f
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = true)
                setPadding(0, 0, 0, 4.dpToPx())
            })

            addView(TextView(context).apply {
                text = "Hareket başlıklarına göre aldığın notlar"
                textSize = 12f
                setTextColor(subTextColor)
                setPremiumFont()
                setPadding(0, 0, 0, 12.dpToPx())
            })

            addView(TextView(context).apply {
                text = noteText
                textSize = 13.5f
                setTextColor(if (workoutNote.isBlank() && workoutDetails.isBlank()) subTextColor else textColor)
                setPremiumFont(isBold = false, isItalic = workoutNote.isBlank() && workoutDetails.isBlank())
                setLineSpacing(0f, 1.18f)
                background = createRoundedBg(softCardColor, 24f, 1, strokeColor)
                setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            })
        }
    }

    private fun createExerciseSummaryCard(
        exercises: List<String>,
        completedExercises: Set<String>,
        exerciseInputs: Map<String, ExerciseLogEntry>,
        cardColor: Int,
        softCardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int,
        successColor: Int,
        strokeColor: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            elevation = 12f
            setPadding(20.dpToPx(), 20.dpToPx(), 20.dpToPx(), 20.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            addView(TextView(context).apply {
                text = "Hareket Özeti"
                textSize = 20f
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = true)
                setPadding(0, 0, 0, 4.dpToPx())
            })

            addView(TextView(context).apply {
                text = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("tr", "TR")).format(Calendar.getInstance().time)
                textSize = 12f
                setTextColor(subTextColor)
                setPremiumFont()
                setPadding(0, 0, 0, 16.dpToPx())
            })

            if (exercises.isEmpty()) {
                addView(TextView(context).apply {
                    text = "Bu antremana bağlı hareket listesi bulunamadı."
                    textSize = 14f
                    setTextColor(subTextColor)
                    setPremiumFont()
                })
            } else {
                exercises.forEachIndexed { index, exerciseName ->
                    addView(createExerciseRow(
                        index = index + 1,
                        exerciseName = exerciseName,
                        entry = exerciseInputs[exerciseName],
                        isCompleted = completedExercises.contains(exerciseName),
                        softCardColor = softCardColor,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        accentColor = accentColor,
                        successColor = successColor,
                        strokeColor = strokeColor
                    ))
                }
            }
        }
    }

    private fun createToolbar(
        cardColor: Int,
        softCardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int
    ): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20.dpToPx(), 22.dpToPx(), 20.dpToPx(), 18.dpToPx())
            setBackgroundColor(cardColor)
            elevation = 12f

            val titleColumn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            titleColumn.addView(TextView(context).apply {
                text = "Antreman Özeti"
                textSize = 21f
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = true)
            })

            titleColumn.addView(TextView(context).apply {
                text = "Bugünkü kayıtların ve notların"
                textSize = 12f
                setTextColor(subTextColor)
                setPremiumFont()
                setPadding(0, 3.dpToPx(), 0, 0)
            })

            val brandBadge = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = createRoundedBg(if (isDarkMode) Color.parseColor("#332A14") else Color.parseColor("#FFF4CC"), 100f, 2, accentColor)
                setPadding(7.dpToPx(), 5.dpToPx(), 10.dpToPx(), 5.dpToPx())
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 44.dpToPx())
            }

            brandBadge.addView(ImageView(context).apply {
                setImageResource(R.drawable.uygsimge)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createRoundedBg(softCardColor, 100f)
                setPadding(4.dpToPx(), 4.dpToPx(), 4.dpToPx(), 4.dpToPx())
                layoutParams = LinearLayout.LayoutParams(34.dpToPx(), 34.dpToPx()).apply {
                    setMargins(0, 0, 7.dpToPx(), 0)
                }
            })

            brandBadge.addView(TextView(context).apply {
                text = "GymBuddy"
                textSize = 12f
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = true)
            })

            addView(titleColumn)
            addView(brandBadge)
        }
    }

    private fun createStatCard(
        title: String,
        value: String,
        cardColor: Int,
        textColor: Int,
        subTextColor: Int,
        strokeColor: Int,
        weight: Float
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = createRoundedBg(cardColor, 28f, 2, strokeColor)
            setPadding(8.dpToPx(), 14.dpToPx(), 8.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)

            addView(TextView(context).apply {
                text = value
                textSize = 17f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                setPremiumFont(isBold = true)
                includeFontPadding = false
            })

            addView(TextView(context).apply {
                text = title
                textSize = 10.5f
                gravity = Gravity.CENTER
                setTextColor(subTextColor)
                setPremiumFont()
                setPadding(0, 5.dpToPx(), 0, 0)
                includeFontPadding = false
            })
        }
    }

    private fun createExerciseRow(
        index: Int,
        exerciseName: String,
        entry: ExerciseLogEntry?,
        isCompleted: Boolean,
        softCardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int,
        successColor: Int,
        strokeColor: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(softCardColor, 24f, 1, strokeColor)
            setPadding(14.dpToPx(), 12.dpToPx(), 14.dpToPx(), 12.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 10.dpToPx()) }

            addView(TextView(context).apply {
                text = if (isCompleted) "✓" else index.toString()
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(if (isCompleted) Color.WHITE else Color.BLACK)
                setPremiumFont(isBold = true)
                background = createRoundedBg(if (isCompleted) successColor else accentColor, 100f)
                layoutParams = LinearLayout.LayoutParams(32.dpToPx(), 32.dpToPx()).apply {
                    setMargins(0, 0, 12.dpToPx(), 0)
                }
            })

            val textColumn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            textColumn.addView(TextView(context).apply {
                text = exerciseName
                textSize = 14.5f
                setTextColor(textColor)
                setPremiumFont(isBold = true)
            })

            val parts = mutableListOf<String>()
            if (!entry?.sets.isNullOrBlank()) parts.add("Set ${entry?.sets}")
            if (!entry?.reps.isNullOrBlank()) parts.add("Tekrar ${entry?.reps}")
            if (!entry?.weight.isNullOrBlank()) parts.add("${entry?.weight} kg")

            textColumn.addView(TextView(context).apply {
                text = if (parts.isEmpty()) "Set / tekrar / ağırlık girilmedi" else parts.joinToString("  •  ")
                textSize = 12f
                setTextColor(if (parts.isEmpty()) subTextColor else accentColor)
                setPremiumFont(isBold = false, isItalic = parts.isEmpty())
                setPadding(0, 4.dpToPx(), 0, 0)
            })

            addView(textColumn)
        }
    }

    private fun parseExerciseLogEntries(raw: String?): Map<String, ExerciseLogEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("||")
            .mapNotNull { item ->
                val parts = item.split("::")
                if (parts.size >= 5) {
                    decodeValue(parts[0]) to ExerciseLogEntry(
                        sets = decodeValue(parts[1]),
                        reps = decodeValue(parts[2]),
                        weight = decodeValue(parts[3]),
                        note = decodeValue(parts.subList(4, parts.size).joinToString("::"))
                    )
                } else null
            }
            .toMap()
    }

    private fun decodeValue(value: String): String = try { Uri.decode(value) ?: "" } catch (_: Exception) { value }

    private fun formatDuration(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return when {
            hours > 0 -> String.format(Locale.US, "%d sa %02d dk", hours, minutes)
            minutes > 0 -> String.format(Locale.US, "%d dk %02d sn", minutes, secs)
            else -> String.format(Locale.US, "%d sn", secs)
        }
    }

    private fun createRoundedBg(color: Int, radius: Float, strokeWidth: Int = 0, strokeColor: Int = Color.TRANSPARENT): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
        }
    }

    private fun View.addBounceEffect() {
        this.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(100).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
            }
            false
        }
    }

    private fun TextView.setPremiumFont(isBold: Boolean = false, isItalic: Boolean = false) {
        try {
            val fontRes = when {
                isBold && isItalic -> R.font.poppinsbolditalic
                isBold -> R.font.poppinsbold
                isItalic -> R.font.poppinsitalic
                else -> R.font.poppinsregular
            }
            this.typeface = ResourcesCompat.getFont(context, fontRes)
        } catch (_: Exception) {
            val fallbackStyle = when {
                isBold && isItalic -> Typeface.BOLD_ITALIC
                isBold -> Typeface.BOLD
                isItalic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            this.setTypeface(null, fallbackStyle)
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}
