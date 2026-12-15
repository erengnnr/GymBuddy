package com.example.gymbuddy

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import java.util.Locale
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class CalorieCalculatorActivity : AppCompatActivity() {

    private var isDarkMode = true

    private lateinit var genderSpinner: Spinner
    private lateinit var activitySpinner: Spinner
    private lateinit var trainingSpinner: Spinner
    private lateinit var goalSpinner: Spinner

    private lateinit var ageInput: EditText
    private lateinit var heightInput: EditText
    private lateinit var weightInput: EditText
    private lateinit var waistInput: EditText
    private lateinit var neckInput: EditText
    private lateinit var hipInput: EditText

    private lateinit var resultContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        isDarkMode = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .getBoolean("IS_DARK_MODE", true)

        setContentView(buildScreen())
    }

    private fun buildScreen(): View {
        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val inputColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#333333" else "#E5E5EA")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        root.addView(createCalorieToolbar())

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dpToPx(), 24.dpToPx(), 20.dpToPx(), 32.dpToPx())
        }

        scrollView.addView(content)
        root.addView(scrollView)

        content.addView(
            createSectionThemeCard(
                title = "GÜNLÜK KALORİ İHTİYACI",
                subtitle = "Vücut ölçülerine ve hedefine göre günlük kalori hedefini hesapla"
            )
        )

        val formCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 34f, 2, strokeColor)
            elevation = 10f
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 18.dpToPx()) }
        }

        formCard.addView(sectionTitle("Vücut Bilgileri", textColor, accentColor))

        genderSpinner = createSpinner(listOf("Erkek", "Kadın"), inputColor, textColor)
        activitySpinner = createSpinner(
            listOf(
                "Düşük aktif",
                "Orta aktif",
                "Aktif",
                "Çok aktif"
            ), inputColor, textColor
        )
        trainingSpinner = createSpinner(
            listOf(
                "Yeni başladım",
                "Düzenli spor yapıyorum",
                "İleri seviye"
            ), inputColor, textColor
        )
        goalSpinner = createSpinner(
            listOf(
                "Kilo koruma",
                "Yağ yakımı",
                "Kas kazanımı"
            ), inputColor, textColor
        )

        formCard.addView(createLabel("Cinsiyet", subTextColor))
        formCard.addView(genderSpinner)

        formCard.addView(createInputGrid(
            listOf(
                InputSpec("Yaş", "Örn: 22") { ageInput = it },
                InputSpec("Boy (cm)", "Örn: 178") { heightInput = it },
                InputSpec("Kilo (kg)", "Örn: 75") { weightInput = it }
            ), inputColor, textColor, subTextColor, accentColor
        ))

        formCard.addView(createSpacer(8))
        formCard.addView(sectionTitle("Bel / Boyun / Kalça Ölçümü", textColor, accentColor))
        formCard.addView(TextView(this).apply {
            text = "Yağ oranını daha gerçekçi tahmin etmek için mezura ölçülerini cm olarak gir. Kalça ölçüsü özellikle kadın hesaplamasında kullanılır."
            textSize = 12f
            setTextColor(subTextColor)
            setPremiumFont()
            setLineSpacing(0f, 1.25f)
            setPadding(0, 0, 0, 14.dpToPx())
        })

        formCard.addView(createInputGrid(
            listOf(
                InputSpec("Bel (cm)", "Örn: 82") { waistInput = it },
                InputSpec("Boyun (cm)", "Örn: 38") { neckInput = it },
                InputSpec("Kalça (cm)", "Opsiyonel") { hipInput = it }
            ), inputColor, textColor, subTextColor, accentColor
        ))

        formCard.addView(createSpacer(8))
        formCard.addView(sectionTitle("Aktivite ve Hedef", textColor, accentColor))
        formCard.addView(createLabel("Günlük aktivite", subTextColor))
        formCard.addView(activitySpinner)
        formCard.addView(createLabel("Spor geçmişi", subTextColor))
        formCard.addView(trainingSpinner)
        formCard.addView(createLabel("Hedef", subTextColor))
        formCard.addView(goalSpinner)

        val calculateButton = TextView(this).apply {
            text = "Hesapla"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            setPremiumFont(isBold = true)
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                58.dpToPx()
            ).apply { setMargins(0, 24.dpToPx(), 0, 0) }
            elevation = 12f
            addBounceEffect()
            setOnClickListener { calculateAndRenderResult() }
        }

        formCard.addView(calculateButton)
        content.addView(formCard)

        resultContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(resultContainer)

        // Sonuç alanı sadece hesaplama sonrası dolar.

        return root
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
                    maxLines = 3
                    setLineSpacing(0f, 1.12f)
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
                background = createRoundedBg(
                    badgeBg,
                    24f,
                    1.dpToPx(),
                    badgeStroke
                )
                layoutParams = LinearLayout.LayoutParams(
                    66.dpToPx(),
                    58.dpToPx()
                ).apply {
                    setMargins(10.dpToPx(), 0, 0, 0)
                }
            })
        }
    }


    private fun createCalorieToolbar(): LinearLayout {
        val barColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val strokeColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")
        val softBgColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24.dpToPx(), 28.dpToPx(), 24.dpToPx(), 14.dpToPx())
            elevation = 8f
            background = createRoundedBg(barColor, 0f, 1, strokeColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            addView(createCircularArrowIcon(textColor, softBgColor).apply {
                contentDescription = "Geri dön"
                layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                    setMargins(0, 0, 14.dpToPx(), 0)
                }
                addBounceEffect()
                setOnClickListener { finish() }
            })

            addView(TextView(context).apply {
                text = "Günlük Kalori"
                textSize = 18f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                gravity = Gravity.CENTER_VERTICAL
                includeFontPadding = false
                setSingleLine(true)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            })

            addView(createBrandBadge(compact = false).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    38.dpToPx()
                )
            })
        }
    }

    private fun createCircularArrowIcon(
        iconColor: Int,
        backgroundColor: Int,
        forward: Boolean = false,
        sizeDp: Int = 42,
        paddingDp: Int = 10,
        strokeColor: Int = Color.TRANSPARENT
    ): ImageView {
        return ImageView(this).apply {
            setImageResource(R.drawable.ic_back)
            setColorFilter(iconColor)
            rotation = if (forward) 180f else 0f
            scaleType = ImageView.ScaleType.CENTER
            background = createRoundedBg(
                backgroundColor,
                100f,
                if (strokeColor == Color.TRANSPARENT) 0 else 1,
                strokeColor
            )
            setPadding(
                paddingDp.dpToPx(),
                paddingDp.dpToPx(),
                paddingDp.dpToPx(),
                paddingDp.dpToPx()
            )
            layoutParams = LinearLayout.LayoutParams(sizeDp.dpToPx(), sizeDp.dpToPx())
        }
    }

    private fun createBrandBadge(compact: Boolean = false): LinearLayout {
        val accentColor = appAccentColor()
        val badgeBg = Color.parseColor(if (isDarkMode) "#2E260A" else "#FFF4CC")
        val badgeStroke = Color.parseColor(if (isDarkMode) "#6B570F" else "#FFE082")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = createRoundedBg(badgeBg, 100f, 2, badgeStroke)
            setPadding(7.dpToPx(), 0, if (compact) 8.dpToPx() else 10.dpToPx(), 0)

            addView(ImageView(context).apply {
                setImageResource(R.drawable.uygsimge)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createRoundedBg(Color.WHITE, 100f, 2, accentColor)
                clipToOutline = true
                layoutParams = LinearLayout.LayoutParams(32.dpToPx(), 32.dpToPx())
            })

            if (!compact) {
                addView(TextView(context).apply {
                    text = "GymBuddy"
                    textSize = 10.5f
                    includeFontPadding = false
                    setTextColor(textColor)
                    setPremiumFont(isBold = true, isItalic = false)
                    setPadding(7.dpToPx(), 0, 0, 0)
                })
            }
        }
    }

    private fun appAccentColor(): Int {
        return Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
    }

    private fun calculateAndRenderResult() {
        val age = ageInput.toNumber()
        val height = heightInput.toNumber()
        val weight = weightInput.toNumber()
        val waist = waistInput.toNumber()
        val neck = neckInput.toNumber()
        val hip = hipInput.toNumber()

        if (age == null || height == null || weight == null) {
            Toast.makeText(this, "Yaş, boy ve kilo alanları zorunlu.", Toast.LENGTH_SHORT).show()
            return
        }

        if (age < 12 || age > 90 || height < 120 || height > 230 || weight < 35 || weight > 250) {
            Toast.makeText(this, "Lütfen gerçekçi değerler gir.", Toast.LENGTH_SHORT).show()
            return
        }

        val isFemale = genderSpinner.selectedItem.toString() == "Kadın"
        val activity = activitySpinner.selectedItemPosition
        val training = trainingSpinner.selectedItemPosition
        val goal = goalSpinner.selectedItemPosition

        val bodyFat = estimateBodyFat(
            isFemale = isFemale,
            age = age,
            heightCm = height,
            weightKg = weight,
            waistCm = waist,
            neckCm = neck,
            hipCm = hip,
            activityLevel = activity,
            trainingLevel = training
        )

        val fatMass = weight * bodyFat / 100.0
        val leanMass = weight - fatMass
        val estimatedMuscleMass = leanMass * when (training) {
            0 -> 0.48
            1 -> 0.52
            else -> 0.55
        }

        val bmr = if (isFemale) {
            10.0 * weight + 6.25 * height - 5.0 * age - 161.0
        } else {
            10.0 * weight + 6.25 * height - 5.0 * age + 5.0
        }

        val activityMultiplier = when (activity) {
            0 -> 1.35
            1 -> 1.50
            2 -> 1.68
            else -> 1.82
        }

        val trainingBonus = when (training) {
            0 -> 0.00
            1 -> 0.04
            else -> 0.07
        }

        val tdee = bmr * (activityMultiplier + trainingBonus)
        val targetCalories = when (goal) {
            1 -> tdee * 0.85
            2 -> tdee * 1.10
            else -> tdee
        }

        renderResult(
            bodyFat = bodyFat,
            fatMass = fatMass,
            leanMass = leanMass,
            muscleMass = estimatedMuscleMass,
            bmr = bmr,
            tdee = tdee,
            targetCalories = targetCalories,
            goal = goal
        )
    }

    private fun estimateBodyFat(
        isFemale: Boolean,
        age: Double,
        heightCm: Double,
        weightKg: Double,
        waistCm: Double?,
        neckCm: Double?,
        hipCm: Double?,
        activityLevel: Int,
        trainingLevel: Int
    ): Double {
        val bmi = weightKg / (heightCm / 100.0).pow(2.0)

        val bmiBased = 1.20 * bmi + 0.23 * age - if (isFemale) 5.4 else 16.2

        val measurementBased = if (!isFemale && waistCm != null && neckCm != null && waistCm > neckCm && heightCm > 0) {
            495.0 / (1.0324 - 0.19077 * log10(waistCm - neckCm) + 0.15456 * log10(heightCm)) - 450.0
        } else if (isFemale && waistCm != null && neckCm != null && hipCm != null && waistCm + hipCm > neckCm && heightCm > 0) {
            495.0 / (1.29579 - 0.35004 * log10(waistCm + hipCm - neckCm) + 0.22100 * log10(heightCm)) - 450.0
        } else {
            null
        }

        val base = if (measurementBased != null && measurementBased.isFinite()) {
            measurementBased * 0.70 + bmiBased * 0.30
        } else {
            bmiBased
        }

        val activityAdjustment = when (activityLevel) {
            0 -> 1.2
            1 -> 0.0
            2 -> -1.0
            else -> -1.8
        }

        val trainingAdjustment = when (trainingLevel) {
            0 -> 0.8
            1 -> -1.2
            else -> -2.4
        }

        val estimated = base + activityAdjustment + trainingAdjustment
        return if (isFemale) {
            estimated.coerceIn(12.0, 45.0)
        } else {
            estimated.coerceIn(6.0, 38.0)
        }
    }

    private fun renderResult(
        bodyFat: Double,
        fatMass: Double,
        leanMass: Double,
        muscleMass: Double,
        bmr: Double,
        tdee: Double,
        targetCalories: Double,
        goal: Int
    ) {
        resultContainer.removeAllViews()

        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val subCardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#333333" else "#E5E5EA")

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 34f, 2, strokeColor)
            elevation = 12f
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        card.addView(TextView(this).apply {
            text = "Sonuç"
            textSize = 24f
            setTextColor(accentColor)
            setPremiumFont(isBold = true, isItalic = true)
        })

        card.addView(TextView(this).apply {
            text = when (goal) {
                1 -> "Yağ yakımı için önerilen günlük hedef"
                2 -> "Kas kazanımı için önerilen günlük hedef"
                else -> "Kilo koruma için önerilen günlük hedef"
            }
            textSize = 13f
            setTextColor(subTextColor)
            setPremiumFont()
            setPadding(0, 4.dpToPx(), 0, 18.dpToPx())
        })

        val targetCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = createRoundedBg(if (isDarkMode) Color.parseColor("#332A14") else Color.parseColor("#FFF4CC"), 28f, 2, accentColor)
            setPadding(18.dpToPx(), 18.dpToPx(), 18.dpToPx(), 18.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
        }

        targetCard.addView(TextView(this).apply {
            text = "${targetCalories.round()} kcal"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(accentColor)
            setPremiumFont(isBold = true, isItalic = true)
        })

        targetCard.addView(TextView(this).apply {
            text = "günlük kalori hedefi"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(subTextColor)
            setPremiumFont()
        })
        card.addView(targetCard)

        card.addView(createResultGrid(
            subCardColor = subCardColor,
            textColor = textColor,
            subTextColor = subTextColor,
            accentColor = accentColor,
            items = listOf(
                ResultItem("Yağ Oranı", "%${bodyFat.oneDecimal()}"),
                ResultItem("Yağ Kütlesi", "${fatMass.oneDecimal()} kg"),
                ResultItem("Yağsız Kütle", "${leanMass.oneDecimal()} kg"),
                ResultItem("Kas Tahmini", "${muscleMass.oneDecimal()} kg"),
                ResultItem("Bazal Metabolizma", "${bmr.round()} kcal"),
                ResultItem("Bakım Kalorisi", "${tdee.round()} kcal")
            )
        ))

        card.addView(TextView(this).apply {
            text = "Not: Bu hesap tıbbi ölçüm değildir. En iyi sonuç için bel, boyun ve kalça ölçülerini mezurayla gir."
            textSize = 11f
            setTextColor(subTextColor)
            setPremiumFont()
            setLineSpacing(0f, 1.25f)
            setPadding(0, 16.dpToPx(), 0, 0)
        })

        resultContainer.addView(card)
    }

    private fun createResultGrid(
        subCardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int,
        items: List<ResultItem>
    ): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        for (rowItems in items.chunked(2)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 2f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 10.dpToPx()) }
            }

            for (item in rowItems) {
                row.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = createRoundedBg(subCardColor, 24f)
                    setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 14.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply { setMargins(4.dpToPx(), 0, 4.dpToPx(), 0) }

                    addView(TextView(context).apply {
                        text = item.value
                        textSize = 20f
                        setTextColor(accentColor)
                        setPremiumFont(isBold = true)
                    })

                    addView(TextView(context).apply {
                        text = item.label
                        textSize = 11f
                        setTextColor(subTextColor)
                        setPremiumFont()
                        setPadding(0, 4.dpToPx(), 0, 0)
                    })
                })
            }

            if (rowItems.size == 1) {
                row.addView(Space(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                })
            }
            wrapper.addView(row)
        }

        return wrapper
    }

    private data class InputSpec(
        val label: String,
        val hint: String,
        val assign: (EditText) -> Unit
    )

    private data class ResultItem(val label: String, val value: String)

    private fun createInputGrid(
        specs: List<InputSpec>,
        inputColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int
    ): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        for (rowSpecs in specs.chunked(2)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 2f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
            }

            for (spec in rowSpecs) {
                val item = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply { setMargins(4.dpToPx(), 0, 4.dpToPx(), 0) }
                }

                item.addView(createLabel(spec.label, subTextColor))

                val input = EditText(this).apply {
                    hint = spec.hint
                    textSize = 15f
                    setSingleLine(true)
                    inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                    setTextColor(textColor)
                    setHintTextColor(subTextColor)
                    setPremiumFont()
                    background = createRoundedBg(inputColor, 22f, 2, Color.TRANSPARENT)
                    setPadding(14.dpToPx(), 12.dpToPx(), 14.dpToPx(), 12.dpToPx())
                }
                spec.assign(input)
                item.addView(input)
                row.addView(item)
            }

            if (rowSpecs.size == 1) {
                row.addView(Space(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
            }

            wrapper.addView(row)
        }

        return wrapper
    }

    private fun createSpinner(items: List<String>, bgColor: Int, textColor: Int): Spinner {
        val adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                return super.getView(position, convertView, parent).apply {
                    if (this is TextView) {
                        setTextColor(textColor)
                        textSize = 15f
                        setPremiumFont()
                        setPadding(14.dpToPx(), 12.dpToPx(), 14.dpToPx(), 12.dpToPx())
                    }
                }
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                return super.getDropDownView(position, convertView, parent).apply {
                    setBackgroundColor(bgColor)
                    if (this is TextView) {
                        setTextColor(textColor)
                        textSize = 15f
                        setPremiumFont()
                        setPadding(18.dpToPx(), 16.dpToPx(), 18.dpToPx(), 16.dpToPx())
                    }
                }
            }
        }
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        return Spinner(this).apply {
            this.adapter = adapter
            background = createRoundedBg(bgColor, 22f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                54.dpToPx()
            ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
        }
    }

    private fun sectionTitle(title: String, textColor: Int, accentColor: Int): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 14.dpToPx())

            addView(View(context).apply {
                background = createRoundedBg(accentColor, 100f)
                layoutParams = LinearLayout.LayoutParams(5.dpToPx(), 24.dpToPx()).apply {
                    setMargins(0, 0, 10.dpToPx(), 0)
                }
            })

            addView(TextView(context).apply {
                text = title
                textSize = 18f
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = true)
            })
        }
    }

    private fun createLabel(text: String, color: Int): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(color)
            setPremiumFont(isBold = true)
            setPadding(4.dpToPx(), 0, 0, 6.dpToPx())
        }
    }

    private fun createSpacer(heightDp: Int): Space {
        return Space(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, heightDp.dpToPx())
        }
    }

    private fun EditText.toNumber(): Double? {
        val normalized = text.toString().trim().replace(',', '.')
        return normalized.toDoubleOrNull()
    }

    private fun Double.round(): Int = this.toInt().coerceAtLeast(0)

    private fun Double.oneDecimal(): String = String.format(Locale.US, "%.1f", this)

    private fun View.addBounceEffect() {
        this.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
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
            typeface = ResourcesCompat.getFont(context, fontRes)
        } catch (e: Exception) {
            val fallbackStyle = when {
                isBold && isItalic -> Typeface.BOLD_ITALIC
                isBold -> Typeface.BOLD
                isItalic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            setTypeface(null, fallbackStyle)
        }
    }

    private fun createRoundedBg(
        color: Int,
        radiusDp: Float,
        strokeWidth: Int = 0,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp * resources.displayMetrics.density
            if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}
