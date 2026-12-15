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
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class SharedProgramPreviewActivity : AppCompatActivity() {

    private val sharedProgramCollection = "sharedPrograms"

    private var isDarkMode = true
    private lateinit var firestore: FirebaseFirestore
    private lateinit var screenRoot: FrameLayout
    private var loadedProgram: SharedProgram? = null

    private data class SharedDay(
        val displayName: String,
        val order: Int,
        val exercises: List<String>,
        val detailsRaw: String,
        val inputsRaw: String
    )

    private data class SharedProgram(
        val shareId: String,
        val name: String,
        val ownerName: String,
        val days: List<SharedDay>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        isDarkMode = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .getBoolean("IS_DARK_MODE", true)

        firestore = FirebaseFirestore.getInstance()

        screenRoot = FrameLayout(this).apply {
            setBackgroundColor(pageBackgroundColor())
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        setContentView(screenRoot)

        loadProgramFromIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        loadProgramFromIntent(intent)
    }

    private fun loadProgramFromIntent(sourceIntent: Intent) {
        val shareId = extractShareId(sourceIntent.data)
        if (shareId.isNullOrBlank()) {
            showErrorScreen(
                title = "Bağlantı geçersiz",
                message = "Paylaşılan program kimliği bağlantıda bulunamadı."
            )
            return
        }

        showLoadingScreen()

        firestore.collection(sharedProgramCollection)
            .document(shareId)
            .get()
            .addOnSuccessListener { document ->
                if (!document.exists()) {
                    showErrorScreen(
                        title = "Program bulunamadı",
                        message = "Bu paylaşım kaldırılmış veya bağlantı hatalı olabilir."
                    )
                    return@addOnSuccessListener
                }

                val schemaVersion = document.getLong("schemaVersion")?.toInt() ?: 1
                if (schemaVersion != 1) {
                    showErrorScreen(
                        title = "Program açılamadı",
                        message = "Bu paylaşım, uygulamanın desteklemediği yeni bir biçimde oluşturulmuş."
                    )
                    return@addOnSuccessListener
                }

                val rawDays = document.get("days") as? List<*>
                val parsedDays = rawDays
                    ?.mapNotNull { rawDay ->
                        val map = rawDay as? Map<*, *> ?: return@mapNotNull null
                        val displayName = map["displayName"]
                            ?.toString()
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: return@mapNotNull null

                        val order = (map["order"] as? Number)?.toInt() ?: Int.MAX_VALUE
                        val exercises = (map["exercises"] as? List<*>)
                            ?.mapNotNull { it?.toString()?.trim() }
                            ?.filter { it.isNotEmpty() }
                            ?: emptyList()

                        SharedDay(
                            displayName = displayName,
                            order = order,
                            exercises = exercises,
                            detailsRaw = map["details"]?.toString().orEmpty(),
                            inputsRaw = map["inputs"]?.toString().orEmpty()
                        )
                    }
                    ?.sortedBy { it.order }
                    ?: emptyList()

                if (parsedDays.isEmpty()) {
                    showErrorScreen(
                        title = "Program boş",
                        message = "Bu paylaşımın içinde görüntülenecek antrenman günü bulunmuyor."
                    )
                    return@addOnSuccessListener
                }

                val program = SharedProgram(
                    shareId = shareId,
                    name = document.getString("name")
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: "Paylaşılan GymBuddy Programı",
                    ownerName = document.getString("ownerName")
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: "GymBuddy kullanıcısı",
                    days = parsedDays
                )

                loadedProgram = program
                renderProgram(program)
            }
            .addOnFailureListener { error ->
                showErrorScreen(
                    title = "Program yüklenemedi",
                    message = error.localizedMessage
                        ?: "Bağlantı kontrol edilirken bir sorun oluştu."
                )
            }
    }

    private fun extractShareId(uri: Uri?): String? {
        if (uri == null) return null

        return when {
            uri.scheme.equals("https", ignoreCase = true) &&
                    uri.host.equals("gymbuddy-83bed.web.app", ignoreCase = true) -> {
                val segments = uri.pathSegments
                if (segments.firstOrNull().equals("p", ignoreCase = true)) {
                    segments.getOrNull(1)
                } else {
                    segments.lastOrNull()
                }
            }

            uri.scheme.equals("gymbuddy", ignoreCase = true) &&
                    uri.host.equals("program", ignoreCase = true) -> {
                uri.pathSegments.lastOrNull()
            }

            else -> uri.pathSegments.lastOrNull()
        }?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun showLoadingScreen() {
        screenRoot.removeAllViews()
        screenRoot.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

            addView(ProgressBar(context).apply {
                isIndeterminate = true
            })

            addView(TextView(context).apply {
                text = "Paylaşılan program yükleniyor…"
                textSize = 15f
                setPremiumFont(isBold = true)
                setTextColor(primaryTextColor())
                gravity = Gravity.CENTER
                setPadding(0, 18.dpToPx(), 0, 0)
            })
        })
    }

    private fun showErrorScreen(title: String, message: String) {
        screenRoot.removeAllViews()
        screenRoot.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28.dpToPx(), 28.dpToPx(), 28.dpToPx(), 28.dpToPx())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

            addView(TextView(context).apply {
                text = "!"
                textSize = 28f
                setPremiumFont(isBold = true)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                background = createRoundedBg(accentColor(), 100f)
                layoutParams = LinearLayout.LayoutParams(64.dpToPx(), 64.dpToPx())
            })

            addView(TextView(context).apply {
                text = title
                textSize = 23f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(primaryTextColor())
                gravity = Gravity.CENTER
                setPadding(0, 20.dpToPx(), 0, 8.dpToPx())
            })

            addView(TextView(context).apply {
                text = message
                textSize = 13.5f
                setPremiumFont()
                setTextColor(secondaryTextColor())
                gravity = Gravity.CENTER
                setLineSpacing(0f, 1.25f)
            })

            addView(TextView(context).apply {
                text = "Ana Ekrana Dön"
                textSize = 15f
                setPremiumFont(isBold = true)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                background = createRoundedBg(accentColor(), 100f)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    54.dpToPx()
                ).apply {
                    setMargins(0, 26.dpToPx(), 0, 0)
                }
                addBounceEffect()
                setOnClickListener { openHome(startTab = 1) }
            })
        })
    }

    private fun renderProgram(program: SharedProgram) {
        screenRoot.removeAllViews()

        val main = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pageBackgroundColor())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        main.addView(createToolbar())

        val scroll = ScrollView(this).apply {
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dpToPx(), 20.dpToPx(), 20.dpToPx(), 38.dpToPx())
        }

        content.addView(createHeroCard(program))

        val detailMapCache = program.days.associateWith { parseExerciseDetails(it.detailsRaw) }

        program.days.forEachIndexed { dayIndex, day ->
            val detailsMap = detailMapCache[day].orEmpty()

            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = createRoundedBg(
                    cardColor(),
                    34f,
                    2,
                    strokeColor()
                )
                elevation = 8f
                setPadding(18.dpToPx(), 18.dpToPx(), 18.dpToPx(), 10.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 14.dpToPx())
                }

                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, 0, 0, 10.dpToPx())

                    addView(TextView(context).apply {
                        text = (dayIndex + 1).toString().padStart(2, '0')
                        textSize = 13f
                        setPremiumFont(isBold = true)
                        setTextColor(accentColor())
                        gravity = Gravity.CENTER
                        background = createRoundedBg(softCardColor(), 100f)
                        layoutParams = LinearLayout.LayoutParams(
                            44.dpToPx(),
                            44.dpToPx()
                        ).apply {
                            setMargins(0, 0, 12.dpToPx(), 0)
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
                            text = day.displayName
                            textSize = 17f
                            setPremiumFont(isBold = true, isItalic = true)
                            setTextColor(primaryTextColor())
                            includeFontPadding = false
                        })

                        addView(TextView(context).apply {
                            text = if (day.exercises.isEmpty()) {
                                "Hareket eklenmemiş"
                            } else {
                                "${day.exercises.size} hareket"
                            }
                            textSize = 11.5f
                            setPremiumFont()
                            setTextColor(secondaryTextColor())
                            setPadding(0, 4.dpToPx(), 0, 0)
                        })
                    })
                })

                if (day.exercises.isEmpty()) {
                    addView(TextView(context).apply {
                        text = "Bu gün için hareket bulunmuyor."
                        textSize = 12.5f
                        setPremiumFont()
                        setTextColor(secondaryTextColor())
                        setPadding(4.dpToPx(), 8.dpToPx(), 4.dpToPx(), 12.dpToPx())
                    })
                } else {
                    day.exercises.forEachIndexed { exerciseIndex, exerciseName ->
                        addView(LinearLayout(context).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            setPadding(4.dpToPx(), 11.dpToPx(), 4.dpToPx(), 11.dpToPx())

                            addView(TextView(context).apply {
                                text = "•"
                                textSize = 18f
                                setPremiumFont(isBold = true)
                                setTextColor(accentColor())
                                gravity = Gravity.TOP
                                layoutParams = LinearLayout.LayoutParams(
                                    18.dpToPx(),
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                )
                            })

                            addView(LinearLayout(context).apply {
                                orientation = LinearLayout.VERTICAL
                                layoutParams = LinearLayout.LayoutParams(
                                    0,
                                    LinearLayout.LayoutParams.WRAP_CONTENT,
                                    1f
                                )

                                addView(TextView(context).apply {
                                    text = exerciseName
                                    textSize = 14f
                                    setPremiumFont(isBold = true)
                                    setTextColor(primaryTextColor())
                                })

                                detailsMap[exerciseName]
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let { detail ->
                                        addView(TextView(context).apply {
                                            text = detail
                                            textSize = 11f
                                            setPremiumFont()
                                            setTextColor(secondaryTextColor())
                                            setPadding(0, 4.dpToPx(), 0, 0)
                                            setLineSpacing(0f, 1.18f)
                                        })
                                    }
                            })
                        })

                        if (exerciseIndex != day.exercises.lastIndex) {
                            addView(View(context).apply {
                                setBackgroundColor(strokeColor())
                                layoutParams = LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    1.dpToPx()
                                )
                            })
                        }
                    }
                }
            })
        }

        content.addView(createActionButton(
            text = "Kayıtlı Programlara Ekle",
            filled = false
        ) {
            importProgram(makeActive = false)
        })

        content.addView(createActionButton(
            text = "Aktif Program Olarak Kullan",
            filled = true
        ) {
            importProgram(makeActive = true)
        })

        content.addView(TextView(this).apply {
            text = "Program kaydedilirken kişisel ağırlık geçmişi ve antrenman kayıtları aktarılmaz."
            textSize = 11f
            setPremiumFont()
            setTextColor(secondaryTextColor())
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.2f)
            setPadding(12.dpToPx(), 14.dpToPx(), 12.dpToPx(), 0)
        })

        scroll.addView(content)
        main.addView(scroll)
        screenRoot.addView(main)
    }

    private fun createToolbar(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(cardColor())
            elevation = 10f
            setPadding(20.dpToPx(), 22.dpToPx(), 20.dpToPx(), 16.dpToPx())

            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_back)
                setColorFilter(primaryTextColor())
                scaleType = ImageView.ScaleType.CENTER
                background = createRoundedBg(softCardColor(), 100f)
                setPadding(10.dpToPx(), 10.dpToPx(), 10.dpToPx(), 10.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    42.dpToPx(),
                    42.dpToPx()
                ).apply {
                    setMargins(0, 0, 14.dpToPx(), 0)
                }
                contentDescription = "Geri dön"
                addBounceEffect()
                setOnClickListener { finish() }
            })

            addView(TextView(context).apply {
                text = "Paylaşılan Program"
                textSize = 18f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(primaryTextColor())
                includeFontPadding = false
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            })

            addView(createBrandBadge())
        }
    }

    private fun createHeroCard(program: SharedProgram): LinearLayout {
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
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                gradientColors
            ).apply {
                cornerRadius = 36f * resources.displayMetrics.density
                setStroke(
                    1.dpToPx(),
                    Color.parseColor(if (isDarkMode) "#4A4428" else "#E6D899")
                )
            }
            elevation = 10f
            setPadding(22.dpToPx(), 20.dpToPx(), 22.dpToPx(), 20.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 18.dpToPx())
            }

            addView(TextView(context).apply {
                text = "PAYLAŞILAN PROGRAM"
                textSize = 12f
                setPremiumFont(isBold = true)
                setTextColor(accentColor())
                includeFontPadding = false
            })

            addView(TextView(context).apply {
                text = program.name
                textSize = 23f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(primaryTextColor())
                includeFontPadding = false
                setPadding(0, 8.dpToPx(), 0, 6.dpToPx())
            })

            addView(TextView(context).apply {
                text = "${program.ownerName} tarafından paylaşıldı • ${program.days.size} günlük rutin"
                textSize = 12.5f
                setPremiumFont()
                setTextColor(secondaryTextColor())
                setLineSpacing(0f, 1.2f)
            })
        }
    }

    private fun createActionButton(
        text: String,
        filled: Boolean,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14.5f
            setPremiumFont(isBold = true)
            setTextColor(if (filled) Color.BLACK else accentColor())
            gravity = Gravity.CENTER
            background = if (filled) {
                createRoundedBg(accentColor(), 100f)
            } else {
                createRoundedBg(softCardColor(), 100f, 2, accentColor())
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                56.dpToPx()
            ).apply {
                setMargins(0, if (filled) 10.dpToPx() else 6.dpToPx(), 0, 0)
            }
            addBounceEffect()
            setOnClickListener { onClick() }
        }
    }

    private fun importProgram(makeActive: Boolean) {
        val program = loadedProgram ?: return
        val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)

        val importedProgramKey = "IMPORTED_SHARED_PROGRAM_${program.shareId}"
        val previouslyImportedName = pref.getString(importedProgramKey, "").orEmpty()
        val previousContent = if (previouslyImportedName.isNotBlank()) {
            pref.getString("PROGRAM_ICERIGI_$previouslyImportedName", "").orEmpty()
        } else {
            ""
        }

        if (previouslyImportedName.isNotBlank() && previousContent.isNotBlank()) {
            if (makeActive) {
                pref.edit()
                    .putString("KAYITLI_PROGRAM", previousContent)
                    .putString("AKTIF_KAYITLI_PROGRAM_ADI", previouslyImportedName)
                    .apply()
                showThemedToast("$previouslyImportedName aktif program yapıldı")
                openHome(startTab = 1)
            } else {
                showThemedToast("Bu program zaten kayıtlı: $previouslyImportedName")
            }
            return
        }

        val savedPrograms = pref
            .getStringSet("KAYITLI_PROGRAMLAR_LISTESI", emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

        val uniqueProgramName = uniqueProgramName(program.name, savedPrograms)
        val reservedDayNames = collectExistingDayNames(pref).toMutableSet()

        val importedDays = program.days.mapIndexed { index, day ->
            val uniqueDayName = uniqueDayName(
                originalName = day.displayName,
                shareId = program.shareId,
                dayIndex = index,
                reservedNames = reservedDayNames
            )
            reservedDayNames.add(uniqueDayName.lowercase(Locale.getDefault()))
            uniqueDayName to day
        }

        val editor = pref.edit()

        importedDays.forEach { (savedDayName, day) ->
            editor.putString(
                "${savedDayName}_secilen_hareketler_liste",
                day.exercises.joinToString(",")
            )
            editor.remove("${savedDayName}_secilen_hareketler")
            editor.putString(
                "${savedDayName}_hareket_detaylari",
                day.detailsRaw
            )
            editor.putString(
                "${savedDayName}_exercise_inputs",
                day.inputsRaw
            )
            editor.remove("${savedDayName}_PROGRAM_NOTE")
        }

        val importedDayNames = importedDays.map { it.first }
        savedPrograms.add(uniqueProgramName)

        editor.putStringSet("KAYITLI_PROGRAMLAR_LISTESI", savedPrograms)
        editor.putString(
            "PROGRAM_ICERIGI_$uniqueProgramName",
            importedDayNames.joinToString(",")
        )
        editor.putString(importedProgramKey, uniqueProgramName)

        if (makeActive) {
            editor.putString(
                "KAYITLI_PROGRAM",
                importedDayNames.joinToString(",")
            )
            editor.putString(
                "AKTIF_KAYITLI_PROGRAM_ADI",
                uniqueProgramName
            )
        }

        editor.apply()

        if (makeActive) {
            showThemedToast("$uniqueProgramName kaydedildi ve aktif program yapıldı")
            openHome(startTab = 1)
        } else {
            showThemedToast("$uniqueProgramName kayıtlı programlara eklendi")
        }
    }

    private fun uniqueProgramName(
        requestedName: String,
        savedPrograms: Set<String>
    ): String {
        val base = requestedName.trim().ifBlank { "Paylaşılan Program" }
        val existingLowercase = savedPrograms
            .map { it.lowercase(Locale.getDefault()) }
            .toSet()

        if (base.lowercase(Locale.getDefault()) !in existingLowercase) {
            return base
        }

        var suffix = 2
        while (true) {
            val candidate = "$base ($suffix)"
            if (candidate.lowercase(Locale.getDefault()) !in existingLowercase) {
                return candidate
            }
            suffix++
        }
    }

    private fun collectExistingDayNames(
        pref: android.content.SharedPreferences
    ): Set<String> {
        val result = linkedSetOf<String>()

        fun addProgramDays(raw: String?) {
            raw?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.forEach { result.add(it.lowercase(Locale.getDefault())) }
        }

        addProgramDays(pref.getString("KAYITLI_PROGRAM", null))

        pref.all.forEach { (key, value) ->
            when {
                key.startsWith("PROGRAM_ICERIGI_") -> {
                    addProgramDays(value as? String)
                }

                key.endsWith("_secilen_hareketler_liste") -> {
                    result.add(
                        key.removeSuffix("_secilen_hareketler_liste")
                            .lowercase(Locale.getDefault())
                    )
                }

                key.endsWith("_hareket_detaylari") -> {
                    result.add(
                        key.removeSuffix("_hareket_detaylari")
                            .lowercase(Locale.getDefault())
                    )
                }

                key.endsWith("_exercise_inputs") -> {
                    result.add(
                        key.removeSuffix("_exercise_inputs")
                            .lowercase(Locale.getDefault())
                    )
                }
            }
        }

        return result
    }

    private fun uniqueDayName(
        originalName: String,
        shareId: String,
        dayIndex: Int,
        reservedNames: Set<String>
    ): String {
        val base = originalName.trim().ifBlank { "Gün ${dayIndex + 1}" }
        val normalizedBase = base.lowercase(Locale.getDefault())

        if (normalizedBase !in reservedNames) {
            return base
        }

        val shortId = shareId
            .take(4)
            .uppercase(Locale.US)
            .ifBlank { "PAYL" }

        val sharedCandidate = "$base • $shortId"
        if (
            sharedCandidate.lowercase(Locale.getDefault())
            !in reservedNames
        ) {
            return sharedCandidate
        }

        var suffix = 2
        while (true) {
            val candidate = "$sharedCandidate ($suffix)"
            if (
                candidate.lowercase(Locale.getDefault())
                !in reservedNames
            ) {
                return candidate
            }
            suffix++
        }
    }

    private fun parseExerciseDetails(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()

        return raw.split("||")
            .mapNotNull { item ->
                val parts = item.split("::", limit = 2)
                if (
                    parts.size == 2 &&
                    parts[0].isNotBlank() &&
                    parts[1].isNotBlank()
                ) {
                    parts[0] to parts[1]
                } else {
                    null
                }
            }
            .toMap()
    }

    private fun openHome(startTab: Int) {
        startActivity(
            Intent(this, HomeActivity::class.java).apply {
                putExtra("START_TAB", startTab)
                addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
        )
        finish()
    }

    private fun createBrandBadge(): LinearLayout {
        val badgeBg = Color.parseColor(
            if (isDarkMode) "#2E260A" else "#FFF4CC"
        )
        val badgeStroke = Color.parseColor(
            if (isDarkMode) "#6B570F" else "#FFE082"
        )

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(
                badgeBg,
                100f,
                2,
                badgeStroke
            )
            setPadding(7.dpToPx(), 0, 10.dpToPx(), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                38.dpToPx()
            )

            addView(ImageView(context).apply {
                setImageResource(R.drawable.uygsimge)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createRoundedBg(
                    Color.WHITE,
                    100f,
                    2,
                    accentColor()
                )
                clipToOutline = true
                layoutParams = LinearLayout.LayoutParams(
                    28.dpToPx(),
                    28.dpToPx()
                )
            })

            addView(TextView(context).apply {
                text = "GymBuddy"
                textSize = 10.5f
                setPremiumFont(isBold = true)
                setTextColor(primaryTextColor())
                includeFontPadding = false
                setPadding(7.dpToPx(), 0, 0, 0)
            })
        }
    }

    private fun showThemedToast(message: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(
                cardColor(),
                100f,
                2,
                strokeColor()
            )
            setPadding(
                18.dpToPx(),
                13.dpToPx(),
                18.dpToPx(),
                13.dpToPx()
            )
            elevation = 18f
        }

        root.addView(TextView(this).apply {
            text = "✓"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor(), 100f)
            layoutParams = LinearLayout.LayoutParams(
                28.dpToPx(),
                28.dpToPx()
            ).apply {
                setMargins(0, 0, 10.dpToPx(), 0)
            }
        })

        root.addView(TextView(this).apply {
            text = message
            textSize = 13f
            setPremiumFont(isBold = true)
            setTextColor(primaryTextColor())
        })

        Toast(this).apply {
            duration = Toast.LENGTH_LONG
            view = root
            setGravity(
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
                0,
                84.dpToPx()
            )
            show()
        }
    }

    private fun View.addBounceEffect() {
        setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    view.animate()
                        .scaleX(0.96f)
                        .scaleY(0.96f)
                        .setDuration(90)
                        .start()
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(90)
                        .start()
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
            val style = when {
                isBold && isItalic -> Typeface.BOLD_ITALIC
                isBold -> Typeface.BOLD
                isItalic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            setTypeface(null, style)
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
            if (strokeWidth > 0) {
                setStroke(strokeWidth, strokeColor)
            }
        }
    }

    private fun pageBackgroundColor(): Int {
        return Color.parseColor(
            if (isDarkMode) "#000000" else "#F8F9FA"
        )
    }

    private fun cardColor(): Int {
        return Color.parseColor(
            if (isDarkMode) "#1C1C1E" else "#FFFFFF"
        )
    }

    private fun softCardColor(): Int {
        return Color.parseColor(
            if (isDarkMode) "#2C2C2E" else "#F1F3F5"
        )
    }

    private fun primaryTextColor(): Int {
        return Color.parseColor(
            if (isDarkMode) "#FFFFFF" else "#1A1A1A"
        )
    }

    private fun secondaryTextColor(): Int {
        return Color.parseColor(
            if (isDarkMode) "#A9A9AE" else "#6C757D"
        )
    }

    private fun strokeColor(): Int {
        return Color.parseColor(
            if (isDarkMode) "#34343A" else "#E5E5EA"
        )
    }

    private fun accentColor(): Int {
        return Color.parseColor(
            if (isDarkMode) "#FFD54A" else "#F5B800"
        )
    }

    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}
