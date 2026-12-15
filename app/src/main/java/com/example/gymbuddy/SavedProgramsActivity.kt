package com.example.gymbuddy

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat

class SavedProgramsActivity : AppCompatActivity() {

    private var isDarkMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", true)

        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val toolbarColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softCardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#333333" else "#E5E5EA")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val dangerColor = Color.parseColor("#FF5252")

        val savedPrograms = sharedPref
            .getStringSet("KAYITLI_PROGRAMLAR_LISTESI", emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

        val sortedPrograms = savedPrograms
            .filter { it.isNotBlank() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })

        val activeProgramName = sharedPref.getString("AKTIF_KAYITLI_PROGRAM_ADI", "").orEmpty()

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        mainContainer.addView(
            createToolbar(
                toolbarColor = toolbarColor,
                softCardColor = softCardColor,
                textColor = textColor,
                subTextColor = subTextColor,
                accentColor = accentColor
            )
        )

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
            setPadding(20.dpToPx(), 22.dpToPx(), 20.dpToPx(), 36.dpToPx())
        }

        scrollView.addView(content)
        mainContainer.addView(scrollView)

        content.addView(
            createSectionThemeCard(
                title = "RUTİNLER",
                subtitle = "Kaydettiğin programları yönet"
            )
        )

        if (sortedPrograms.isEmpty()) {
            content.addView(
                createEmptyState(
                    cardColor = cardColor,
                    softCardColor = softCardColor,
                    textColor = textColor,
                    subTextColor = subTextColor,
                    accentColor = accentColor,
                    strokeColor = strokeColor
                )
            )
        } else {
            sortedPrograms.forEachIndexed { index, programName ->
                val programContent = sharedPref.getString("PROGRAM_ICERIGI_$programName", "").orEmpty()
                val days = programContent
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                content.addView(
                    createProgramCard(
                        index = index,
                        programName = programName,
                        dayCount = days.size,
                        isActive = activeProgramName.equals(programName, ignoreCase = false),
                        cardColor = cardColor,
                        softCardColor = softCardColor,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        accentColor = accentColor,
                        dangerColor = dangerColor,
                        strokeColor = strokeColor,
                        onLoad = { showLoadProgramDialog(programName, programContent) },
                        onDelete = { showDeleteProgramDialog(programName) }
                    )
                )
            }
        }

        setContentView(mainContainer)
    }

    private fun createToolbar(
        toolbarColor: Int,
        softCardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(toolbarColor)
            setPadding(20.dpToPx(), 18.dpToPx(), 20.dpToPx(), 18.dpToPx())
            minimumHeight = 88.dpToPx()
            elevation = 16f

            // Uygulama geneliyle aynı geri ikonu: yazı karakteri değil, gerçek ic_back drawable.
            val backButton = ImageView(context).apply {
                setImageResource(R.drawable.ic_back)
                setColorFilter(textColor)
                scaleType = ImageView.ScaleType.CENTER
                background = createRoundedBg(softCardColor, 100f)
                setPadding(10.dpToPx(), 10.dpToPx(), 10.dpToPx(), 10.dpToPx())
                layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                    setMargins(0, 0, 14.dpToPx(), 0)
                }
                contentDescription = "Geri dön"
                addBounceEffect()
                setOnClickListener { finishSmoothly() }
            }

            addView(backButton)

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                addView(TextView(context).apply {
                    text = "Kayıtlı Programlar"
                    textSize = 20f
                    setTextColor(textColor)
                    setPremiumFont(isBold = true, isItalic = true)
                    includeFontPadding = false
                })

            })

            addView(createBrandBadge(
                softCardColor = softCardColor,
                textColor = textColor,
                accentColor = accentColor
            ))
        }
    }


    private fun createBrandBadge(
        softCardColor: Int,
        textColor: Int,
        accentColor: Int
    ): LinearLayout {
        val badgeBg = Color.parseColor(if (isDarkMode) "#2E260A" else "#FFF4CC")
        val strokeColor = Color.parseColor(if (isDarkMode) "#6B570F" else "#FFE082")

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = createRoundedBg(badgeBg, 100f, 2, strokeColor)
            setPadding(8.dpToPx(), 0, 12.dpToPx(), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                38.dpToPx()
            )

            addView(ImageView(context).apply {
                setImageResource(R.drawable.uygsimge)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createRoundedBg(Color.WHITE, 100f, 2, accentColor)
                clipToOutline = true
                layoutParams = LinearLayout.LayoutParams(26.dpToPx(), 26.dpToPx())
            })

            addView(TextView(context).apply {
                text = "GymBuddy"
                textSize = 11f
                includeFontPadding = false
                setTextColor(textColor)
                setPremiumFont(isBold = true)
                setPadding(7.dpToPx(), 0, 0, 0)
            })
        }
    }

    private fun createEmptyState(
        cardColor: Int,
        softCardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int,
        strokeColor: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = createRoundedBg(cardColor, 40f, 2, strokeColor)
            elevation = 10f
            setPadding(28.dpToPx(), 48.dpToPx(), 28.dpToPx(), 48.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            addView(TextView(context).apply {
                text = "+"
                textSize = 32f
                gravity = Gravity.CENTER
                setTextColor(accentColor)
                setPremiumFont(isBold = true)
                background = createRoundedBg(softCardColor, 100f, 2, accentColor)
                layoutParams = LinearLayout.LayoutParams(68.dpToPx(), 68.dpToPx())
            })

            addView(TextView(context).apply {
                text = "Henüz kayıtlı program yok"
                textSize = 20f
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = true)
                gravity = Gravity.CENTER
                setPadding(0, 22.dpToPx(), 0, 8.dpToPx())
            })

            addView(TextView(context).apply {
                text = "Programım ekranından sevdiğin rutini kaydettiğinde burada görünür."
                textSize = 13f
                setTextColor(subTextColor)
                setPremiumFont()
                gravity = Gravity.CENTER
                setLineSpacing(0f, 1.25f)
            })
        }
    }

    private fun createProgramCard(
        index: Int,
        programName: String,
        dayCount: Int,
        isActive: Boolean,
        cardColor: Int,
        softCardColor: Int,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int,
        dangerColor: Int,
        strokeColor: Int,
        onLoad: () -> Unit,
        onDelete: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(
                cardColor,
                36f,
                if (isActive) 4 else 2,
                if (isActive) accentColor else strokeColor
            )
            elevation = 12f
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 16.dpToPx())
            }
            addBounceEffect()
            setOnClickListener { onLoad() }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL

                addView(TextView(context).apply {
                    text = (index + 1).toString().padStart(2, '0')
                    textSize = 14f
                    gravity = Gravity.CENTER
                    setTextColor(accentColor)
                    setPremiumFont(isBold = true)
                    background = createRoundedBg(softCardColor, 100f)
                    layoutParams = LinearLayout.LayoutParams(46.dpToPx(), 46.dpToPx()).apply {
                        setMargins(0, 0, 14.dpToPx(), 0)
                    }
                })

                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                    addView(TextView(context).apply {
                        text = programName
                        textSize = 18f
                        setTextColor(textColor)
                        setPremiumFont(isBold = true, isItalic = true)
                        includeFontPadding = false
                    })

                    addView(TextView(context).apply {
                        text = if (dayCount <= 0) "Program detayı eksik" else "$dayCount günlük rutin"
                        textSize = 12f
                        setTextColor(subTextColor)
                        setPremiumFont()
                        setPadding(0, 6.dpToPx(), 0, 0)
                    })
                })

                if (isActive) {
                    addView(TextView(context).apply {
                        text = "Aktif"
                        textSize = 11f
                        setTextColor(accentColor)
                        setPremiumFont(isBold = true)
                        gravity = Gravity.CENTER
                        background = createRoundedBg(softCardColor, 100f, 2, accentColor)
                        setPadding(12.dpToPx(), 7.dpToPx(), 12.dpToPx(), 7.dpToPx())
                    })
                }
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 20.dpToPx(), 0, 0)

                addView(TextView(context).apply {
                    text = if (isActive) "Aktif program" else "Programı yükle"
                    textSize = 14f
                    setTextColor(if (isActive) subTextColor else Color.WHITE)
                    setPremiumFont(isBold = true)
                    gravity = Gravity.CENTER
                    background = createRoundedBg(if (isActive) softCardColor else accentColor, 100f)
                    setPadding(18.dpToPx(), 12.dpToPx(), 18.dpToPx(), 12.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(0, 0, 12.dpToPx(), 0)
                    }
                    addBounceEffect()
                    setOnClickListener { onLoad() }
                })

                addView(TextView(context).apply {
                    text = "Sil"
                    textSize = 14f
                    setTextColor(dangerColor)
                    setPremiumFont(isBold = true)
                    gravity = Gravity.CENTER
                    background = createRoundedBg(softCardColor, 100f)
                    setPadding(18.dpToPx(), 12.dpToPx(), 18.dpToPx(), 12.dpToPx())
                    addBounceEffect()
                    setOnClickListener { onDelete() }
                })
            })
        }
    }

    private fun showLoadProgramDialog(programName: String, programContent: String) {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val days = programContent.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        if (days.isEmpty()) {
            Toast.makeText(this, "Program detayı bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }

        showModernConfirmDialog(
            title = programName,
            message = "Bu program aktif programın olacak. $programName, ${days.size} günlük rutin olarak Programım ekranına yüklenecek.",
            positiveText = "Yükle",
            negativeText = "Vazgeç",
            isDanger = false
        ) {
            sharedPref.edit()
                .putString("KAYITLI_PROGRAM", programContent)
                .putString("AKTIF_KAYITLI_PROGRAM_ADI", programName)
                .apply()
            showThemedToast("$programName başarıyla yüklendi")
            recreate()
        }
    }

    private fun showDeleteProgramDialog(programName: String) {
        showModernConfirmDialog(
            title = "Programı Sil",
            message = "'$programName' kayıtlı programlardan kaldırılacak. Bu işlem aktif programını silmez.",
            positiveText = "Sil",
            negativeText = "İptal",
            isDanger = true
        ) {
            val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            val savedPrograms = sharedPref
                .getStringSet("KAYITLI_PROGRAMLAR_LISTESI", emptySet())
                ?.toMutableSet()
                ?: mutableSetOf()

            savedPrograms.remove(programName)
            val editor = sharedPref.edit()
                .putStringSet("KAYITLI_PROGRAMLAR_LISTESI", savedPrograms)
                .remove("PROGRAM_ICERIGI_$programName")
            if (sharedPref.getString("AKTIF_KAYITLI_PROGRAM_ADI", "") == programName) {
                editor.remove("AKTIF_KAYITLI_PROGRAM_ADI")
            }
            editor.apply()

            showThemedToast("Program silindi")
            recreate()
        }
    }

    private fun showModernConfirmDialog(
        title: String,
        message: String,
        positiveText: String,
        negativeText: String,
        isDanger: Boolean,
        onPositive: () -> Unit
    ) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val actionColor = if (isDanger) Color.parseColor("#FF5252") else accentColor

        lateinit var dialog: AlertDialog

        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 40f)
            setPadding(28.dpToPx(), 28.dpToPx(), 28.dpToPx(), 28.dpToPx())

            addView(TextView(context).apply {
                text = title
                textSize = 22f
                setTextColor(textColor)
                setPremiumFont(isBold = true, isItalic = true)
            })

            addView(TextView(context).apply {
                text = message
                textSize = 14f
                setTextColor(subTextColor)
                setPremiumFont()
                setLineSpacing(0f, 1.25f)
                setPadding(0, 12.dpToPx(), 0, 24.dpToPx())
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL

                addView(TextView(context).apply {
                    text = negativeText
                    textSize = 14f
                    setTextColor(subTextColor)
                    setPremiumFont(isBold = true)
                    gravity = Gravity.CENTER
                    background = createRoundedBg(softBg, 100f)
                    setPadding(16.dpToPx(), 13.dpToPx(), 16.dpToPx(), 13.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(0, 0, 10.dpToPx(), 0)
                    }
                    addBounceEffect()
                    setOnClickListener { dialog.dismiss() }
                })

                addView(TextView(context).apply {
                    text = positiveText
                    textSize = 14f
                    setTextColor(Color.WHITE)
                    setPremiumFont(isBold = true)
                    gravity = Gravity.CENTER
                    background = createRoundedBg(actionColor, 100f)
                    setPadding(16.dpToPx(), 13.dpToPx(), 16.dpToPx(), 13.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    addBounceEffect()
                    setOnClickListener {
                        dialog.dismiss()
                        onPositive()
                    }
                })
            })
        }

        dialog = AlertDialog.Builder(this).setView(dialogView).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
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

    private fun finishSmoothly() {
        // V42: Günlük Kalori ekranındaki gibi sistemin doğal geri dönüş animasyonu korunsun.
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        finishSmoothly()
    }

    private fun View.addBounceEffect() {
        setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start()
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
