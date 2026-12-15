package com.example.gymbuddy

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.DragEvent
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DayDetailActivity : AppCompatActivity() {

    private lateinit var dayName: String
    private var isDarkMode = false
    private lateinit var container: LinearLayout
    private lateinit var chronometer: Chronometer
    private var isWorkoutSession = false
    private var exerciseDetails: Map<String, String> = emptyMap()
    private var programExerciseInputs: MutableMap<String, ExerciseLogEntry> = mutableMapOf()
    private var sessionExerciseInputs: MutableMap<String, ExerciseLogEntry> = mutableMapOf()
    private var sessionGroupNotes: MutableMap<String, String> = mutableMapOf()
    private var sessionWorkoutNote: String = ""
    private var todayKeyForSession: String = ""
    private val completedWorkoutExercises: MutableSet<String> = mutableSetOf()

    private data class ExerciseLogEntry(
        var sets: String = "",
        var reps: String = "",
        var weight: String = "",
        var note: String = ""
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        dayName = intent.getStringExtra("DAY_NAME") ?: "Antrenman Günü"
        isWorkoutSession = intent.getBooleanExtra("START_TIMER", false)
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", true)

        todayKeyForSession = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        exerciseDetails = parseExerciseDetails(sharedPref.getString("${dayName}_hareket_detaylari", null))
        programExerciseInputs = parseExerciseLogEntries(sharedPref.getString("${dayName}_exercise_inputs", null)).toMutableMap()
        val persistedSessionInputs = parseExerciseLogEntries(sharedPref.getString(sessionExerciseInputKey(), null)).toMutableMap()
        sessionExerciseInputs = if (persistedSessionInputs.isNotEmpty()) {
            persistedSessionInputs
        } else {
            programExerciseInputs.mapValues { (_, value) -> value.copy() }.toMutableMap()
        }
        sessionGroupNotes = parseSimpleStringMap(sharedPref.getString(sessionGroupNotesKey(), null)).toMutableMap()
        sessionWorkoutNote = sharedPref.getString(sessionWorkoutNoteKey(), "").orEmpty()
        var rawExercisesList = sharedPref.getString("${dayName}_secilen_hareketler_liste", null)?.split(",")?.filter { it.isNotBlank() }?.toMutableList()

        if (rawExercisesList == null || rawExercisesList.isEmpty()) {
            val oldSet = sharedPref.getStringSet("${dayName}_secilen_hareketler", emptySet()) ?: emptySet()
            rawExercisesList = oldSet.toMutableList()
            sharedPref.edit().putString("${dayName}_secilen_hareketler_liste", rawExercisesList.joinToString(",")).apply()
        }
        ensureExerciseInputDefaults(rawExercisesList)
        renderScreen(rawExercisesList)
    }


    private fun parseExerciseDetails(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("||")
            .mapNotNull { item ->
                val parts = item.split("::", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) parts[0] to parts[1] else null
            }
            .toMap()
    }

    private fun encodeValue(value: String): String = Uri.encode(value) ?: ""

    private fun decodeValue(value: String): String = try { Uri.decode(value) ?: "" } catch (_: Exception) { value }

    private fun normalizeSetValue(value: String): String {
        return Regex("""(\d+)""").find(value)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun normalizeRepValue(value: String): String {
        val cleaned = value
            .replace("tekrar", "", ignoreCase = true)
            .replace("tkr", "", ignoreCase = true)
            .replace("rep", "", ignoreCase = true)
            .replace("reps", "", ignoreCase = true)
            .trim()
        val range = Regex("""(\d+)\s*[–-]\s*(\d+)""").find(cleaned)
        if (range != null) return "${range.groupValues[1]}–${range.groupValues[2]}"
        return Regex("""(\d+)""").find(cleaned)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun parseExerciseLogEntries(raw: String?): Map<String, ExerciseLogEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("||")
            .mapNotNull { item ->
                val parts = item.split("::")
                if (parts.size >= 5) {
                    decodeValue(parts[0]) to ExerciseLogEntry(
                        sets = normalizeSetValue(decodeValue(parts[1])),
                        reps = normalizeRepValue(decodeValue(parts[2])),
                        weight = decodeValue(parts[3]).take(7),
                        note = decodeValue(parts.subList(4, parts.size).joinToString("::"))
                    )
                } else null
            }
            .toMap()
    }

    private fun serializeExerciseLogEntries(entries: Map<String, ExerciseLogEntry>): String {
        return entries.entries.joinToString("||") { (name, value) ->
            listOf(name, normalizeSetValue(value.sets), normalizeRepValue(value.reps), value.weight.take(7), value.note)
                .joinToString("::") { encodeValue(it) }
        }
    }

    private fun parseSimpleStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("||")
            .mapNotNull { item ->
                val parts = item.split("::", limit = 2)
                if (parts.size == 2) decodeValue(parts[0]) to decodeValue(parts[1]) else null
            }
            .toMap()
    }

    private fun serializeSimpleStringMap(entries: Map<String, String>): String {
        return entries.entries.joinToString("||") { (key, value) -> "${encodeValue(key)}::${encodeValue(value)}" }
    }

    private fun sessionExerciseInputKey(): String = "WORKOUT_SESSION_INPUTS_${todayKeyForSession}_$dayName"

    private fun sessionGroupNotesKey(): String = "WORKOUT_SESSION_GROUP_NOTES_${todayKeyForSession}_$dayName"

    private fun sessionWorkoutNoteKey(): String = "WORKOUT_SESSION_NOTE_${todayKeyForSession}_$dayName"

    private fun defaultExerciseLogEntry(exerciseName: String): ExerciseLogEntry {
        val detail = exerciseDetails[exerciseName].orEmpty()
        val setValue = Regex("""(\d+)\s*set""", RegexOption.IGNORE_CASE)
            .find(detail)
            ?.groupValues
            ?.getOrNull(1)
            .orEmpty()

        val repValue = Regex("""x\s*([0-9]+(?:\s*[–-]\s*[0-9]+)?)\s*(?:tekrar|tkr|rep)?""", RegexOption.IGNORE_CASE)
            .find(detail)
            ?.groupValues
            ?.getOrNull(1)
            ?.replace(" ", "")
            .orEmpty()

        return ExerciseLogEntry(sets = normalizeSetValue(setValue), reps = normalizeRepValue(repValue))
    }

    private fun mergeMissingPlanValues(target: ExerciseLogEntry, fallback: ExerciseLogEntry) {
        target.sets = normalizeSetValue(target.sets)
        target.reps = normalizeRepValue(target.reps)
        target.weight = target.weight.take(7)
        val cleanFallbackSets = normalizeSetValue(fallback.sets)
        val cleanFallbackReps = normalizeRepValue(fallback.reps)
        if (target.sets.isBlank() && cleanFallbackSets.isNotBlank()) target.sets = cleanFallbackSets
        if (target.reps.isBlank() && cleanFallbackReps.isNotBlank()) target.reps = cleanFallbackReps
        if (target.weight.isBlank() && fallback.weight.isNotBlank()) target.weight = fallback.weight.take(7)
    }

    private fun ensureExerciseInputDefaults(exercises: List<String>) {
        var programChanged = false
        var sessionChanged = false

        exercises.forEach { exerciseName ->
            val detailDefault = defaultExerciseLogEntry(exerciseName)
            val programEntry = programExerciseInputs.getOrPut(exerciseName) {
                programChanged = true
                detailDefault.copy()
            }
            val beforeProgram = programEntry.copy()
            mergeMissingPlanValues(programEntry, detailDefault)
            if (beforeProgram != programEntry) programChanged = true

            if (isWorkoutSession) {
                val sessionEntry = sessionExerciseInputs.getOrPut(exerciseName) {
                    sessionChanged = true
                    programEntry.copy()
                }
                val beforeSession = sessionEntry.copy()
                mergeMissingPlanValues(sessionEntry, programEntry)
                mergeMissingPlanValues(sessionEntry, detailDefault)
                if (beforeSession != sessionEntry) sessionChanged = true
            }
        }

        val editor = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE).edit()
        if (programChanged) editor.putString("${dayName}_exercise_inputs", serializeExerciseLogEntries(programExerciseInputs))
        if (isWorkoutSession && sessionChanged) editor.putString(sessionExerciseInputKey(), serializeExerciseLogEntries(sessionExerciseInputs))
        if (programChanged || sessionChanged) editor.apply()
    }

    private fun inputMapForCurrentMode(): MutableMap<String, ExerciseLogEntry> {
        return if (isWorkoutSession) sessionExerciseInputs else programExerciseInputs
    }

    private fun getInputForExercise(exerciseName: String): ExerciseLogEntry {
        val map = inputMapForCurrentMode()
        return map.getOrPut(exerciseName) { defaultExerciseLogEntry(exerciseName) }
    }

    private fun saveCurrentExerciseInputs() {
        val prefKey = if (isWorkoutSession) sessionExerciseInputKey() else "${dayName}_exercise_inputs"
        val data = serializeExerciseLogEntries(inputMapForCurrentMode())
        getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .edit()
            .putString(prefKey, data)
            .apply()
    }

    private fun saveSessionGroupNotes() {
        getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .edit()
            .putString(sessionGroupNotesKey(), serializeSimpleStringMap(sessionGroupNotes))
            .apply()
    }

    private fun saveSessionWorkoutNote() {
        getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .edit()
            .putString(sessionWorkoutNoteKey(), sessionWorkoutNote)
            .apply()
    }

    private fun saveProgramDayNote(note: String) {
        getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .edit()
            .putString("${dayName}_PROGRAM_NOTE", note)
            .apply()
    }

    private fun buildWorkoutHistoryDetails(rawExercisesList: List<String>): String {
        val lines = mutableListOf<String>()
        if (sessionWorkoutNote.isNotBlank()) {
            lines.add("Antreman notu:")
            lines.add(sessionWorkoutNote.trim())
        }

        val filledExercises = rawExercisesList.mapNotNull { exercise ->
            val entry = sessionExerciseInputs[exercise] ?: return@mapNotNull null
            val parts = mutableListOf<String>()
            if (entry.sets.isNotBlank()) parts.add("Set: ${entry.sets}")
            if (entry.reps.isNotBlank()) parts.add("Tekrar: ${entry.reps}")
            if (entry.weight.isNotBlank()) parts.add("Ağırlık: ${entry.weight}")
            if (parts.isEmpty()) null else "- $exercise → ${parts.joinToString(" • ")}"
        }

        if (filledExercises.isNotEmpty()) {
            if (lines.isNotEmpty()) lines.add("")
            lines.add("Hareket kayıtları:")
            lines.addAll(filledExercises)
        }

        return lines.joinToString("\n").trim()
    }

    private fun showSessionToast(message: String) {
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val bgColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(bgColor, 100f, 2, strokeColor)
            setPadding(18.dpToPx(), 13.dpToPx(), 18.dpToPx(), 13.dpToPx())
            elevation = 18f
        }
        root.addView(TextView(this).apply {
            text = "✓"
            textSize = 16f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(28.dpToPx(), 28.dpToPx()).apply {
                setMargins(0, 0, 10.dpToPx(), 0)
            }
        })
        root.addView(TextView(this).apply {
            text = message
            textSize = 13.5f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
        })
        Toast(this).apply {
            duration = Toast.LENGTH_LONG
            view = root
            setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, 92.dpToPx())
            show()
        }
    }

    private fun View.addBounceEffect() {
        this.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { v.animate().scaleX(0.90f).scaleY(0.90f).setDuration(100).start() }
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

    private fun renderScreen(rawExercisesList: MutableList<String>) {
        val bgColor = Color.parseColor(if (isDarkMode) "#121212" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val subCardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F0F0F0")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val completedBgColor = Color.parseColor(if (isDarkMode) "#22FFFFFF" else "#12000000")
        val completedStrokeColor = Color.parseColor(if (isDarkMode) "#44FFFFFF" else "#22000000")
        val completedIconColor = Color.parseColor(if (isDarkMode) "#C7C7CC" else "#6C757D")

        // 3D NEUMORPHIC KENARLIK RENKLERİ
        val strokeColorMain = Color.parseColor(if (isDarkMode) "#333333" else "#E5E5EA")
        val strokeColorSub = Color.parseColor(if (isDarkMode) "#48484A" else "#D1D1D6")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(Color.parseColor(if(isDarkMode) "#1C1C1E" else "#FFFFFF")); setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx()); elevation = 16f
            gravity = Gravity.CENTER_VERTICAL

            val backIcon = ImageView(context).apply {
                setImageResource(R.drawable.ic_back)
                setColorFilter(textColor)
                layoutParams = LinearLayout.LayoutParams(28.dpToPx(), 28.dpToPx()).apply { setMargins(0, 0, 16.dpToPx(), 0) }
                addBounceEffect()
                setOnClickListener { finish() }
            }

            val titleText = TextView(context).apply {
                text = dayName
                textSize = if (isWorkoutSession) 17f else 20f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val workoutNoteButton = TextView(context).apply {
                text = if (sessionWorkoutNote.isBlank()) "Antreman Notu Ekle" else "Antreman Notu ✓"
                textSize = 10.5f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(if (sessionWorkoutNote.isBlank()) accentColor else Color.BLACK)
                gravity = Gravity.CENTER
                includeFontPadding = false
                maxLines = 1
                setSingleLine(true)
                ellipsize = android.text.TextUtils.TruncateAt.END
                background = createRoundedBg(
                    if (sessionWorkoutNote.isBlank()) Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5") else accentColor,
                    100f,
                    1,
                    if (sessionWorkoutNote.isBlank()) strokeColorSub else accentColor
                )
                setPadding(8.dpToPx(), 0, 8.dpToPx(), 0)
                // V45: Sayaç her saniye değişirken butonun konumu oynamasın diye sabit genişlik/yükseklik.
                layoutParams = LinearLayout.LayoutParams(122.dpToPx(), 36.dpToPx()).apply {
                    setMargins(8.dpToPx(), 0, 8.dpToPx(), 0)
                }
                visibility = if (isWorkoutSession) View.VISIBLE else View.GONE
                addBounceEffect()
                setOnClickListener { showWorkoutNoteDialog() }
            }

            chronometer = Chronometer(context).apply {
                textSize = 18f
                setPremiumFont(isBold = true)
                setTextColor(accentColor)
                includeFontPadding = false
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                minWidth = 72.dpToPx()
                maxLines = 1
                setSingleLine(true)
                layoutParams = LinearLayout.LayoutParams(76.dpToPx(), LinearLayout.LayoutParams.WRAP_CONTENT)
                base = SystemClock.elapsedRealtime()

                if (isWorkoutSession) {
                    visibility = View.VISIBLE
                    start()
                } else {
                    visibility = View.GONE
                }
            }

            addView(backIcon); addView(titleText); addView(workoutNoteButton); addView(chronometer)
        }
        mainContainer.addView(toolbar)

        val scrollView = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24.dpToPx(), 32.dpToPx(), 24.dpToPx(), 48.dpToPx()) }
        scrollView.addView(container)
        mainContainer.addView(scrollView)

        if (isWorkoutSession) {
            container.addView(TextView(this).apply {
                text = "Odaklan ve Bitir"
                textSize = 28f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                setPadding(0, 0, 0, 8.dpToPx())
            })
            container.addView(TextView(this).apply {
                text = "Antrenman süren başladı. Hareketleri bitirdikçe işaretle."
                textSize = 14f
                setTextColor(accentColor)
                setPremiumFont(isBold = false, isItalic = true)
                setPadding(0, 0, 0, 32.dpToPx())
            })
        } else {
            container.addView(
                createSectionThemeCard(
                    title = "PROGRAM DETAYI",
                    subtitle = "Kas bölgelerini ≡ ile sürükle; alt bölgeleri oklarla sırala"
                )
            )
        }

        if (rawExercisesList.isEmpty()) {
            container.addView(TextView(this).apply { text = "Bu gün için hareket bulunamadı. Aşağıdan kas grubu ekleyebilirsin."; setTextColor(subTextColor); setPremiumFont(); setPadding(0,0,0,32.dpToPx()) })
        } else {
            val hierarchy = LinkedHashMap<String, LinkedHashMap<String, MutableList<String>>>()
            for (ex in rawExercisesList) {
                val (mainGroup, subGroup) = getExerciseCategoryAndTarget(ex)
                if (!hierarchy.containsKey(mainGroup)) hierarchy[mainGroup] = LinkedHashMap()
                if (!hierarchy[mainGroup]!!.containsKey(subGroup)) hierarchy[mainGroup]!![subGroup] = mutableListOf()
                hierarchy[mainGroup]!![subGroup]!!.add(ex)
            }

            // Ana kas bölgeleri ≡ tutamacıyla sürüklenir.
            // Alt bölgeler oklarla, hareket kartları ise mevcut sürükleme sistemiyle sıralanmaya devam eder.
            var dragSessionActive = false
            var draggedItem: View? = null
            var lockedDragParent: ViewGroup? = null
            var lockedDragType: String? = null
            var lastPointerScreenY = Float.NaN
            var orderChangedDuringDrag = false
            var lastReorderUptime = 0L
            var draggedOriginalAlpha = 1f
            var draggedOriginalElevation = 0f
            var originalTypePosition = -1
            var stableDesiredPosition = -1
            var currentMarkerPosition = -1
            var dropApplied = false
            var dropIndicator: TextView? = null

            fun dragType(view: View?): String? {
                val tagValue = view?.tag?.toString().orEmpty()
                return when {
                    tagValue.startsWith("GROUP_") -> "GROUP"
                    tagValue.startsWith("SUB_") -> "SUB"
                    tagValue.startsWith("EX_") -> "EX"
                    else -> null
                }
            }

            fun updatePointerScreenY(targetView: View, event: DragEvent) {
                val location = IntArray(2)
                targetView.getLocationOnScreen(location)
                lastPointerScreenY = location[1] + event.y
            }

            fun sameTypeChildren(parent: ViewGroup, type: String): List<View> {
                val result = ArrayList<View>()
                for (i in 0 until parent.childCount) {
                    val child = parent.getChildAt(i)
                    if (dragType(child) == type) result.add(child)
                }
                return result
            }

            fun viewTopOnScreen(view: View): Int {
                val location = IntArray(2)
                view.getLocationOnScreen(location)
                return location[1]
            }

            fun dropIndicatorOccupiedHeight(parent: ViewGroup): Int {
                val marker = dropIndicator ?: return 0
                if (marker.parent !== parent) return 0

                val params = marker.layoutParams as? ViewGroup.MarginLayoutParams
                val markerHeight = when {
                    marker.height > 0 -> marker.height
                    params != null && params.height > 0 -> params.height
                    else -> 0
                }

                return markerHeight +
                        (params?.topMargin ?: 0) +
                        (params?.bottomMargin ?: 0)
            }

            fun normalizedViewMiddleYOnScreen(view: View, parent: ViewGroup): Float {
                var middle = viewTopOnScreen(view) + (view.height / 2f)

                // Gösterge listeye eklendiğinde altındaki kartları aşağı itiyor.
                // Kartın göstergesiz orta noktasını kullanarak göstergenin kendi
                // hedef eşiğini değiştirmesini ve sınırda gidip gelmesini önle.
                val marker = dropIndicator
                if (marker != null && marker.parent === parent) {
                    val markerIndex = parent.indexOfChild(marker)
                    val viewIndex = parent.indexOfChild(view)

                    if (
                        markerIndex >= 0 &&
                        viewIndex >= 0 &&
                        markerIndex < viewIndex
                    ) {
                        middle -= dropIndicatorOccupiedHeight(parent)
                    }
                }

                return middle
            }

            fun createDropIndicator(): TextView {
                return TextView(this).apply {
                    tag = "DROP_INDICATOR"
                    text = "BURAYA TAŞINACAK"
                    textSize = 10.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(Color.parseColor(if (isDarkMode) "#000000" else "#1A1A1A"))
                    gravity = Gravity.CENTER
                    background = createRoundedBg(accentColor, 100f, 1, Color.parseColor("#66FFFFFF"))
                    alpha = 0.95f
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        28.dpToPx()
                    ).apply {
                        setMargins(0, 4.dpToPx(), 0, 8.dpToPx())
                    }
                }
            }

            fun removeDropIndicator() {
                val marker = dropIndicator
                (marker?.parent as? ViewGroup)?.removeView(marker)
                currentMarkerPosition = -1
            }

            fun desiredPositionForPointer(parent: ViewGroup, type: String, dragged: View): Int {
                val siblingsWithoutDragged = sameTypeChildren(parent, type)
                    .filter { it !== dragged }

                if (siblingsWithoutDragged.isEmpty()) {
                    return originalTypePosition.coerceAtLeast(0)
                }

                val maxPosition = siblingsWithoutDragged.size
                var position = stableDesiredPosition
                    .takeIf { it in 0..maxPosition }
                    ?: originalTypePosition.coerceIn(0, maxPosition)

                if (lastPointerScreenY.isNaN()) {
                    stableDesiredPosition = position
                    return position
                }

                // Yalnızca ana kas gruplarında ölü alan kullanılır.
                // Kartın dış çizgisine temas etmek sıralama değiştirmez;
                // hedef kartın orta çizgisi belirgin biçimde geçilmelidir.
                val hysteresis = if (type == "GROUP") {
                    20.dpToPx().toFloat()
                } else {
                    0f
                }

                while (position < maxPosition) {
                    val nextBoundary = normalizedViewMiddleYOnScreen(
                        siblingsWithoutDragged[position],
                        parent
                    )

                    if (lastPointerScreenY > nextBoundary + hysteresis) {
                        position++
                    } else {
                        break
                    }
                }

                while (position > 0) {
                    val previousBoundary = normalizedViewMiddleYOnScreen(
                        siblingsWithoutDragged[position - 1],
                        parent
                    )

                    if (lastPointerScreenY < previousBoundary - hysteresis) {
                        position--
                    } else {
                        break
                    }
                }

                stableDesiredPosition = position.coerceIn(0, maxPosition)
                return stableDesiredPosition
            }

            fun showDropIndicatorAtPosition(parent: ViewGroup, type: String, dragged: View, desiredPosition: Int) {
                val originalPosition = originalTypePosition.coerceAtLeast(0)
                stableDesiredPosition = desiredPosition

                // Kart hâlâ kendi eski yerindeyse ekstra çizgi göstermeyelim; kart zaten şeffaf haliyle orada.
                if (desiredPosition == originalPosition) {
                    removeDropIndicator()
                    return
                }

                val marker = dropIndicator ?: createDropIndicator().also { dropIndicator = it }
                if (marker.parent !== parent) {
                    (marker.parent as? ViewGroup)?.removeView(marker)
                } else {
                    parent.removeView(marker)
                }

                val siblingsWithoutDragged = sameTypeChildren(parent, type).filter { it !== dragged }
                val insertBefore = siblingsWithoutDragged.getOrNull(desiredPosition)
                val actualIndex = if (insertBefore != null) {
                    parent.indexOfChild(insertBefore)
                } else {
                    siblingsWithoutDragged.lastOrNull()?.let { parent.indexOfChild(it) + 1 } ?: parent.childCount
                }

                parent.addView(marker, actualIndex.coerceIn(0, parent.childCount))

                if (currentMarkerPosition != desiredPosition) {
                    currentMarkerPosition = desiredPosition
                    dragged.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                }
            }

            fun updateDropIndicatorAtPointer(force: Boolean = false) {
                val dragged = draggedItem ?: return
                val type = lockedDragType ?: return
                val parent = lockedDragParent ?: return
                if (lastPointerScreenY.isNaN()) return

                val siblings = sameTypeChildren(parent, type)
                if (siblings.size <= 1) return

                val now = SystemClock.uptimeMillis()
                if (!force && now - lastReorderUptime < 24L) return
                lastReorderUptime = now

                val desiredPosition = desiredPositionForPointer(parent, type, dragged)
                showDropIndicatorAtPosition(parent, type, dragged, desiredPosition)
            }

            fun applyDropIfNeeded(): Boolean {
                val dragged = draggedItem ?: return false
                val parent = lockedDragParent ?: return false
                val type = lockedDragType ?: return false
                val marker = dropIndicator ?: return false
                if (marker.parent !== parent) return false

                val beforePosition = sameTypeChildren(parent, type).indexOf(dragged)
                if (beforePosition == -1) return false

                parent.removeView(dragged)
                val markerIndex = parent.indexOfChild(marker).coerceAtLeast(0)
                parent.removeView(marker)
                parent.addView(dragged, markerIndex.coerceIn(0, parent.childCount))

                val afterPosition = sameTypeChildren(parent, type).indexOf(dragged)
                currentMarkerPosition = -1
                return afterPosition != -1 && afterPosition != beforePosition
            }

            fun calculateAutoScrollStep(): Int {
                if (!dragSessionActive || lastPointerScreenY.isNaN()) return 0

                val location = IntArray(2)
                scrollView.getLocationOnScreen(location)
                val top = location[1].toFloat()
                val bottom = top + scrollView.height
                val edgeZone = 138.dpToPx().toFloat()

                fun curvedSpeed(depth: Float): Int {
                    val normalized = (depth / edgeZone).coerceIn(0f, 1f)
                    val curve = kotlin.math.ln(1.0 + 9.0 * normalized) / kotlin.math.ln(10.0)
                    return (3.0 + 25.0 * curve).toInt().coerceIn(3, 28)
                }

                return when {
                    lastPointerScreenY < top + edgeZone && scrollView.canScrollVertically(-1) -> {
                        -curvedSpeed(top + edgeZone - lastPointerScreenY)
                    }
                    lastPointerScreenY > bottom - edgeZone && scrollView.canScrollVertically(1) -> {
                        curvedSpeed(lastPointerScreenY - (bottom - edgeZone))
                    }
                    else -> 0
                }
            }

            val autoScrollLoop = object : Runnable {
                override fun run() {
                    if (!dragSessionActive) return

                    val step = calculateAutoScrollStep()
                    if (step != 0) {
                        val before = scrollView.scrollY
                        scrollView.scrollBy(0, step)
                        if (scrollView.scrollY != before) {
                            updateDropIndicatorAtPointer(force = true)
                        }
                    }

                    scrollView.postOnAnimation(this)
                }
            }

            fun beginDrag(view: View) {
                if (dragSessionActive) return
                val type = dragType(view) ?: return
                val parent = view.parent as? ViewGroup ?: return

                dragSessionActive = true
                draggedItem = view
                lockedDragParent = parent
                lockedDragType = type
                orderChangedDuringDrag = false
                dropApplied = false
                lastPointerScreenY = Float.NaN
                lastReorderUptime = 0L
                currentMarkerPosition = -1
                originalTypePosition = sameTypeChildren(parent, type).indexOf(view)
                stableDesiredPosition = originalTypePosition
                draggedOriginalAlpha = view.alpha
                draggedOriginalElevation = view.elevation

                view.animate().cancel()
                view.alpha = 0.42f
                view.scaleX = 1f
                view.scaleY = 1f
                view.translationX = 0f
                view.translationY = 0f
                view.elevation = draggedOriginalElevation

                scrollView.removeCallbacks(autoScrollLoop)
                scrollView.postOnAnimation(autoScrollLoop)
            }

            fun finishDrag() {
                if (!dragSessionActive) return
                dragSessionActive = false
                scrollView.removeCallbacks(autoScrollLoop)

                if (!dropApplied) {
                    removeDropIndicator()
                }

                draggedItem?.let { view ->
                    view.animate().cancel()
                    view.alpha = draggedOriginalAlpha
                    view.scaleX = 1f
                    view.scaleY = 1f
                    view.translationX = 0f
                    view.translationY = 0f
                    view.elevation = draggedOriginalElevation
                }

                if (orderChangedDuringDrag) saveOrderFromViews()

                draggedItem = null
                lockedDragParent = null
                lockedDragType = null
                lastPointerScreenY = Float.NaN
                originalTypePosition = -1
                stableDesiredPosition = -1
                currentMarkerPosition = -1
                orderChangedDuringDrag = false
                dropApplied = false
            }

            val dragListener = View.OnDragListener { targetView, event ->
                val localView = event.localState as? View
                when (event.action) {
                    DragEvent.ACTION_DRAG_STARTED -> {
                        if (dragType(localView) == null) return@OnDragListener false
                        localView?.let { beginDrag(it) }
                        true
                    }

                    DragEvent.ACTION_DRAG_LOCATION -> {
                        updatePointerScreenY(targetView, event)
                        updateDropIndicatorAtPointer()
                        true
                    }

                    DragEvent.ACTION_DRAG_ENTERED -> {
                        updatePointerScreenY(targetView, event)

                        // İç içe kartların sınırından geçerken bu olay arka arkaya
                        // gelebilir; normal zaman filtresini koruyarak sekmeyi azalt.
                        updateDropIndicatorAtPointer(force = false)
                        true
                    }

                    DragEvent.ACTION_DRAG_EXITED -> true

                    DragEvent.ACTION_DROP -> {
                        updatePointerScreenY(targetView, event)
                        updateDropIndicatorAtPointer(force = true)
                        val moved = applyDropIfNeeded()
                        if (moved) orderChangedDuringDrag = true
                        dropApplied = true
                        true
                    }

                    DragEvent.ACTION_DRAG_ENDED -> {
                        finishDrag()
                        true
                    }

                    else -> true
                }
            }

            container.setOnDragListener(dragListener)

            fun subGroupCardsOf(parent: ViewGroup): List<View> {
                val cards = ArrayList<View>()
                for (i in 0 until parent.childCount) {
                    val child = parent.getChildAt(i)
                    if (child.tag?.toString()?.startsWith("SUB_") == true) cards.add(child)
                }
                return cards
            }

            fun refreshSubGroupMoveButtons(parent: ViewGroup) {
                val cards = subGroupCardsOf(parent)
                cards.forEachIndexed { index, card ->
                    val headerRow = (card as? LinearLayout)?.getChildAt(0) as? LinearLayout ?: return@forEachIndexed
                    for (i in 0 until headerRow.childCount) {
                        when (headerRow.getChildAt(i).tag?.toString()) {
                            "SUB_MOVE_UP" -> headerRow.getChildAt(i).visibility = if (index > 0) View.VISIBLE else View.GONE
                            "SUB_MOVE_DOWN" -> headerRow.getChildAt(i).visibility = if (index < cards.lastIndex) View.VISIBLE else View.GONE
                        }
                    }
                }
            }

            fun moveSubGroupCard(card: LinearLayout, direction: Int) {
                val parent = card.parent as? LinearLayout ?: return
                val cards = subGroupCardsOf(parent)
                val currentPosition = cards.indexOf(card)
                if (currentPosition == -1) return

                val targetPosition = (currentPosition + direction).coerceIn(0, cards.lastIndex)
                if (targetPosition == currentPosition) return

                val targetCard = cards[targetPosition]
                parent.removeView(card)

                val targetIndexAfterRemove = parent.indexOfChild(targetCard)
                val insertIndex = if (direction < 0) {
                    targetIndexAfterRemove
                } else {
                    targetIndexAfterRemove + 1
                }

                parent.addView(card, insertIndex.coerceIn(0, parent.childCount))
                card.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                refreshSubGroupMoveButtons(parent)
                saveOrderFromViews()
            }

            fun createSubGroupMoveButton(symbol: String, isVisibleInitially: Boolean, onClick: () -> Unit): TextView {
                return TextView(this).apply {
                    text = symbol
                    textSize = 18f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(accentColor)
                    gravity = Gravity.CENTER
                    background = createRoundedBg(
                        Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5"),
                        100f,
                        1,
                        Color.parseColor(if (isDarkMode) "#48484A" else "#D1D1D6")
                    )
                    visibility = if (isVisibleInitially) View.VISIBLE else View.GONE
                    layoutParams = LinearLayout.LayoutParams(34.dpToPx(), 34.dpToPx()).apply {
                        setMargins(8.dpToPx(), 0, 0, 0)
                    }
                    addBounceEffect()
                    setOnClickListener { onClick() }
                }
            }

            val groupEntries = hierarchy.entries.toList()
            for (groupEntry in groupEntries) {
                val groupName = groupEntry.key
                val subMap = groupEntry.value
                var mainCompletedCount = 0
                val mainTotalCount = subMap.values.sumOf { it.size }

                val groupCard = LinearLayout(this).apply {
                    // YENİ: 3D Kenarlık ve Yüksek Elevation eklendi
                    orientation = LinearLayout.VERTICAL; background = createRoundedBg(cardColor, 48f, 2, strokeColorMain); elevation = 16f
                    setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 24.dpToPx()) }
                    tag = "GROUP_$groupName"
                }

                groupCard.setOnDragListener(dragListener)

                val groupHeaderRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, 16.dpToPx()) }

                val groupIcon = ImageView(this).apply {
                    setImageResource(R.drawable.ic_muscle); setColorFilter(accentColor)
                    layoutParams = LinearLayout.LayoutParams(28.dpToPx(), 28.dpToPx()).apply { setMargins(0, 0, 12.dpToPx(), 0) }
                }

                val groupHeader = TextView(this).apply { text = groupName.uppercase(); textSize = 18f; setPremiumFont(isBold = true); setTextColor(textColor); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }

                val addExerciseIcon = ImageView(this).apply {
                    setImageResource(R.drawable.ic_add); setColorFilter(accentColor)
                    layoutParams = LinearLayout.LayoutParams(28.dpToPx(), 28.dpToPx()).apply { setMargins(0, 0, 24.dpToPx(), 0) }
                    addBounceEffect()
                    setOnClickListener { showExerciseSelectionDialog(groupName, rawExercisesList) }
                }

                val deleteRegionIcon = ImageView(this).apply {
                    setImageResource(R.drawable.ic_delete)
                    setColorFilter(Color.parseColor("#FF5252"))
                    layoutParams = LinearLayout.LayoutParams(24.dpToPx(), 24.dpToPx())
                    addBounceEffect()
                    setOnClickListener {
                        showDeleteRegionDialog(groupName, subMap, rawExercisesList)
                    }
                }

                fun startGroupDrag(): Boolean {
                    if (isWorkoutSession) return false

                    groupCard.startDragAndDrop(
                        ClipData.newPlainText(
                            "gymbuddy_group_drag",
                            groupCard.tag?.toString().orEmpty()
                        ),
                        View.DragShadowBuilder(groupHeaderRow),
                        groupCard,
                        0
                    )
                    return true
                }

                val groupDragHandle = TextView(this).apply {
                    text = "≡"
                    textSize = 28f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(subTextColor)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    contentDescription = "$groupName kas grubunu sürükle"
                    background = createRoundedBg(
                        Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5"),
                        100f,
                        1,
                        Color.parseColor(if (isDarkMode) "#48484A" else "#D1D1D6")
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        38.dpToPx(),
                        38.dpToPx()
                    ).apply {
                        setMargins(8.dpToPx(), 0, 12.dpToPx(), 0)
                    }
                    visibility = if (isWorkoutSession) View.GONE else View.VISIBLE
                    addBounceEffect()
                    setOnLongClickListener { startGroupDrag() }
                }

                if (!isWorkoutSession) {
                    // Başlık satırını basılı tutmak da ≡ tutamacıyla aynı sürüklemeyi başlatır.
                    groupHeaderRow.setOnLongClickListener { startGroupDrag() }
                }

                groupHeaderRow.addView(groupIcon)
                groupHeaderRow.addView(groupHeader)
                groupHeaderRow.addView(groupDragHandle)
                groupHeaderRow.addView(addExerciseIcon)
                groupHeaderRow.addView(deleteRegionIcon)
                groupCard.addView(groupHeaderRow)

                val subGroupEntries = subMap.entries.toList()
                for ((subGroupIndex, subGroupEntry) in subGroupEntries.withIndex()) {
                    val subGroupName = subGroupEntry.key
                    val exercises = subGroupEntry.value
                    var subCompletedCount = 0
                    val subTotalCount = exercises.size

                    val subGroupCard = LinearLayout(this).apply {
                        // YENİ: İç kartlara da ince çerçeve ve derinlik eklendi
                        orientation = LinearLayout.VERTICAL; background = createRoundedBg(subCardColor, 32f, 2, strokeColorSub); elevation = 8f
                        setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16.dpToPx()) }
                        tag = "SUB_$subGroupName"
                    }

                    subGroupCard.setOnDragListener(dragListener)

                    val subHeaderRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(8.dpToPx(), 0, 0, 12.dpToPx())
                    }

                    val subHeader = TextView(this).apply {
                        text = subGroupName.uppercase()
                        textSize = 14f
                        setPremiumFont(isBold = true)
                        setTextColor(accentColor)
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    }

                    val upButton = createSubGroupMoveButton("↑", subGroupIndex > 0) {
                        moveSubGroupCard(subGroupCard, -1)
                    }.apply { tag = "SUB_MOVE_UP" }

                    val downButton = createSubGroupMoveButton("↓", subGroupIndex < subGroupEntries.lastIndex) {
                        moveSubGroupCard(subGroupCard, 1)
                    }.apply { tag = "SUB_MOVE_DOWN" }

                    subHeaderRow.addView(subHeader)
                    subHeaderRow.addView(upButton)
                    subHeaderRow.addView(downButton)
                    subGroupCard.addView(subHeaderRow)

                    for (exerciseName in exercises) {
                        var isCompleted = completedWorkoutExercises.contains(exerciseName)

                        val exCard = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                            background = createRoundedBg(Color.TRANSPARENT, 24f, 0, Color.TRANSPARENT)
                            setPadding(8.dpToPx(), 16.dpToPx(), 8.dpToPx(), 16.dpToPx())
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                            tag = "EX_$exerciseName"
                        }

                        exCard.setOnLongClickListener {
                            exCard.startDragAndDrop(
                                ClipData.newPlainText("gymbuddy_drag", exCard.tag?.toString().orEmpty()),
                                View.DragShadowBuilder(exCard),
                                exCard,
                                View.DRAG_FLAG_OPAQUE
                            )
                            true
                        }
                        exCard.setOnDragListener(dragListener)

                        val checkIcon = if (isWorkoutSession) {
                            ImageView(this).apply {
                                setImageResource(if (isCompleted) R.drawable.ic_circle_check else R.drawable.ic_circle_empty)
                                setColorFilter(if (isCompleted) completedIconColor else subTextColor)
                                layoutParams = LinearLayout.LayoutParams(28.dpToPx(), 28.dpToPx()).apply {
                                    setMargins(0, 0, 16.dpToPx(), 0)
                                }
                                addBounceEffect()
                            }
                        } else null

                        val exTextColumn = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        }

                        val exNameText = TextView(this).apply {
                            text = exerciseName
                            textSize = 15f
                            setPremiumFont(isBold = true)
                            setTextColor(textColor)
                        }

                        exTextColumn.addView(exNameText)
                        exTextColumn.addView(
                            createExerciseInputPanel(
                                exerciseName = exerciseName,
                                textColor = textColor,
                                subTextColor = subTextColor,
                                accentColor = accentColor,
                                strokeColor = strokeColorSub,
                                cardColor = Color.parseColor(if (isDarkMode) "#222224" else "#F7F7F8")
                            )
                        )

                        val infoIcon = ImageView(this).apply {
                            setImageResource(R.drawable.ic_info); setColorFilter(subTextColor)
                            layoutParams = LinearLayout.LayoutParams(24.dpToPx(), 24.dpToPx()).apply { setMargins(16.dpToPx(), 0, 16.dpToPx(), 0) }
                            addBounceEffect()
                            setOnClickListener { showExerciseInfoDialog(exerciseName, subGroupName) }
                        }

                        val deleteExIcon = ImageView(this).apply {
                            setImageResource(R.drawable.ic_remove)
                            setColorFilter(Color.parseColor("#FF5252"))
                            layoutParams = LinearLayout.LayoutParams(20.dpToPx(), 20.dpToPx())
                            addBounceEffect()
                            setOnClickListener {
                                showDeleteExerciseDialog(exerciseName, rawExercisesList)
                            }
                        }

                        if (isCompleted) {
                            exCard.background = createRoundedBg(completedBgColor, 24f, 2, completedStrokeColor)
                            exNameText.setTextColor(subTextColor)
                            exNameText.alpha = 0.75f
                        }

                        checkIcon?.let { exCard.addView(it) }
                        exCard.addView(exTextColumn); exCard.addView(infoIcon); exCard.addView(deleteExIcon)

                        checkIcon?.let { completionIcon ->
                            completionIcon.setOnClickListener {
                                isCompleted = !isCompleted
                                if (isCompleted) {
                                    completedWorkoutExercises.add(exerciseName)
                                    subCompletedCount++
                                    mainCompletedCount++
                                    exCard.background = createRoundedBg(completedBgColor, 24f, 2, completedStrokeColor)
                                    completionIcon.setImageResource(R.drawable.ic_circle_check)
                                    completionIcon.setColorFilter(completedIconColor)
                                    exNameText.setTextColor(subTextColor)
                                    exNameText.alpha = 0.75f
                                } else {
                                    completedWorkoutExercises.remove(exerciseName)
                                    subCompletedCount--
                                    mainCompletedCount--
                                    exCard.background = createRoundedBg(Color.TRANSPARENT, 24f, 0, Color.TRANSPARENT)
                                    completionIcon.setImageResource(R.drawable.ic_circle_empty)
                                    completionIcon.setColorFilter(subTextColor)
                                    exNameText.setTextColor(textColor)
                                    exNameText.alpha = 1f
                                }

                                if (subCompletedCount == subTotalCount) {
                                    subGroupCard.background = createRoundedBg(completedBgColor, 32f, 2, completedStrokeColor)
                                } else {
                                    subGroupCard.background = createRoundedBg(subCardColor, 32f, 2, strokeColorSub)
                                }

                                if (mainCompletedCount == mainTotalCount) {
                                    groupCard.background = createRoundedBg(completedBgColor, 48f, 2, completedStrokeColor)
                                } else {
                                    groupCard.background = createRoundedBg(cardColor, 48f, 2, strokeColorMain)
                                }
                            }
                        }
                        subGroupCard.addView(exCard)
                    }
                    groupCard.addView(subGroupCard)
                }
                container.addView(groupCard)
            }
        }

        if (!isWorkoutSession) {
            container.addView(
                createSectionActionCard(
                    title = "KAS GRUBU EKLE",
                    subtitle = "Programına yeni bir kas bölgesi ve hareket ekle",
                    actionText = "EKLE",
                    bottomMarginDp = 14
                ) {
                    showAddRegionDialog(rawExercisesList)
                }
            )

            container.addView(createProgramDayNoteCard())
        }

        val finishWorkoutBtn = Button(this).apply {
            text = "İDMANI BİTİR"
            setBackgroundColor(Color.parseColor("#4CAF50"))
            setTextColor(Color.WHITE); setPremiumFont(isBold = true)
            background = createRoundedBg(Color.parseColor("#4CAF50"), 100f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 60.dpToPx()).apply { setMargins(0, 16.dpToPx(), 0, 32.dpToPx()) }
            elevation = 16f
            addBounceEffect()

            setOnClickListener {
                chronometer.stop()
                val elapsedMillis = SystemClock.elapsedRealtime() - chronometer.base
                val elapsedSeconds = elapsedMillis / 1000

                val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

                val sessionDetails = buildWorkoutHistoryDetails(rawExercisesList)
                getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
                    .edit()
                    .putLong("LAST_WORKOUT_SECONDS", elapsedSeconds)
                    .putString("LAST_WORKOUT_NAME", dayName)
                    .putString("WORKOUT_HISTORY_$todayKey", "$dayName|$elapsedSeconds|${encodeValue(sessionDetails)}")
                    .apply()

                showSessionToast("Antrenman kaydedildi. Tebrikler 🎉")

                val summaryIntent = Intent(this@DayDetailActivity, WorkoutSummaryActivity::class.java).apply {
                    putExtra("DAY_NAME", dayName)
                    putExtra("WORKOUT_SECONDS", elapsedSeconds)
                    putExtra("WORKOUT_DETAILS", sessionDetails)
                    putExtra("WORKOUT_NOTE", sessionWorkoutNote)
                    putExtra("EXERCISE_INPUTS", serializeExerciseLogEntries(sessionExerciseInputs))
                    putStringArrayListExtra("EXERCISE_LIST", ArrayList(rawExercisesList))
                    putStringArrayListExtra("COMPLETED_EXERCISES", ArrayList(completedWorkoutExercises))
                }
                startActivity(summaryIntent)
                finish()
            }
        }
        if (isWorkoutSession) {
            container.addView(finishWorkoutBtn)
        }

        setContentView(mainContainer)
    }

    private fun createExerciseInputPanel(
        exerciseName: String,
        textColor: Int,
        subTextColor: Int,
        accentColor: Int,
        strokeColor: Int,
        cardColor: Int
    ): LinearLayout {
        val entry = getInputForExercise(exerciseName)
        val fieldBg = Color.parseColor(if (isDarkMode) "#202022" else "#FFFFFF")

        fun saveField(onChanged: () -> Unit) {
            onChanged()
            saveCurrentExerciseInputs()
        }

        fun labelText(label: String): TextView {
            return TextView(this).apply {
                text = label
                // V45: Dar telefonlarda "AĞIRLIK" yazısı iki satıra bölünmesin.
                textSize = if (label == "AĞIRLIK") 8.2f else 9.5f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(subTextColor)
                includeFontPadding = false
                maxLines = 1
                setSingleLine(true)
                ellipsize = android.text.TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 5.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
        }

        fun selectableField(label: String, value: String, hint: String, weight: Float, onClick: () -> Unit): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
                    setMargins(0, 0, 6.dpToPx(), 0)
                }
                addView(labelText(label))
                addView(TextView(context).apply {
                    val displayValue = when (label) {
                        "SET" -> normalizeSetValue(value)
                        "TEKRAR" -> normalizeRepValue(value)
                        else -> value
                    }
                    text = displayValue.ifBlank { hint }
                    textSize = 11.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(if (displayValue.isBlank()) subTextColor else textColor)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    minHeight = 0
                    setSingleLine(true)
                    background = createRoundedBg(fieldBg, 16f, 1, strokeColor)
                    setPadding(8.dpToPx(), 9.dpToPx(), 8.dpToPx(), 9.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        40.dpToPx()
                    )
                    addBounceEffect()
                    setOnClickListener { onClick() }
                })
            }
        }

        fun kgField(): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.10f).apply {
                    setMargins(0, 0, 0, 0)
                }
                addView(labelText("AĞIRLIK"))
                addView(EditText(context).apply {
                    setText(entry.weight)
                    hint = "kg"
                    textSize = 12f
                    setSingleLine(true)
                    setSelectAllOnFocus(false)
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    filters = arrayOf(InputFilter.LengthFilter(7))
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(textColor)
                    setHintTextColor(subTextColor)
                    includeFontPadding = false
                    minHeight = 0
                    background = createRoundedBg(fieldBg, 16f, 1, strokeColor)
                    setPadding(10.dpToPx(), 9.dpToPx(), 10.dpToPx(), 9.dpToPx())
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            entry.weight = s?.toString().orEmpty()
                            saveCurrentExerciseInputs()
                        }
                        override fun afterTextChanged(s: Editable?) {}
                    })
                })
            }
        }

        fun readOnlyField(label: String, value: String, weight: Float): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
                    setMargins(0, 0, 6.dpToPx(), 0)
                }
                addView(labelText(label))
                addView(TextView(context).apply {
                    val displayValue = when (label) {
                        "SET" -> normalizeSetValue(value)
                        "TEKRAR" -> normalizeRepValue(value)
                        else -> value.take(7)
                    }
                    text = displayValue.ifBlank { "-" }
                    textSize = 11.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(if (displayValue.isBlank()) subTextColor else textColor)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    setSingleLine(true)
                    background = createRoundedBg(fieldBg, 16f, 1, strokeColor)
                    setPadding(8.dpToPx(), 9.dpToPx(), 8.dpToPx(), 9.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        40.dpToPx()
                    )
                })
            }
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 20f, 1, strokeColor)
            setPadding(10.dpToPx(), 10.dpToPx(), 10.dpToPx(), 10.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 10.dpToPx(), 0, 0) }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL

                if (isWorkoutSession) {
                    addView(readOnlyField("SET", entry.sets, 0.76f))
                    addView(readOnlyField("TEKRAR", entry.reps, 1.18f))
                    addView(readOnlyField("AĞIRLIK", entry.weight, 1.10f))
                } else {
                    addView(selectableField("SET", entry.sets, "Seç", 0.76f) {
                        showSetChoiceDialog(entry.sets) { selectedSet ->
                            saveField { entry.sets = selectedSet }
                            renderScreen(getCurrentExerciseListFromPrefs())
                        }
                    })
                    addView(selectableField("TEKRAR", entry.reps, "Seç", 1.18f) {
                        showRepPickerDialog(entry.reps) { selectedRep ->
                            saveField { entry.reps = selectedRep }
                            renderScreen(getCurrentExerciseListFromPrefs())
                        }
                    })
                    addView(kgField())
                }
            })
        }
    }

    private fun showSetChoiceDialog(currentValue: String, onSelected: (String) -> Unit) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")
        val dialog = AlertDialog.Builder(this).create()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f, 2, strokeColor)
            setPadding(24.dpToPx(), 22.dpToPx(), 24.dpToPx(), 24.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "Set Sayısı"
            textSize = 21f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "1 ile 9 arasında seç."
            textSize = 12f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(0, 5.dpToPx(), 0, 16.dpToPx())
        })

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        for (number in 1..9) {
            val value = number.toString()
            val selected = currentValue == value
            row.addView(TextView(this).apply {
                text = value
                textSize = 16f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(if (selected) Color.BLACK else textColor)
                gravity = Gravity.CENTER
                background = createRoundedBg(
                    if (selected) accentColor else cardBg,
                    100f,
                    1,
                    if (selected) accentColor else strokeColor
                )
                layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                    setMargins(4.dpToPx(), 0, 4.dpToPx(), 0)
                }
                addBounceEffect()
                setOnClickListener {
                    onSelected(value)
                    dialog.dismiss()
                }
            })
        }

        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        })

        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }

    private fun showRepPickerDialog(currentValue: String, onSelected: (String) -> Unit) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")
        val dialog = AlertDialog.Builder(this).create()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f, 2, strokeColor)
            setPadding(24.dpToPx(), 22.dpToPx(), 24.dpToPx(), 24.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "Tekrar Sayısı"
            textSize = 21f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 14.dpToPx())
        })

        val picker = NumberPicker(this).apply {
            minValue = 1
            maxValue = 99
            value = currentValue.toIntOrNull()?.coerceIn(1, 99) ?: 10
            wrapSelectorWheel = true
            descendantFocusability = NumberPicker.FOCUS_BLOCK_DESCENDANTS
            background = createRoundedBg(cardBg, 24f, 1, strokeColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                150.dpToPx()
            )
        }
        root.addView(picker)

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 18.dpToPx(), 0, 0)
        }
        buttonRow.addView(TextView(this).apply {
            text = "Vazgeç"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f, 1, strokeColor)
            layoutParams = LinearLayout.LayoutParams(0, 52.dpToPx(), 1f).apply { setMargins(0, 0, 8.dpToPx(), 0) }
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })
        buttonRow.addView(TextView(this).apply {
            text = "Seç"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(0, 52.dpToPx(), 1f).apply { setMargins(8.dpToPx(), 0, 0, 0) }
            addBounceEffect()
            setOnClickListener {
                onSelected(picker.value.toString())
                dialog.dismiss()
            }
        })
        root.addView(buttonRow)

        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }

    private fun createProgramDayNoteCard(): LinearLayout {
        val savedNote = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .getString("${dayName}_PROGRAM_NOTE", "")
            .orEmpty()

        return createSectionActionCard(
            title = "GÜN NOTU",
            subtitle = if (savedNote.isBlank()) {
                "Bu güne özel program notu ekle"
            } else {
                "Not kaydedildi; düzenlemek için aç"
            },
            actionText = if (savedNote.isBlank()) "AÇ" else "DÜZENLE",
            bottomMarginDp = 14
        ) {
            showProgramDayNoteDialog()
        }
    }

    private fun showProgramDayNoteDialog() {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")
        val savedNote = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .getString("${dayName}_PROGRAM_NOTE", "")
            .orEmpty()

        val dialog = AlertDialog.Builder(this).create()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 22.dpToPx(), 24.dpToPx(), 22.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "$dayName Notu"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Bu alan programın içinde kalır; antrenman takvim notlarına karışmaz."
            textSize = 12.5f
            setPremiumFont(isBold = false, isItalic = false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(0, 6.dpToPx(), 0, 14.dpToPx())
        })

        val noteInput = EditText(this).apply {
            setText(savedNote)
            hint = "Bu gün için kapsamlı program notunu yaz...\nÖrn: tempo, dikkat edilecek hareketler, alternatifler..."
            textSize = 14f
            minLines = 8
            maxLines = 14
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPremiumFont(false, false)
            setTextColor(textColor)
            setHintTextColor(subTextColor)
            gravity = Gravity.TOP or Gravity.START
            background = createRoundedBg(cardBg, 24f, 1, strokeColor)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                260.dpToPx()
            ).apply { setMargins(0, 0, 0, 18.dpToPx()) }
        }
        root.addView(noteInput)

        val buttonRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttonRow.addView(TextView(this).apply {
            text = "Vazgeç"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f, 1, strokeColor)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(0, 0, 8.dpToPx(), 0) }
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })
        buttonRow.addView(TextView(this).apply {
            text = "Kaydet"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(8.dpToPx(), 0, 0, 0) }
            addBounceEffect()
            setOnClickListener {
                saveProgramDayNote(noteInput.text?.toString().orEmpty())
                dialog.dismiss()
                renderScreen(getCurrentExerciseListFromPrefs())
            }
        })
        root.addView(buttonRow)

        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun buildWorkoutNoteTemplate(): String {
        val exercises = getCurrentExerciseListFromPrefs()
        if (exercises.isEmpty()) return ""
        return exercises.joinToString("\n\n") { exercise -> "$exercise için not:" }
    }

    private fun showWorkoutNoteDialog() {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")
        val noteTemplate = buildWorkoutNoteTemplate()
        val initialNote = sessionWorkoutNote.ifBlank { noteTemplate }

        val dialog = AlertDialog.Builder(this).create()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 22.dpToPx(), 24.dpToPx(), 22.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "$dayName Notları"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        })

        root.addView(TextView(this).apply {
            text = "Bugünkü hareketler hazır başlık olarak eklendi. Bu not idmanı bitirince takvim kaydına geçer."
            textSize = 12.5f
            setPremiumFont(isBold = false, isItalic = false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(0, 6.dpToPx(), 0, 14.dpToPx())
            setLineSpacing(0f, 1.18f)
        })

        val noteInput = EditText(this).apply {
            setText(initialNote)
            hint = "Bugünkü hareketler için not yaz..."
            textSize = 14f
            minLines = 8
            maxLines = 14
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPremiumFont(false, false)
            setTextColor(textColor)
            setHintTextColor(subTextColor)
            gravity = Gravity.TOP or Gravity.START
            background = createRoundedBg(cardBg, 24f, 1, strokeColor)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                280.dpToPx()
            ).apply { setMargins(0, 0, 0, 18.dpToPx()) }
            if (initialNote.isNotBlank()) setSelection(initialNote.length)
        }
        root.addView(noteInput)

        val buttonRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttonRow.addView(TextView(this).apply {
            text = "Vazgeç"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f, 1, strokeColor)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(0, 0, 8.dpToPx(), 0) }
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })
        buttonRow.addView(TextView(this).apply {
            text = "Kaydet"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(8.dpToPx(), 0, 0, 0) }
            addBounceEffect()
            setOnClickListener {
                sessionWorkoutNote = noteInput.text?.toString().orEmpty()
                saveSessionWorkoutNote()
                dialog.dismiss()
                renderScreen(getCurrentExerciseListFromPrefs())
            }
        })
        root.addView(buttonRow)

        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun createGroupNoteButton(groupName: String, subTextColor: Int, accentColor: Int, cardColor: Int, strokeColor: Int): TextView {
        val hasNote = !sessionGroupNotes[groupName].isNullOrBlank()
        return TextView(this).apply {
            text = if (hasNote) "Not ✓" else "Not"
            textSize = 11f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(if (hasNote) Color.BLACK else accentColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(if (hasNote) accentColor else cardColor, 100f, 1, if (hasNote) accentColor else strokeColor)
            setPadding(10.dpToPx(), 7.dpToPx(), 10.dpToPx(), 7.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(8.dpToPx(), 0, 8.dpToPx(), 0) }
            addBounceEffect()
            setOnClickListener { showGroupNoteDialog(groupName) }
        }
    }

    private fun showGroupNoteDialog(groupName: String) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")

        val dialog = AlertDialog.Builder(this).create()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(26.dpToPx(), 24.dpToPx(), 26.dpToPx(), 24.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "$groupName Notu"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        })

        val noteInput = EditText(this).apply {
            setText(sessionGroupNotes[groupName].orEmpty())
            hint = "Bu bölge için antrenman notu..."
            textSize = 14f
            minLines = 4
            maxLines = 8
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPremiumFont(false, false)
            setTextColor(textColor)
            setHintTextColor(subTextColor)
            background = createRoundedBg(cardBg, 24f, 1, strokeColor)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 18.dpToPx(), 0, 18.dpToPx()) }
        }
        root.addView(noteInput)

        val buttonRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttonRow.addView(TextView(this).apply {
            text = "Vazgeç"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f, 1, strokeColor)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(0, 0, 8.dpToPx(), 0) }
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })
        buttonRow.addView(TextView(this).apply {
            text = "Kaydet"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(8.dpToPx(), 0, 0, 0) }
            addBounceEffect()
            setOnClickListener {
                val note = noteInput.text?.toString().orEmpty()
                if (note.isBlank()) sessionGroupNotes.remove(groupName) else sessionGroupNotes[groupName] = note
                saveSessionGroupNotes()
                dialog.dismiss()
                renderScreen(getCurrentExerciseListFromPrefs())
            }
        })
        root.addView(buttonRow)

        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }

    private fun getCurrentExerciseListFromPrefs(): MutableList<String> {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val list = sharedPref.getString("${dayName}_secilen_hareketler_liste", null)
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toMutableList()
        if (list != null) return list
        return (sharedPref.getStringSet("${dayName}_secilen_hareketler", emptySet()) ?: emptySet()).toMutableList()
    }

    private fun saveOrderFromViews() {
        val newOrderedList = mutableListOf<String>()
        for (i in 0 until container.childCount) {
            val groupCard = container.getChildAt(i) as? LinearLayout ?: continue
            if (groupCard.tag?.toString()?.startsWith("GROUP_") == true) {
                for (j in 0 until groupCard.childCount) {
                    val subGroupCard = groupCard.getChildAt(j) as? LinearLayout ?: continue
                    if (subGroupCard.tag?.toString()?.startsWith("SUB_") == true) {
                        for (k in 0 until subGroupCard.childCount) {
                            val exCard = subGroupCard.getChildAt(k) as? LinearLayout ?: continue
                            val tag = exCard.tag?.toString() ?: ""
                            if (tag.startsWith("EX_")) {
                                newOrderedList.add(tag.replace("EX_", ""))
                            }
                        }
                    }
                }
            }
        }
        getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE).edit().putString("${dayName}_secilen_hareketler_liste", newOrderedList.joinToString(",")).apply()
    }

    private fun showExerciseSelectionDialog(regionName: String, currentExercisesList: MutableList<String>) {
        val targetEnum = MuscleGroup.values().find { it.displayName == regionName }
        val availableExercises = if (targetEnum != null) {
            WorkoutRepository.allExercises.filter { it.muscleGroup == targetEnum }
        } else {
            emptyList()
        }

        if (availableExercises.isEmpty()) {
            Toast.makeText(this, "Bu kategori için hazır hareket bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")
        val starColor = Color.parseColor("#FFC107")
        val turkishLocale = Locale("tr", "TR")
        var currentSortMode = "DEFAULT"

        val dialog = AlertDialog.Builder(this).create()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 22.dpToPx(), 24.dpToPx(), 24.dpToPx())
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleBox.addView(TextView(this).apply {
            text = "$regionName Kütüphanesi"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
        })
        titleBox.addView(TextView(this).apply {
            text = "Eklemek istediğin hareketi seç."
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })

        val sortBtn = TextView(this).apply {
            text = "⇅"
            textSize = 22f
            gravity = Gravity.CENTER
            setPremiumFont(isBold = true)
            setTextColor(accentColor)
            background = createRoundedBg(cardBg, 100f, 1, strokeColor)
            layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                setMargins(0, 0, 10.dpToPx(), 0)
            }
            addBounceEffect()
        }

        val closeBtn = TextView(this).apply {
            text = "×"
            textSize = 26f
            gravity = Gravity.CENTER
            setPremiumFont(isBold = true)
            setTextColor(subTextColor)
            background = createRoundedBg(cardBg, 100f, 1, strokeColor)
            layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx())
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        }
        topRow.addView(titleBox)
        topRow.addView(sortBtn)
        topRow.addView(closeBtn)
        root.addView(topRow)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                520.dpToPx()
            ).apply { setMargins(0, 24.dpToPx(), 0, 0) }
        }

        val listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 8.dpToPx())
        }

        fun sortWithinSubGroup(exercises: List<Exercise>): List<Exercise> {
            return when (currentSortMode) {
                "STAR" -> exercises.sortedWith(
                    compareByDescending<Exercise> { recommendationStarCount(it.recommendation) }
                        .thenByDescending { difficultyRank(it.difficulty) }
                        .thenBy { it.name.lowercase(turkishLocale) }
                )
                "DIFFICULTY" -> exercises.sortedWith(
                    compareByDescending<Exercise> { difficultyRank(it.difficulty) }
                        .thenByDescending { recommendationStarCount(it.recommendation) }
                        .thenBy { it.name.lowercase(turkishLocale) }
                )
                "AZ" -> exercises.sortedBy { it.name.lowercase(turkishLocale) }
                else -> exercises
            }
        }

        fun createExerciseCard(ex: Exercise): LinearLayout {
            val exCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = createRoundedBg(cardBg, 26f, 1, strokeColor)
                elevation = 6f
                setPadding(18.dpToPx(), 18.dpToPx(), 18.dpToPx(), 18.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
                addBounceEffect()
            }

            val titleRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            titleRow.addView(TextView(this).apply {
                text = ex.name
                textSize = 15f
                setPremiumFont(isBold = true)
                setTextColor(textColor)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            titleRow.addView(TextView(this).apply {
                text = formatRecommendationStars(ex.recommendation)
                textSize = 12f
                setPremiumFont(isBold = true)
                setTextColor(starColor)
                setPadding(12.dpToPx(), 0, 0, 0)
            })

            val difficultyColor = when {
                ex.difficulty.contains("Düşük") || ex.difficulty.contains("Kolay") -> Color.parseColor("#4CAF50")
                ex.difficulty.contains("Orta") -> Color.parseColor("#FF9800")
                else -> Color.parseColor("#F44336")
            }
            val detailsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 12.dpToPx(), 0, 0)
            }
            detailsRow.addView(TextView(this).apply {
                text = ex.difficulty.uppercase(Locale.getDefault())
                textSize = 10f
                setPremiumFont(isBold = true)
                setTextColor(Color.WHITE)
                background = createRoundedBg(difficultyColor, 100f)
                setPadding(12.dpToPx(), 6.dpToPx(), 12.dpToPx(), 6.dpToPx())
            })

            exCard.addView(titleRow)
            exCard.addView(detailsRow)
            exCard.setOnClickListener {
                if (!currentExercisesList.contains(ex.name)) {
                    currentExercisesList.add(ex.name)
                    getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
                        .edit()
                        .putString("${dayName}_secilen_hareketler_liste", currentExercisesList.joinToString(","))
                        .apply()
                    dialog.dismiss()
                    renderScreen(currentExercisesList)
                } else {
                    Toast.makeText(this@DayDetailActivity, "Bu hareket zaten ekli.", Toast.LENGTH_SHORT).show()
                }
            }
            return exCard
        }

        fun renderExerciseList() {
            listContainer.removeAllViews()

            val groupedExercises = availableExercises.groupBy { it.subGroup.displayName }
            for ((subRegion, exercises) in groupedExercises) {
                listContainer.addView(TextView(this).apply {
                    text = subRegion.uppercase(Locale("tr", "TR"))
                    textSize = 12f
                    setPremiumFont(isBold = true)
                    setTextColor(accentColor)
                    setPadding(4.dpToPx(), 18.dpToPx(), 0, 10.dpToPx())
                })

                for (ex in sortWithinSubGroup(exercises)) {
                    listContainer.addView(createExerciseCard(ex))
                }
            }
        }

        fun showSortMenu(anchor: View) {
            val popupRoot = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = createRoundedBg(dialogBg, 24f, 1, strokeColor)
                setPadding(8.dpToPx(), 8.dpToPx(), 8.dpToPx(), 8.dpToPx())
            }

            lateinit var popup: PopupWindow

            fun addSortOption(label: String, mode: String) {
                popupRoot.addView(TextView(this).apply {
                    text = label
                    textSize = 14f
                    gravity = Gravity.CENTER_VERTICAL
                    setPremiumFont(isBold = true)
                    setTextColor(if (currentSortMode == mode) accentColor else textColor)
                    background = createRoundedBg(if (currentSortMode == mode) cardBg else Color.TRANSPARENT, 18f)
                    setPadding(16.dpToPx(), 12.dpToPx(), 16.dpToPx(), 12.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 0, 0, 4.dpToPx()) }
                    addBounceEffect()
                    setOnClickListener {
                        currentSortMode = mode
                        renderExerciseList()
                        popup.dismiss()
                    }
                })
            }

            addSortOption("Yıldıza göre", "STAR")
            addSortOption("Zorluğa göre", "DIFFICULTY")
            addSortOption("A-Z", "AZ")

            popup = PopupWindow(
                popupRoot,
                220.dpToPx(),
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
            ).apply {
                isOutsideTouchable = true
                elevation = 18f
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            }
            popup.showAsDropDown(anchor, -178.dpToPx(), 8.dpToPx())
        }

        sortBtn.setOnClickListener { showSortMenu(sortBtn) }
        renderExerciseList()

        scrollView.setBackgroundColor(Color.TRANSPARENT)
        listContainer.setBackgroundColor(Color.TRANSPARENT)
        root.setBackgroundColor(Color.TRANSPARENT)
        root.background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
        scrollView.addView(listContainer)
        root.addView(scrollView)

        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }

    private fun showAddRegionDialog(currentExercisesList: MutableList<String>) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")

        val dialog = AlertDialog.Builder(this).create()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 22.dpToPx(), 24.dpToPx(), 24.dpToPx())
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleBox.addView(TextView(this).apply {
            text = "Kas Grubu Ekle"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
        })
        titleBox.addView(TextView(this).apply {
            text = "Programa eklemek istediğin bölgeyi seç."
            textSize = 13f
            setTextColor(subTextColor)
            setPremiumFont(false, false)
            setPadding(0, 4.dpToPx(), 0, 0)
        })
        val closeBtn = TextView(this).apply {
            text = "×"
            textSize = 26f
            gravity = Gravity.CENTER
            setPremiumFont(isBold = true)
            setTextColor(subTextColor)
            background = createRoundedBg(cardBg, 100f)
            layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx())
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        }
        topRow.addView(titleBox)
        topRow.addView(closeBtn)
        root.addView(topRow)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 22.dpToPx(), 0, 0) }
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        MuscleGroup.values().forEach { region ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = createRoundedBg(cardBg, 28f, 1, strokeColor)
                setPadding(18.dpToPx(), 18.dpToPx(), 18.dpToPx(), 18.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
                elevation = 6f
                addBounceEffect()
                setOnClickListener {
                    dialog.dismiss()
                    showExerciseSelectionDialog(region.displayName, currentExercisesList)
                }
            }
            card.addView(TextView(this).apply {
                text = region.displayName
                textSize = 16f
                setPremiumFont(isBold = true)
                setTextColor(textColor)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            card.addView(TextView(this).apply {
                text = "›"
                textSize = 30f
                setPremiumFont(isBold = true)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
            })
            list.addView(card)
        }
        scrollView.addView(list)
        root.addView(scrollView)

        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }

    private fun showDeleteRegionDialog(
        groupName: String,
        subMap: LinkedHashMap<String, MutableList<String>>,
        rawExercisesList: MutableList<String>
    ) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val dangerColor = Color.parseColor("#FF5252")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")
        val dialog = AlertDialog.Builder(this).create()
        val exerciseCount = subMap.values.sumOf { it.size }
        val subGroupCount = subMap.keys.size

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(26.dpToPx(), 26.dpToPx(), 26.dpToPx(), 26.dpToPx())
        }
        root.addView(TextView(this).apply {
            text = "Kas Grubunu Sil"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = groupName
            textSize = 18f
            setPremiumFont(isBold = true)
            setTextColor(dangerColor)
            gravity = Gravity.CENTER
            setPadding(0, 14.dpToPx(), 0, 8.dpToPx())
        })
        root.addView(TextView(this).apply {
            text = "Bu işlem $subGroupCount alt bölge ve $exerciseCount hareketi programdan kaldıracak."
            textSize = 14f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
            setPadding(8.dpToPx(), 0, 8.dpToPx(), 22.dpToPx())
        })

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        buttonRow.addView(TextView(this).apply {
            text = "Vazgeç"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(0, 0, 8.dpToPx(), 0) }
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })
        buttonRow.addView(TextView(this).apply {
            text = "Sil"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = createRoundedBg(dangerColor, 100f)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(8.dpToPx(), 0, 0, 0) }
            addBounceEffect()
            setOnClickListener {
                subMap.values.forEach { subList ->
                    rawExercisesList.removeAll(subList)
                    subList.forEach { exerciseName ->
                        programExerciseInputs.remove(exerciseName)
                        sessionExerciseInputs.remove(exerciseName)
                    }
                }
                getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
                    .edit()
                    .putString("${dayName}_secilen_hareketler_liste", rawExercisesList.joinToString(","))
                    .putString("${dayName}_exercise_inputs", serializeExerciseLogEntries(programExerciseInputs))
                    .putString(sessionExerciseInputKey(), serializeExerciseLogEntries(sessionExerciseInputs))
                    .apply()
                dialog.dismiss()
                renderScreen(rawExercisesList)
            }
        })
        root.addView(buttonRow)
        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }

    private fun showDeleteExerciseDialog(exerciseName: String, rawExercisesList: MutableList<String>) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val dangerColor = Color.parseColor("#FF5252")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")
        val dialog = AlertDialog.Builder(this).create()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(26.dpToPx(), 26.dpToPx(), 26.dpToPx(), 26.dpToPx())
        }
        root.addView(TextView(this).apply {
            text = "Hareketi Sil"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = exerciseName
            textSize = 17f
            setPremiumFont(isBold = true)
            setTextColor(dangerColor)
            gravity = Gravity.CENTER
            setPadding(0, 14.dpToPx(), 0, 8.dpToPx())
        })
        root.addView(TextView(this).apply {
            text = "Bu hareket programdan kaldırılacak. Emin misin?"
            textSize = 14f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
            setPadding(8.dpToPx(), 0, 8.dpToPx(), 22.dpToPx())
        })
        val buttonRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttonRow.addView(TextView(this).apply {
            text = "Vazgeç"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(0, 0, 8.dpToPx(), 0) }
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })
        buttonRow.addView(TextView(this).apply {
            text = "Sil"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = createRoundedBg(dangerColor, 100f)
            layoutParams = LinearLayout.LayoutParams(0, 54.dpToPx(), 1f).apply { setMargins(8.dpToPx(), 0, 0, 0) }
            addBounceEffect()
            setOnClickListener {
                rawExercisesList.remove(exerciseName)
                programExerciseInputs.remove(exerciseName)
                sessionExerciseInputs.remove(exerciseName)
                getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
                    .edit()
                    .putString("${dayName}_secilen_hareketler_liste", rawExercisesList.joinToString(","))
                    .putString("${dayName}_exercise_inputs", serializeExerciseLogEntries(programExerciseInputs))
                    .putString(sessionExerciseInputKey(), serializeExerciseLogEntries(sessionExerciseInputs))
                    .apply()
                dialog.dismiss()
                renderScreen(rawExercisesList)
            }
        })
        root.addView(buttonRow)
        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }

    private fun showExerciseInfoDialog(exerciseName: String, targetMuscle: String) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
        val strokeColor = Color.parseColor(if (isDarkMode) "#34343A" else "#E5E5EA")
        val youtubeRed = Color.parseColor("#FF3B30")
        val tipText = WorkoutRepository.allExercises.find { it.name == exerciseName }?.description
            ?: "Ağırlığı kaldırırken nefes ver, indirirken kontrollü ol. Form bozulursa ağırlığı düşür."

        val dialog = AlertDialog.Builder(this).create()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(26.dpToPx(), 24.dpToPx(), 26.dpToPx(), 26.dpToPx())
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleBox.addView(TextView(this).apply {
            text = exerciseName
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
        })
        titleBox.addView(TextView(this).apply {
            text = "Hedef bölge: $targetMuscle"
            textSize = 13f
            setPremiumFont(isBold = true)
            setTextColor(accentColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })
        val closeBtn = TextView(this).apply {
            text = "×"
            textSize = 26f
            gravity = Gravity.CENTER
            setPremiumFont(isBold = true)
            setTextColor(subTextColor)
            background = createRoundedBg(cardBg, 100f)
            layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx())
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        }
        topRow.addView(titleBox)
        topRow.addView(closeBtn)
        root.addView(topRow)

        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardBg, 28f, 1, strokeColor)
            setPadding(18.dpToPx(), 18.dpToPx(), 18.dpToPx(), 18.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 22.dpToPx(), 0, 18.dpToPx()) }
            addView(TextView(context).apply {
                text = "Form İpucu"
                textSize = 13f
                setPremiumFont(isBold = true)
                setTextColor(accentColor)
            })
            addView(TextView(context).apply {
                text = tipText
                textSize = 14f
                setPremiumFont(false, false)
                setTextColor(textColor)
                setLineSpacing(0f, 1.35f)
                setPadding(0, 8.dpToPx(), 0, 0)
            })
        })

        root.addView(TextView(this).apply {
            text = "YouTube’da İzle"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = createRoundedBg(youtubeRed, 100f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                56.dpToPx()
            ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
            addBounceEffect()
            setOnClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode("$exerciseName nasıl yapılır gym")}")))
            }
        })

        root.addView(TextView(this).apply {
            text = "Anladım"
            textSize = 15f
            setPremiumFont(isBold = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                54.dpToPx()
            )
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })

        dialog.setView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }

    private fun recommendationStarCount(recommendation: String): Int {
        return recommendation.count { it == '⭐' }.coerceIn(1, 5)
    }

    private fun formatRecommendationStars(recommendation: String): String {
        return "⭐".repeat(recommendationStarCount(recommendation))
    }

    private fun difficultyRank(difficulty: String): Int {
        val normalized = difficulty.lowercase(Locale("tr", "TR"))
        return when {
            normalized.contains("çok yüksek") -> 4
            normalized.contains("yüksek") -> 3
            normalized.contains("orta") -> 2
            normalized.contains("düşük") || normalized.contains("kolay") -> 1
            else -> 2
        }
    }

    private fun getExerciseCategoryAndTarget(name: String): Pair<String, String> { val found = WorkoutRepository.allExercises.find { it.name.equals(name, ignoreCase = true) }; return if (found != null) Pair(found.muscleGroup.displayName, found.subGroup.displayName) else Pair("Diğer Hareketler", "Genel") }

    private fun createSectionActionCard(
        title: String,
        subtitle: String,
        actionText: String,
        bottomMarginDp: Int = 14,
        onClick: () -> Unit
    ): LinearLayout {
        val accentColor = Color.parseColor(if (isDarkMode) "#FFD54A" else "#E0A900")
        val titleColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subtitleColor = Color.parseColor(if (isDarkMode) "#A9A9AE" else "#6C675A")
        val strokeColor = Color.parseColor(if (isDarkMode) "#4A4428" else "#E6D899")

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
            minimumHeight = 94.dpToPx()
            setPadding(22.dpToPx(), 16.dpToPx(), 14.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, bottomMarginDp.dpToPx())
            }
            addBounceEffect()
            setOnClickListener { onClick() }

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
                    textSize = 19f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(titleColor)
                    includeFontPadding = false
                    maxLines = 2
                })

                addView(TextView(context).apply {
                    text = subtitle
                    textSize = 12.5f
                    setPremiumFont(isBold = false, isItalic = false)
                    setTextColor(subtitleColor)
                    includeFontPadding = false
                    maxLines = 2
                    setLineSpacing(0f, 1.10f)
                    setPadding(0, 7.dpToPx(), 10.dpToPx(), 0)
                })
            })

            addView(TextView(context).apply {
                text = actionText
                textSize = if (actionText.length > 5) 10.5f else 12f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(accentColor, 100f)
                layoutParams = LinearLayout.LayoutParams(
                    if (actionText.length > 5) 88.dpToPx() else 72.dpToPx(),
                    44.dpToPx()
                ).apply {
                    setMargins(12.dpToPx(), 0, 0, 0)
                }
            })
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
                setMargins(0, 0, 0, 24.dpToPx())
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


    private fun createRoundedBg(color: Int, radiusDp: Float, strokeWidth: Int = 0, strokeColor: Int = Color.TRANSPARENT): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density; if (strokeWidth > 0) setStroke(strokeWidth, strokeColor) }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}