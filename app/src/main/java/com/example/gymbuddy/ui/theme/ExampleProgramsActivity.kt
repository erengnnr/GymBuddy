package com.example.gymbuddy

import android.animation.LayoutTransition
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import java.util.Locale
import kotlin.math.roundToInt

class ExampleProgramsActivity : AppCompatActivity() {

    private var isDarkMode = true

    private data class ExampleProgram(
        val title: String,
        val ratePrefKey: String,
        val summary: String,
        val tags: List<String>,
        val guidance: String,
        val days: LinkedHashMap<String, List<Pair<String, String>>>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", true)

        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        mainContainer.addView(createPageToolbar("Örnek Programlar"))

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dpToPx(), 24.dpToPx(), 20.dpToPx(), 48.dpToPx())
        }
        scrollView.addView(content)
        mainContainer.addView(scrollView)

        content.addView(
            createSectionThemeCard(
                title = "EN ÇOK SEVİLEN PROGRAMLAR",
                subtitle = "Hipertrofi, 5x5, güç, kardiyo ve kalça odaklı hazır programları incele"
            )
        )

        examplePrograms().forEach { program ->
            content.addView(createExpandableProgramCard(program))
        }

        setContentView(mainContainer)
    }

    private fun createExpandableProgramCard(program: ExampleProgram): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val innerCardBg = Color.parseColor(if (isDarkMode) "#242426" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#333333" else "#E5E5EA")
        val rowLineColor = Color.parseColor(if (isDarkMode) "#38383A" else "#E6E6EB")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            elevation = 8f
            setPadding(20.dpToPx(), 20.dpToPx(), 20.dpToPx(), 20.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
            layoutTransition = LayoutTransition()
        }

        val headerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(Color.TRANSPARENT, 0f)
            addBounceEffect()
        }

        val averageChip = createAverageRatingChip(innerCardBg, accentColor, strokeColor)
        loadAverageRating(program.ratePrefKey, averageChip)

        headerLayout.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 5.dpToPx())

            addView(TextView(context).apply {
                text = program.title
                textSize = 18f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(textColor)
                maxLines = 2
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            })

            addView(averageChip)
        })

        headerLayout.addView(TextView(this).apply {
            text = program.summary
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setLineSpacing(0f, 1.18f)
            setPadding(0, 0, 0, 12.dpToPx())
        })

        val tagsLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 12.dpToPx())
        }
        program.tags.forEach { tag ->
            tagsLayout.addView(TextView(this).apply {
                text = tag
                textSize = 10.5f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                background = createRoundedBg(innerCardBg, 100f, 1, strokeColor)
                setPadding(10.dpToPx(), 6.dpToPx(), 10.dpToPx(), 6.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 7.dpToPx(), 0) }
            })
        }
        headerLayout.addView(tagsLayout)

        val expandIndicatorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        expandIndicatorRow.addView(TextView(this).apply {
            text = "İçeriği Gör"
            textSize = 13f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(subTextColor)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        })
        val arrowIcon = TextView(this).apply {
            text = "▼"
            textSize = 14f
            setTextColor(subTextColor)
        }
        expandIndicatorRow.addView(arrowIcon)
        headerLayout.addView(expandIndicatorRow)
        card.addView(headerLayout)

        val expandableContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, 16.dpToPx(), 0, 0)
        }

        expandableContent.addView(View(this).apply {
            setBackgroundColor(strokeColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1.dpToPx()
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
        })

        expandableContent.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(innerCardBg, 24f, 1, strokeColor)
            setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 14.dpToPx()) }

            addView(TextView(context).apply {
                text = "PROGRAM NOTLARI"
                textSize = 12.5f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(accentColor)
                includeFontPadding = false
            })

            addView(TextView(context).apply {
                text = program.guidance
                textSize = 12.5f
                setPremiumFont(false, false)
                setTextColor(textColor)
                setLineSpacing(0f, 1.25f)
                setPadding(0, 8.dpToPx(), 0, 0)
            })
        })

        program.days.forEach { (dayName, exercises) ->
            val dayCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = createRoundedBg(innerCardBg, 24f, 1, strokeColor)
                setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 6.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
            }

            dayCard.addView(TextView(this).apply {
                text = dayName.uppercase(Locale("tr", "TR"))
                textSize = 13.5f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER_VERTICAL
                background = createRoundedBg(accentColor, 14f)
                includeFontPadding = false
                setPadding(12.dpToPx(), 7.dpToPx(), 12.dpToPx(), 7.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 8.dpToPx()) }
            })

            exercises.forEachIndexed { index, item ->
                val exRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, 10.dpToPx(), 0, 10.dpToPx())
                }

                exRow.addView(TextView(this).apply {
                    text = item.first
                    textSize = 13.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(textColor)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                })

                exRow.addView(TextView(this).apply {
                    text = item.second
                    textSize = 10.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(accentColor)
                    gravity = Gravity.END
                    maxLines = 3
                    layoutParams = LinearLayout.LayoutParams(
                        118.dpToPx(),
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(8.dpToPx(), 0, 0, 0) }
                })

                dayCard.addView(exRow)

                if (index != exercises.lastIndex) {
                    dayCard.addView(View(this).apply {
                        setBackgroundColor(rowLineColor)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1.dpToPx()
                        )
                    })
                }
            }
            expandableContent.addView(dayCard)
        }

        expandableContent.addView(TextView(this).apply {
            text = "Programı Yükle"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 12.dpToPx(), 0, 0) }
            addBounceEffect()
            setOnClickListener { saveExampleProgram(program) }
        })

        expandableContent.addView(
            createInteractiveRatingModule(
                itemTitle = program.title,
                prefKey = program.ratePrefKey,
                averageChip = averageChip
            )
        )

        card.addView(expandableContent)

        headerLayout.setOnClickListener {
            val isExpanded = expandableContent.visibility == View.VISIBLE
            expandableContent.visibility = if (isExpanded) View.GONE else View.VISIBLE
            arrowIcon.text = if (isExpanded) "▼" else "▲"
        }

        return card
    }

    private fun createAverageRatingChip(bgColor: Int, accentColor: Int, strokeColor: Int): TextView {
        return TextView(this).apply {
            text = "— ★"
            textSize = 12f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            includeFontPadding = false
            background = createRoundedBg(bgColor, 100f, 1, strokeColor)
            setPadding(10.dpToPx(), 6.dpToPx(), 10.dpToPx(), 6.dpToPx())
            minWidth = 58.dpToPx()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(10.dpToPx(), 0, 0, 0) }
        }
    }

    private fun updateAverageRatingChip(chip: TextView, average: Float?, count: Long) {
        chip.text = if (average != null && count > 0L) {
            String.format(Locale.US, "%.1f ★", average)
        } else {
            "— ★"
        }
    }

    private fun loadAverageRating(prefKey: String, chip: TextView) {
        // Firestore yanıtı gelene kadar kullanıcının bu cihazdaki kayıtlı puanını göster.
        // Böylece bağlantı/izin sorunu olduğunda daha önce verilen 5 puan yeniden “—” olmaz.
        val localRating = readRatingValue(prefKey)
        if (localRating > 0f) {
            updateAverageRatingChip(chip, localRating, 1L)
        }

        FirebaseFirestore.getInstance()
            .collection("ratings")
            .document(prefKey)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Yerel puan varsa ekranda kalır; yoksa mevcut “—” durumu korunur.
                    return@addSnapshotListener
                }

                val count = snapshot?.getLong("count") ?: 0L
                val average = snapshot?.getDouble("average")?.toFloat()

                if (average != null && count > 0L) {
                    updateAverageRatingChip(chip, average, count)
                } else if (localRating > 0f) {
                    updateAverageRatingChip(chip, localRating, 1L)
                } else {
                    updateAverageRatingChip(chip, null, 0L)
                }
            }
    }

    private fun createInteractiveRatingModule(
        itemTitle: String,
        prefKey: String,
        averageChip: TextView
    ): LinearLayout {
        val cardBg = Color.parseColor(if (isDarkMode) "#242426" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#333333" else "#E5E5EA")
        val starSize = 36.dpToPx()
        val starTextSize = 29f
        val savedRating = readRatingValue(prefKey)
        var selectedRating = savedRating
        val filledStarViews = mutableListOf<TextView>()

        lateinit var ratingLabel: TextView
        lateinit var submitButton: TextView
        var starStrip: LinearLayout? = null
        lateinit var starPill: FrameLayout

        fun formatRating(value: Float): String {
            if (value <= 0f) return "Puan seç"
            return if (value % 1f == 0f) "${value.toInt()}/5" else String.format(Locale.US, "%.1f/5", value)
        }

        fun renderStars(value: Float) {
            filledStarViews.forEachIndexed { index, star ->
                val fillRatio = (value - index).coerceIn(0f, 1f)
                val visibleWidth = (starSize * fillRatio).roundToInt().coerceIn(0, starSize)
                star.clipBounds = Rect(0, 0, visibleWidth, starSize)
            }
            ratingLabel.text = formatRating(value)
        }

        fun ratingFromX(rawX: Float): Float {
            val strip = starStrip ?: return 0.5f
            if (strip.width <= 0) return 0.5f
            val stripLeft = strip.left.toFloat()
            val xInsideStrip = (rawX - stripLeft).coerceIn(0f, strip.width.toFloat())
            val raw = (xInsideStrip / strip.width.toFloat()) * 5f
            return ((raw * 2f).roundToInt() / 2f).coerceIn(0.5f, 5f)
        }

        fun submitRatingToFirestore(rating: Float) {
            val user = FirebaseAuth.getInstance().currentUser
            if (user == null) {
                showThemedToast("Puan vermek için giriş yapmalısın.", isError = true)
                startActivity(Intent(this@ExampleProgramsActivity, HomeActivity::class.java).apply {
                    putExtra("START_TAB", 4)
                    putExtra("SHOW_AUTH", true)
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                })
                finish()
                return
            }

            submitButton.isEnabled = false
            submitButton.alpha = 0.72f

            val db = FirebaseFirestore.getInstance()
            val summaryRef = db.collection("ratings").document(prefKey)
            val userRatingRef = summaryRef.collection("users").document(user.uid)

            db.runTransaction { transaction ->
                val summarySnap = transaction.get(summaryRef)
                val userSnap = transaction.get(userRatingRef)

                val oldUserRating = userSnap.getDouble("rating")
                var total = summarySnap.getDouble("total") ?: 0.0
                var count = summarySnap.getLong("count") ?: 0L

                if (oldUserRating != null) {
                    total = total - oldUserRating + rating.toDouble()
                } else {
                    total += rating.toDouble()
                    count += 1L
                }

                val average = if (count > 0L) total / count.toDouble() else 0.0

                transaction.set(
                    summaryRef,
                    hashMapOf(
                        "total" to total,
                        "count" to count,
                        "average" to average,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )

                transaction.set(
                    userRatingRef,
                    hashMapOf(
                        "rating" to rating.toDouble(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )

                Pair(average.toFloat(), count)
            }.addOnSuccessListener { result ->
                val average = result.first
                val count = result.second
                getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
                    .edit()
                    .putFloat(prefKey, rating)
                    .apply()
                updateAverageRatingChip(averageChip, average, count)
                showThemedToast("${itemTitle} puanın kaydedildi: ${formatRating(rating)}")
                submitButton.visibility = View.GONE
            }.addOnFailureListener { error ->
                val message = if (
                    error is FirebaseFirestoreException &&
                    error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                ) {
                    "Puan kaydedilemedi: Firestore erişimi reddetti."
                } else {
                    "Puan kaydedilemedi. İnternet bağlantını kontrol et."
                }
                showThemedToast(message, isError = true)
            }.addOnCompleteListener {
                submitButton.isEnabled = true
                submitButton.alpha = 1f
            }
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardBg, 28f, 1, strokeColor)
            elevation = 10f
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16.dpToPx(), 0, 0) }

            addView(TextView(context).apply {
                text = "Puanlama"
                textSize = 14f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(textColor)
                includeFontPadding = false
                setPadding(0, 0, 0, 12.dpToPx())
            })

            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            starPill = FrameLayout(context).apply {
                background = createRoundedBg(if (isDarkMode) Color.parseColor("#1C1C1E") else Color.WHITE, 100f, 1, strokeColor)
                setPadding(10.dpToPx(), 6.dpToPx(), 10.dpToPx(), 6.dpToPx())
                layoutParams = LinearLayout.LayoutParams(0, 48.dpToPx(), 1f)
            }

            starStrip = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    (starSize * 5),
                    starSize,
                    Gravity.CENTER
                )
            }

            repeat(5) {
                val starFrame = FrameLayout(context).apply {
                    layoutParams = LinearLayout.LayoutParams(starSize, starSize)
                }

                starFrame.addView(TextView(context).apply {
                    text = "★"
                    textSize = starTextSize
                    includeFontPadding = false
                    gravity = Gravity.CENTER
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(subTextColor)
                    alpha = 0.45f
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                })

                val filledStar = TextView(context).apply {
                    text = "★"
                    textSize = starTextSize
                    includeFontPadding = false
                    gravity = Gravity.CENTER
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(accentColor)
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    clipBounds = Rect(0, 0, 0, starSize)
                }
                filledStarViews.add(filledStar)
                starFrame.addView(filledStar)
                starStrip?.addView(starFrame)
            }

            starStrip?.let { starPill.addView(it) }
            starPill.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                        selectedRating = ratingFromX(event.x)
                        renderStars(selectedRating)
                        submitButton.visibility = View.VISIBLE
                        true
                    }
                    else -> true
                }
            }
            row.addView(starPill)

            ratingLabel = TextView(context).apply {
                text = formatRating(selectedRating)
                textSize = 13f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(if (isDarkMode) Color.parseColor("#1C1C1E") else Color.WHITE, 100f, 1, strokeColor)
                setPadding(10.dpToPx(), 0, 10.dpToPx(), 0)
                layoutParams = LinearLayout.LayoutParams(72.dpToPx(), 48.dpToPx()).apply {
                    setMargins(10.dpToPx(), 0, 0, 0)
                }
            }
            row.addView(ratingLabel)
            addView(row)

            submitButton = TextView(context).apply {
                text = "Puanı Gönder"
                textSize = 12.5f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(accentColor, 100f)
                setPadding(16.dpToPx(), 12.dpToPx(), 16.dpToPx(), 12.dpToPx())
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 12.dpToPx(), 0, 0) }
                addBounceEffect()
                setOnClickListener { submitRatingToFirestore(selectedRating) }
            }
            addView(submitButton)
            post { renderStars(selectedRating) }
        }
    }

    private fun readRatingValue(prefKey: String): Float {
        val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        return try {
            pref.getFloat(prefKey, 0f)
        } catch (_: ClassCastException) {
            val oldInt = try { pref.getInt(prefKey, 0) } catch (_: Exception) { 0 }
            val migrated = oldInt.toFloat()
            pref.edit().remove(prefKey).putFloat(prefKey, migrated).apply()
            migrated
        }
    }

    private fun saveExampleProgram(program: ExampleProgram) {
        val days = program.days.keys.toList()
        val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val editor = pref.edit()

        editor.putString("KAYITLI_PROGRAM", days.joinToString(","))
        editor.putString("AKTIF_KAYITLI_PROGRAM_ADI", program.title)

        program.days.forEach { (dayName, exercises) ->
            val details = exercises.joinToString("||") { "${it.first}::${it.second}" }
            editor.putString(
                "${dayName}_secilen_hareketler_liste",
                exercises.map { it.first }.joinToString(",")
            )
            editor.putString("${dayName}_hareket_detaylari", details)
            editor.putString(
                "${dayName}_exercise_inputs",
                buildExerciseInputsFromPairs(exercises)
            )
            editor.remove("${dayName}_secilen_hareketler")
        }

        val savedList = pref
            .getStringSet("KAYITLI_PROGRAMLAR_LISTESI", emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

        savedList.add(program.title)
        editor.putStringSet("KAYITLI_PROGRAMLAR_LISTESI", savedList)
        editor.putString("PROGRAM_ICERIGI_${program.title}", days.joinToString(","))
        editor.apply()

        showThemedToast("${program.title} başarıyla yüklendi")
    }

    private fun buildExerciseInputsFromPairs(exercises: List<Pair<String, String>>): String {
        return exercises.joinToString("||") { (exerciseName, prescription) ->
            buildExerciseInputEntry(exerciseName, prescription)
        }
    }

    private fun normalizeRoutineReps(value: String): String {
        val range = Regex("""(\d+)\s*[–-]\s*(\d+)""").find(value)
        if (range != null) return "${range.groupValues[1]}–${range.groupValues[2]}"
        return Regex("""(\d+)""").find(value)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun buildExerciseInputEntry(exerciseName: String, prescription: String): String {
        val setValue = Regex("""(\d+)\s*set""", RegexOption.IGNORE_CASE)
            .find(prescription)
            ?.groupValues
            ?.getOrNull(1)
            .orEmpty()

        val repValue = Regex("""x\s*([0-9]+(?:\s*[–-]\s*[0-9]+)?)\s*(?:tekrar|tkr|rep)?""", RegexOption.IGNORE_CASE)
            .find(prescription)
            ?.groupValues
            ?.getOrNull(1)
            ?.replace(" ", "")
            .orEmpty()

        return listOf(exerciseName, setValue, normalizeRoutineReps(repValue), "", "")
            .joinToString("::") { encodeRoutineValue(it) }
    }

    private fun encodeRoutineValue(value: String): String = Uri.encode(value) ?: ""

    private fun examplePrograms(): List<ExampleProgram> {
        return listOf(
            ExampleProgram(
                title = "Kas Doluluğu • 5 Gün",
                ratePrefKey = "RATE_PROGRAM_KAS_DOLULUGU_5_DAY",
                summary = "Haftada 5 Gün • Dengeli hacim, kontrollü tekrarlar ve kas gelişimi odaklı.",
                tags = listOf("5 Gün", "Hipertrofi", "Orta-İleri"),
                guidance = "Ağırlığı tüm tekrarları temiz formda tamamlayabileceğin seviyede seç. Bileşik hareketlerde yaklaşık 2 dakika, izolasyon hareketlerinde 60–90 saniye dinlen. Bir hareketin tekrar aralığının üst sınırına tüm setlerde ulaştığında ağırlığı küçük bir miktar artır.",
                days = linkedMapOf(
                    "Kas Doluluğu • İtiş" to listOf(
                        "Bench Press" to "3 set x 6–8 tekrar",
                        "Incline Dumbbell Press" to "3 set x 8–10 tekrar",
                        "Cable Crossover" to "2 set x 12–15 tekrar",
                        "Seated Dumbbell Shoulder Press" to "3 set x 8–10 tekrar",
                        "Cable Lateral Raise" to "3 set x 12–15 tekrar",
                        "Rope Pushdown" to "3 set x 10–12 tekrar",
                        "Cable Overhead Extension" to "2 set x 12–15 tekrar"
                    ),
                    "Kas Doluluğu • Çekiş" to listOf(
                        "Lat Pulldown" to "3 set x 8–10 tekrar",
                        "Chest Supported Machine Row" to "3 set x 8–10 tekrar",
                        "Seated Cable Row" to "2 set x 10–12 tekrar",
                        "Reverse Pec Deck Fly" to "3 set x 12–15 tekrar",
                        "EZ Bar Curl" to "3 set x 8–10 tekrar",
                        "Cable Face Away Curl" to "2 set x 10–12 tekrar",
                        "Dumbbell Hammer Curl" to "2 set x 12–15 tekrar"
                    ),
                    "Kas Doluluğu • Bacak" to listOf(
                        "Hack Squat" to "3 set x 8–10 tekrar",
                        "Barbell Romanian Deadlift" to "3 set x 8–10 tekrar",
                        "Bulgarian Split Squat" to "2 set x 10–12 tekrar • her bacak",
                        "Leg Extension" to "3 set x 12–15 tekrar",
                        "Lying Leg Curl" to "3 set x 10–12 tekrar",
                        "Standing Calf Raise" to "4 set x 10–15 tekrar"
                    ),
                    "Kas Doluluğu • Üst Vücut" to listOf(
                        "Incline Bench Press" to "3 set x 8–10 tekrar",
                        "Chest Supported T Bar Row" to "3 set x 8–10 tekrar",
                        "Machine Chest Press" to "2 set x 10–12 tekrar",
                        "Lat Pulldown Wide Grip" to "2 set x 10–12 tekrar",
                        "Dumbbell Lateral Raise" to "3 set x 12–15 tekrar",
                        "Cable Face Pull" to "3 set x 12–15 tekrar",
                        "Triceps Pushdown" to "2 set x 10–12 tekrar"
                    ),
                    "Kas Doluluğu • Alt + Kollar" to listOf(
                        "Leg Press" to "3 set x 10–12 tekrar",
                        "Seated Leg Curl" to "3 set x 10–12 tekrar",
                        "Dumbbell Step Up" to "2 set x 10–12 tekrar • her bacak",
                        "Seated Calf Raise" to "3 set x 12–15 tekrar",
                        "Dumbbell Incline Curl" to "3 set x 10–12 tekrar",
                        "Cable Rope Curl" to "2 set x 12–15 tekrar",
                        "Cable Overhead Extension" to "3 set x 10–12 tekrar",
                        "Cable Crunch" to "3 set x 12–15 tekrar"
                    )
                )
            ),
            ExampleProgram(
                title = "Başlangıç 5x5",
                ratePrefKey = "RATE_PROGRAM_GYMBUDDY_5X5",
                summary = "Haftada 3 Gün • Temel kaldırışlarda teknik, kuvvet ve düzenli yük artışı.",
                tags = listOf("3 Gün", "5x5", "Başlangıç"),
                guidance = "Antrenmanlar arasında en az bir gün dinlen. İlk hafta rahat tamamlayabileceğin ağırlıklarla başla. Tüm 5x5 setleri temiz formda tamamlandığında üst vücuda 2–2,5 kg, squat ve deadlift'e 2,5–5 kg ekle. Ana setlerde failure yapma; 2–3 dakika dinlen.",
                days = linkedMapOf(
                    "5x5 • Gün A1" to listOf(
                        "Squat" to "5 set x 5 tekrar • RIR 2",
                        "Bench Press" to "5 set x 5 tekrar • RIR 2",
                        "Barbell Row" to "5 set x 5 tekrar • RIR 2",
                        "Plank" to "3 set x 45–60 saniye"
                    ),
                    "5x5 • Gün B" to listOf(
                        "Squat" to "5 set x 5 tekrar • RIR 2",
                        "Barbell Overhead Press" to "5 set x 5 tekrar • RIR 2",
                        "Conventional Deadlift" to "1 set x 5 tekrar • ağır ama temiz",
                        "Pull Up" to "3 set x 6–10 tekrar • RIR 1–2"
                    ),
                    "5x5 • Gün A2" to listOf(
                        "Squat" to "5 set x 5 tekrar • RIR 2",
                        "Bench Press" to "5 set x 5 tekrar • RIR 2",
                        "Barbell Row" to "5 set x 5 tekrar • RIR 2",
                        "Hanging Knee Raise" to "3 set x 10–15 tekrar"
                    )
                )
            ),
            ExampleProgram(
                title = "Güç Antrenmanı • 4 Gün",
                ratePrefKey = "RATE_PROGRAM_POWER_4_DAY",
                summary = "Haftada 4 Gün • Üst-alt bölünmüş, ana kaldırışlarda kuvvet ve destekleyici hacim.",
                tags = listOf("4 Gün", "Güç", "Orta-İleri"),
                guidance = "Üst 1 / Alt 1 / dinlenme / Üst 2 / Alt 2 düzeni uygundur. Ana kaldırışlarda 2–4 dakika, yardımcı hareketlerde 90–120 saniye dinlen. Tekrar aralığının üst sınırına tüm setlerde ulaştığında küçük bir ağırlık artışı yap.",
                days = linkedMapOf(
                    "Güç 4G • Üst 1" to listOf(
                        "Bench Press" to "5 set x 3–5 tekrar • RIR 2",
                        "Barbell Row" to "4 set x 5 tekrar • RIR 2",
                        "Barbell Overhead Press" to "3 set x 5 tekrar • RIR 2",
                        "Weighted Pull Up" to "4 set x 4–6 tekrar • RIR 1–2",
                        "Close Grip Bench Press" to "3 set x 6 tekrar • RIR 1–2",
                        "Cable Face Pull" to "3 set x 12–15 tekrar"
                    ),
                    "Güç 4G • Alt 1" to listOf(
                        "Low Bar Squat" to "5 set x 3–5 tekrar • RIR 2",
                        "Barbell Romanian Deadlift" to "4 set x 5–6 tekrar • RIR 2",
                        "Leg Press" to "3 set x 6–8 tekrar • RIR 1–2",
                        "Seated Leg Curl" to "3 set x 8–10 tekrar",
                        "Standing Calf Raise" to "4 set x 8–12 tekrar",
                        "Ab Rollout" to "3 set x 8–12 tekrar"
                    ),
                    "Güç 4G • Üst 2" to listOf(
                        "Incline Bench Press" to "4 set x 5–6 tekrar • RIR 2",
                        "Chest Supported T Bar Row" to "4 set x 6 tekrar • RIR 1–2",
                        "Dumbbell Overhead Press" to "3 set x 6–8 tekrar",
                        "Lat Pulldown" to "3 set x 6–8 tekrar",
                        "Dips" to "3 set x 6–8 tekrar • RIR 1",
                        "EZ Bar Curl" to "3 set x 8–10 tekrar",
                        "Triceps Pushdown" to "3 set x 8–10 tekrar"
                    ),
                    "Güç 4G • Alt 2" to listOf(
                        "Conventional Deadlift" to "4 set x 3 tekrar • RIR 2",
                        "Pause Back Squat" to "4 set x 4 tekrar • RIR 2",
                        "Bulgarian Split Squat" to "3 set x 6–8 tekrar",
                        "Lying Leg Curl" to "3 set x 8–10 tekrar",
                        "Seated Calf Raise" to "4 set x 10–12 tekrar",
                        "Hanging Knee Raise" to "3 set x 10–15 tekrar"
                    )
                )
            ),
            ExampleProgram(
                title = "Kardiyo Severler",
                ratePrefKey = "RATE_PROGRAM_CARDIO_LOVERS",
                summary = "Haftada 4 Gün • Yalnızca kardiyo hareketleriyle dayanıklılık ve kondisyon.",
                tags = listOf("4 Gün", "Kardiyo", "Her Seviye"),
                guidance = "Zone 2 günlerinde konuşabilecek ama şarkı söylemekte zorlanacak tempoyu hedefle. Interval gününü haftada yalnızca bir kez yüksek eforla uygula. Süreleri kondisyonuna göre alt sınırdan başlatıp haftada 5 dakika artırabilirsin.",
                days = linkedMapOf(
                    "Kardiyo • Zone 2" to listOf(
                        "Koşu Bandı (Treadmill)" to "1 set x 35–45 dakika • eğimli Zone 2",
                        "Eliptik Bisiklet (Elliptical)" to "1 set x 10 dakika • rahat soğuma"
                    ),
                    "Kardiyo • Interval" to listOf(
                        "Kondisyon Bisikleti" to "1 set x 24 dakika • 8 tur: 1 dk hızlı / 2 dk rahat",
                        "Koşu Bandı (Treadmill)" to "1 set x 10–15 dakika • rahat tempo"
                    ),
                    "Kardiyo • Merdiven Karma" to listOf(
                        "Merdiven Makinesi (Stairmaster)" to "1 set x 20–25 dakika • kontrollü tempo",
                        "Eliptik Bisiklet (Elliptical)" to "1 set x 20–25 dakika • Zone 2"
                    ),
                    "Kardiyo • Uzun Dayanıklılık" to listOf(
                        "Koşu Bandı (Treadmill)" to "1 set x 45–60 dakika • rahat tempo",
                        "Kondisyon Bisikleti" to "1 set x 15–20 dakika • kolay bitiriş"
                    )
                )
            ),
            ExampleProgram(
                title = "Kalça Odaklı Bacak • 2 Gün",
                ratePrefKey = "RATE_PROGRAM_GLUTE_FOCUS_2_DAY",
                summary = "Haftada 2 Gün • Kalça büyümesi, arka bacak ve tek taraflı kuvvet odaklı.",
                tags = listOf("2 Gün", "Kalça", "Orta"),
                guidance = "İki gün arasında en az 48–72 saat bırak. Hip thrust hareketlerinde üstte bir saniye sık, RDL ve split squatlarda kontrollü iniş kullan. Kalçayı hissetmek için ağırlığı değil hareket açıklığını ve formu önceliklendir.",
                days = linkedMapOf(
                    "Kalça • Güç Günü" to listOf(
                        "Barbell Hip Thrust" to "4 set x 6–8 tekrar • RIR 1–2",
                        "Barbell Romanian Deadlift" to "4 set x 6–8 tekrar • RIR 2",
                        "Bulgarian Split Squat" to "3 set x 8–10 tekrar • her bacak",
                        "Seated Leg Curl" to "3 set x 10–12 tekrar",
                        "Machine Seated Hip Abduction" to "3 set x 12–15 tekrar",
                        "Cable Kickback" to "3 set x 12–15 tekrar • her bacak",
                        "Standing Calf Raise" to "3 set x 10–15 tekrar"
                    ),
                    "Kalça • Hacim Günü" to listOf(
                        "Smith Machine Hip Thrust" to "4 set x 8–10 tekrar • RIR 1",
                        "Barbell Sumo Deadlift" to "3 set x 6–8 tekrar • RIR 2",
                        "Front Foot Elevated Split Squat" to "3 set x 10–12 tekrar • her bacak",
                        "45 Dumbbell Glute Focused Extension" to "3 set x 10–12 tekrar",
                        "Machine Glute Kickback" to "3 set x 12–15 tekrar • her bacak",
                        "Cable Hip Abduction" to "3 set x 12–15 tekrar • her bacak",
                        "Lying Leg Curl" to "3 set x 10–12 tekrar"
                    )
                )
            )
        )
    }

    private fun createPageToolbar(title: String): LinearLayout {
        val barColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val strokeColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")
        val softBgColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5") // Arka plan rengi

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(barColor)
            setPadding(20.dpToPx(), 24.dpToPx(), 20.dpToPx(), 14.dpToPx())
            elevation = 8f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            background = createRoundedBg(barColor, 0f, 1, strokeColor)

            // Uygulama geneliyle aynı geri ikonu: yazı karakteri değil, gerçek ic_back drawable.
            val backBtn = ImageView(context).apply {
                setImageResource(R.drawable.ic_back)
                setColorFilter(textColor)
                scaleType = ImageView.ScaleType.CENTER
                background = createRoundedBg(softBgColor, 100f)
                setPadding(10.dpToPx(), 10.dpToPx(), 10.dpToPx(), 10.dpToPx())
                layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                    setMargins(0, 0, 14.dpToPx(), 0)
                }
                contentDescription = "Geri dön"
                addBounceEffect()
                setOnClickListener { finishSmoothly() }
            }
            addView(backBtn)

            addView(TextView(context).apply {
                text = title
                textSize = 18f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                gravity = Gravity.CENTER_VERTICAL
                includeFontPadding = false
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            addView(createBrandBadge().apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    38.dpToPx()
                )
            })
        }
    }

    private fun finishSmoothly() {
        // V42: Günlük Kalori ekranındaki gibi sistemin doğal geri dönüş animasyonu korunsun.
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        finishSmoothly()
    }

    private fun showThemedToast(message: String, isError: Boolean = false) {
        val bgColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val accentColor = if (isError) Color.parseColor("#FF5252") else Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")

        val toastContent = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(bgColor, 24f, 2, accentColor)
            setPadding(16.dpToPx(), 12.dpToPx(), 18.dpToPx(), 12.dpToPx())
            elevation = 16f
        }

        toastContent.addView(TextView(this).apply {
            text = if (isError) "!" else "✓"
            textSize = 14f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(if (isError) Color.WHITE else Color.BLACK)
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(28.dpToPx(), 28.dpToPx()).apply {
                setMargins(0, 0, 12.dpToPx(), 0)
            }
        })

        toastContent.addView(TextView(this).apply {
            text = message
            textSize = 13f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
            maxLines = 3
        })

        Toast(this).apply {
            duration = Toast.LENGTH_LONG
            setView(toastContent)
            setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, 96.dpToPx())
            show()
        }
    }

    private fun createBrandBadge(): LinearLayout {
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val badgeBg = Color.parseColor(if (isDarkMode) "#2E260A" else "#FFF4CC")
        val badgeStroke = Color.parseColor(if (isDarkMode) "#6B570F" else "#FFE082")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = createRoundedBg(badgeBg, 100f, 2, badgeStroke)
            setPadding(8.dpToPx(), 0, 12.dpToPx(), 0)

            addView(ImageView(context).apply {
                setImageResource(R.drawable.uygsimge)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createRoundedBg(Color.WHITE, 100f, 2, accentColor)
                clipToOutline = true
                layoutParams = LinearLayout.LayoutParams(34.dpToPx(), 34.dpToPx())
            })

            addView(TextView(context).apply {
                text = "GymBuddy"
                textSize = 11f
                includeFontPadding = false
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = false)
                setPadding(7.dpToPx(), 0, 0, 0)
            })
        }
    }

    private fun View.addBounceEffect() {
        this.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100).start() }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.animate().scaleX(1f).scaleY(1f).setDuration(100).start() }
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
        } catch (e: Exception) {
            val fallbackStyle = when {
                isBold && isItalic -> Typeface.BOLD_ITALIC
                isBold -> Typeface.BOLD
                isItalic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            this.setTypeface(null, fallbackStyle)
        }
    }


    private fun createSectionThemeCard(
        title: String,
        subtitle: String
    ): LinearLayout {
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#E0A900")
        val titleColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subtitleColor = Color.parseColor(if (isDarkMode) "#A9A9AE" else "#6C675A")
        val strokeColor = Color.parseColor(if (isDarkMode) "#4A4428" else "#E6D899")
        val badgeBg = Color.parseColor(if (isDarkMode) "#25210F" else "#FFF8D8")
        val badgeStroke = Color.parseColor(if (isDarkMode) "#665817" else "#D7B92F")

        val gradientColors = if (isDarkMode) {
            intArrayOf(
                Color.parseColor("#302A10"),
                Color.parseColor("#211F17"),
                Color.parseColor("#1C1C1E")
            )
        } else {
            intArrayOf(
                Color.parseColor("#FFF0A8"),
                Color.parseColor("#FFF9DF"),
                Color.parseColor("#FFFFFF")
            )
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                gradientColors
            ).apply {
                cornerRadius = 34f * resources.displayMetrics.density
                setStroke(1.dpToPx(), strokeColor)
            }
            elevation = 8f
            minimumHeight = 96.dpToPx()
            setPadding(22.dpToPx(), 16.dpToPx(), 14.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 18.dpToPx())
            }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )

                addView(TextView(context).apply {
                    text = title
                    textSize = if (title.length > 24) 17f else 20f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(titleColor)
                    includeFontPadding = false
                    maxLines = 2
                    setLineSpacing(0f, 1.0f)
                })

                addView(TextView(context).apply {
                    text = subtitle
                    textSize = 13f
                    setPremiumFont(isBold = false, isItalic = false)
                    setTextColor(subtitleColor)
                    includeFontPadding = false
                    maxLines = 2
                    setPadding(0, 8.dpToPx(), 10.dpToPx(), 0)
                })
            })

            addView(TextView(context).apply {
                text = "GYM\nBUDDY"
                textSize = 9.5f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(badgeBg, 24f, 1.dpToPx(), badgeStroke)
                layoutParams = LinearLayout.LayoutParams(
                    66.dpToPx(),
                    58.dpToPx()
                ).apply {
                    setMargins(10.dpToPx(), 0, 0, 0)
                }
            })
        }
    }

    private fun createRoundedBg(color: Int, radiusDp: Float, strokeWidth: Int = 0, strokeColor: Int = Color.TRANSPARENT): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density; if (strokeWidth > 0) setStroke(strokeWidth, strokeColor) }
    }
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}