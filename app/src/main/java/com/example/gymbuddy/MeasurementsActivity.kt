package com.example.gymbuddy

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

class MeasurementsActivity : AppCompatActivity() {

    private data class BodyMeasurement(
        val id: String,
        val dateKey: String,
        val weight: Double?,
        val bodyFat: Double?,
        val waist: Double?,
        val chest: Double?,
        val hip: Double?,
        val neck: Double?,
        val rightArm: Double?,
        val leftArm: Double?,
        val rightThigh: Double?,
        val leftThigh: Double?,
        val rightCalf: Double?,
        val leftCalf: Double?
    )

    private data class MeasurementField(
        val key: String,
        val label: String,
        val unit: String,
        val value: Double?
    )

    private var isDarkMode = true
    private lateinit var contentHost: FrameLayout

    private val prefName = "GymBuddyHafiza"
    private val measurementsKey = "BODY_MEASUREMENTS_V1"
    private val trLocale = Locale("tr", "TR")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        isDarkMode = getSharedPreferences(prefName, Context.MODE_PRIVATE)
            .getBoolean("IS_DARK_MODE", true)

        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        window.statusBarColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        window.navigationBarColor = bgColor

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        root.addView(createPageToolbar())

        contentHost = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        root.addView(contentHost)

        setContentView(root)
        renderScreen()
    }

    private fun renderScreen() {
        contentHost.removeAllViews()

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dpToPx(), 18.dpToPx(), 20.dpToPx(), 48.dpToPx())
        }
        scrollView.addView(content)

        val measurements = loadMeasurements()
        content.addView(createHeroCard(measurements))
        content.addView(createNewMeasurementButton())

        content.addView(TextView(this).apply {
            text = "ÖLÇÜM GEÇMİŞİ"
            textSize = 12f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(appAccentColor())
            includeFontPadding = false
            setPadding(2.dpToPx(), 24.dpToPx(), 0, 12.dpToPx())
        })

        if (measurements.isEmpty()) {
            content.addView(createEmptyStateCard())
        } else {
            measurements.forEachIndexed { index, measurement ->
                val olderMeasurement = measurements.getOrNull(index + 1)
                content.addView(createHistoryCard(measurement, olderMeasurement))
            }
        }

        contentHost.addView(scrollView)
    }

    private fun createHeroCard(measurements: List<BodyMeasurement>): LinearLayout {
        val latest = measurements.firstOrNull()
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#9A9AA0" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#5B4A12" else "#E4C354")
        val innerColor = Color.parseColor(if (isDarkMode) "#272312" else "#FFF9E7")
        val accentColor = appAccentColor()

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 34f, 2, strokeColor)
            elevation = 12f
            setPadding(20.dpToPx(), 19.dpToPx(), 20.dpToPx(), 20.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 14.dpToPx()) }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL

                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )

                    addView(TextView(context).apply {
                        text = "Vücut Ölçümleri"
                        textSize = 24f
                        setPremiumFont(isBold = true, isItalic = true)
                        setTextColor(textColor)
                        includeFontPadding = false
                    })

                    addView(TextView(context).apply {
                        text = if (latest == null) {
                            "İlk kaydını ekleyerek değişimini takip etmeye başla."
                        } else {
                            "Son kayıt • ${formatDisplayDate(latest.dateKey)}"
                        }
                        textSize = 12.5f
                        setPremiumFont(false, false)
                        setTextColor(subTextColor)
                        setPadding(0, 6.dpToPx(), 0, 0)
                    })
                })

                addView(TextView(context).apply {
                    text = measurements.size.toString()
                    textSize = 17f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(Color.BLACK)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    background = createRoundedBg(accentColor, 100f)
                    layoutParams = LinearLayout.LayoutParams(46.dpToPx(), 46.dpToPx())
                })
            })

            if (latest != null) {
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = createRoundedBg(innerColor, 26f, 1, strokeColor)
                    setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 14.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 17.dpToPx(), 0, 0) }

                    val firstRow = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                    }
                    firstRow.addView(createHeroMetric("KİLO", formatMetric(latest.weight, "kg")).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        ).apply { setMargins(0, 0, 6.dpToPx(), 0) }
                    })
                    firstRow.addView(createHeroMetric("YAĞ ORANI", formatMetric(latest.bodyFat, "%")).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        ).apply { setMargins(6.dpToPx(), 0, 0, 0) }
                    })
                    addView(firstRow)

                    val secondRow = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(0, 12.dpToPx(), 0, 0)
                    }
                    secondRow.addView(createHeroMetric("BEL", formatMetric(latest.waist, "cm")).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        ).apply { setMargins(0, 0, 6.dpToPx(), 0) }
                    })
                    secondRow.addView(createHeroMetric("KALÇA", formatMetric(latest.hip, "cm")).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        ).apply { setMargins(6.dpToPx(), 0, 0, 0) }
                    })
                    addView(secondRow)
                })
            }
        }
    }

    private fun createHeroMetric(label: String, value: String): LinearLayout {
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A8A8AD" else "#6C757D")

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            addView(TextView(context).apply {
                text = label
                textSize = 9.5f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(subTextColor)
                includeFontPadding = false
            })

            addView(TextView(context).apply {
                text = value
                textSize = 17f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                includeFontPadding = false
                setPadding(0, 5.dpToPx(), 0, 0)
            })
        }
    }

    private fun createNewMeasurementButton(): TextView {
        return TextView(this).apply {
            text = "+  YENİ ÖLÇÜM KAYDET"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            includeFontPadding = false
            background = createRoundedBg(appAccentColor(), 100f)
            setPadding(18.dpToPx(), 16.dpToPx(), 18.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            addBounceEffect()
            setOnClickListener { showMeasurementEditor(null) }
        }
    }

    private fun createEmptyStateCard(): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#343436" else "#E5E5EA")
        val accentColor = appAccentColor()

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = createRoundedBg(cardColor, 30f, 2, strokeColor)
            setPadding(22.dpToPx(), 28.dpToPx(), 22.dpToPx(), 28.dpToPx())

            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_measurements)
                setColorFilter(accentColor)
                background = createRoundedBg(
                    Color.parseColor(if (isDarkMode) "#332A14" else "#FFF8E1"),
                    100f
                )
                setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 14.dpToPx())
                layoutParams = LinearLayout.LayoutParams(54.dpToPx(), 54.dpToPx())
            })

            addView(TextView(context).apply {
                text = "Henüz ölçüm kaydı yok"
                textSize = 17f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                setPadding(0, 14.dpToPx(), 0, 0)
            })

            addView(TextView(context).apply {
                text = "Tüm alanları doldurmak zorunda değilsin. Ölçtüğün değerleri girmen yeterli."
                textSize = 12f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                gravity = Gravity.CENTER
                setLineSpacing(0f, 1.2f)
                setPadding(8.dpToPx(), 7.dpToPx(), 8.dpToPx(), 0)
            })
        }
    }

    private fun createHistoryCard(
        measurement: BodyMeasurement,
        olderMeasurement: BodyMeasurement?
    ): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#9A9AA0" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#343436" else "#E5E5EA")
        val accentColor = appAccentColor()

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 30f, 2, strokeColor)
            elevation = 7f
            setPadding(18.dpToPx(), 17.dpToPx(), 18.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 14.dpToPx()) }
            addBounceEffect()
            setOnClickListener { showMeasurementDetails(measurement) }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL

                addView(TextView(context).apply {
                    text = formatDayNumber(measurement.dateKey)
                    textSize = 16f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(Color.BLACK)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    background = createRoundedBg(accentColor, 18f)
                    layoutParams = LinearLayout.LayoutParams(46.dpToPx(), 46.dpToPx()).apply {
                        setMargins(0, 0, 13.dpToPx(), 0)
                    }
                })

                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )

                    addView(TextView(context).apply {
                        text = formatMonthYear(measurement.dateKey)
                        textSize = 16.5f
                        setPremiumFont(isBold = true, isItalic = false)
                        setTextColor(textColor)
                        includeFontPadding = false
                    })

                    addView(TextView(context).apply {
                        text = buildHistorySummary(measurement)
                        textSize = 11.8f
                        setPremiumFont(false, false)
                        setTextColor(subTextColor)
                        maxLines = 2
                        setPadding(0, 5.dpToPx(), 8.dpToPx(), 0)
                    })
                })

                addView(createCircularArrowIcon(
                    iconColor = subTextColor,
                    backgroundColor = softColor,
                    forward = true,
                    sizeDp = 38,
                    paddingDp = 10,
                    strokeColor = strokeColor
                ))
            })

            val changes = buildChangeLabels(measurement, olderMeasurement)
            if (changes.isNotEmpty()) {
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(59.dpToPx(), 12.dpToPx(), 0, 0)

                    changes.take(3).forEach { change ->
                        addView(TextView(context).apply {
                            text = change
                            textSize = 9.8f
                            setPremiumFont(isBold = true, isItalic = false)
                            setTextColor(accentColor)
                            gravity = Gravity.CENTER
                            background = createRoundedBg(softColor, 100f, 1, strokeColor)
                            setPadding(9.dpToPx(), 5.dpToPx(), 9.dpToPx(), 5.dpToPx())
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply { setMargins(0, 0, 7.dpToPx(), 0) }
                        })
                    }
                })
            }
        }
    }

    private fun showMeasurementDetails(measurement: BodyMeasurement) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A6" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val accentColor = appAccentColor()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f, 2, strokeColor)
            setPadding(20.dpToPx(), 20.dpToPx(), 20.dpToPx(), 18.dpToPx())
        }
        val dialog = AlertDialog.Builder(this).setView(content).create()

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 15.dpToPx())

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )

                addView(TextView(context).apply {
                    text = "Ölçüm Detayı"
                    textSize = 22f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                })

                addView(TextView(context).apply {
                    text = formatDisplayDate(measurement.dateKey)
                    textSize = 12.5f
                    setPremiumFont(false, false)
                    setTextColor(accentColor)
                    setPadding(0, 5.dpToPx(), 0, 0)
                })
            })

            addView(TextView(context).apply {
                text = "×"
                textSize = 23f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(subTextColor)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(softBg, 100f, 1, strokeColor)
                layoutParams = LinearLayout.LayoutParams(40.dpToPx(), 40.dpToPx())
                addBounceEffect()
                setOnClickListener { dialog.dismiss() }
            })
        })

        val details = measurementFields(measurement).filter { it.value != null }
        val detailsScroll = ScrollView(this).apply {
            isFillViewport = false
        }
        val detailsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        detailsScroll.addView(detailsContainer)

        details.forEach { field ->
            detailsContainer.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = createRoundedBg(softBg, 22f, 1, strokeColor)
                setPadding(14.dpToPx(), 12.dpToPx(), 14.dpToPx(), 12.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 8.dpToPx()) }

                addView(TextView(context).apply {
                    text = field.label
                    textSize = 12.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(subTextColor)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                })

                addView(TextView(context).apply {
                    text = formatMetric(field.value, field.unit)
                    textSize = 14f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                })
            })
        }

        content.addView(detailsScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10.dpToPx(), 0, 0)

            addView(TextView(context).apply {
                text = "SİL"
                textSize = 13f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.parseColor("#FF6B6B"))
                gravity = Gravity.CENTER
                background = createRoundedBg(softBg, 100f, 1, strokeColor)
                setPadding(14.dpToPx(), 13.dpToPx(), 14.dpToPx(), 13.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    0.38f
                ).apply { setMargins(0, 0, 8.dpToPx(), 0) }
                addBounceEffect()
                setOnClickListener {
                    dialog.dismiss()
                    confirmDeleteMeasurement(measurement)
                }
            })

            addView(TextView(context).apply {
                text = "DÜZENLE"
                textSize = 13f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                background = createRoundedBg(accentColor, 100f)
                setPadding(14.dpToPx(), 13.dpToPx(), 14.dpToPx(), 13.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    0.62f
                )
                addBounceEffect()
                setOnClickListener {
                    dialog.dismiss()
                    showMeasurementEditor(measurement)
                }
            })
        })

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            dialog.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.94f).toInt(),
                (resources.displayMetrics.heightPixels * 0.86f).toInt()
            )
        }
        dialog.show()
    }

    private fun showMeasurementEditor(existing: BodyMeasurement?) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val inputBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A6" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val accentColor = appAccentColor()

        val outer = FrameLayout(this)
        val scrollView = ScrollView(this).apply {
            isFillViewport = true
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f, 2, strokeColor)
            setPadding(20.dpToPx(), 20.dpToPx(), 20.dpToPx(), 18.dpToPx())
        }
        scrollView.addView(content)
        outer.addView(scrollView)

        val dialog = AlertDialog.Builder(this).setView(outer).create()

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 16.dpToPx())

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )

                addView(TextView(context).apply {
                    text = if (existing == null) "Yeni Ölçüm" else "Ölçümü Düzenle"
                    textSize = 22f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                })

                addView(TextView(context).apply {
                    text = "Sadece ölçtüğün alanları doldurabilirsin."
                    textSize = 12f
                    setPremiumFont(false, false)
                    setTextColor(subTextColor)
                    setPadding(0, 5.dpToPx(), 0, 0)
                })
            })

            addView(TextView(context).apply {
                text = "×"
                textSize = 23f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(subTextColor)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(inputBg, 100f, 1, strokeColor)
                layoutParams = LinearLayout.LayoutParams(40.dpToPx(), 40.dpToPx())
                addBounceEffect()
                setOnClickListener { dialog.dismiss() }
            })
        })

        var selectedDateKey = existing?.dateKey ?: todayDateKey()

        val dateButton = TextView(this).apply {
            text = formatDisplayDate(selectedDateKey)
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(inputBg, 24f, 1, strokeColor)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 14.dpToPx()) }
            addBounceEffect()
            setOnClickListener {
                val calendar = calendarFromDateKey(selectedDateKey)
                DatePickerDialog(
                    this@MeasurementsActivity,
                    { _, year, month, dayOfMonth ->
                        selectedDateKey = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            dayOfMonth
                        )
                        text = formatDisplayDate(selectedDateKey)
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
        }

        content.addView(TextView(this).apply {
            text = "ÖLÇÜM TARİHİ"
            textSize = 10.5f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            includeFontPadding = false
            setPadding(2.dpToPx(), 0, 0, 7.dpToPx())
        })
        content.addView(dateButton)

        val inputs = linkedMapOf<String, EditText>()
        val fieldDefinitions = measurementFields(existing)

        fieldDefinitions.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 10.dpToPx()) }
            }

            pair.forEachIndexed { index, field ->
                val inputCard = createMeasurementInput(field, inputs).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        if (index == 0) {
                            setMargins(0, 0, 5.dpToPx(), 0)
                        } else {
                            setMargins(5.dpToPx(), 0, 0, 0)
                        }
                    }
                }
                row.addView(inputCard)
            }

            if (pair.size == 1) {
                row.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        1.dpToPx(),
                        1f
                    ).apply { setMargins(5.dpToPx(), 0, 0, 0) }
                })
            }

            content.addView(row)
        }

        content.addView(TextView(this).apply {
            text = if (existing == null) "ÖLÇÜMÜ KAYDET" else "DEĞİŞİKLİKLERİ KAYDET"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(16.dpToPx(), 15.dpToPx(), 16.dpToPx(), 15.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 8.dpToPx(), 0, 0) }
            addBounceEffect()
            setOnClickListener {
                val values = inputs.mapValues { (_, editText) ->
                    parseMeasurementValue(editText.text.toString())
                }

                if (values.values.all { it == null }) {
                    showThemedToast("En az bir ölçüm değeri gir.", isError = true)
                    return@setOnClickListener
                }

                if ((values["bodyFat"] ?: 0.0) > 100.0) {
                    showThemedToast("Yağ oranı 100'den büyük olamaz.", isError = true)
                    return@setOnClickListener
                }

                if (values.values.filterNotNull().any { it <= 0.0 }) {
                    showThemedToast("Ölçüm değerleri sıfırdan büyük olmalı.", isError = true)
                    return@setOnClickListener
                }

                val measurement = BodyMeasurement(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    dateKey = selectedDateKey,
                    weight = values["weight"],
                    bodyFat = values["bodyFat"],
                    waist = values["waist"],
                    chest = values["chest"],
                    hip = values["hip"],
                    neck = values["neck"],
                    rightArm = values["rightArm"],
                    leftArm = values["leftArm"],
                    rightThigh = values["rightThigh"],
                    leftThigh = values["leftThigh"],
                    rightCalf = values["rightCalf"],
                    leftCalf = values["leftCalf"]
                )

                val allMeasurements = loadMeasurements().toMutableList()
                val existingIndex = allMeasurements.indexOfFirst { it.id == measurement.id }

                if (existingIndex >= 0) {
                    allMeasurements[existingIndex] = measurement
                } else {
                    allMeasurements.add(measurement)
                }

                saveMeasurements(allMeasurements)
                dialog.dismiss()
                renderScreen()
                showThemedToast(
                    if (existing == null) "Ölçüm kaydedildi." else "Ölçüm güncellendi."
                )
            }
        })

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            dialog.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.95f).toInt(),
                (resources.displayMetrics.heightPixels * 0.91f).toInt()
            )
        }
        dialog.show()
    }

    private fun createMeasurementInput(
        field: MeasurementField,
        inputs: MutableMap<String, EditText>
    ): LinearLayout {
        val inputBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A6" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            addView(TextView(context).apply {
                text = field.label.uppercase(trLocale)
                textSize = 9.5f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(subTextColor)
                includeFontPadding = false
                setPadding(2.dpToPx(), 0, 0, 6.dpToPx())
            })

            val editText = EditText(context).apply {
                hint = field.unit
                setText(field.value?.let { formatNumber(it) }.orEmpty())
                textSize = 14f
                setSingleLine(true)
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setTextColor(textColor)
                setHintTextColor(subTextColor)
                setPremiumFont(isBold = true, isItalic = false)
                background = createRoundedBg(inputBg, 22f, 1, strokeColor)
                setPadding(13.dpToPx(), 12.dpToPx(), 13.dpToPx(), 12.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            inputs[field.key] = editText
            addView(editText)
        }
    }

    private fun confirmDeleteMeasurement(measurement: BodyMeasurement) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A6" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 32f, 2, strokeColor)
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 18.dpToPx())
        }
        val dialog = AlertDialog.Builder(this).setView(content).create()

        content.addView(TextView(this).apply {
            text = "Ölçüm silinsin mi?"
            textSize = 21f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
        })

        content.addView(TextView(this).apply {
            text = "${formatDisplayDate(measurement.dateKey)} tarihli kayıt kalıcı olarak silinecek."
            textSize = 12.5f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setLineSpacing(0f, 1.22f)
            setPadding(0, 8.dpToPx(), 0, 18.dpToPx())
        })

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL

            addView(TextView(context).apply {
                text = "VAZGEÇ"
                textSize = 13f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                background = createRoundedBg(softBg, 100f, 1, strokeColor)
                setPadding(12.dpToPx(), 13.dpToPx(), 12.dpToPx(), 13.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { setMargins(0, 0, 6.dpToPx(), 0) }
                addBounceEffect()
                setOnClickListener { dialog.dismiss() }
            })

            addView(TextView(context).apply {
                text = "SİL"
                textSize = 13f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = createRoundedBg(Color.parseColor("#FF5252"), 100f)
                setPadding(12.dpToPx(), 13.dpToPx(), 12.dpToPx(), 13.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { setMargins(6.dpToPx(), 0, 0, 0) }
                addBounceEffect()
                setOnClickListener {
                    val updated = loadMeasurements().filterNot { it.id == measurement.id }
                    saveMeasurements(updated)
                    dialog.dismiss()
                    renderScreen()
                    showThemedToast("Ölçüm silindi.")
                }
            })
        })

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            dialog.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.92f).toInt(),
                WindowManager.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.show()
    }

    private fun measurementFields(measurement: BodyMeasurement?): List<MeasurementField> {
        return listOf(
            MeasurementField("weight", "Kilo", "kg", measurement?.weight),
            MeasurementField("bodyFat", "Yağ Oranı", "%", measurement?.bodyFat),
            MeasurementField("waist", "Bel", "cm", measurement?.waist),
            MeasurementField("chest", "Göğüs", "cm", measurement?.chest),
            MeasurementField("hip", "Kalça", "cm", measurement?.hip),
            MeasurementField("neck", "Boyun", "cm", measurement?.neck),
            MeasurementField("rightArm", "Sağ Kol", "cm", measurement?.rightArm),
            MeasurementField("leftArm", "Sol Kol", "cm", measurement?.leftArm),
            MeasurementField("rightThigh", "Sağ Bacak", "cm", measurement?.rightThigh),
            MeasurementField("leftThigh", "Sol Bacak", "cm", measurement?.leftThigh),
            MeasurementField("rightCalf", "Sağ Baldır", "cm", measurement?.rightCalf),
            MeasurementField("leftCalf", "Sol Baldır", "cm", measurement?.leftCalf)
        )
    }

    private fun buildHistorySummary(measurement: BodyMeasurement): String {
        val values = listOfNotNull(
            measurement.weight?.let { "Kilo ${formatMetric(it, "kg")}" },
            measurement.bodyFat?.let { "Yağ ${formatMetric(it, "%")}" },
            measurement.waist?.let { "Bel ${formatMetric(it, "cm")}" },
            measurement.rightArm?.let { "Sağ kol ${formatMetric(it, "cm")}" }
        )
        return if (values.isEmpty()) "Kayıtlı ölçümleri görüntüle" else values.take(3).joinToString("  •  ")
    }

    private fun buildChangeLabels(
        current: BodyMeasurement,
        older: BodyMeasurement?
    ): List<String> {
        if (older == null) return emptyList()

        val changes = mutableListOf<String>()

        fun addChange(label: String, currentValue: Double?, olderValue: Double?, unit: String) {
            if (currentValue == null || olderValue == null) return
            val difference = currentValue - olderValue
            if (abs(difference) < 0.05) return
            val sign = if (difference > 0) "+" else ""
            changes.add("$label $sign${formatNumber(difference)} $unit")
        }

        addChange("Kilo", current.weight, older.weight, "kg")
        addChange("Yağ", current.bodyFat, older.bodyFat, "%")
        addChange("Bel", current.waist, older.waist, "cm")
        addChange("Kol", averageOf(current.rightArm, current.leftArm), averageOf(older.rightArm, older.leftArm), "cm")

        return changes
    }

    private fun averageOf(first: Double?, second: Double?): Double? {
        return when {
            first != null && second != null -> (first + second) / 2.0
            first != null -> first
            else -> second
        }
    }

    private fun loadMeasurements(): List<BodyMeasurement> {
        val raw = getSharedPreferences(prefName, Context.MODE_PRIVATE)
            .getString(measurementsKey, "[]")
            .orEmpty()

        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<BodyMeasurement>()

            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue

                fun number(key: String): Double? {
                    if (!item.has(key) || item.isNull(key)) return null
                    return item.optDouble(key).takeUnless { it.isNaN() }
                }

                result.add(
                    BodyMeasurement(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        dateKey = item.optString("dateKey").ifBlank { todayDateKey() },
                        weight = number("weight"),
                        bodyFat = number("bodyFat"),
                        waist = number("waist"),
                        chest = number("chest"),
                        hip = number("hip"),
                        neck = number("neck"),
                        rightArm = number("rightArm"),
                        leftArm = number("leftArm"),
                        rightThigh = number("rightThigh"),
                        leftThigh = number("leftThigh"),
                        rightCalf = number("rightCalf"),
                        leftCalf = number("leftCalf")
                    )
                )
            }

            result.sortedWith(
                compareByDescending<BodyMeasurement> { it.dateKey }
                    .thenByDescending { it.id }
            )
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveMeasurements(measurements: List<BodyMeasurement>) {
        val array = JSONArray()

        measurements.sortedWith(
            compareByDescending<BodyMeasurement> { it.dateKey }
                .thenByDescending { it.id }
        ).forEach { measurement ->
            val item = JSONObject()
            item.put("id", measurement.id)
            item.put("dateKey", measurement.dateKey)

            fun putNumber(key: String, value: Double?) {
                if (value != null) item.put(key, value)
            }

            putNumber("weight", measurement.weight)
            putNumber("bodyFat", measurement.bodyFat)
            putNumber("waist", measurement.waist)
            putNumber("chest", measurement.chest)
            putNumber("hip", measurement.hip)
            putNumber("neck", measurement.neck)
            putNumber("rightArm", measurement.rightArm)
            putNumber("leftArm", measurement.leftArm)
            putNumber("rightThigh", measurement.rightThigh)
            putNumber("leftThigh", measurement.leftThigh)
            putNumber("rightCalf", measurement.rightCalf)
            putNumber("leftCalf", measurement.leftCalf)

            array.put(item)
        }

        getSharedPreferences(prefName, Context.MODE_PRIVATE)
            .edit()
            .putString(measurementsKey, array.toString())
            .apply()
    }

    private fun parseMeasurementValue(raw: String): Double? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isBlank()) return null
        return normalized.toDoubleOrNull()
    }

    private fun todayDateKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    }

    private fun calendarFromDateKey(dateKey: String): Calendar {
        return Calendar.getInstance().apply {
            time = try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey)
                    ?: Calendar.getInstance().time
            } catch (_: Exception) {
                Calendar.getInstance().time
            }
        }
    }

    private fun formatDisplayDate(dateKey: String): String {
        val date = calendarFromDateKey(dateKey).time
        return SimpleDateFormat("d MMMM yyyy", trLocale).format(date)
    }

    private fun formatDayNumber(dateKey: String): String {
        return SimpleDateFormat("dd", trLocale).format(calendarFromDateKey(dateKey).time)
    }

    private fun formatMonthYear(dateKey: String): String {
        val value = SimpleDateFormat("MMMM yyyy", trLocale).format(calendarFromDateKey(dateKey).time)
        return value.replaceFirstChar { if (it.isLowerCase()) it.titlecase(trLocale) else it.toString() }
    }

    private fun formatMetric(value: Double?, unit: String): String {
        return if (value == null) "—" else "${formatNumber(value)} $unit"
    }

    private fun formatNumber(value: Double): String {
        val rounded = String.format(Locale.US, "%.1f", value)
        return if (rounded.endsWith(".0")) rounded.dropLast(2) else rounded
    }

    private fun createPageToolbar(): LinearLayout {
        val barColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val strokeColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")
        val softBgColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(barColor, 0f, 1, strokeColor)
            setPadding(20.dpToPx(), 24.dpToPx(), 20.dpToPx(), 14.dpToPx())
            elevation = 8f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            addView(createCircularArrowIcon(
                iconColor = textColor,
                backgroundColor = softBgColor,
                forward = false,
                sizeDp = 42,
                paddingDp = 10,
                strokeColor = strokeColor
            ).apply {
                layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                    setMargins(0, 0, 14.dpToPx(), 0)
                }
                contentDescription = "Geri dön"
                addBounceEffect()
                setOnClickListener { finish() }
            })

            addView(TextView(context).apply {
                text = "Ölçümler"
                textSize = 18f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                gravity = Gravity.CENTER_VERTICAL
                includeFontPadding = false
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            })

            addView(createBrandBadge().apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    38.dpToPx()
                )
            })
        }
    }

    private fun createBrandBadge(): LinearLayout {
        val accentColor = appAccentColor()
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
                textSize = 10.5f
                includeFontPadding = false
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = false)
                setPadding(7.dpToPx(), 0, 0, 0)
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

    private fun showThemedToast(message: String, isError: Boolean = false) {
        val bgColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val accentColor = if (isError) Color.parseColor("#FF5252") else appAccentColor()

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

    private fun View.addBounceEffect() {
        setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start()
                }
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                }
            }
            false
        }
    }

    private fun TextView.setPremiumFont(
        isBold: Boolean = false,
        isItalic: Boolean = false
    ) {
        try {
            val fontRes = when {
                isBold && isItalic -> R.font.poppinsbolditalic
                isBold -> R.font.poppinsbold
                isItalic -> R.font.poppinsitalic
                else -> R.font.poppinsregular
            }
            typeface = ResourcesCompat.getFont(context, fontRes)
        } catch (_: Exception) {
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
        radius: Float,
        strokeWidth: Int = 0,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = radius
            if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
        }
    }

    private fun appAccentColor(): Int {
        return Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
    }

    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}
