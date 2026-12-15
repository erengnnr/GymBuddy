package com.example.gymbuddy

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.os.Build
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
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
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class HomeActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var bottomNav: LinearLayout
    private lateinit var navTabs: List<LinearLayout>
    private var isDarkMode = true
    private var isRoutineEditMode = false
    private val profileImageRequestCode = 4100
    private val workoutReminderChannelId = "gymbuddy_workout_reminders"
    private val workoutNotificationPermissionRequestCode = 5100
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var googleSignInClient: GoogleSignInClient? = null
    private val googleSignInRequestCode = 6200
    private var activeProfileAuthDialog: AlertDialog? = null
    private val sharedProgramCollection = "sharedPrograms"
    private val sharedProgramHost = "gymbuddy-83bed.web.app"

    private data class RoutineEditDay(
        val originalName: String,
        var currentName: String
    )

    private var routineEditDays = mutableListOf<RoutineEditDay>()

    // Sihirbaz Değişkenleri
    private var currentWizardStep = 1
    private var tempSelectedDay = "Haftada 3 Gün"
    private var tempIsHypertrophy = true
    private var tempIsStrength = false
    private var tempIsFatLoss = false
    private var tempIsFemale = false
    private var tempIsThreeDayBeginner = true
    private var wizardMode = "HOME"
    private var customProgramDayCount = 3
    private var selectedCalendarKey: String? = null
    private var isCalendarExpanded = false
    private var resetWizardAfterRoutineTransition = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", true)
        firebaseAuth = FirebaseAuth.getInstance()
        firebaseAuth.setLanguageCode("tr")
        firestore = FirebaseFirestore.getInstance()
        configureGoogleSignIn()
        ensureWorkoutReminderChannel()
        requestWorkoutNotificationPermissionIfNeeded()

        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")

        val rootLayout = FrameLayout(this).apply {
            setBackgroundColor(bgColor)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        viewPager = ViewPager2(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            adapter = PagerAdapter()
            offscreenPageLimit = 5
        }
        rootLayout.addView(viewPager)

        bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = createRoundedBg(cardColor, 100f)
            setPadding(8.dpToPx(), 16.dpToPx(), 8.dpToPx(), 16.dpToPx())
            elevation = 24f
            weightSum = 5f
            val params = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
            params.gravity = Gravity.BOTTOM
            params.setMargins(24.dpToPx(), 0, 24.dpToPx(), 24.dpToPx())
            layoutParams = params
        }

        // YENİ: EMOJİLER YERİNE GERÇEK İKONLAR (R.drawable...) EKLENDİ
        navTabs = listOf(
            createNavTab(R.drawable.ic_wizard, "Sihirbaz", 0),
            createNavTab(R.drawable.ic_program, "Programım", 1),
            createNavTab(R.drawable.ic_workout, "Antrenman", 2),
            createNavTab(R.drawable.ic_explore, "Keşfet", 3),
            createNavTab(R.drawable.ic_account, "Profil", 4)
        )
        navTabs.forEach { bottomNav.addView(it) }
        rootLayout.addView(bottomNav)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateNavSelection(position)
            }

            override fun onPageScrollStateChanged(state: Int) {
                if (
                    state == ViewPager2.SCROLL_STATE_IDLE &&
                    resetWizardAfterRoutineTransition &&
                    viewPager.currentItem == 1
                ) {
                    resetWizardAfterRoutineTransition = false
                    wizardMode = "HOME"
                    currentWizardStep = 1

                    // Sihirbazı ancak Programım geçişi tamamen bittikten sonra sıfırla.
                    // Böylece geçiş sırasında sihirbaz ana ekranı bir anlığına görünmez.
                    viewPager.adapter?.notifyItemChanged(0)
                }
            }
        })

        setContentView(rootLayout)

        val startTab = intent.getIntExtra("START_TAB", 2)
        viewPager.setCurrentItem(startTab, false)
        if (intent.getBooleanExtra("SHOW_AUTH", false)) {
            viewPager.post {
                if (firebaseAuth.currentUser == null) showProfileAuthDialog(startWithCreateAccount = false)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewPager.adapter?.notifyDataSetChanged()
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val isWizardTabOpen = ::viewPager.isInitialized && viewPager.currentItem == 0

        if (isWizardTabOpen) {
            when {
                wizardMode == "RECOMMENDED" && currentWizardStep > 1 -> {
                    currentWizardStep--
                    viewPager.adapter?.notifyDataSetChanged()
                    return
                }
                wizardMode != "HOME" -> {
                    wizardMode = "HOME"
                    currentWizardStep = 1
                    viewPager.adapter?.notifyDataSetChanged()
                    return
                }
            }
        }

        super.onBackPressed()
    }


    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == googleSignInRequestCode) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val account = task.getResult(ApiException::class.java)
                val idToken = account.idToken
                if (idToken.isNullOrBlank()) {
                    showThemedToast("Google giriş anahtarı alınamadı.", isError = true)
                    return
                }
                signInWithGoogleToken(idToken)
            } catch (_: Exception) {
                showThemedToast("Google ile giriş iptal edildi veya başarısız oldu.", isError = true)
            }
            return
        }

        if (requestCode == profileImageRequestCode && resultCode == RESULT_OK) {
            val selectedImageUri = data?.data ?: return
            contentResolver.takePersistableUriPermissionSafe(selectedImageUri)
            getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
                .edit()
                .putString("PROFILE_IMAGE_URI", selectedImageUri.toString())
                .apply()
            viewPager.adapter?.notifyDataSetChanged()
        }
    }

    private fun android.content.ContentResolver.takePersistableUriPermissionSafe(uri: Uri) {
        try {
            takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
            // Galeri sağlayıcısı kalıcı izin desteklemiyorsa sorun değil; URI yine bu oturumda kullanılabilir.
        }
    }

    // --- MİKRO ANİMASYON ---
    private fun View.addBounceEffect() {
        this.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(100).start() }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.animate().scaleX(1f).scaleY(1f).setDuration(100).start() }
            }
            false
        }
    }

    // --- TİPOGRAFİ ---
    private fun TextView.setPremiumFont(isBold: Boolean = false, isItalic: Boolean = false) {
        try {
            val fontRes = when {
                isBold && isItalic -> R.font.poppinsbolditalic
                isBold -> R.font.poppinsbold
                isItalic -> R.font.poppinsitalic
                else -> R.font.poppinsregular
            }
            val customTypeface = ResourcesCompat.getFont(context, fontRes)
            this.typeface = customTypeface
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

    inner class PagerAdapter : RecyclerView.Adapter<PagerAdapter.PageViewHolder>() {
        inner class PageViewHolder(val container: FrameLayout) : RecyclerView.ViewHolder(container)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
            return PageViewHolder(FrameLayout(this@HomeActivity).apply { layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT) })
        }
        override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
            holder.container.removeAllViews()
            val pageView = when (position) {
                0 -> buildWizardView()
                1 -> buildRoutineView()
                2 -> buildDashboardView()
                3 -> buildDiscoverView()
                else -> buildProfileView()
            }
            holder.container.addView(pageView)
        }
        override fun getItemCount(): Int = 5
    }

    // ========================================================================
    // SAYFA 0: PROGRAMIM
    // ========================================================================
    private fun buildRoutineView(): View {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val kayitliProgram = sharedPref.getString("KAYITLI_PROGRAM", null)

        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val dangerColor = Color.parseColor("#FF5252")
        val softButtonColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")

        val programDays = kayitliProgram
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val editAction = if (programDays.isNotEmpty()) {
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL

                addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_savebutton)
                    setColorFilter(accentColor)
                    background = createRoundedBg(softButtonColor, 100f, 2, Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA"))
                    setPadding(8.dpToPx(), 8.dpToPx(), 8.dpToPx(), 8.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(38.dpToPx(), 38.dpToPx()).apply {
                        setMargins(0, 0, 5.dpToPx(), 0)
                    }
                    addBounceEffect()
                    setOnClickListener { showSaveCurrentProgramDialog(programDays) }
                })

                addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_sharebutton)
                    setColorFilter(accentColor)
                    background = createRoundedBg(softButtonColor, 100f, 2, Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA"))
                    setPadding(8.dpToPx(), 8.dpToPx(), 8.dpToPx(), 8.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(38.dpToPx(), 38.dpToPx()).apply {
                        setMargins(0, 0, 5.dpToPx(), 0)
                    }
                    addBounceEffect()
                    setOnClickListener { shareCurrentProgram(programDays) }
                })

                addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_editbutton)
                    setColorFilter(if (isRoutineEditMode) Color.parseColor("#4CAF50") else accentColor)
                    background = createRoundedBg(
                        if (isRoutineEditMode) Color.parseColor(if (isDarkMode) "#1E3A2A" else "#E8F5E9") else softButtonColor,
                        100f,
                        2,
                        Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
                    )
                    setPadding(8.dpToPx(), 8.dpToPx(), 8.dpToPx(), 8.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(38.dpToPx(), 38.dpToPx())
                    addBounceEffect()

                    setOnClickListener {
                        if (!isRoutineEditMode) {
                            isRoutineEditMode = true
                            routineEditDays = programDays
                                .map { RoutineEditDay(originalName = it, currentName = it) }
                                .toMutableList()
                            viewPager.adapter?.notifyDataSetChanged()
                        } else {
                            val saved = saveRoutineEditChanges()
                            if (saved) {
                                isRoutineEditMode = false
                                routineEditDays.clear()
                                viewPager.adapter?.notifyDataSetChanged()
                            }
                        }
                    }
                })
            }
        } else null

        mainContainer.addView(createPageToolbar("Programım", editAction, titleTextSize = 16f))

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 170.dpToPx())
        }
        scrollView.addView(container)
        mainContainer.addView(scrollView)

        if (programDays.isEmpty()) {
            container.addView(TextView(this).apply {
                text = "Kayıtlı bir programın yok.\nSihirbaz'dan oluşturabilirsin."
                textSize = 16f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                gravity = Gravity.CENTER
                setPadding(0, 64.dpToPx(), 0, 0)
            })
            return mainContainer
        }

        if (isRoutineEditMode && routineEditDays.isEmpty()) {
            routineEditDays = programDays
                .map { RoutineEditDay(originalName = it, currentName = it) }
                .toMutableList()
        }

        val visibleDays = if (isRoutineEditMode) {
            routineEditDays
        } else {
            programDays.map { RoutineEditDay(originalName = it, currentName = it) }
        }

        val routineCardViews = mutableListOf<View>()
        var routineDraggingView: View? = null
        var routineDragStartIndex = -1
        var routineInsertIndex = -1
        var routineDragActive = false
        var routineLastScreenY = 0f

        val routineInsertIndicator = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(14.dpToPx(), 4.dpToPx(), 14.dpToPx(), 8.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                28.dpToPx()
            ).apply { setMargins(0, -4.dpToPx(), 0, 8.dpToPx()) }

            addView(TextView(context).apply {
                text = "BURAYA TAŞINACAK"
                textSize = 10f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                includeFontPadding = false
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            })

            addView(View(context).apply {
                background = createRoundedBg(accentColor, 100f)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    3.dpToPx()
                ).apply { setMargins(0, 5.dpToPx(), 0, 0) }
            })
        }

        fun removeRoutineInsertIndicator() {
            (routineInsertIndicator.parent as? ViewGroup)?.removeView(routineInsertIndicator)
        }

        fun updateRoutineDragScreenY(targetView: View, event: DragEvent) {
            val targetLocation = IntArray(2)
            targetView.getLocationOnScreen(targetLocation)
            routineLastScreenY = targetLocation[1] + event.y
        }

        fun calculateRoutineInsertIndex(screenY: Float): Int {
            if (routineCardViews.isEmpty()) return 0

            routineCardViews.forEachIndexed { index, card ->
                val location = IntArray(2)
                card.getLocationOnScreen(location)
                val cardMiddleY = location[1] + card.height / 2f
                if (screenY < cardMiddleY) return index
            }

            return routineCardViews.size
        }

        fun showRoutineInsertIndicator(insertIndex: Int) {
            val safeIndex = insertIndex.coerceIn(0, routineCardViews.size)
            if (safeIndex == routineInsertIndex && routineInsertIndicator.parent != null) return

            routineInsertIndex = safeIndex
            removeRoutineInsertIndicator()

            val childIndex = when {
                routineCardViews.isEmpty() -> 0
                safeIndex >= routineCardViews.size -> {
                    val lastCardIndex = container.indexOfChild(routineCardViews.last())
                    if (lastCardIndex == -1) container.childCount else lastCardIndex + 1
                }
                else -> {
                    val anchorIndex = container.indexOfChild(routineCardViews[safeIndex])
                    if (anchorIndex == -1) container.childCount else anchorIndex
                }
            }

            container.addView(routineInsertIndicator, childIndex.coerceIn(0, container.childCount))
        }

        fun updateRoutineInsertIndicatorFromLastPosition() {
            if (!routineDragActive) return
            showRoutineInsertIndicator(calculateRoutineInsertIndex(routineLastScreenY))
        }

        val routineAutoScrollRunnable = object : Runnable {
            override fun run() {
                if (!routineDragActive) return

                val scrollLocation = IntArray(2)
                scrollView.getLocationOnScreen(scrollLocation)
                val yInsideScroll = routineLastScreenY - scrollLocation[1]
                val edgeZone = 112.dpToPx().toFloat()
                val topDistance = yInsideScroll
                val bottomDistance = scrollView.height - yInsideScroll

                val scrollStep = when {
                    topDistance < edgeZone -> {
                        val distance = (edgeZone - topDistance).coerceAtLeast(1f)
                        -(Math.log1p((distance / edgeZone * 12f).toDouble()) * 13.5).toInt().coerceAtLeast(3)
                    }
                    bottomDistance < edgeZone -> {
                        val distance = (edgeZone - bottomDistance).coerceAtLeast(1f)
                        (Math.log1p((distance / edgeZone * 12f).toDouble()) * 13.5).toInt().coerceAtLeast(3)
                    }
                    else -> 0
                }.coerceIn(-30, 30)

                if (scrollStep != 0 && scrollView.canScrollVertically(if (scrollStep > 0) 1 else -1)) {
                    scrollView.scrollBy(0, scrollStep)
                    updateRoutineInsertIndicatorFromLastPosition()
                }

                scrollView.postOnAnimation(this)
            }
        }

        fun startRoutineDrag(draggedView: View) {
            if (routineDragActive) return

            routineDraggingView = draggedView
            routineDragStartIndex = routineCardViews.indexOf(draggedView)
            routineInsertIndex = -1

            val draggedLocation = IntArray(2)
            draggedView.getLocationOnScreen(draggedLocation)
            routineLastScreenY = draggedLocation[1] + draggedView.height / 2f
            routineDragActive = true

            draggedView.animate().cancel()
            draggedView.alpha = 0.46f
            draggedView.elevation = 28f
            scrollView.postOnAnimation(routineAutoScrollRunnable)
        }

        fun finishRoutineDrag(commitChange: Boolean) {
            val draggedView = routineDraggingView
            val fromIndex = routineDragStartIndex
            val rawInsertIndex = routineInsertIndex.coerceIn(0, routineCardViews.size)

            routineDragActive = false
            routineDraggingView = null
            routineDragStartIndex = -1
            routineInsertIndex = -1
            removeRoutineInsertIndicator()

            draggedView?.let {
                it.animate().cancel()
                it.alpha = 1f
                it.elevation = 0f
            }

            if (!commitChange || draggedView == null || fromIndex !in routineEditDays.indices) return

            var toIndex = rawInsertIndex
            if (fromIndex < toIndex) toIndex--
            toIndex = toIndex.coerceIn(0, routineEditDays.lastIndex)

            if (toIndex != fromIndex) {
                val movedItem = routineEditDays.removeAt(fromIndex)
                routineEditDays.add(toIndex, movedItem)
                viewPager.adapter?.notifyDataSetChanged()
            }
        }

        val routineDragListener = View.OnDragListener { targetView, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> {
                    val draggedView = event.localState as? View ?: return@OnDragListener true
                    startRoutineDrag(draggedView)
                    true
                }

                DragEvent.ACTION_DRAG_LOCATION,
                DragEvent.ACTION_DRAG_ENTERED -> {
                    updateRoutineDragScreenY(targetView, event)
                    updateRoutineInsertIndicatorFromLastPosition()
                    true
                }

                DragEvent.ACTION_DROP -> {
                    updateRoutineDragScreenY(targetView, event)
                    updateRoutineInsertIndicatorFromLastPosition()
                    finishRoutineDrag(commitChange = true)
                    true
                }

                DragEvent.ACTION_DRAG_ENDED -> {
                    finishRoutineDrag(commitChange = event.result)
                    true
                }

                else -> true
            }
        }

        if (isRoutineEditMode) {
            container.setOnDragListener(routineDragListener)
        }

        for ((index, item) in visibleDays.withIndex()) {
            val dayName = item.currentName
            val dataKeyName = item.originalName

            val exercisesList = sharedPref.getString("${dataKeyName}_secilen_hareketler_liste", null)
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: sharedPref.getStringSet("${dataKeyName}_secilen_hareketler", emptySet())
                    ?.toList()
                ?: emptyList()

            val dayCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = createRoundedBg(cardColor, 32f)
                setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 16.dpToPx())
                }

                if (!isRoutineEditMode) {
                    addBounceEffect()
                    setOnClickListener {
                        startActivity(
                            Intent(this@HomeActivity, DayDetailActivity::class.java).apply {
                                putExtra("DAY_NAME", dayName)
                                putExtra("START_TIMER", false)
                            }
                        )
                    }
                }
            }

            routineCardViews.add(dayCard)

            if (isRoutineEditMode) {
                dayCard.setOnLongClickListener {
                    it.startDragAndDrop(
                        ClipData.newPlainText("", ""),
                        View.DragShadowBuilder(it),
                        it,
                        0
                    )
                    true
                }

                dayCard.setOnDragListener(routineDragListener)
            }

            val cardHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            cardHeader.addView(TextView(this).apply {
                text = "${index + 1}"
                textSize = 24f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(36.dpToPx(), 36.dpToPx())
            })

            val textsContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16.dpToPx(), 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            if (isRoutineEditMode) {
                val nameInput = EditText(this).apply {
                    setText(dayName)
                    textSize = 18f
                    setSingleLine(true)
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(textColor)
                    setHintTextColor(subTextColor)
                    background = createRoundedBg(
                        if (isDarkMode) Color.parseColor("#2C2C2E") else Color.parseColor("#F1F3F5"),
                        24f,
                        2,
                        accentColor
                    )
                    setPadding(16.dpToPx(), 8.dpToPx(), 16.dpToPx(), 8.dpToPx())

                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            if (index in routineEditDays.indices) {
                                routineEditDays[index].currentName = s?.toString().orEmpty()
                            }
                        }

                        override fun afterTextChanged(s: Editable?) {}
                    })
                }

                textsContainer.addView(nameInput)
            } else {
                textsContainer.addView(TextView(this).apply {
                    text = dayName
                    textSize = 20f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                })
            }

            textsContainer.addView(TextView(this).apply {
                text = if (exercisesList.isEmpty()) "Hareket yok" else "${exercisesList.size} Hareket"
                textSize = 12f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                setPadding(0, 6.dpToPx(), 0, 0)
            })

            cardHeader.addView(textsContainer)

            if (isRoutineEditMode) {
                val dragHandle = TextView(this).apply {
                    text = "≡"
                    textSize = 28f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(subTextColor)
                    gravity = Gravity.CENTER
                    setPadding(16.dpToPx(), 8.dpToPx(), 16.dpToPx(), 8.dpToPx())
                    background = createRoundedBg(softButtonColor, 100f)
                    addBounceEffect()

                    setOnLongClickListener {
                        dayCard.startDragAndDrop(
                            ClipData.newPlainText("", ""),
                            View.DragShadowBuilder(dayCard),
                            dayCard,
                            0
                        )
                        true
                    }
                }
                cardHeader.addView(dragHandle)
            } else {
                cardHeader.addView(createCircularArrowIcon(
                    iconColor = accentColor,
                    backgroundColor = softButtonColor,
                    forward = true,
                    sizeDp = 38,
                    paddingDp = 10,
                    strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
                ))
            }

            dayCard.addView(cardHeader)

            if (isRoutineEditMode) {
                dayCard.addView(TextView(this).apply {
                    text = "Sıralamak için kartı veya ≡ ikonunu basılı tutup sürükle."
                    textSize = 11f
                    setPremiumFont(false, false)
                    setTextColor(subTextColor)
                    setPadding(52.dpToPx(), 14.dpToPx(), 0, 0)
                })
            }

            container.addView(dayCard)
        }

        if (isRoutineEditMode) {
            container.addView(TextView(this).apply {
                text = "İptal"
                textSize = 15f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(dangerColor)
                gravity = Gravity.CENTER
                setPadding(0, 18.dpToPx(), 0, 18.dpToPx())
                addBounceEffect()

                setOnClickListener {
                    isRoutineEditMode = false
                    routineEditDays.clear()
                    viewPager.adapter?.notifyDataSetChanged()
                }
            })
        }

        return mainContainer
    }

    // ========================================================================
    // SAYFA 2: SİHİRBAZ
    // ========================================================================
    private fun buildWizardView(): View {
        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        mainContainer.addView(
            createPageToolbar(
                title = when (wizardMode) {
                    "RECOMMENDED" -> "Program Oluşturma"
                    "CUSTOM" -> "Kendin Oluştur"
                    else -> "Sihirbaz"
                },
                showBackButton = wizardMode != "HOME",
                onBackClick = {
                    if (wizardMode == "RECOMMENDED" && currentWizardStep > 1) {
                        currentWizardStep--
                        viewPager.adapter?.notifyDataSetChanged()
                    } else {
                        wizardMode = "HOME"
                        currentWizardStep = 1
                        viewPager.adapter?.notifyDataSetChanged()
                    }
                },
                titleTextSize = if (wizardMode == "RECOMMENDED") 15.5f else 18f
            )
        )

        if (wizardMode == "HOME") {
            val contentContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 132.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            }
            mainContainer.addView(contentContainer)
            renderWizardHome(contentContainer)
        } else {
            val scrollView = ScrollView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            }
            val contentContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24.dpToPx(), 16.dpToPx(), 24.dpToPx(), 132.dpToPx())
            }
            scrollView.addView(contentContainer)
            mainContainer.addView(scrollView)

            when (wizardMode) {
                "RECOMMENDED" -> renderWizardStep(contentContainer)
                "CUSTOM" -> renderCustomProgramCreator(contentContainer)
                else -> renderWizardHome(contentContainer)
            }
        }

        return mainContainer
    }



    private fun renderWizardHome(container: LinearLayout) {
        container.removeAllViews()
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()

        container.addView(createWizardEntryCard(
            title = "Program Oluşturma Sihirbazı",
            desc = "Hedefini, seviyeni ve antrenman sıklığını seç; sana dengeli bir rutin önerelim.",
            badge = "Önerilen",
            backgroundRes = R.drawable.sihirbazarkap
        ) {
            wizardMode = "RECOMMENDED"
            currentWizardStep = 1
            viewPager.adapter?.notifyDataSetChanged()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(0, 0, 0, 20.dpToPx()) }
        })

        container.addView(createWizardEntryCard(
            title = "Kendin Oluştur",
            desc = "Sadece gün sayısını seç. Programım ekranına Gün 1, Gün 2... olarak boş rutin oluşturalım.",
            badge = "Boş Şablon",
            backgroundRes = R.drawable.kendinolustur
        ) {
            wizardMode = "CUSTOM"
            viewPager.adapter?.notifyDataSetChanged()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        })
    }

    private fun createWizardEntryCard(
        title: String,
        desc: String,
        badge: String,
        backgroundRes: Int,
        onClick: () -> Unit
    ): FrameLayout {
        val accentColor = appAccentColor()
        val strokeColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")

        return FrameLayout(this).apply {
            background = createRoundedBg(Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF"), 40f, 2, strokeColor)
            clipToOutline = true
            elevation = 14f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                292.dpToPx()
            ).apply { setMargins(0, 0, 0, 20.dpToPx()) }
            addBounceEffect()
            setOnClickListener { onClick() }

            addView(ImageView(context).apply {
                setImageResource(backgroundRes)
                scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = if (isDarkMode) 0.62f else 0.76f
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })

            addView(View(context).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(
                        Color.parseColor("#26000000"),
                        Color.parseColor("#8A000000"),
                        Color.parseColor("#E6000000")
                    )
                )
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })

            val logoBadge = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = createRoundedBg(Color.parseColor("#AA000000"), 100f, 2, Color.parseColor("#44FFFFFF"))
                setPadding(10.dpToPx(), 8.dpToPx(), 12.dpToPx(), 8.dpToPx())
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    setMargins(18.dpToPx(), 18.dpToPx(), 0, 0)
                }
            }

            logoBadge.addView(ImageView(context).apply {
                setImageResource(R.drawable.uygsimge)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createRoundedBg(Color.WHITE, 100f, 1, Color.parseColor("#33FFFFFF"))
                clipToOutline = true
                layoutParams = LinearLayout.LayoutParams(30.dpToPx(), 30.dpToPx()).apply {
                    setMargins(0, 0, 8.dpToPx(), 0)
                }
            })

            logoBadge.addView(TextView(context).apply {
                text = badge
                textSize = 12f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.WHITE)
                includeFontPadding = false
            })

            addView(logoBadge)

            addView(FrameLayout(context).apply {
                background = createRoundedBg(Color.parseColor("#77000000"), 100f, 2, Color.parseColor("#33FFFFFF"))
                layoutParams = FrameLayout.LayoutParams(46.dpToPx(), 46.dpToPx()).apply {
                    gravity = Gravity.TOP or Gravity.END
                    setMargins(0, 18.dpToPx(), 18.dpToPx(), 0)
                }

                addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_back)
                    setColorFilter(Color.WHITE)
                    rotation = 180f
                    scaleType = ImageView.ScaleType.CENTER
                    setPadding(12.dpToPx(), 12.dpToPx(), 12.dpToPx(), 12.dpToPx())
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                })
            })

            val texts = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM
                setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }

            texts.addView(TextView(context).apply {
                text = title
                textSize = 28f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(Color.WHITE)
                includeFontPadding = false
            })

            texts.addView(TextView(context).apply {
                text = desc
                textSize = 13.5f
                setPremiumFont(false, false)
                setTextColor(Color.parseColor("#E5E5EA"))
                setLineSpacing(0f, 1.25f)
                setPadding(0, 12.dpToPx(), 0, 0)
            })

            addView(texts)

            addView(View(context).apply {
                background = createRoundedBg(Color.TRANSPARENT, 40f, 3, accentColor)
                alpha = if (isDarkMode) 0.55f else 0.42f
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })
        }
    }

    private fun renderCustomProgramCreator(container: LinearLayout) {
        container.removeAllViews()
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()

        container.addView(TextView(this).apply {
            text = "Kaç günlük bir rutin istersin?"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A"))
            gravity = Gravity.CENTER
            includeFontPadding = false
            setPadding(0, 0, 0, 8.dpToPx())
        })

        container.addView(TextView(this).apply {
            text = "Gün sayını seç; boş rutin Programım'a eklensin."
            textSize = 12.5f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setPadding(0, 0, 0, 14.dpToPx())
        })

        val options = listOf(2, 3, 4, 5, 6)
        options.forEach { dayCount ->
            container.addView(createOptionCard(
                title = "$dayCount Günlük Rutin",
                desc = "",
                isSelected = customProgramDayCount == dayCount
            ) {
                customProgramDayCount = dayCount
                renderCustomProgramCreator(container)
            })
        }

        container.addView(TextView(this).apply {
            text = "BOŞ PROGRAMI OLUŞTUR"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(16.dpToPx(), 18.dpToPx(), 16.dpToPx(), 18.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 18.dpToPx(), 0, 0) }
            addBounceEffect()
            setOnClickListener { generateAndSaveCustomProgram() }
        })
    }

    private fun generateAndSaveCustomProgram() {
        val routineDays = (1..customProgramDayCount).map { "Gün $it" }
        val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val editor = pref.edit()

        val oldRoutineDays = pref.getString("KAYITLI_PROGRAM", null)
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        (oldRoutineDays + routineDays).distinct().forEach { dayName ->
            clearRoutineDayData(editor, dayName)
        }

        editor.putString("KAYITLI_PROGRAM", routineDays.joinToString(","))
        editor.remove("AKTIF_KAYITLI_PROGRAM_ADI")
        editor.apply()

        showThemedToast("$customProgramDayCount günlük yeni boş şablon oluşturuldu.")
        openRoutineWithSmoothTransition()
    }

    private fun openRoutineWithSmoothTransition() {
        isRoutineEditMode = false
        routineEditDays.clear()

        // Önce hedef sayfayı yeni program verileriyle hazırla.
        // Tüm sayfaları yenilemek, geçiş sırasında kısa bir ekran sıçramasına neden oluyordu.
        viewPager.adapter?.notifyItemChanged(1)
        resetWizardAfterRoutineTransition = true

        viewPager.post {
            viewPager.setCurrentItem(1, true)
        }
    }

    private fun clearRoutineDayData(editor: android.content.SharedPreferences.Editor, dayName: String) {
        editor.remove("${dayName}_secilen_hareketler_liste")
        editor.remove("${dayName}_secilen_hareketler")
        editor.remove("${dayName}_hareket_detaylari")
        editor.remove("${dayName}_exercise_inputs")
        editor.remove("${dayName}_PROGRAM_NOTE")
    }

    private fun renderWizardStep(container: LinearLayout) {
        container.removeAllViews()
        val accentColor = appAccentColor()
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")

        val stepLabel = "ADIM $currentWizardStep / ${if (tempSelectedDay == "Haftada 3 Gün") 4 else 3}"

        fun addWizardStepHeader(title: String, subtitle: String) {
            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            headerRow.addView(TextView(this).apply {
                text = title
                textSize = if (currentWizardStep == 1) 25f else 28f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                includeFontPadding = false
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            headerRow.addView(TextView(this).apply {
                text = stepLabel
                setTextColor(accentColor)
                textSize = 12f
                setPremiumFont(isBold = true, isItalic = true)
                gravity = Gravity.END
                includeFontPadding = false
            })

            container.addView(headerRow)
            container.addView(TextView(this).apply {
                text = subtitle
                textSize = if (currentWizardStep == 1) 13f else 14f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                setPadding(0, 8.dpToPx(), 0, if (currentWizardStep == 1) 18.dpToPx() else 32.dpToPx())
            })
        }

        when (currentWizardStep) {
            1 -> {
                addWizardStepHeader(
                    title = "Antrenman Sıklığı",
                    subtitle = "Haftada kaç gün spor salonuna gideceksin?"
                )
                val days = listOf("Haftada 2 Gün", "Haftada 3 Gün", "Haftada 4 Gün", "Haftada 5 Gün", "Haftada 6 Gün")
                for (day in days) container.addView(createOptionCard(day, "", tempSelectedDay == day) { tempSelectedDay = day; renderWizardStep(container) })
            }
            2 -> {
                addWizardStepHeader(
                    title = "Ana Hedefin",
                    subtitle = "Birden fazla seçim yapabilirsin."
                )
                container.addView(createOptionCard("Hipertrofi", "Kas kütlesini büyütmek.", tempIsHypertrophy) { tempIsHypertrophy = !tempIsHypertrophy; renderWizardStep(container) })
                container.addView(createOptionCard("Güç Artışı", "Ağırlıkları maksimize etmek.", tempIsStrength) { tempIsStrength = !tempIsStrength; renderWizardStep(container) })
                container.addView(createOptionCard("Yağ Yakımı", "Definasyon ve hatları belirginleştirme.", tempIsFatLoss) { tempIsFatLoss = !tempIsFatLoss; renderWizardStep(container) })
            }
            3 -> {
                addWizardStepHeader(
                    title = "Cinsiyetiniz",
                    subtitle = "Antrenman hacmi ve dinlenme süreleri için önemlidir."
                )
                container.addView(createOptionCard("Erkek", "", !tempIsFemale) { tempIsFemale = false; renderWizardStep(container) })
                container.addView(createOptionCard("Kadın", "", tempIsFemale) { tempIsFemale = true; renderWizardStep(container) })
            }
            4 -> {
                addWizardStepHeader(
                    title = "Tecrübe Seviyesi",
                    subtitle = "İlk 3 ayında olanlara Full Body önerilir. Daha tecrübeliysen parçalı sistem daha verimlidir."
                )
                container.addView(createOptionCard("Başlangıç Seviyesi", "3 Gün Full Body", tempIsThreeDayBeginner) { tempIsThreeDayBeginner = true; renderWizardStep(container) })
                container.addView(createOptionCard("Tecrübeliyim", "Full + Upper + Lower Split", !tempIsThreeDayBeginner) { tempIsThreeDayBeginner = false; renderWizardStep(container) })
            }
        }

        val nextBtn = Button(this).apply {
            text = if (currentWizardStep == 4 || (currentWizardStep == 3 && tempSelectedDay != "Haftada 3 Gün")) "PROGRAMI OLUŞTUR" else "İLERİ"
            setBackgroundColor(accentColor); setTextColor(Color.WHITE); setPremiumFont(isBold = true, isItalic = false)
            background = createRoundedBg(accentColor, 100f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 60.dpToPx()).apply {
                setMargins(0, if (currentWizardStep == 1) 10.dpToPx() else 48.dpToPx(), 0, 0)
            }
            addBounceEffect()

            setOnClickListener {
                if (currentWizardStep == 2 && !tempIsHypertrophy && !tempIsStrength && !tempIsFatLoss) {
                    showThemedToast("Lütfen en az bir hedef seçin!", isError = true)
                    return@setOnClickListener
                }
                if (currentWizardStep == 3 && tempSelectedDay != "Haftada 3 Gün") generateAndSaveProgram()
                else if (currentWizardStep == 4) generateAndSaveProgram()
                else { currentWizardStep++; renderWizardStep(container) }
            }
        }

        if (currentWizardStep > 1) {
            val backBtn = Button(this).apply {
                text = "GERİ DÖN"
                setBackgroundColor(Color.TRANSPARENT); setTextColor(accentColor); setPremiumFont(isBold = true, isItalic = false)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 16.dpToPx(), 0, 0) }
                addBounceEffect()
                setOnClickListener { currentWizardStep--; renderWizardStep(container) }
            }
            container.addView(nextBtn); container.addView(backBtn)
        } else {
            container.addView(nextBtn)
        }
    }

    private fun createOptionCard(title: String, desc: String, isSelected: Boolean, compact: Boolean = false, onClick: () -> Unit): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val selectedBgColor = Color.parseColor(if (isDarkMode) "#332A14" else "#FFF8E1")
        val inactiveStrokeColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")
        val inactiveIconBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(
                if (isSelected) selectedBgColor else cardColor,
                32f,
                if (isSelected) 3 else 2,
                if (isSelected) accentColor else inactiveStrokeColor
            )
            setPadding(
                if (compact) 18.dpToPx() else 24.dpToPx(),
                if (compact) 18.dpToPx() else 24.dpToPx(),
                if (compact) 18.dpToPx() else 24.dpToPx(),
                if (compact) 18.dpToPx() else 24.dpToPx()
            )
            elevation = if (isSelected) 10f else 4f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, if (compact) 9.dpToPx() else 14.dpToPx()) }
            addBounceEffect()

            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val texts = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            texts.addView(TextView(context).apply {
                text = title
                textSize = if (compact) 16.5f else 18f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(textColor)
                includeFontPadding = false
            })

            if (desc.isNotEmpty()) {
                texts.addView(TextView(context).apply {
                    text = desc
                    textSize = 12f
                    setTextColor(subTextColor)
                    setPremiumFont(false, false)
                    setPadding(0, 6.dpToPx(), 0, 0)
                    includeFontPadding = false
                })
            }

            val statusIcon = ImageView(context).apply {
                setImageResource(if (isSelected) R.drawable.ic_circle_check else R.drawable.ic_circle_empty)
                setColorFilter(if (isSelected) accentColor else subTextColor)
                background = createRoundedBg(
                    if (isSelected) Color.parseColor(if (isDarkMode) "#3A3018" else "#FFF3CD") else inactiveIconBg,
                    100f,
                    if (isSelected) 2 else 1,
                    if (isSelected) accentColor else inactiveStrokeColor
                )
                setPadding(7.dpToPx(), 7.dpToPx(), 7.dpToPx(), 7.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    if (compact) 34.dpToPx() else 38.dpToPx(),
                    if (compact) 34.dpToPx() else 38.dpToPx()
                ).apply { setMargins(16.dpToPx(), 0, 0, 0) }
            }

            row.addView(texts)
            row.addView(statusIcon)
            addView(row)
            setOnClickListener { onClick() }
        }
    }

    private fun generateAndSaveProgram() {
        val routineDays = buildRecommendedRoutineDays()
        val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val editor = pref.edit()

        editor.putString("KAYITLI_PROGRAM", routineDays.joinToString(","))
        editor.remove("AKTIF_KAYITLI_PROGRAM_ADI")

        routineDays.forEach { dayName ->
            val exercises = buildExercisesForRecommendedDay(dayName)
            val details = buildExerciseDetailsForDay(dayName, exercises)
            editor.putString("${dayName}_secilen_hareketler_liste", exercises.joinToString(","))
            editor.putString("${dayName}_hareket_detaylari", details)
            editor.putString("${dayName}_exercise_inputs", buildExerciseInputsFromDetails(details))
            editor.remove("${dayName}_secilen_hareketler")
        }

        editor.apply()

        showThemedToast("Program Başarıyla Oluşturuldu!")
        openRoutineWithSmoothTransition()
    }

    private fun buildRecommendedRoutineDays(): List<String> {
        return when (tempSelectedDay) {
            "Haftada 2 Gün" -> listOf("Full Body 1", "Full Body 2")
            "Haftada 3 Gün" -> {
                if (tempIsThreeDayBeginner) listOf("Full Body 1", "Full Body 2", "Full Body 3")
                else listOf("Upper Day", "Lower Day", "Full Body Day")
            }
            "Haftada 4 Gün" -> listOf("Upper 1", "Lower 1", "Upper 2", "Lower 2")
            "Haftada 5 Gün" -> listOf("Push", "Pull", "Legs", "Upper", "Lower")
            "Haftada 6 Gün" -> listOf("Push 1", "Pull 1", "Leg 1", "Push 2", "Pull 2", "Leg 2")
            else -> listOf("Full Body 1", "Full Body 2", "Full Body 3")
        }
    }

    private fun buildExercisesForRecommendedDay(dayName: String): List<String> {
        val normalized = dayName.lowercase(Locale.getDefault())

        val base = when {
            normalized == "upper day" -> threeDayUpperExercises()
            normalized == "lower day" -> threeDayLowerExercises()
            normalized == "full body day" -> threeDayExperiencedFullBodyExercises()

            normalized == "upper 1" -> upperOneExercises()
            normalized == "lower 1" -> lowerOneExercises()
            normalized == "upper 2" -> upperTwoExercises()
            normalized == "lower 2" -> lowerTwoExercises()

            normalized == "push" || normalized == "push 1" -> pushOneExercises()
            normalized == "pull" || normalized == "pull 1" -> pullOneExercises()
            normalized == "legs" || normalized == "leg 1" || normalized == "legs 1" -> legsOneExercises()
            normalized == "upper" -> fiveDayUpperExercises()
            normalized == "lower" -> fiveDayLowerExercises()
            normalized == "push 2" -> pushTwoExercises()
            normalized == "pull 2" -> pullTwoExercises()
            normalized == "leg 2" || normalized == "legs 2" -> legsTwoExercises()

            normalized.contains("push") -> pushOneExercises()
            normalized.contains("pull") -> pullOneExercises()
            normalized.contains("leg") -> legsOneExercises()
            normalized.contains("lower") -> lowerOneExercises()
            normalized.contains("upper") -> upperOneExercises()
            else -> fullBodyExercises(dayName)
        }.toMutableList()

        applyFemaleGlutePreference(dayName, base)
        applyFatLossCardioPreference(dayName, base)

        return base.distinct()
    }

    private fun isStrengthOnly(): Boolean {
        return tempIsStrength && !tempIsHypertrophy
    }

    private fun isGluteWeightedDay(dayName: String): Boolean {
        return dayName.contains("Lower", ignoreCase = true) ||
                dayName.contains("Leg", ignoreCase = true) ||
                dayName.contains("Full", ignoreCase = true)
    }

    private fun applyFemaleGlutePreference(dayName: String, base: MutableList<String>) {
        if (!tempIsFemale || !isGluteWeightedDay(dayName)) return

        val normalized = dayName.lowercase(Locale.getDefault())
        val gluteAdds = when {
            normalized.contains("full") -> listOf("Barbell Hip Thrust")
            normalized.contains("lower") || normalized.contains("leg") -> listOf(
                "Barbell Hip Thrust",
                "Machine Seated Hip Abduction",
                "Cable Kickback"
            )
            else -> emptyList()
        }

        gluteAdds.reversed().forEach { exercise ->
            if (!base.contains(exercise)) {
                val insertIndex = when {
                    exercise == "Barbell Hip Thrust" -> minOf(2, base.size)
                    else -> base.size
                }
                base.add(insertIndex, exercise)
            }
        }
    }

    private fun applyFatLossCardioPreference(dayName: String, base: MutableList<String>) {
        if (!tempIsFatLoss) return

        val cardioExercises = if (!tempIsStrength && !tempIsHypertrophy) {
            listOf(
                "Koşu Bandı (Treadmill)",
                "Eliptik Bisiklet (Elliptical)",
                "Kondisyon Bisikleti"
            )
        } else {
            listOf(
                when {
                    dayName.contains("Leg", ignoreCase = true) || dayName.contains("Lower", ignoreCase = true) -> "Eliptik Bisiklet (Elliptical)"
                    dayName.contains("Full", ignoreCase = true) -> "Koşu Bandı (Treadmill)"
                    else -> "Kondisyon Bisikleti"
                }
            )
        }

        cardioExercises.forEach { cardio ->
            if (!base.contains(cardio)) base.add(cardio)
        }
    }

    private fun threeDayUpperExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Bench Press",
                "Dips",
                "Pull Up",
                "Barbell Row",
                "Barbell Overhead Press",
                "Dumbbell Lateral Raise",
                "Cable Face Pull",
                "EZ Bar Curl",
                "Triceps Pushdown"
            )
        } else {
            listOf(
                "Bench Press",
                "Lat Pulldown",
                "Seated Cable Row",
                "Incline Dumbbell Press",
                "Machine Overhead Press",
                "Dumbbell Lateral Raise",
                "Cable Face Pull",
                "EZ Bar Curl",
                "Triceps Pushdown"
            )
        }
    }

    private fun threeDayLowerExercises(): List<String> {
        return listOf(
            "Squat",
            "Barbell Romanian Deadlift",
            "Leg Extension",
            "Seated Leg Curl",
            "Leg Press",
            "Seated Calf Raise",
            "Rope Crunch"
        )
    }

    private fun threeDayExperiencedFullBodyExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Squat",
                "Bench Press",
                "Dips",
                "Chest Supported T Bar Row",
                "Lat Pulldown",
                "Machine Overhead Press",
                "Dumbbell Lateral Raise",
                "Machine Biceps Curl",
                "Rope Pushdown"
            )
        } else {
            listOf(
                "Machine Chest Press",
                "Chest Supported T Bar Row",
                "Machine Pulldown",
                "Leg Press",
                "Lying Leg Curl",
                "Seated Dumbbell Shoulder Press",
                "Cable Lateral Raise",
                "Reverse Pec Deck Fly",
                "Machine Biceps Curl",
                "Rope Pushdown"
            )
        }
    }

    private fun upperOneExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Bench Press",
                "Dips",
                "Lat Pulldown",
                "Seated Cable Row",
                "Barbell Overhead Press",
                "Dumbbell Lateral Raise",
                "Triceps Pushdown",
                "EZ Bar Curl"
            )
        } else {
            listOf(
                "Bench Press",
                "Incline Dumbbell Press",
                "Lat Pulldown",
                "Seated Cable Row",
                "Machine Overhead Press",
                "Dumbbell Lateral Raise",
                "Cable Crossover",
                "Triceps Pushdown",
                "Dumbbell Biceps Curl"
            )
        }
    }

    private fun lowerOneExercises(): List<String> {
        return listOf(
            "Barbell Romanian Deadlift",
            "Seated Leg Curl",
            "Leg Extension",
            "Leg Press",
            "Machine Back Extension",
            "Seated Calf Raise",
            "Hanging Knee Raise"
        )
    }

    private fun upperTwoExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Bench Press",
                "Dips",
                "Chest Supported T Bar Row",
                "Lat Pulldown Wide Grip",
                "Machine Chest Press",
                "Seated Dumbbell Shoulder Press",
                "Cable Lateral Raise",
                "Cable Face Pull",
                "EZ Bar Curl",
                "Rope Pushdown"
            )
        } else {
            listOf(
                "Incline Bench Press",
                "Chest Supported T Bar Row",
                "Lat Pulldown Wide Grip",
                "Machine Chest Press",
                "Seated Dumbbell Shoulder Press",
                "Cable Lateral Raise",
                "Cable Face Pull",
                "EZ Bar Curl",
                "Rope Pushdown"
            )
        }
    }

    private fun lowerTwoExercises(): List<String> {
        return listOf(
            "Squat",
            "Hack Squat",
            "Leg Extension",
            "Lying Leg Curl",
            "Bulgarian Split Squat",
            "Standing Calf Raise",
            "Rope Crunch"
        )
    }

    private fun pushOneExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Bench Press",
                "Dips",
                "Machine Chest Press",
                "Barbell Overhead Press",
                "Dumbbell Lateral Raise",
                "Triceps Pushdown",
                "Cable Overhead Extension"
            )
        } else {
            listOf(
                "Incline Bench Press",
                "Machine Chest Press",
                "Dips",
                "Cable Crossover",
                "Machine Overhead Press",
                "Dumbbell Lateral Raise",
                "Triceps Pushdown",
                "Cable Overhead Extension"
            )
        }
    }

    private fun pullOneExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Barbell Row",
                "Chest Supported Machine Row",
                "Lat Pulldown",
                "Cable Pullover",
                "Cable Face Pull",
                "EZ Bar Curl",
                "Dumbbell Hammer Curl"
            )
        } else {
            listOf(
                "Lat Pulldown",
                "Cable Pullover",
                "Seated Cable Row",
                "Chest Supported T Bar Row",
                "Machine Back Extension",
                "Cable Face Pull",
                "EZ Bar Curl",
                "Dumbbell Hammer Curl"
            )
        }
    }

    private fun legsOneExercises(): List<String> {
        return listOf(
            "Squat",
            "Leg Press",
            "Leg Extension",
            "Seated Leg Curl",
            "Barbell Romanian Deadlift",
            "Seated Calf Raise",
            "Plank"
        )
    }

    private fun fiveDayUpperExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Bench Press",
                "Dips",
                "Chest Supported T Bar Row",
                "Lat Pulldown Wide Grip",
                "Barbell Overhead Press",
                "Dumbbell Lateral Raise",
                "Reverse Pec Deck Fly",
                "Machine Biceps Curl",
                "Rope Pushdown"
            )
        } else {
            listOf(
                "Bench Press",
                "Chest Supported T Bar Row",
                "Lat Pulldown Wide Grip",
                "Incline Dumbbell Press",
                "Seated Dumbbell Shoulder Press",
                "Machine Lateral Raise",
                "Reverse Pec Deck Fly",
                "Machine Biceps Curl",
                "Rope Pushdown"
            )
        }
    }

    private fun fiveDayLowerExercises(): List<String> {
        return listOf(
            "Barbell Romanian Deadlift",
            "Hack Squat",
            "Lying Leg Curl",
            "Leg Extension",
            "Dumbbell Step Up",
            "Standing Calf Raise",
            "Cable Crunch"
        )
    }

    private fun pushTwoExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Bench Press",
                "Dips",
                "Machine Chest Press",
                "Seated Dumbbell Shoulder Press",
                "Cable Lateral Raise",
                "Cable Overhead Extension",
                "Rope Pushdown"
            )
        } else {
            listOf(
                "Incline Bench Press",
                "Machine Chest Press",
                "Pec Deck Fly",
                "Seated Dumbbell Shoulder Press",
                "Cable Lateral Raise",
                "Cable Overhead Extension",
                "Rope Pushdown"
            )
        }
    }

    private fun pullTwoExercises(): List<String> {
        return if (isStrengthOnly()) {
            listOf(
                "Barbell Row",
                "Chest Supported Machine Row",
                "Lat Pulldown",
                "Cable Pullover",
                "Reverse Pec Deck Fly",
                "Cable Face Away Curl",
                "Reverse Curl"
            )
        } else {
            listOf(
                "Lat Pulldown",
                "Cable Pullover",
                "Seated Cable Row",
                "Chest Supported T Bar Row",
                "Machine Back Extension",
                "Reverse Pec Deck Fly",
                "Cable Face Away Curl",
                "Reverse Curl"
            )
        }
    }

    private fun legsTwoExercises(): List<String> {
        return listOf(
            "Squat",
            "Hack Squat",
            "Leg Extension",
            "Lying Leg Curl",
            "Bulgarian Split Squat",
            "Standing Calf Raise",
            "Rope Crunch"
        )
    }

    private fun fullBodyExercises(dayName: String): List<String> {
        val secondDay = dayName.contains("2")
        val thirdDay = dayName.contains("3")

        return when {
            isStrengthOnly() && secondDay -> listOf(
                "Squat",
                "Seated Leg Curl",
                "Bench Press",
                "Dips",
                "Pec Deck Fly",
                "Lat Pulldown",
                "T-Bar Row",
                "Seated Dumbbell Shoulder Press",
                "Dumbbell Lateral Raise",
                "Machine Biceps Curl",
                "Triceps Pushdown",
                "Seated Calf Raise"
            )
            isStrengthOnly() && thirdDay -> listOf(
                "Leg Press",
                "Lying Leg Curl",
                "Bench Press",
                "Dips",
                "High-to-Low Cable Fly",
                "Machine Pulldown",
                "Chest Supported Machine Row",
                "Machine Overhead Press",
                "Cable Lateral Raise",
                "Cable Face Pull",
                "Cable Rope Curl",
                "Rope Pushdown",
                "Plank"
            )
            isStrengthOnly() -> listOf(
                "Squat",
                "Barbell Romanian Deadlift",
                "Leg Extension",
                "Bench Press",
                "Dips",
                "Cable Crossover",
                "Lat Pulldown",
                "Seated Cable Row",
                "Machine Overhead Press",
                "Dumbbell Lateral Raise",
                "Reverse Pec Deck Fly",
                "Machine Biceps Curl",
                "Triceps Pushdown"
            )
            secondDay -> listOf(
                "Squat",
                "Seated Leg Curl",
                "Incline Dumbbell Press",
                "Pec Deck Fly",
                "Lat Pulldown",
                "T-Bar Row",
                "Seated Dumbbell Shoulder Press",
                "Dumbbell Lateral Raise",
                "Machine Biceps Curl",
                "Triceps Pushdown",
                "Seated Calf Raise"
            )
            thirdDay -> listOf(
                "Leg Press",
                "Lying Leg Curl",
                "Incline Chest Press Machine",
                "High-to-Low Cable Fly",
                "Machine Pulldown",
                "Chest Supported Machine Row",
                "Machine Lateral Raise",
                "Cable Face Pull",
                "Cable Rope Curl",
                "Rope Pushdown",
                "Plank"
            )
            else -> listOf(
                "Barbell Romanian Deadlift",
                "Leg Extension",
                "Machine Chest Press",
                "Cable Crossover",
                "Lat Pulldown",
                "Seated Cable Row",
                "Machine Overhead Press",
                "Dumbbell Lateral Raise",
                "Reverse Pec Deck Fly",
                "Machine Biceps Curl",
                "Triceps Pushdown"
            )
        }
    }

    private fun buildExerciseDetailsForDay(dayName: String, exercises: List<String>): String {
        return exercises.joinToString("||") { exercise ->
            "$exercise::${exercisePrescription(dayName, exercise)}"
        }
    }

    private fun buildExerciseInputsFromDetails(rawDetails: String): String {
        if (rawDetails.isBlank()) return ""
        return rawDetails.split("||")
            .mapNotNull { item ->
                val parts = item.split("::", limit = 2)
                if (parts.size == 2) buildExerciseInputEntry(parts[0], parts[1]) else null
            }
            .joinToString("||")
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

    private fun exercisePrescription(dayName: String, exercise: String): String {
        val normalizedDay = dayName.lowercase(Locale.getDefault())
        val strengthBased = tempIsStrength

        if (exercise == "Koşu Bandı (Treadmill)") return "1 set x 15–25 dakika eğik yürüyüş"
        if (exercise == "Eliptik Bisiklet (Elliptical)" || exercise == "Kondisyon Bisikleti") return "1 set x 15–25 dakika"
        if (exercise == "Merdiven Makinesi (Stairmaster)") return "1 set x 10–20 dakika"

        val heavyExercises = setOf(
            "Bench Press",
            "Dumbbell Bench Press",
            "Incline Bench Press",
            "Incline Dumbbell Press",
            "Incline Chest Press Machine",
            "Machine Chest Press",
            "Dips",
            "Weighted Dips",
            "Close Grip Bench Press",
            "Barbell Overhead Press",
            "Dumbbell Overhead Press",
            "Seated Dumbbell Shoulder Press",
            "Machine Overhead Press",
            "Smith Machine Overhead Press",
            "Pull Up",
            "Weighted Pull Up",
            "Chin Up",
            "Weighted Chin Up",
            "Machine Assisted Pull Up",
            "Lat Pulldown",
            "Lat Pulldown Wide Grip",
            "Lat Pulldown Narrow Grip",
            "Lat Pulldown Supinated",
            "Machine Pulldown",
            "Barbell Row",
            "Wide Grip Barbell Row",
            "T-Bar Row",
            "Chest Supported T Bar Row",
            "Chest Supported Machine Row",
            "Seated Cable Row",
            "Squat",
            "Barbell Squat",
            "Low Bar Squat",
            "Hack Squat",
            "Leg Press",
            "Barbell Romanian Deadlift",
            "Dumbbell Romanian Deadlift",
            "Barbell Stiff Leg Deadlift",
            "Conventional Deadlift",
            "Trap Bar Deadlift",
            "Barbell Sumo Deadlift",
            "Barbell Hip Thrust",
            "Hip Thruster"
        )

        val mainHeavyExercises = setOf(
            "Bench Press",
            "Incline Bench Press",
            "Barbell Overhead Press",
            "Pull Up",
            "Barbell Row",
            "Chest Supported T Bar Row",
            "Squat",
            "Hack Squat",
            "Leg Press",
            "Barbell Romanian Deadlift",
            "Barbell Hip Thrust",
            "Hip Thruster"
        )

        if (strengthBased && heavyExercises.contains(exercise)) {
            val setCount = if (mainHeavyExercises.contains(exercise)) 3 else 2
            return "$setCount set x 6–8 tekrar"
        }

        val lateralRaises = setOf("Dumbbell Lateral Raise", "Cable Lateral Raise", "Machine Lateral Raise")
        if (lateralRaises.contains(exercise)) return "3 set x 10–12 tekrar"

        val flyRearAndPullover = setOf(
            "Cable Crossover",
            "Low-to-High Cable Fly",
            "High-to-Low Cable Fly",
            "Pec Deck Fly",
            "Reverse Pec Deck Fly",
            "Dumbbell Reverse Fly",
            "Cable Reverse Fly",
            "Cable Face Pull",
            "Seated Cable Face Pull",
            "Cable Pullover"
        )
        if (flyRearAndPullover.contains(exercise)) return "2 set x 10–12 tekrar"

        val legIsolation = setOf("Leg Extension", "Seated Leg Curl", "Lying Leg Curl", "Dumbbell Lying Leg Curl")
        if (legIsolation.contains(exercise)) {
            val threeSetDay = normalizedDay.contains("full body 1") ||
                    normalizedDay.contains("lower 1") ||
                    normalizedDay.contains("lower 2") ||
                    normalizedDay.contains("leg") ||
                    normalizedDay.contains("legs")
            val setCount = if (threeSetDay && exercise != "Dumbbell Lying Leg Curl") 3 else 2
            return "$setCount set x 8–10 tekrar"
        }

        val gluteIsolation = setOf("Machine Seated Hip Abduction", "Cable Kickback", "Machine Glute Kickback", "Cable Hip Abduction", "Lateral Band Walk")
        if (gluteIsolation.contains(exercise)) return "2 set x 10–12 tekrar"

        val calfExercises = setOf("Seated Calf Raise", "Standing Calf Raise", "Smith Machine Calf Raise", "Single Leg Calf Raise", "Single Arm Dumbbell Calf Raise", "Leg Press Machine Calf Raise")
        if (calfExercises.contains(exercise)) return "2 set x 10–15 tekrar"

        val coreExercises = setOf("Rope Crunch", "Cable Crunch", "Hanging Knee Raise", "Plank", "Side Plank", "Ab Rollout", "Crunch", "Reverse Crunch", "Lying Leg Raise", "Mountain Climbers")
        if (coreExercises.contains(exercise)) return "2 set x 10–15 tekrar"

        val armIsolation = setOf(
            "EZ Bar Curl",
            "Barbell Curl",
            "Dumbbell Biceps Curl",
            "Alternating Dumbbell Curl",
            "Dumbbell Hammer Curl",
            "Dumbbell Incline Curl",
            "Cable Face Away Curl",
            "Cable Rope Curl",
            "Reverse Curl",
            "Zottman Curl",
            "Preacher Curl",
            "Preacher Curl Machine",
            "Single Arm Dumbbell Preacher Curl",
            "Machine Biceps Curl",
            "Spider Curl",
            "Triceps Pushdown",
            "Rope Pushdown",
            "Single Arm Supinated Pushdown",
            "Cable Overhead Extension",
            "Single Arm Cable Overhead Extension",
            "Dumbbell Overhead Extension",
            "Single Arm Dumbbell Overhead Extension",
            "Dumbbell Skull Crusher",
            "EZ Bar Skull Crusher",
            "Bench Dips"
        )
        if (armIsolation.contains(exercise)) return "2 set x 8–10 tekrar"

        if (heavyExercises.contains(exercise)) {
            val setCount = if (mainHeavyExercises.contains(exercise)) 3 else 2
            return "$setCount set x 8–10 tekrar"
        }

        return "2 set x 8–10 tekrar"
    }


    // ========================================================================
    // SAYFA 3: ANTRENMAN / ANA EKRAN
    // ========================================================================
    private fun buildDashboardView(): View {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val buttonBgColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")
        val strokeColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")
        val completedBg = Color.parseColor(if (isDarkMode) "#22FFFFFF" else "#12000000")
        val todayBg = Color.parseColor(if (isDarkMode) "#332A14" else "#FFF8E1")
        val selectedSoftBg = Color.parseColor(if (isDarkMode) "#3A3018" else "#FFF3CD")

        val today = Calendar.getInstance()
        if (selectedCalendarKey == null) selectedCalendarKey = dateKey(today)

        fun calendarFromKey(key: String?): Calendar {
            val cal = Calendar.getInstance()
            if (!key.isNullOrBlank()) {
                try {
                    val parsedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key)
                    if (parsedDate != null) cal.time = parsedDate
                } catch (_: Exception) { }
            }
            return cal
        }

        fun monthTitle(calendar: Calendar): String {
            val months = arrayOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
            return "${months[calendar.get(Calendar.MONTH)]} ${calendar.get(Calendar.YEAR)}"
        }

        fun dayName(calendar: Calendar): String {
            val names = arrayOf("Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi")
            return names[calendar.get(Calendar.DAY_OF_WEEK) - 1]
        }

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        mainContainer.addView(createPageToolbar("Antrenman"))

        val dashboardScrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val scrollContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dpToPx(), 12.dpToPx(), 16.dpToPx(), 112.dpToPx())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
            clipToPadding = false
        }
        dashboardScrollView.addView(scrollContent)
        mainContainer.addView(dashboardScrollView)

        val heroDateCard = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.parseColor(if (isDarkMode) "#2B2412" else "#FFF4CC"),
                    Color.parseColor(if (isDarkMode) "#161616" else "#FFFFFF")
                )
            ).apply {
                cornerRadius = 34f.dpToPxFloat()
                setStroke(2, Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA"))
            }
            elevation = 10f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                96.dpToPx()
            ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
        }

        heroDateCard.addView(TextView(this).apply {
            text = today.get(Calendar.DAY_OF_MONTH).toString()
            textSize = 52f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            includeFontPadding = false
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(76.dpToPx(), FrameLayout.LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setMargins(18.dpToPx(), 0, 0, 0)
            }
        })

        val monthsForHero = arrayOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        val dayNamesForHero = arrayOf("Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi")
        val dateTextColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setMargins(104.dpToPx(), 0, 92.dpToPx(), 0)
            }
        }
        dateTextColumn.addView(TextView(this).apply {
            text = monthsForHero[today.get(Calendar.MONTH)].uppercase(Locale("tr", "TR"))
            textSize = 20f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
            includeFontPadding = false
        })
        dateTextColumn.addView(TextView(this).apply {
            text = "${dayNamesForHero[today.get(Calendar.DAY_OF_WEEK) - 1]} • Bugünkü ritmini kur"
            textSize = 12.5f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(subTextColor)
            includeFontPadding = false
            setPadding(0, 8.dpToPx(), 0, 0)
        })
        heroDateCard.addView(dateTextColumn)

        heroDateCard.addView(TextView(this).apply {
            text = "GYM\nBUDDY"
            textSize = 11f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(if (isDarkMode) Color.parseColor("#AAFFD54A") else Color.parseColor("#CCB88300"))
            gravity = Gravity.CENTER
            includeFontPadding = false
            background = createRoundedBg(
                Color.parseColor(if (isDarkMode) "#221C0E" else "#FFF8E1"),
                18f,
                2,
                Color.parseColor(if (isDarkMode) "#44FFD54A" else "#D6B300")
            )
            layoutParams = FrameLayout.LayoutParams(68.dpToPx(), 52.dpToPx()).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                setMargins(0, 0, 16.dpToPx(), 0)
            }
        })
        scrollContent.addView(heroDateCard)

        lateinit var selectedDetailText: TextView
        fun updateSelectedDayInfo(key: String) {
            val cal = calendarFromKey(key)
            val info = getWorkoutHistory(key)
            val targetDay = getWorkoutTarget(key)
            val todayKey = dateKey(Calendar.getInstance())
            selectedDetailText.text = when {
                key > todayKey && !targetDay.isNullOrBlank() ->
                    "${formatTurkishDate(cal)} · Hedef: $targetDay."
                key > todayKey ->
                    "${formatTurkishDate(cal)} · Bu güne hedef eklemek için tarihi seç."
                info != null -> {
                    if (info.second > 0L) {
                        "${formatTurkishDate(cal)} · ${info.first} yaptın. Süre: ${formatDuration(info.second)}."
                    } else {
                        "${formatTurkishDate(cal)} · ${info.first} yaptın."
                    }
                }
                key < todayKey ->
                    "${formatTurkishDate(cal)} · Kayıt yok. Antrenman yaptıysan not etmeyi unutma."
                else ->
                    "${formatTurkishDate(cal)} · Bugün için kayıtlı antrenman yok."
            }
            selectedDetailText.setTextColor(if (info != null || !targetDay.isNullOrBlank()) accentColor else subTextColor)
        }

        val calendarCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            elevation = 8f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
        }

        val calendarTitleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        calendarTitleRow.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(TextView(context).apply {
                text = "Takvim"
                textSize = 25f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(accentColor)
                includeFontPadding = true
            })
            addView(TextView(context).apply {
                text = monthTitle(calendarFromKey(selectedCalendarKey))
                textSize = 12f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(subTextColor)
                setPadding(0, 6.dpToPx(), 0, 0)
            })
        })

        val todayButton = TextView(this).apply {
            text = "Bugün"
            textSize = 12f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(14.dpToPx(), 9.dpToPx(), 14.dpToPx(), 9.dpToPx())
            background = createRoundedBg(selectedSoftBg, 100f, 2, accentColor)
            addBounceEffect()
            setOnClickListener {
                selectedCalendarKey = dateKey(Calendar.getInstance())
                viewPager.adapter?.notifyDataSetChanged()
            }
        }
        calendarTitleRow.addView(todayButton)

        val rightArrow = TextView(this).apply {
            text = if (isCalendarExpanded) "▲" else "▼"
            textSize = 16f
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(16.dpToPx(), 10.dpToPx(), 0, 10.dpToPx())
        }
        calendarTitleRow.addView(rightArrow)
        calendarCard.addView(calendarTitleRow)

        val daysOfWeek = arrayOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

        fun createWeekHeader(): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 7f
                setPadding(0, 18.dpToPx(), 0, 8.dpToPx())
                for (dayLabel in daysOfWeek) {
                    addView(TextView(context).apply {
                        text = dayLabel
                        textSize = 11f
                        setPremiumFont(isBold = true, isItalic = false)
                        setTextColor(subTextColor)
                        gravity = Gravity.CENTER
                        includeFontPadding = false
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })
                }
            }
        }

        fun createCalendarDayCell(cellCal: Calendar, compact: Boolean): FrameLayout {
            val key = dateKey(cellCal)
            val todayKey = dateKey(Calendar.getInstance())
            val selectedKey = selectedCalendarKey ?: todayKey
            val isToday = key == todayKey
            val isSelected = key == selectedKey
            val hasWorkout = getWorkoutHistory(key) != null
            val targetDay = getWorkoutTarget(key)
            val hasTarget = !targetDay.isNullOrBlank()
            val selectedMonth = calendarFromKey(selectedCalendarKey)
            val isThisMonth = cellCal.get(Calendar.MONTH) == selectedMonth.get(Calendar.MONTH) &&
                    cellCal.get(Calendar.YEAR) == selectedMonth.get(Calendar.YEAR)
            val showTodayOutline = isToday && !isSelected

            val size = if (compact) 42.dpToPx() else 38.dpToPx()
            return FrameLayout(this).apply {
                layoutParams = if (compact) {
                    LinearLayout.LayoutParams(0, 50.dpToPx(), 1f)
                } else {
                    LinearLayout.LayoutParams(0, 44.dpToPx(), 1f)
                }
                setPadding(0, 2.dpToPx(), 0, 2.dpToPx())
                addBounceEffect()
                setOnClickListener {
                    selectedCalendarKey = key
                    updateSelectedDayInfo(key)
                    viewPager.adapter?.notifyDataSetChanged()

                    when {
                        key > todayKey -> window.decorView.post { showWorkoutTargetDialog(key) }
                        getWorkoutHistory(key) != null -> window.decorView.post { showPastWorkoutDialog(key) }
                        key < todayKey -> window.decorView.post { showPastWorkoutDialog(key) }
                    }
                }

                addView(TextView(context).apply {
                    text = cellCal.get(Calendar.DAY_OF_MONTH).toString()
                    textSize = if (compact) 14f else 13f
                    setPremiumFont(isBold = isSelected || isToday || hasWorkout || hasTarget, isItalic = false)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    setTextColor(
                        when {
                            isSelected -> Color.WHITE
                            hasWorkout -> accentColor
                            hasTarget -> accentColor
                            showTodayOutline -> accentColor
                            !isThisMonth && !compact -> subTextColor
                            else -> textColor
                        }
                    )
                    alpha = if (!isThisMonth && !compact) 0.32f else 1f
                    background = when {
                        isSelected -> createRoundedBg(accentColor, 100f)
                        hasWorkout -> createRoundedBg(completedBg, 100f, 2, accentColor)
                        hasTarget -> createRoundedBg(selectedSoftBg, 100f, 2, accentColor)
                        showTodayOutline -> createRoundedBg(todayBg, 100f, 2, accentColor)
                        else -> createRoundedBg(Color.TRANSPARENT, 100f)
                    }
                    layoutParams = FrameLayout.LayoutParams(size, size, Gravity.CENTER)
                })

                if (hasWorkout) {
                    addView(TextView(context).apply {
                        text = "✓"
                        textSize = 9f
                        setPremiumFont(isBold = true, isItalic = false)
                        gravity = Gravity.CENTER
                        includeFontPadding = false
                        setTextColor(if (isSelected) accentColor else Color.WHITE)
                        background = createRoundedBg(if (isSelected) Color.WHITE else accentColor, 100f)
                        layoutParams = FrameLayout.LayoutParams(16.dpToPx(), 16.dpToPx(), Gravity.BOTTOM or Gravity.END).apply {
                            setMargins(0, 0, 7.dpToPx(), 0)
                        }
                    })
                } else if (hasTarget) {
                    addView(TextView(context).apply {
                        text = "●"
                        textSize = 8f
                        setPremiumFont(isBold = true, isItalic = false)
                        gravity = Gravity.CENTER
                        includeFontPadding = false
                        setTextColor(if (isSelected) Color.WHITE else accentColor)
                        layoutParams = FrameLayout.LayoutParams(16.dpToPx(), 16.dpToPx(), Gravity.BOTTOM or Gravity.END).apply {
                            setMargins(0, 0, 7.dpToPx(), 0)
                        }
                    })
                }
            }
        }

        val compactWeekContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (isCalendarExpanded) View.GONE else View.VISIBLE
        }
        compactWeekContainer.addView(createWeekHeader())

        val startOfWeek = Calendar.getInstance().apply {
            val diff = (get(Calendar.DAY_OF_WEEK) + 5) % 7
            add(Calendar.DAY_OF_MONTH, -diff)
        }
        val weekRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            weightSum = 7f
        }
        for (i in 0..6) {
            val cellCal = Calendar.getInstance().apply {
                timeInMillis = startOfWeek.timeInMillis
                add(Calendar.DAY_OF_MONTH, i)
            }
            weekRow.addView(createCalendarDayCell(cellCal, compact = true))
        }
        compactWeekContainer.addView(weekRow)
        calendarCard.addView(compactWeekContainer)

        val expandedCalendarContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (isCalendarExpanded) View.VISIBLE else View.GONE
        }
        expandedCalendarContainer.addView(createWeekHeader())

        val monthCal = calendarFromKey(selectedCalendarKey).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val firstDayOfWeekIdx = (monthCal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        monthCal.add(Calendar.DAY_OF_MONTH, -firstDayOfWeekIdx)
        for (week in 0..5) {
            val monthWeekRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 7f
                setPadding(0, 3.dpToPx(), 0, 3.dpToPx())
            }
            for (dayInWeek in 0..6) {
                val cellCal = Calendar.getInstance().apply { timeInMillis = monthCal.timeInMillis }
                monthWeekRow.addView(createCalendarDayCell(cellCal, compact = false))
                monthCal.add(Calendar.DAY_OF_MONTH, 1)
            }
            expandedCalendarContainer.addView(monthWeekRow)
        }
        calendarCard.addView(expandedCalendarContainer)

        selectedDetailText = TextView(this).apply {
            textSize = 13f
            setPremiumFont(isBold = true, isItalic = false)
            setLineSpacing(0f, 1.25f)
            setPadding(4.dpToPx(), 18.dpToPx(), 4.dpToPx(), 0)
        }
        // V39: Takvim kartının altında gün kaydı/not metni göstermiyoruz.
        // Detaylar zaten güne basınca açılan popup içinde gösteriliyor.
        selectedDetailText.visibility = View.GONE
        updateSelectedDayInfo(selectedCalendarKey ?: dateKey(today))

        val toggleClickRoute = View.OnClickListener {
            isCalendarExpanded = !isCalendarExpanded
            viewPager.adapter?.notifyDataSetChanged()
        }
        calendarTitleRow.setOnClickListener(toggleClickRoute)
        rightArrow.setOnClickListener(toggleClickRoute)
        scrollContent.addView(calendarCard)

        val exerciseCard = FrameLayout(this).apply {
            background = createRoundedBg(cardColor, 36f, 2, strokeColor)
            clipToOutline = true
            elevation = 10f
            minimumHeight = if (isCalendarExpanded) 248.dpToPx() else 264.dpToPx()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                if (isCalendarExpanded) 272.dpToPx() else 316.dpToPx()
            ).apply {
                setMargins(0, 0, 0, 0)
            }
        }

        exerciseCard.addView(ImageView(this).apply {
            setImageResource(R.drawable.egzbaslat)
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = if (isDarkMode) 0.50f else 0.64f
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        })

        exerciseCard.addView(View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#66000000"),
                    Color.parseColor("#9F000000"),
                    Color.parseColor("#F0000000")
                )
            )
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        })

        exerciseCard.addView(TextView(this).apply {
            text = "Egzersiz"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            includeFontPadding = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                setMargins(24.dpToPx(), 28.dpToPx(), 24.dpToPx(), 0)
            }
        })

        exerciseCard.addView(TextView(this).apply {
            text = "Motivasyon sizi başlatır, ancak alışkanlık\nve disiplin devam ettirir.\nHazırsan bugünkü antrenmanı başlatalım mı?"
            textSize = 14.5f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.22f)
            includeFontPadding = false
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER
                setMargins(30.dpToPx(), 76.dpToPx(), 30.dpToPx(), 92.dpToPx())
            }
        })

        exerciseCard.addView(Button(this).apply {
            text = "Bir egzersiz başlatın"
            isAllCaps = false
            textSize = 15f
            minHeight = 0
            minWidth = 0
            includeFontPadding = true
            setPadding(0, 4.dpToPx(), 0, 4.dpToPx())
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.WHITE)
            background = createRoundedBg(Color.parseColor("#66FFD54A"), 100f, 2, accentColor)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                58.dpToPx()
            ).apply {
                gravity = Gravity.BOTTOM
                setMargins(24.dpToPx(), 0, 24.dpToPx(), 24.dpToPx())
            }
            addBounceEffect()
            setOnClickListener {
                val selectedKey = selectedCalendarKey ?: dateKey(Calendar.getInstance())
                val todayKey = dateKey(Calendar.getInstance())
                if (selectedKey > todayKey) {
                    showThemedToast("Gelecek bir gün için antrenman başlatılamaz.", isError = true)
                    return@setOnClickListener
                }

                val p = sharedPref.getString("KAYITLI_PROGRAM", null)
                if (p.isNullOrEmpty()) {
                    showThemedToast("Sihirbazdan şablon oluşturun.", isError = true)
                } else {
                    val programDays = p.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    showWorkoutStartDialog(programDays)
                }
            }
        })
        scrollContent.addView(exerciseCard)

        // V44: Egzersiz kartı artık takvim seçimine göre büyüyüp küçülmez.
        // Takvimdeki gün kayıtları zaten gün seçilince açılan popup içinde gösteriliyor;
        // bu yüzden kart yüksekliği sabit kalır ve motivasyon alanı zıplamaz.

        return mainContainer
    }


    private fun buildDiscoverView(): View {
        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        mainContainer.addView(createPageToolbar("Keşfet"))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dpToPx(), 24.dpToPx(), 20.dpToPx(), 132.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        mainContainer.addView(content)

        content.addView(createDiscoverBigCard(
            title = "Tarifler",
            subtitle = "Proteinli öğünler, pratik tabaklar ve hedefe göre beslenme fikirleri.",
            backgroundRes = R.drawable.bg_recipes
        ) {
            // V42: Günlük Kalori ekranındaki gibi doğal/smooth geçiş kullanılır.
            startActivity(Intent(this@HomeActivity, RecipesActivity::class.java))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(0, 0, 0, 20.dpToPx()) }
        })

        content.addView(createDiscoverBigCard(
            title = "Örnek Programlar",
            subtitle = "Hazır antrenman programlarını incele, yükle ve kendi geri bildirimini ver.",
            backgroundRes = R.drawable.gyn_pic
        ) {
            // V42: Günlük Kalori ekranındaki gibi doğal/smooth geçiş kullanılır.
            startActivity(Intent(this@HomeActivity, ExampleProgramsActivity::class.java))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(0, 0, 0, 20.dpToPx()) }
        })

        content.addView(createDiscoverBigCard(
            title = "Supplementler",
            subtitle = "Kanıt düzeyi, kullanım amacı ve tier listleriyle supplementleri keşfet.",
            backgroundRes = R.drawable.bg_supplement_guide
        ) {
            startActivity(Intent(this@HomeActivity, SupplementGuideActivity::class.java))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        })

        return mainContainer
    }


    // ========================================================================
    // SAYFA 4: AYARLAR
    // ========================================================================
    private fun buildProfileView(): View {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softCardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val accentColor = appAccentColor()

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        mainContainer.addView(createPageToolbar("Profil"))

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 132.dpToPx())
        }
        scrollView.addView(contentContainer)
        mainContainer.addView(scrollView)

        val profileCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = createRoundedBg(cardColor, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 28.dpToPx(), 24.dpToPx(), 28.dpToPx())
            elevation = 10f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 24.dpToPx()) }
        }

        val photoFrame = FrameLayout(this).apply {
            background = createRoundedBg(
                if (isDarkMode) Color.parseColor("#332A14") else Color.parseColor("#FFF8E1"),
                100f,
                3,
                accentColor
            )
            setPadding(6.dpToPx(), 6.dpToPx(), 6.dpToPx(), 6.dpToPx())
            layoutParams = LinearLayout.LayoutParams(104.dpToPx(), 104.dpToPx())
            addBounceEffect()
            setOnClickListener {
                val pickIntent = Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivityForResult(pickIntent, profileImageRequestCode)
            }
        }

        val imageUriString = sharedPref.getString("PROFILE_IMAGE_URI", null)
        val profileImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = createRoundedBg(softCardColor, 100f)
            clipToOutline = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            if (!imageUriString.isNullOrEmpty()) {
                try {
                    setImageURI(Uri.parse(imageUriString))
                } catch (_: Exception) {
                    setImageResource(R.drawable.ic_account)
                    setColorFilter(accentColor)
                    setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
                }
            } else {
                setImageResource(R.drawable.ic_account)
                setColorFilter(accentColor)
                setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
            }
        }
        photoFrame.addView(profileImage)

        val cameraBadge = TextView(this).apply {
            text = "+"
            textSize = 20f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(Color.WHITE)
            setPremiumFont(isBold = true, isItalic = false)
            background = createRoundedBg(accentColor, 100f)
            layoutParams = FrameLayout.LayoutParams(32.dpToPx(), 32.dpToPx()).apply {
                gravity = Gravity.BOTTOM or Gravity.END
            }
        }
        photoFrame.addView(cameraBadge)
        profileCard.addView(photoFrame)

        val currentUser = firebaseAuth.currentUser
        val signedInUserId = currentUser?.displayName?.takeIf { it.isNotBlank() }
        val signedInEmail = currentUser?.email

        profileCard.addView(TextView(this).apply {
            text = if (currentUser == null) "GymBuddy Profili" else (signedInUserId ?: "GymBuddy Kullanıcısı")
            textSize = 24f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            setPadding(0, 18.dpToPx(), 0, 4.dpToPx())
        })

        if (currentUser == null) {
            profileCard.addView(TextView(this).apply {
                text = "Giriş Yap"
                textSize = 22f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = createRoundedBg(
                    Color.parseColor(if (isDarkMode) "#44FFD54A" else "#44F5B800"),
                    100f,
                    2,
                    accentColor
                )
                setPadding(28.dpToPx(), 12.dpToPx(), 28.dpToPx(), 12.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 10.dpToPx(), 0, 0) }
                addBounceEffect()
                setOnClickListener { showProfileAuthDialog(startWithCreateAccount = false) }
            })
        } else {
            profileCard.addView(TextView(this).apply {
                text = signedInEmail ?: "Oturum açık"
                textSize = 14f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                gravity = Gravity.CENTER
                setPadding(0, 8.dpToPx(), 0, 0)
            })
            profileCard.addView(TextView(this).apply {
                text = "Çıkış Yap"
                textSize = 15f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                background = createRoundedBg(softCardColor, 100f, 1, strokeColor)
                setPadding(22.dpToPx(), 10.dpToPx(), 22.dpToPx(), 10.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 12.dpToPx(), 0, 0) }
                addBounceEffect()
                setOnClickListener {
                    firebaseAuth.signOut()
                    googleSignInClient?.signOut()
                    showThemedToast("Çıkış yapıldı.")
                    viewPager.adapter?.notifyDataSetChanged()
                }
            })
        }
        contentContainer.addView(profileCard)

        val measurementsCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
            addBounceEffect()
            setOnClickListener {
                startActivity(Intent(this@HomeActivity, MeasurementsActivity::class.java))
            }
        }

        val measurementsIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_measurements)
            setColorFilter(accentColor)
            background = createRoundedBg(
                if (isDarkMode) Color.parseColor("#332A14") else Color.parseColor("#FFF8E1"),
                100f
            )
            setPadding(12.dpToPx(), 12.dpToPx(), 12.dpToPx(), 12.dpToPx())
            layoutParams = LinearLayout.LayoutParams(48.dpToPx(), 48.dpToPx()).apply {
                setMargins(0, 0, 16.dpToPx(), 0)
            }
        }

        val measurementsTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        measurementsTexts.addView(TextView(this).apply {
            text = "Ölçümler"
            textSize = 18f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
        })

        measurementsTexts.addView(TextView(this).apply {
            text = "Kilo, yağ oranı ve vücut çevrelerini tarihle kaydet."
            textSize = 12f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })

        measurementsCard.addView(measurementsIcon)
        measurementsCard.addView(measurementsTexts)
        measurementsCard.addView(createCircularArrowIcon(
            iconColor = subTextColor,
            backgroundColor = softCardColor,
            forward = true,
            sizeDp = 38,
            paddingDp = 10,
            strokeColor = strokeColor
        ))
        contentContainer.addView(TextView(this).apply {
            text = "Profil Ayarları"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            setPadding(0, 0, 0, 16.dpToPx())
        })

        val themeCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
        }

        val themeIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_settings)
            setColorFilter(accentColor)
            background = createRoundedBg(
                if (isDarkMode) Color.parseColor("#332A14") else Color.parseColor("#FFF8E1"),
                100f
            )
            setPadding(12.dpToPx(), 12.dpToPx(), 12.dpToPx(), 12.dpToPx())
            layoutParams = LinearLayout.LayoutParams(48.dpToPx(), 48.dpToPx()).apply {
                setMargins(0, 0, 16.dpToPx(), 0)
            }
        }

        val themeTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        themeTexts.addView(TextView(this).apply {
            text = "Tema"
            textSize = 18f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
        })
        themeTexts.addView(TextView(this).apply {
            text = if (isDarkMode) "Karanlık tema aktif" else "Açık tema aktif"
            textSize = 12f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })

        val themeSwitch = Switch(this).apply {
            isChecked = isDarkMode
            setOnCheckedChangeListener { _, isChecked ->
                sharedPref.edit().putBoolean("IS_DARK_MODE", isChecked).apply()
                val intent = Intent(this@HomeActivity, HomeActivity::class.java)
                intent.putExtra("START_TAB", 4)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
                finish()
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }
        }

        themeCard.addView(themeIcon)
        themeCard.addView(themeTexts)
        themeCard.addView(themeSwitch)
        contentContainer.addView(themeCard)

        val savedProgramsCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
            addBounceEffect()
            setOnClickListener { startActivity(Intent(this@HomeActivity, SavedProgramsActivity::class.java)) }
        }

        val savedIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_program)
            setColorFilter(accentColor)
            background = createRoundedBg(
                if (isDarkMode) Color.parseColor("#332A14") else Color.parseColor("#FFF8E1"),
                100f
            )
            setPadding(12.dpToPx(), 12.dpToPx(), 12.dpToPx(), 12.dpToPx())
            layoutParams = LinearLayout.LayoutParams(48.dpToPx(), 48.dpToPx()).apply {
                setMargins(0, 0, 16.dpToPx(), 0)
            }
        }

        val savedTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        savedTexts.addView(TextView(this).apply {
            text = "Kayıtlı Programlar"
            textSize = 18f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
        })
        savedTexts.addView(TextView(this).apply {
            text = "Kaydettiğin rutinleri görüntüle ve yükle."
            textSize = 12f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })

        savedProgramsCard.addView(savedIcon)
        savedProgramsCard.addView(savedTexts)
        savedProgramsCard.addView(createCircularArrowIcon(
            iconColor = subTextColor,
            backgroundColor = softCardColor,
            forward = true,
            sizeDp = 38,
            paddingDp = 10,
            strokeColor = strokeColor
        ))
        contentContainer.addView(savedProgramsCard)

        val calorieCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
            addBounceEffect()
            setOnClickListener { startActivity(Intent(this@HomeActivity, CalorieCalculatorActivity::class.java)) }
        }

        val calorieIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_workout)
            setColorFilter(accentColor)
            background = createRoundedBg(
                if (isDarkMode) Color.parseColor("#332A14") else Color.parseColor("#FFF8E1"),
                100f
            )
            setPadding(12.dpToPx(), 12.dpToPx(), 12.dpToPx(), 12.dpToPx())
            layoutParams = LinearLayout.LayoutParams(48.dpToPx(), 48.dpToPx()).apply {
                setMargins(0, 0, 16.dpToPx(), 0)
            }
        }

        val calorieTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        calorieTexts.addView(TextView(this).apply {
            text = "Günlük Kalori İhtiyacı"
            textSize = 18f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
        })
        calorieTexts.addView(TextView(this).apply {
            text = "Hedefine göre kalori hesabını yap."
            textSize = 12f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })

        calorieCard.addView(calorieIcon)
        calorieCard.addView(calorieTexts)
        calorieCard.addView(createCircularArrowIcon(
            iconColor = subTextColor,
            backgroundColor = softCardColor,
            forward = true,
            sizeDp = 38,
            paddingDp = 10,
            strokeColor = strokeColor
        ))
        contentContainer.addView(calorieCard)
        contentContainer.addView(measurementsCard)

        val feedbackCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = createRoundedBg(cardColor, 32f, 2, strokeColor)
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
            addBounceEffect()
            setOnClickListener { showFeedbackMailDialog() }
        }

        val feedbackIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_sharebutton)
            setColorFilter(accentColor)
            background = createRoundedBg(
                if (isDarkMode) Color.parseColor("#332A14") else Color.parseColor("#FFF8E1"),
                100f
            )
            setPadding(12.dpToPx(), 12.dpToPx(), 12.dpToPx(), 12.dpToPx())
            layoutParams = LinearLayout.LayoutParams(48.dpToPx(), 48.dpToPx()).apply {
                setMargins(0, 0, 16.dpToPx(), 0)
            }
        }

        val feedbackTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        feedbackTexts.addView(TextView(this).apply {
            text = "Öneri Gönder"
            textSize = 18f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
        })
        feedbackTexts.addView(TextView(this).apply {
            text = "Konu ve içeriğini yaz, doğrudan bize ulaşsın."
            textSize = 12f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })

        feedbackCard.addView(feedbackIcon)
        feedbackCard.addView(feedbackTexts)
        feedbackCard.addView(createCircularArrowIcon(
            iconColor = subTextColor,
            backgroundColor = softCardColor,
            forward = true,
            sizeDp = 38,
            paddingDp = 10,
            strokeColor = strokeColor
        ))
        contentContainer.addView(feedbackCard)

        return mainContainer
    }


    private fun showThemedToast(message: String, isError: Boolean = false) {
        val bgColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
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

    private fun isPasswordAuthUser(user: FirebaseUser): Boolean {
        return user.providerData.any { it.providerId == "password" }
    }

    private fun buildAuthActionCodeSettings(): ActionCodeSettings {
        return ActionCodeSettings.newBuilder()
            .setUrl("https://gymbuddy-83bed.firebaseapp.com")
            .setHandleCodeInApp(false)
            .setAndroidPackageName(packageName, true, null)
            .build()
    }

    private fun sendVerificationMailAndSignOut(
        user: FirebaseUser,
        successMessage: String = "Doğrulama maili gönderildi. Mailini doğruladıktan sonra giriş yap."
    ) {
        firebaseAuth.setLanguageCode("tr")
        user.sendEmailVerification(buildAuthActionCodeSettings())
            .addOnCompleteListener { task ->
                firebaseAuth.signOut()
                viewPager.adapter?.notifyDataSetChanged()
                if (task.isSuccessful) {
                    showThemedToast(successMessage)
                } else {
                    showThemedToast(task.exception?.localizedMessage ?: "Doğrulama maili gönderilemedi.", isError = true)
                }
            }
    }

    private fun showForgotPasswordDialog(prefillIdentifier: String = "") {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val inputBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val softBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F8F9FA")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val accentColor = appAccentColor()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 20.dpToPx())
        }
        val dialog = AlertDialog.Builder(this).setView(content).create()

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 18.dpToPx())
        }
        val titleTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleTexts.addView(TextView(this).apply {
            text = "Şifre Sıfırlama"
            textSize = 24f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
        })
        titleTexts.addView(TextView(this).apply {
            text = "E-posta veya kullanıcı ID yaz; sıfırlama maili gönderelim."
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })
        titleRow.addView(titleTexts)
        titleRow.addView(TextView(this).apply {
            text = "×"
            textSize = 24f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(inputBg, 100f)
            layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx())
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })
        content.addView(titleRow)

        val identifierInput = EditText(this).apply {
            hint = "E-posta veya kullanıcı ID"
            setText(prefillIdentifier)
            textSize = 15f
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setTextColor(textColor)
            setHintTextColor(subTextColor)
            setPremiumFont(false, false)
            background = createRoundedBg(inputBg, 24f, 1, strokeColor)
            setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
        }
        content.addView(identifierInput)

        content.addView(TextView(this).apply {
            text = "Mail gelmezse spam klasörünü kontrol et; kullanıcı ID yazdıysan hesabın e-postasına gönderilir."
            textSize = 12f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(4.dpToPx(), 0, 4.dpToPx(), 16.dpToPx())
        })

        val sendButton = TextView(this).apply {
            text = "SIFIRLAMA MAİLİ GÖNDER"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 28f)
            setPadding(18.dpToPx(), 15.dpToPx(), 18.dpToPx(), 15.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
            addBounceEffect()
        }
        content.addView(sendButton)

        content.addView(TextView(this).apply {
            text = "Giriş ekranına dön"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(0, 4.dpToPx(), 0, 0)
            addBounceEffect()
            setOnClickListener {
                dialog.dismiss()
                showProfileAuthDialog(startWithCreateAccount = false)
            }
        })

        fun setLoading(loading: Boolean) {
            sendButton.isEnabled = !loading
            sendButton.alpha = if (loading) 0.65f else 1f
        }

        fun sendResetToEmail(email: String) {
            firebaseAuth.setLanguageCode("tr")
            firebaseAuth.sendPasswordResetEmail(email, buildAuthActionCodeSettings())
                .addOnSuccessListener {
                    setLoading(false)
                    dialog.dismiss()
                    showThemedToast("Şifre sıfırlama maili gönderildi.")
                }
                .addOnFailureListener { error ->
                    setLoading(false)
                    showThemedToast(error.localizedMessage ?: "Şifre sıfırlama gönderilemedi.", isError = true)
                }
        }

        sendButton.setOnClickListener {
            val identifier = identifierInput.text.toString().trim()
            if (identifier.isBlank()) {
                showThemedToast("E-posta veya kullanıcı ID yaz.", isError = true)
                return@setOnClickListener
            }

            setLoading(true)
            when {
                isValidEmail(identifier) -> sendResetToEmail(identifier)
                isValidUserId(identifier) -> {
                    firestore.collection("usernames")
                        .document(normalizeUserId(identifier))
                        .get()
                        .addOnSuccessListener { document ->
                            val email = document.getString("email")
                            if (email.isNullOrBlank()) {
                                setLoading(false)
                                showThemedToast("Bu kullanıcı ID bulunamadı.", isError = true)
                            } else {
                                sendResetToEmail(email)
                            }
                        }
                        .addOnFailureListener { error ->
                            setLoading(false)
                            showThemedToast(error.localizedMessage ?: "Kullanıcı ID kontrol edilemedi.", isError = true)
                        }
                }
                else -> {
                    setLoading(false)
                    showThemedToast("Geçerli bir e-posta veya kullanıcı ID yaz.", isError = true)
                }
            }
        }

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        dialog.show()
    }

    private fun showFeedbackMailDialog() {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val inputBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val accentColor = appAccentColor()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 20.dpToPx())
            clipToOutline = true
            elevation = 24f

            // Dialog görünür olmadan önce gizli tutuyoruz. Böylece ilk karede
            // kare/beyaz pencere gösterilip sonradan yuvarlaklaşma sorunu oluşmaz.
            alpha = 0f
            scaleX = 0.94f
            scaleY = 0.94f
            translationY = 16.dpToPx().toFloat()
        }

        // AlertDialog'un varsayılan dikdörtgen paneli yerine tamamen şeffaf
        // pencereli özel Dialog kullanıyoruz.
        val dialog = android.app.Dialog(this).apply {
            requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
            setContentView(content)
            setCancelable(true)
            setCanceledOnTouchOutside(true)

            window?.apply {
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
                decorView.setBackgroundColor(Color.TRANSPARENT)
                addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.62f)
                setGravity(Gravity.CENTER)
                setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }

        fun dismissFeedbackDialog(afterDismiss: () -> Unit = {}) {
            if (!dialog.isShowing) {
                afterDismiss()
                return
            }

            content.animate().cancel()
            content.animate()
                .alpha(0f)
                .scaleX(0.97f)
                .scaleY(0.97f)
                .translationY(10.dpToPx().toFloat())
                .setDuration(150L)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .withEndAction {
                    dialog.dismiss()
                    afterDismiss()
                }
                .start()
        }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 18.dpToPx())
        }
        val titleTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleTexts.addView(TextView(this).apply {
            text = "Öneri Gönder"
            textSize = 24f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
        })
        titleTexts.addView(TextView(this).apply {
            text = "Konu ve içeriği yaz; önerin direkt bize iletilsin."
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })
        titleRow.addView(titleTexts)
        titleRow.addView(TextView(this).apply {
            text = "×"
            textSize = 24f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(inputBg, 100f)
            layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx())
            addBounceEffect()
            setOnClickListener { dismissFeedbackDialog() }
        })
        content.addView(titleRow)

        val subjectInput = EditText(this).apply {
            hint = "Konu"
            textSize = 15f
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                    android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
            setTextColor(textColor)
            setHintTextColor(subTextColor)
            setPremiumFont(false, false)
            background = createRoundedBg(inputBg, 24f, 1, strokeColor)
            setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
        }
        content.addView(subjectInput)

        val bodyInput = EditText(this).apply {
            hint = "İçerik / öneri"
            textSize = 15f
            minLines = 5
            gravity = Gravity.TOP or Gravity.START
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                    android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
            setTextColor(textColor)
            setHintTextColor(subTextColor)
            setPremiumFont(false, false)
            background = createRoundedBg(inputBg, 24f, 1, strokeColor)
            setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                150.dpToPx()
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
        }
        content.addView(bodyInput)

        val sendButton = TextView(this).apply {
            text = "ÖNERİYİ GÖNDER"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 28f)
            setPadding(18.dpToPx(), 15.dpToPx(), 18.dpToPx(), 15.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            addBounceEffect()
        }
        content.addView(sendButton)

        sendButton.setOnClickListener {
            val subject = subjectInput.text.toString().trim()
            val body = bodyInput.text.toString().trim()
            if (subject.isBlank()) {
                showThemedToast("Konu yaz.", isError = true)
                return@setOnClickListener
            }
            if (body.isBlank()) {
                showThemedToast("İçerik yaz.", isError = true)
                return@setOnClickListener
            }

            val currentUser = firebaseAuth.currentUser
            sendButton.isEnabled = false
            sendButton.alpha = 0.65f

            val feedbackData = hashMapOf<String, Any?>(
                "subject" to subject,
                "body" to body,
                "userId" to (currentUser?.displayName ?: "Misafir"),
                "email" to (currentUser?.email ?: "Oturum yok"),
                "uid" to (currentUser?.uid ?: "guest"),
                "platform" to "Android",
                "app" to "GymBuddy",
                "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )

            firestore.collection("feedback")
                .add(feedbackData)
                .addOnSuccessListener {
                    dismissFeedbackDialog {
                        showThemedToast("Önerin gönderildi. Teşekkürler!")
                    }
                }
                .addOnFailureListener { error ->
                    sendButton.isEnabled = true
                    sendButton.alpha = 1f
                    showThemedToast(error.localizedMessage ?: "Öneri gönderilemedi.", isError = true)
                }
        }

        dialog.setOnShowListener {
            // İçerik ekrana tek parça hâlinde, yuvarlak köşeleri korunarak gelir.
            content.post {
                content.animate().cancel()
                content.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .translationY(0f)
                    .setDuration(250L)
                    .setInterpolator(android.view.animation.DecelerateInterpolator(1.6f))
                    .start()
            }
        }

        dialog.show()

        // show() sonrasında pencere ölçüsü kesinleştiği için genişliği burada ayarlıyoruz.
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            decorView.setBackgroundColor(Color.TRANSPARENT)
            setLayout(
                (resources.displayMetrics.widthPixels * 0.90f).toInt(),
                android.view.WindowManager.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun markEmailVerifiedInFirestore(user: FirebaseUser, email: String) {
        val normalizedUserId = user.displayName
            ?.takeIf { it.isNotBlank() }
            ?.let { normalizeUserId(it) }

        firestore.collection("users")
            .document(user.uid)
            .update("emailVerified", true)

        if (!normalizedUserId.isNullOrBlank()) {
            firestore.collection("usernames")
                .document(normalizedUserId)
                .update("emailVerified", true)
        } else {
            firestore.collection("usernames")
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .addOnSuccessListener { snapshot ->
                    snapshot.documents.firstOrNull()?.reference?.update("emailVerified", true)
                }
        }
    }

    private fun showProfileAuthDialog(startWithCreateAccount: Boolean = false) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val inputBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val softBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F8F9FA")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val accentColor = appAccentColor()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 20.dpToPx())
        }
        val dialog = AlertDialog.Builder(this).setView(content).create()
        activeProfileAuthDialog = dialog

        fun setButtonLoading(button: TextView, loading: Boolean) {
            button.isEnabled = !loading
            button.alpha = if (loading) 0.65f else 1f
        }

        fun finishAuthSuccess(message: String, dialogToClose: AlertDialog) {
            showThemedToast(message)
            dialogToClose.dismiss()
            viewPager.adapter?.notifyDataSetChanged()
        }

        fun signInWithResolvedEmail(
            email: String,
            password: String,
            primaryButton: TextView,
            dialogToClose: AlertDialog
        ) {
            firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val user = authResult.user
                    if (user != null && isPasswordAuthUser(user) && !user.isEmailVerified) {
                        setButtonLoading(primaryButton, false)
                        sendVerificationMailAndSignOut(
                            user,
                            "Şifren doğru; giriş için e-posta onayını tamamlaman gerekiyor. Doğrulama mailini tekrar gönderdim."
                        )
                        return@addOnSuccessListener
                    }
                    if (user != null && isPasswordAuthUser(user) && user.isEmailVerified) {
                        markEmailVerifiedInFirestore(user, email)
                    }
                    finishAuthSuccess("Giriş yapıldı.", dialogToClose)
                }
                .addOnFailureListener { error ->
                    setButtonLoading(primaryButton, false)
                    firestore.collection("usernames")
                        .whereEqualTo("email", email)
                        .limit(1)
                        .get()
                        .addOnSuccessListener { snapshot ->
                            val isKnownUnverified = snapshot.documents
                                .firstOrNull()
                                ?.getBoolean("emailVerified") == false

                            val message = if (isKnownUnverified) {
                                "Şifre yanlış ve e-posta onayı yapılmamış. Şifreni kontrol et; ardından mailindeki doğrulama linkini aç."
                            } else {
                                "Şifre yanlış olabilir. E-posta onayın tamamlanmadıysa doğrulama linkini de açman gerekiyor."
                            }
                            showThemedToast(message, isError = true)
                        }
                        .addOnFailureListener {
                            showThemedToast(
                                "Şifre yanlış olabilir. E-posta onayın tamamlanmadıysa doğrulama linkini de açman gerekiyor.",
                                isError = true
                            )
                        }
                }
        }

        fun sendResetMailForIdentifier(identifier: String) {
            val cleanIdentifier = identifier.trim()
            when {
                cleanIdentifier.isBlank() -> {
                    showThemedToast("E-posta veya kullanıcı ID yaz.", isError = true)
                }
                isValidEmail(cleanIdentifier) -> {
                    firebaseAuth.setLanguageCode("tr")
                    firebaseAuth.sendPasswordResetEmail(cleanIdentifier, buildAuthActionCodeSettings())
                        .addOnSuccessListener {
                            showThemedToast("Şifre sıfırlama maili gönderildi.")
                        }
                        .addOnFailureListener { error ->
                            showThemedToast(error.localizedMessage ?: "Şifre sıfırlama gönderilemedi.", isError = true)
                        }
                }
                isValidUserId(cleanIdentifier) -> {
                    firestore.collection("usernames")
                        .document(normalizeUserId(cleanIdentifier))
                        .get()
                        .addOnSuccessListener { document ->
                            val email = document.getString("email")
                            if (email.isNullOrBlank()) {
                                showThemedToast("Bu kullanıcı ID bulunamadı.", isError = true)
                            } else {
                                firebaseAuth.setLanguageCode("tr")
                                firebaseAuth.sendPasswordResetEmail(email, buildAuthActionCodeSettings())
                                    .addOnSuccessListener {
                                        showThemedToast("Şifre sıfırlama maili gönderildi.")
                                    }
                                    .addOnFailureListener { error ->
                                        showThemedToast(error.localizedMessage ?: "Şifre sıfırlama gönderilemedi.", isError = true)
                                    }
                            }
                        }
                        .addOnFailureListener { error ->
                            showThemedToast(error.localizedMessage ?: "Kullanıcı ID kontrol edilemedi.", isError = true)
                        }
                }
                else -> {
                    showThemedToast("Geçerli bir e-posta veya kullanıcı ID yaz.", isError = true)
                }
            }
        }

        fun render(isCreateAccount: Boolean) {
            content.removeAllViews()

            val titleRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, 18.dpToPx())
            }
            val titleTexts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            titleTexts.addView(TextView(this).apply {
                text = if (isCreateAccount) "Hesap Oluştur" else "Giriş Yap"
                textSize = 24f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
            })
            titleTexts.addView(TextView(this).apply {
                text = if (isCreateAccount) "Kullanıcı ID, e-posta ve şifreyle profilini oluştur; e-postanı doğrulayınca giriş yaparsın." else "E-posta veya kullanıcı ID ile devam et."
                textSize = 13f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                setPadding(0, 4.dpToPx(), 0, 0)
            })
            titleRow.addView(titleTexts)
            titleRow.addView(TextView(this).apply {
                text = "×"
                textSize = 24f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(subTextColor)
                gravity = Gravity.CENTER
                background = createRoundedBg(inputBg, 100f)
                layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx())
                addBounceEffect()
                setOnClickListener { dialog.dismiss() }
            })
            content.addView(titleRow)

            var userIdInput: EditText? = null
            if (isCreateAccount) {
                userIdInput = EditText(this).apply {
                    hint = "Kullanıcı ID"
                    textSize = 15f
                    setSingleLine(true)
                    inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_NORMAL
                    setTextColor(textColor)
                    setHintTextColor(subTextColor)
                    setPremiumFont(false, false)
                    background = createRoundedBg(inputBg, 24f, 1, strokeColor)
                    setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 0, 0, 10.dpToPx()) }
                }
                content.addView(userIdInput)

                content.addView(TextView(this).apply {
                    text = "3-20 karakter • harf, rakam, _ veya ."
                    textSize = 11f
                    setPremiumFont(false, false)
                    setTextColor(subTextColor)
                    setPadding(4.dpToPx(), 0, 0, 12.dpToPx())
                })
            }

            val identifierInput = EditText(this).apply {
                hint = if (isCreateAccount) "E-posta" else "E-posta veya kullanıcı ID"
                textSize = 15f
                setSingleLine(true)
                inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                setTextColor(textColor)
                setHintTextColor(subTextColor)
                setPremiumFont(false, false)
                background = createRoundedBg(inputBg, 24f, 1, strokeColor)
                setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
            }
            content.addView(identifierInput)

            val passwordInput = EditText(this).apply {
                hint = "Şifre"
                textSize = 15f
                setSingleLine(true)
                inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                setTextColor(textColor)
                setHintTextColor(subTextColor)
                setPremiumFont(false, false)
                background = createRoundedBg(inputBg, 24f, 1, strokeColor)
                setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 10.dpToPx()) }
            }
            content.addView(passwordInput)

            if (isCreateAccount) {
                content.addView(TextView(this).apply {
                    text = "Şifre en az 8 karakter, 1 harf ve 1 rakam içermeli. Hesap için e-posta doğrulaması gerekir."
                    textSize = 11f
                    setPremiumFont(false, false)
                    setTextColor(subTextColor)
                    setPadding(4.dpToPx(), 0, 0, 14.dpToPx())
                })
            }

            if (!isCreateAccount) {
                content.addView(TextView(this).apply {
                    text = "Şifremi Unuttum"
                    textSize = 13f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(accentColor)
                    gravity = Gravity.END
                    setPadding(0, 0, 0, 14.dpToPx())
                    addBounceEffect()
                    setOnClickListener {
                        val prefill = identifierInput.text.toString().trim()
                        dialog.dismiss()
                        showForgotPasswordDialog(prefill)
                    }
                })
            }

            lateinit var primaryButton: TextView
            primaryButton = TextView(this).apply {
                text = if (isCreateAccount) "HESAP OLUŞTUR" else "GİRİŞ YAP"
                textSize = 15f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                background = createRoundedBg(accentColor, 28f)
                setPadding(18.dpToPx(), 15.dpToPx(), 18.dpToPx(), 15.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
                addBounceEffect()
                setOnClickListener {
                    val identifier = identifierInput.text.toString().trim()
                    val password = passwordInput.text.toString()

                    if (isCreateAccount) {
                        val requestedUserId = userIdInput?.text?.toString()?.trim().orEmpty()
                        val normalizedUserId = normalizeUserId(requestedUserId)
                        val email = identifier

                        if (!isValidUserId(requestedUserId)) {
                            showThemedToast("Kullanıcı ID 3-20 karakter olmalı; harf, rakam, _ veya . içerebilir.", isError = true)
                            return@setOnClickListener
                        }
                        if (!isValidEmail(email)) {
                            showThemedToast("Geçerli bir e-posta yaz.", isError = true)
                            return@setOnClickListener
                        }
                        if (!isValidPassword(password)) {
                            showThemedToast("Şifre en az 8 karakter olmalı, en az 1 harf ve 1 rakam içermeli.", isError = true)
                            return@setOnClickListener
                        }

                        setButtonLoading(primaryButton, true)
                        val usernameRef = firestore.collection("usernames").document(normalizedUserId)

                        usernameRef.get()
                            .addOnSuccessListener { usernameDocument ->
                                if (usernameDocument.exists()) {
                                    setButtonLoading(primaryButton, false)
                                    showThemedToast("Bu kullanıcı ID zaten alınmış.", isError = true)
                                    return@addOnSuccessListener
                                }

                                firebaseAuth.createUserWithEmailAndPassword(email, password)
                                    .addOnSuccessListener { authResult ->
                                        val user = authResult.user
                                        val uid = user?.uid
                                        if (user == null || uid.isNullOrBlank()) {
                                            setButtonLoading(primaryButton, false)
                                            showThemedToast("Hesap oluşturuldu ama kullanıcı bilgisi alınamadı.", isError = true)
                                            return@addOnSuccessListener
                                        }

                                        val usernameData = hashMapOf<String, Any>(
                                            "uid" to uid,
                                            "email" to email,
                                            "userId" to requestedUserId,
                                            "userIdLower" to normalizedUserId,
                                            "emailVerified" to false,
                                            "createdAt" to System.currentTimeMillis()
                                        )
                                        val userData = hashMapOf<String, Any>(
                                            "uid" to uid,
                                            "email" to email,
                                            "userId" to requestedUserId,
                                            "userIdLower" to normalizedUserId,
                                            "emailVerified" to false,
                                            "createdAt" to System.currentTimeMillis()
                                        )

                                        usernameRef.set(usernameData)
                                            .addOnSuccessListener {
                                                firestore.collection("users").document(uid).set(userData)
                                                    .addOnCompleteListener {
                                                        val profileUpdates = UserProfileChangeRequest.Builder()
                                                            .setDisplayName(requestedUserId)
                                                            .build()
                                                        user.updateProfile(profileUpdates)
                                                            .addOnCompleteListener {
                                                                setButtonLoading(primaryButton, false)
                                                                dialog.dismiss()
                                                                sendVerificationMailAndSignOut(
                                                                    user,
                                                                    "Hesap oluşturuldu. Doğrulama mailini gönderdim; mailini doğruladıktan sonra giriş yap."
                                                                )
                                                            }
                                                    }
                                            }
                                            .addOnFailureListener { error ->
                                                setButtonLoading(primaryButton, false)
                                                showThemedToast(error.localizedMessage ?: "Kullanıcı ID kaydedilemedi.", isError = true)
                                            }
                                    }
                                    .addOnFailureListener { error ->
                                        setButtonLoading(primaryButton, false)
                                        showThemedToast(error.localizedMessage ?: "Hesap oluşturulamadı.", isError = true)
                                    }
                            }
                            .addOnFailureListener { error ->
                                setButtonLoading(primaryButton, false)
                                showThemedToast(error.localizedMessage ?: "Kullanıcı ID kontrol edilemedi.", isError = true)
                            }
                    } else {
                        if (identifier.isBlank()) {
                            showThemedToast("E-posta veya kullanıcı ID yaz.", isError = true)
                            return@setOnClickListener
                        }
                        if (password.isBlank()) {
                            showThemedToast("Şifreni yaz.", isError = true)
                            return@setOnClickListener
                        }

                        setButtonLoading(primaryButton, true)
                        if (isValidEmail(identifier)) {
                            signInWithResolvedEmail(identifier, password, primaryButton, dialog)
                        } else if (isValidUserId(identifier)) {
                            firestore.collection("usernames")
                                .document(normalizeUserId(identifier))
                                .get()
                                .addOnSuccessListener { document ->
                                    val email = document.getString("email")
                                    if (email.isNullOrBlank()) {
                                        setButtonLoading(primaryButton, false)
                                        showThemedToast("Bu kullanıcı ID bulunamadı.", isError = true)
                                    } else {
                                        signInWithResolvedEmail(email, password, primaryButton, dialog)
                                    }
                                }
                                .addOnFailureListener { error ->
                                    setButtonLoading(primaryButton, false)
                                    showThemedToast(error.localizedMessage ?: "Kullanıcı ID kontrol edilemedi.", isError = true)
                                }
                        } else {
                            setButtonLoading(primaryButton, false)
                            showThemedToast("Geçerli bir e-posta veya kullanıcı ID yaz.", isError = true)
                        }
                    }
                }
            }
            content.addView(primaryButton)

            if (!isCreateAccount) {
                content.addView(TextView(this).apply {
                    text = "Google ile giriş"
                    textSize = 15f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(textColor)
                    gravity = Gravity.CENTER
                    background = createRoundedBg(softBg, 28f, 1, strokeColor)
                    setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 0, 0, 16.dpToPx()) }
                    addBounceEffect()
                    setOnClickListener { startGoogleSignIn() }
                })
            }

            content.addView(TextView(this).apply {
                text = if (isCreateAccount) "Zaten hesabın var mı? Giriş yap" else "Hesabın mı yok? Hesap oluştur"
                textSize = 14f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                setPadding(0, 4.dpToPx(), 0, 0)
                addBounceEffect()
                setOnClickListener { render(!isCreateAccount) }
            })
        }

        render(startWithCreateAccount)
        dialog.setOnDismissListener {
            if (activeProfileAuthDialog == dialog) activeProfileAuthDialog = null
        }
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        dialog.show()
    }

    private fun configureGoogleSignIn() {
        val webClientIdResId = resources.getIdentifier("default_web_client_id", "string", packageName)
        if (webClientIdResId == 0) {
            googleSignInClient = null
            return
        }

        val webClientId = getString(webClientIdResId)
        if (webClientId.isBlank()) {
            googleSignInClient = null
            return
        }

        val signInOptions = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, signInOptions)
    }

    private fun startGoogleSignIn() {
        val client = googleSignInClient
        if (client == null) {
            showThemedToast(
                "Google ile giriş için Firebase SHA-1 ekleyip google-services.json dosyasını yeniden indirmen gerekiyor.",
                isError = true
            )
            return
        }

        activeProfileAuthDialog?.dismiss()
        client.signOut().addOnCompleteListener {
            startActivityForResult(client.signInIntent, googleSignInRequestCode)
        }
    }

    private fun signInWithGoogleToken(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        firebaseAuth.signInWithCredential(credential)
            .addOnSuccessListener {
                showThemedToast("Google ile giriş yapıldı.")
                viewPager.adapter?.notifyDataSetChanged()
            }
            .addOnFailureListener { error ->
                showThemedToast(error.localizedMessage ?: "Google ile giriş başarısız oldu.", isError = true)
            }
    }

    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun isValidPassword(password: String): Boolean {
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        return password.length >= 8 && hasLetter && hasDigit
    }

    private fun normalizeUserId(userId: String): String {
        return userId.trim().lowercase(Locale.ROOT)
    }

    private fun isValidUserId(userId: String): Boolean {
        return Regex("^[A-Za-z0-9_.]{3,20}$").matches(userId.trim())
    }

    private fun showWorkoutStartDialog(programDays: List<String>) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F4F5F7")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 20.dpToPx())
        }
        val dialog = AlertDialog.Builder(this).setView(content).create()

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 18.dpToPx())
        }
        val titleTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleTexts.addView(TextView(this).apply {
            text = "Antrenman Seç"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
        })
        titleTexts.addView(TextView(this).apply {
            text = "Bugün başlatmak istediğin program gününü seç."
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setPadding(0, 4.dpToPx(), 0, 0)
        })
        titleRow.addView(titleTexts)
        titleRow.addView(TextView(this).apply {
            text = "×"
            textSize = 24f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f)
            layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx())
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })
        content.addView(titleRow)

        for ((index, day) in programDays.withIndex()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = createRoundedBg(cardBg, 28f, 1, strokeColor)
                setPadding(18.dpToPx(), 18.dpToPx(), 18.dpToPx(), 18.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
                addBounceEffect()
                setOnClickListener {
                    dialog.dismiss()
                    startActivity(Intent(this@HomeActivity, DayDetailActivity::class.java).apply {
                        putExtra("DAY_NAME", day)
                        putExtra("START_TIMER", true)
                    })
                }
            }
            row.addView(TextView(this).apply {
                text = "${index + 1}"
                textSize = 16f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                background = createRoundedBg(Color.TRANSPARENT, 100f, 2, accentColor)
                layoutParams = LinearLayout.LayoutParams(38.dpToPx(), 38.dpToPx()).apply { setMargins(0, 0, 14.dpToPx(), 0) }
            })
            row.addView(TextView(this).apply {
                text = day
                textSize = 16f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(textColor)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = "Başlat"
                textSize = 12f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
            })
            content.addView(row)
        }

        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun shareCurrentProgram(programDays: List<String>) {
        if (programDays.isEmpty()) {
            showThemedToast("Paylaşılacak program bulunamadı.", isError = true)
            return
        }

        val currentUser = firebaseAuth.currentUser
        if (currentUser == null) {
            showThemedToast(
                "Program bağlantısı oluşturmak için önce giriş yapmalısın.",
                isError = true
            )
            viewPager.setCurrentItem(4, true)
            viewPager.post {
                showProfileAuthDialog(startWithCreateAccount = false)
            }
            return
        }

        val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val activeSavedName = pref
            .getString("AKTIF_KAYITLI_PROGRAM_ADI", "")
            .orEmpty()
            .trim()

        val programName = activeSavedName.ifBlank { "GymBuddy Programım" }

        val dayPayload = programDays.mapIndexed { index, dayName ->
            val exercises = pref
                .getString("${dayName}_secilen_hareketler_liste", null)
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: pref.getStringSet("${dayName}_secilen_hareketler", emptySet())
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                ?: emptyList()

            hashMapOf<String, Any>(
                "displayName" to dayName,
                "order" to index,
                "exercises" to exercises,
                "details" to pref.getString("${dayName}_hareket_detaylari", "").orEmpty(),
                "inputs" to pref.getString("${dayName}_exercise_inputs", "").orEmpty()
            )
        }

        val ownerName = currentUser.displayName
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: currentUser.email
                ?.substringBefore("@")
                ?.takeIf { it.isNotBlank() }
            ?: "GymBuddy kullanıcısı"

        val document = firestore
            .collection(sharedProgramCollection)
            .document()

        val payload = hashMapOf<String, Any>(
            "schemaVersion" to 1,
            "name" to programName,
            "ownerUid" to currentUser.uid,
            "ownerName" to ownerName,
            "dayCount" to dayPayload.size,
            "days" to dayPayload,
            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
        )

        showThemedToast("Paylaşım bağlantısı hazırlanıyor…")

        document.set(payload)
            .addOnSuccessListener {
                val shareUrl = "https://$sharedProgramHost/p/${document.id}"
                val shareText = buildString {
                    appendLine("GymBuddy Programı: $programName")
                    appendLine("${programDays.size} günlük rutin")
                    appendLine()
                    programDays.forEachIndexed { index, dayName ->
                        appendLine("${index + 1}. $dayName")
                    }
                    appendLine()
                    appendLine("Programı GymBuddy'de görüntüle ve kaydet:")
                    appendLine(shareUrl)
                }

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "$programName • GymBuddy")
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }

                startActivity(Intent.createChooser(shareIntent, "Programı paylaş"))
            }
            .addOnFailureListener { error ->
                showThemedToast(
                    error.localizedMessage
                        ?: "Program bağlantısı oluşturulamadı.",
                    isError = true
                )
            }
    }

    private fun showSaveCurrentProgramDialog(programDays: List<String>) {
        if (programDays.isEmpty()) {
            showThemedToast("Kaydedilecek program bulunamadı.", isError = true)
            return
        }

        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val accentColor = appAccentColor()

        lateinit var dialog: AlertDialog

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f, 2, strokeColor)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 20.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "Programı Kaydet"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 8.dpToPx())
        })

        root.addView(TextView(this).apply {
            text = "Bu programı daha sonra hızlıca kullanmak için kayıtlı programlarına ekle."
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(8.dpToPx(), 0, 8.dpToPx(), 20.dpToPx())
        })

        val input = EditText(this).apply {
            hint = "Program adı"
            setText("Program ${SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date())}")
            setSingleLine(true)
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
            setHintTextColor(subTextColor)
            background = createRoundedBg(cardBg, 24f, 2, strokeColor)
            setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 18.dpToPx()) }
        }
        root.addView(input)

        val previewCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardBg, 24f, 1, strokeColor)
            setPadding(18.dpToPx(), 16.dpToPx(), 18.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 20.dpToPx()) }
        }

        previewCard.addView(TextView(this).apply {
            text = "${programDays.size} gün"
            textSize = 12f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(accentColor)
            setPadding(0, 0, 0, 8.dpToPx())
        })

        previewCard.addView(TextView(this).apply {
            text = programDays.joinToString("  •  ")
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
        })
        root.addView(previewCard)

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        buttonRow.addView(TextView(this).apply {
            text = "İptal"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 10.dpToPx(), 0)
            }
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })

        buttonRow.addView(TextView(this).apply {
            text = "Kaydet"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(10.dpToPx(), 0, 0, 0)
            }
            addBounceEffect()
            setOnClickListener {
                val name = input.text.toString().trim().replace(Regex("\\s+"), " ")
                if (name.isEmpty()) {
                    showThemedToast("Program adı boş bırakılamaz.", isError = true)
                    return@setOnClickListener
                }

                val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
                val savedList = pref.getStringSet("KAYITLI_PROGRAMLAR_LISTESI", emptySet())?.toMutableSet() ?: mutableSetOf()
                val hasSameName = savedList.any { it.equals(name, ignoreCase = true) }
                if (hasSameName) {
                    showThemedToast("Bu isimde kayıtlı program var.", isError = true)
                    return@setOnClickListener
                }

                savedList.add(name)
                pref.edit()
                    .putStringSet("KAYITLI_PROGRAMLAR_LISTESI", savedList)
                    .putString("PROGRAM_ICERIGI_$name", programDays.joinToString(","))
                    .putString("AKTIF_KAYITLI_PROGRAM_ADI", name)
                    .apply()

                showThemedToast("$name kaydedildi")
                dialog.dismiss()
            }
        })

        root.addView(buttonRow)

        dialog = AlertDialog.Builder(this)
            .setView(root)
            .create()

        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }


    private fun createDiscoverBigCard(
        title: String,
        subtitle: String,
        backgroundRes: Int,
        onClick: () -> Unit
    ): FrameLayout {
        val textColor = Color.WHITE
        val subTextColor = Color.parseColor("#E5E5EA")
        val accentColor = appAccentColor()
        val strokeColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")

        return FrameLayout(this).apply {
            background = createRoundedBg(Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF"), 38f, 2, strokeColor)
            clipToOutline = true
            elevation = 14f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                300.dpToPx()
            ).apply {
                setMargins(0, 0, 0, 18.dpToPx())
            }
            addBounceEffect()
            setOnClickListener { onClick() }

            addView(ImageView(context).apply {
                setImageResource(backgroundRes)
                scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = if (isDarkMode) 0.58f else 0.72f
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })

            addView(View(context).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(
                        Color.parseColor("#33000000"),
                        Color.parseColor("#D9000000")
                    )
                )
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })

            val texts = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM
                setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }

            texts.addView(TextView(context).apply {
                text = title
                textSize = 30f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                includeFontPadding = false
                setSingleLine(true)
            })

            texts.addView(TextView(context).apply {
                text = subtitle
                textSize = 14f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                setLineSpacing(0f, 1.22f)
                setPadding(0, 10.dpToPx(), 0, 18.dpToPx())
            })

            texts.addView(TextView(context).apply {
                text = "Keşfet"
                textSize = 13f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = createRoundedBg(Color.parseColor("#33FFD54A"), 100f, 2, accentColor)
                setPadding(16.dpToPx(), 10.dpToPx(), 16.dpToPx(), 10.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            })

            addView(texts)
        }
    }


    private fun showRecipesDialog() {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F8F9FA")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val accentColor = appAccentColor()

        var dialog: AlertDialog? = null
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "Örnek Tarifler"
            textSize = 24f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
            includeFontPadding = false
        })

        root.addView(TextView(this).apply {
            text = "Şimdilik tek tarif sekmesi ekledim. Sonra burayı kart kart büyütürüz."
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            setLineSpacing(0f, 1.25f)
            setPadding(0, 8.dpToPx(), 0, 18.dpToPx())
        })

        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardBg, 28f, 2, strokeColor)
            setPadding(20.dpToPx(), 18.dpToPx(), 20.dpToPx(), 18.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 18.dpToPx()) }

            addView(TextView(context).apply {
                text = "Protein Tozlu Muzlu Shake"
                textSize = 18f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                includeFontPadding = false
            })
            addView(TextView(context).apply {
                text = "Muz + süt + protein tozu + yulaf + fıstık ezmesi. Antrenman sonrası veya pratik ara öğün için hızlı seçenek."
                textSize = 13f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                setLineSpacing(0f, 1.25f)
                setPadding(0, 10.dpToPx(), 0, 0)
            })
            addView(TextView(context).apply {
                text = "Yaklaşık: 30–40 g protein • 450–600 kcal"
                textSize = 12f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(textColor)
                setPadding(0, 12.dpToPx(), 0, 0)
            })
        })

        root.addView(TextView(this).apply {
            text = "Tamam"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            addBounceEffect()
            setOnClickListener { dialog?.dismiss() }
        })

        dialog = AlertDialog.Builder(this).setView(root).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun showExampleProgramsDialog() {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F8F9FA")
        val innerCardBg = Color.parseColor(if (isDarkMode) "#242426" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A1A1AA" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val rowLineColor = Color.parseColor(if (isDarkMode) "#38383A" else "#E6E6EB")
        val accentColor = appAccentColor()

        fun shortDayName(dayName: String): String {
            return when (dayName) {
                "Pazartesi" -> "PZT"
                "Salı" -> "SALI"
                "Çarşamba" -> "ÇARŞAMBA"
                "Cuma" -> "CUMA"
                "Cumartesi" -> "CMT"
                else -> dayName.uppercase(Locale("tr", "TR"))
            }
        }

        fun createExerciseRow(name: String, detail: String): View {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 10.dpToPx(), 0, 10.dpToPx())

                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL

                    addView(TextView(context).apply {
                        text = name
                        textSize = 13.5f
                        setPremiumFont(isBold = true, isItalic = false)
                        setTextColor(textColor)
                        includeFontPadding = false
                        maxLines = 2
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })

                    addView(TextView(context).apply {
                        text = detail
                        textSize = 12f
                        setPremiumFont(isBold = true, isItalic = false)
                        setTextColor(accentColor)
                        gravity = Gravity.END
                        includeFontPadding = false
                        maxLines = 3
                        layoutParams = LinearLayout.LayoutParams(108.dpToPx(), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                            setMargins(10.dpToPx(), 0, 0, 0)
                        }
                    })
                })
            }
        }

        fun createDayCard(dayName: String, exercises: List<Pair<String, String>>): View {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = createRoundedBg(cardBg, 28f, 2, strokeColor)
                setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 6.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 14.dpToPx()) }

                addView(TextView(context).apply {
                    text = shortDayName(dayName)
                    textSize = 18f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(Color.BLACK)
                    gravity = Gravity.CENTER_VERTICAL
                    background = createRoundedBg(accentColor, 18f)
                    includeFontPadding = false
                    setPadding(14.dpToPx(), 8.dpToPx(), 14.dpToPx(), 8.dpToPx())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 0, 0, 8.dpToPx()) }
                })

                exercises.forEachIndexed { index, item ->
                    addView(createExerciseRow(item.first, item.second))
                    if (index != exercises.lastIndex) {
                        addView(View(context).apply {
                            setBackgroundColor(rowLineColor)
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                1.dpToPx()
                            )
                        })
                    }
                }
            }
        }

        var dialog: AlertDialog? = null
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f)
            setPadding(22.dpToPx(), 22.dpToPx(), 22.dpToPx(), 22.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "Guray's Hypertrophy Max"
            textSize = 25f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
            includeFontPadding = false
        })

        root.addView(TextView(this).apply {
            text = "Haftada 5 Gün • Hipertrofi odaklı örnek program"
            textSize = 13f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(accentColor)
            setPadding(0, 8.dpToPx(), 0, 10.dpToPx())
        })

        root.addView(TextView(this).apply {
            val myRate = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE).getInt("RATE_GURAYS_HYPERTROPHY_MAX", 0)
            text = if (myRate > 0) "Rate Verildi: $myRate/5" else "Rate Ver"
            textSize = 13f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(if (myRate > 0) Color.BLACK else accentColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(if (myRate > 0) accentColor else cardBg, 100f, 1, strokeColor)
            setPadding(14.dpToPx(), 10.dpToPx(), 14.dpToPx(), 10.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 14.dpToPx()) }
            addBounceEffect()
            setOnClickListener {
                if (firebaseAuth.currentUser == null) {
                    showThemedToast("Rate vermek için giriş yapmalısın.", isError = true)
                    viewPager.setCurrentItem(4, true)
                    viewPager.post { showProfileAuthDialog(startWithCreateAccount = false) }
                } else {
                    showRateDialog("Guray's Hypertrophy Max", "RATE_GURAYS_HYPERTROPHY_MAX")
                }
            }
        })

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                560.dpToPx()
            )
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(innerCardBg, 28f, 2, strokeColor)
            setPadding(12.dpToPx(), 12.dpToPx(), 12.dpToPx(), 0)
        }
        scroll.addView(content)

        guraysHypertrophyMaxDays().forEach { (dayName, exercises) ->
            content.addView(createDayCard(dayName, exercises))
        }

        root.addView(scroll)

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 18.dpToPx(), 0, 0)
        }
        buttons.addView(TextView(this).apply {
            text = "Kapat"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f, 2, strokeColor)
            setPadding(12.dpToPx(), 13.dpToPx(), 12.dpToPx(), 13.dpToPx())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 10.dpToPx(), 0)
            }
            addBounceEffect()
            setOnClickListener { dialog?.dismiss() }
        })
        buttons.addView(TextView(this).apply {
            text = "Programı Yükle"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(12.dpToPx(), 13.dpToPx(), 12.dpToPx(), 13.dpToPx())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f)
            addBounceEffect()
            setOnClickListener {
                saveGuraysHypertrophyMaxProgram()
                dialog?.dismiss()
            }
        })
        root.addView(buttons)

        dialog = AlertDialog.Builder(this).setView(root).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun showRateDialog(programName: String, prefKey: String) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f, 2, strokeColor)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 22.dpToPx())
        }
        root.addView(TextView(this).apply {
            text = "Rate Ver"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = programName
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(0, 8.dpToPx(), 0, 18.dpToPx())
        })
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        var dialog: AlertDialog? = null
        for (score in 1..5) {
            row.addView(TextView(this).apply {
                text = score.toString()
                textSize = 17f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                background = createRoundedBg(cardBg, 100f, 1, strokeColor)
                layoutParams = LinearLayout.LayoutParams(46.dpToPx(), 46.dpToPx()).apply {
                    setMargins(5.dpToPx(), 0, 5.dpToPx(), 0)
                }
                addBounceEffect()
                setOnClickListener {
                    getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE).edit().putInt(prefKey, score).apply()
                    showThemedToast("Rate kaydedildi: $score/5")
                    dialog?.dismiss()
                    viewPager.adapter?.notifyDataSetChanged()
                }
            })
        }
        root.addView(row)
        root.addView(TextView(this).apply {
            text = "Kapat"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardBg, 100f, 2, strokeColor)
            setPadding(16.dpToPx(), 13.dpToPx(), 16.dpToPx(), 13.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 18.dpToPx(), 0, 0) }
            addBounceEffect()
            setOnClickListener { dialog?.dismiss() }
        })
        dialog = AlertDialog.Builder(this).setView(root).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun saveGuraysHypertrophyMaxProgram() {
        val programName = "Guray's Hypertrophy Max"
        val days = guraysHypertrophyMaxDays().keys.toList()
        val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val editor = pref.edit()

        editor.putString("KAYITLI_PROGRAM", days.joinToString(","))
        editor.putString("AKTIF_KAYITLI_PROGRAM_ADI", programName)

        guraysHypertrophyMaxDays().forEach { (dayName, exercises) ->
            val details = exercises.joinToString("||") { "${it.first}::${it.second}" }
            editor.putString("${dayName}_secilen_hareketler_liste", exercises.map { it.first }.joinToString(","))
            editor.putString("${dayName}_hareket_detaylari", details)
            editor.putString("${dayName}_exercise_inputs", buildExerciseInputsFromPairs(exercises))
            editor.remove("${dayName}_secilen_hareketler")
        }

        val savedList = pref.getStringSet("KAYITLI_PROGRAMLAR_LISTESI", emptySet())?.toMutableSet() ?: mutableSetOf()
        savedList.add(programName)
        editor.putStringSet("KAYITLI_PROGRAMLAR_LISTESI", savedList)
        editor.putString("PROGRAM_ICERIGI_$programName", days.joinToString(","))
        editor.apply()

        showThemedToast("$programName başarıyla yüklendi")
    }

    private fun guraysHypertrophyMaxDays(): LinkedHashMap<String, List<Pair<String, String>>> {
        return linkedMapOf(
            "Pazartesi" to listOf(
                "Machine Chest Press" to "2 set x 5–6 tekrar • RIR 1",
                "Smith Machine Incline Bench Press" to "2 set x 5–6 tekrar • RIR 1",
                "Pec Deck Fly" to "1 set x 6–8 tekrar • failure",
                "Machine Overhead Press" to "2 set x 6–8 tekrar • RIR 1",
                "Dumbbell Lateral Raise" to "3 set x 8–10 tekrar • failure",
                "Triceps Pushdown" to "2 set x 6–8 tekrar • failure",
                "Cable Overhead Extension" to "2 set x 8–10 tekrar • failure"
            ),
            "Salı" to listOf(
                "Lat Pulldown" to "2 set x 6–8 tekrar • RIR 1–failure",
                "Chest Supported T Bar Row" to "3 set x 6–8 tekrar • RIR 1–failure",
                "Seated Cable Row" to "1 set x 8–10 tekrar • failure",
                "Dumbbell Incline Curl" to "2 set x 6–8 tekrar • failure",
                "Cable Rope Curl" to "2 set x 6–8 tekrar • failure",
                "Dumbbell Hammer Curl" to "2 set x 8–10 tekrar • failure",
                "Reverse Curl" to "2 set x 8–10 tekrar • failure"
            ),
            "Çarşamba" to listOf(
                "Leg Press" to "2 set x 6–8 tekrar • RIR 1–2",
                "Smith Machine Squat" to "2 set x 6–8 tekrar • RIR 1–2",
                "Leg Extension" to "2 set x 8–10 tekrar • failure",
                "Seated Leg Curl" to "3 set x 8–10 tekrar • RIR 1"
            ),
            "Cuma" to listOf(
                "Machine Overhead Press" to "2 set x 6–8 tekrar • RIR 1",
                "Dumbbell Lateral Raise" to "3 set x 8–10 tekrar • failure",
                "Smith Machine Incline Bench Press" to "2 set x 5–6 tekrar • RIR 1",
                "Pec Deck Fly" to "2 set x 6–8 tekrar • failure",
                "Cable Reverse Fly" to "2 set x 8–10 tekrar • failure",
                "Triceps Pushdown" to "2 set x 6–8 tekrar • failure",
                "Cable Overhead Extension" to "2 set x 8–10 tekrar • failure"
            ),
            "Cumartesi" to listOf(
                "Chest Supported T Bar Row" to "3 set x 6–8 tekrar • RIR 1–failure",
                "Lat Pulldown" to "3 set x 6–8 tekrar • RIR 1–failure",
                "Barbell Romanian Deadlift" to "2 set x 5–6 tekrar • RIR 1–2",
                "Cable Rope Curl" to "2 set x 6–8 tekrar • failure",
                "Dumbbell Hammer Curl" to "2 set x 8–10 tekrar • failure",
                "Reverse Curl" to "2 set x 8–10 tekrar • failure",
                "Leg Extension" to "2 set x 6–8 tekrar • failure",
                "Seated Leg Curl" to "1 set x 8–10 tekrar • failure",
                "Cable Crunch" to "3 set x 10 tekrar • 2 antrenman sonunda",
                "Standing Calf Raise" to "3 set x 10 tekrar • 2 antrenman sonunda"
            )
        )
    }

    private fun showFeatureSoonDialog(title: String, message: String) {
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 36f)
            setPadding(28.dpToPx(), 28.dpToPx(), 28.dpToPx(), 28.dpToPx())
        }
        root.addView(TextView(this).apply {
            text = title
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(textColor)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = message
            textSize = 14f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
            setPadding(0, 14.dpToPx(), 0, 24.dpToPx())
        })

        var dialog: AlertDialog? = null
        root.addView(TextView(this).apply {
            text = "Tamam"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            addBounceEffect()
            setOnClickListener { dialog?.dismiss() }
        })

        dialog = AlertDialog.Builder(this).setView(root).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }


    private fun createWorkoutPopupDateCard(
        calendar: Calendar,
        statusText: String
    ): FrameLayout {
        val accentColor = appAccentColor()
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val months = arrayOf(
            "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
        )
        val dayNames = arrayOf(
            "Pazar", "Pazartesi", "Salı", "Çarşamba",
            "Perşembe", "Cuma", "Cumartesi"
        )

        return FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.parseColor(if (isDarkMode) "#2B2412" else "#FFF4CC"),
                    Color.parseColor(if (isDarkMode) "#161616" else "#FFFFFF")
                )
            ).apply {
                cornerRadius = 34f.dpToPxFloat()
                setStroke(2, strokeColor)
            }
            clipToOutline = true
            elevation = 10f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                96.dpToPx()
            ).apply {
                setMargins(0, 0, 0, 18.dpToPx())
            }

            addView(TextView(context).apply {
                text = calendar.get(Calendar.DAY_OF_MONTH).toString()
                textSize = 46f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(accentColor)
                includeFontPadding = false
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    72.dpToPx(),
                    FrameLayout.LayoutParams.MATCH_PARENT
                ).apply {
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    setMargins(14.dpToPx(), 0, 0, 0)
                }
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                ).apply {
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    setMargins(94.dpToPx(), 0, 78.dpToPx(), 0)
                }

                addView(TextView(context).apply {
                    text = months[calendar.get(Calendar.MONTH)]
                        .uppercase(Locale("tr", "TR"))
                    textSize = 18f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                })

                addView(TextView(context).apply {
                    text = "${dayNames[calendar.get(Calendar.DAY_OF_WEEK) - 1]} • $statusText"
                    textSize = 11.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(subTextColor)
                    includeFontPadding = false
                    maxLines = 2
                    setPadding(0, 7.dpToPx(), 0, 0)
                })
            })

            addView(TextView(context).apply {
                text = "GYM\nBUDDY"
                textSize = 10f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(
                    if (isDarkMode) {
                        Color.parseColor("#AAFFD54A")
                    } else {
                        Color.parseColor("#CCB88300")
                    }
                )
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(
                    Color.parseColor(if (isDarkMode) "#221C0E" else "#FFF8E1"),
                    18f,
                    2,
                    Color.parseColor(if (isDarkMode) "#44FFD54A" else "#D6B300")
                )
                layoutParams = FrameLayout.LayoutParams(
                    62.dpToPx(),
                    50.dpToPx()
                ).apply {
                    gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    setMargins(0, 0, 12.dpToPx(), 0)
                }
            })
        }
    }

    private fun showWorkoutTargetDialog(key: String) {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val program = sharedPref.getString("KAYITLI_PROGRAM", null)
        if (program.isNullOrBlank()) {
            showThemedToast("Önce bir program oluşturmalısın.", isError = true)
            return
        }

        val programDays = program.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (programDays.isEmpty()) {
            showThemedToast("Program günleri bulunamadı.", isError = true)
            return
        }

        val targetCalendar = calendarFromDateKey(key)
        val existingTarget = getWorkoutTarget(key)
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val dangerColor = Color.parseColor("#FF5252")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f)
            setPadding(26.dpToPx(), 26.dpToPx(), 26.dpToPx(), 22.dpToPx())
        }

        root.addView(
            createWorkoutPopupDateCard(
                calendar = targetCalendar,
                statusText = if (existingTarget.isNullOrBlank()) {
                    "Gelecek gün hedefi"
                } else {
                    "Hedefini güncelle"
                }
            )
        )

        root.addView(TextView(this).apply {
            text = if (existingTarget.isNullOrBlank()) {
                "${formatTurkishDate(targetCalendar)} için hangi günü yapmak istiyorsun?"
            } else {
                "${formatTurkishDate(targetCalendar)} hedefin: $existingTarget\nİstersen farklı bir gün seçebilirsin."
            }
            textSize = 13.5f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
            setPadding(0, 12.dpToPx(), 0, 18.dpToPx())
        })

        var dialog: AlertDialog? = null

        programDays.forEachIndexed { index, dayName ->
            root.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = createRoundedBg(
                    if (dayName == existingTarget) Color.parseColor(if (isDarkMode) "#3A3018" else "#FFF3CD") else cardColor,
                    24f,
                    2,
                    if (dayName == existingTarget) accentColor else strokeColor
                )
                setPadding(18.dpToPx(), 15.dpToPx(), 18.dpToPx(), 15.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 10.dpToPx()) }
                addBounceEffect()
                setOnClickListener {
                    saveWorkoutTarget(key, dayName)
                    scheduleWorkoutReminder(key, dayName)
                    showThemedToast("${formatTurkishDate(targetCalendar)} hedefi: $dayName")
                    dialog?.dismiss()
                    viewPager.adapter?.notifyDataSetChanged()
                }

                addView(TextView(context).apply {
                    text = "${index + 1}"
                    textSize = 16f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(accentColor)
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(30.dpToPx(), 30.dpToPx())
                })

                addView(TextView(context).apply {
                    text = dayName
                    textSize = 15f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(textColor)
                    setPadding(14.dpToPx(), 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })

                if (dayName == existingTarget) {
                    addView(TextView(context).apply {
                        text = "✓"
                        textSize = 17f
                        setPremiumFont(isBold = true, isItalic = false)
                        setTextColor(accentColor)
                        gravity = Gravity.CENTER
                    })
                }
            })
        }

        if (!existingTarget.isNullOrBlank()) {
            root.addView(TextView(this).apply {
                text = "Hedefi Sil"
                textSize = 14f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(dangerColor)
                gravity = Gravity.CENTER
                setPadding(0, 12.dpToPx(), 0, 2.dpToPx())
                addBounceEffect()
                setOnClickListener {
                    sharedPref.edit().remove("WORKOUT_TARGET_$key").apply()
                    cancelWorkoutReminder(key)
                    showThemedToast("Hedef silindi.")
                    dialog?.dismiss()
                    viewPager.adapter?.notifyDataSetChanged()
                }
            })
        }

        root.addView(TextView(this).apply {
            text = "Geri"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardColor, 100f, 2, strokeColor)
            setPadding(16.dpToPx(), 13.dpToPx(), 16.dpToPx(), 13.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 14.dpToPx(), 0, 0) }
            addBounceEffect()
            setOnClickListener { dialog?.dismiss() }
        })

        dialog = AlertDialog.Builder(this).setView(root).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun showPastWorkoutDialog(key: String) {
        val history = getWorkoutHistory(key)
        val cal = calendarFromDateKey(key)
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f)
            setPadding(28.dpToPx(), 28.dpToPx(), 28.dpToPx(), 24.dpToPx())
        }

        root.addView(
            createWorkoutPopupDateCard(
                calendar = cal,
                statusText = if (history != null) {
                    "Geçmiş antrenman"
                } else {
                    "Eksik antrenman kaydı"
                }
            )
        )

        root.addView(TextView(this).apply {
            text = if (history != null) {
                if (history.second > 0L) {
                    "${formatTurkishDate(cal)} günü ${history.first} yaptın.\nSüre: ${formatDuration(history.second)}."
                } else {
                    "${formatTurkishDate(cal)} günü ${history.first} yaptın."
                }
            } else {
                "${formatTurkishDate(cal)} için kayıt görünmüyor.\nO gün antrenman yaptıysan uygulamaya kaydetmeyi unutmuş olabilirsin."
            }
            textSize = 14.5f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(if (history != null) textColor else subTextColor)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.28f)
            setPadding(0, 16.dpToPx(), 0, 24.dpToPx())
        })

        val historyDetails = getWorkoutHistoryDetails(key)
        if (!historyDetails.isNullOrBlank()) {
            root.addView(TextView(this).apply {
                text = "Set / Tekrar / Ağırlık / Notlar"
                textSize = 14f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                setPadding(0, 0, 0, 8.dpToPx())
            })
            root.addView(ScrollView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    220.dpToPx()
                ).apply { setMargins(0, 0, 0, 14.dpToPx()) }
                addView(TextView(context).apply {
                    text = historyDetails
                    textSize = 13f
                    setPremiumFont(isBold = false, isItalic = false)
                    setTextColor(textColor)
                    setLineSpacing(0f, 1.25f)
                    background = createRoundedBg(cardColor, 22f, 1, strokeColor)
                    setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 14.dpToPx())
                })
            })
        }

        var dialog: AlertDialog? = null

        if (history == null) {
            root.addView(TextView(this).apply {
                text = "Antrenman Kaydı Ekle"
                textSize = 15f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = createRoundedBg(accentColor, 100f)
                setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12.dpToPx()) }
                addBounceEffect()
                setOnClickListener {
                    dialog?.dismiss()
                    showPastWorkoutLogPickerDialog(key)
                }
            })
        }

        root.addView(TextView(this).apply {
            text = "Geri"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardColor, 100f, 2, strokeColor)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            addBounceEffect()
            setOnClickListener { dialog?.dismiss() }
        })

        dialog = AlertDialog.Builder(this).setView(root).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun showPastWorkoutLogPickerDialog(key: String) {
        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val program = sharedPref.getString("KAYITLI_PROGRAM", null)
        if (program.isNullOrBlank()) {
            showThemedToast("Önce bir program oluşturmalısın.", isError = true)
            return
        }

        val programDays = program.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (programDays.isEmpty()) {
            showThemedToast("Program günleri bulunamadı.", isError = true)
            return
        }

        val cal = calendarFromDateKey(key)
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f)
            setPadding(26.dpToPx(), 26.dpToPx(), 26.dpToPx(), 22.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "Antrenman Kaydı Ekle"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            includeFontPadding = false
        })

        root.addView(TextView(this).apply {
            text = "${formatTurkishDate(cal)} günü hangi program gününü yaptın?"
            textSize = 13.5f
            setPremiumFont(false, false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
            setPadding(0, 12.dpToPx(), 0, 18.dpToPx())
        })

        var dialog: AlertDialog? = null

        programDays.forEachIndexed { index, dayName ->
            root.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = createRoundedBg(cardColor, 24f, 2, strokeColor)
                setPadding(18.dpToPx(), 15.dpToPx(), 18.dpToPx(), 15.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 10.dpToPx()) }
                addBounceEffect()
                setOnClickListener {
                    saveWorkoutHistory(key, dayName, 0L)
                    showThemedToast("${formatTurkishDate(cal)} kaydı: $dayName")
                    dialog?.dismiss()
                    viewPager.adapter?.notifyDataSetChanged()
                }

                addView(TextView(context).apply {
                    text = "${index + 1}"
                    textSize = 16f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(accentColor)
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(30.dpToPx(), 30.dpToPx())
                })

                addView(TextView(context).apply {
                    text = dayName
                    textSize = 15f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(textColor)
                    setPadding(14.dpToPx(), 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
            })
        }

        root.addView(TextView(this).apply {
            text = "Geri"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = createRoundedBg(cardColor, 100f, 2, strokeColor)
            setPadding(16.dpToPx(), 13.dpToPx(), 16.dpToPx(), 13.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 14.dpToPx(), 0, 0) }
            addBounceEffect()
            setOnClickListener {
                dialog?.dismiss()
                showPastWorkoutDialog(key)
            }
        })

        dialog = AlertDialog.Builder(this).setView(root).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun saveWorkoutHistory(key: String, dayName: String, seconds: Long = 0L) {
        getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .edit()
            .putString("WORKOUT_HISTORY_$key", "$dayName|$seconds")
            .apply()
    }

    private fun getWorkoutTarget(key: String): String? {
        return getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .getString("WORKOUT_TARGET_$key", null)
            ?.takeIf { it.isNotBlank() }
    }

    private fun saveWorkoutTarget(key: String, dayName: String) {
        getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
            .edit()
            .putString("WORKOUT_TARGET_$key", dayName)
            .apply()
    }

    private fun calendarFromDateKey(key: String): Calendar {
        val cal = Calendar.getInstance()
        try {
            val parsedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key)
            if (parsedDate != null) cal.time = parsedDate
        } catch (_: Exception) { }
        return cal
    }

    private fun scheduleWorkoutReminder(key: String, dayName: String) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val reminderCalendar = calendarFromDateKey(key).apply {
            add(Calendar.DAY_OF_MONTH, -1)
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        var triggerAtMillis = reminderCalendar.timeInMillis
        val now = System.currentTimeMillis()
        if (triggerAtMillis <= now) triggerAtMillis = now + 5_000L

        val intent = Intent(this, WorkoutReminderReceiver::class.java).apply {
            putExtra(WorkoutReminderReceiver.EXTRA_DAY_NAME, dayName)
            putExtra(WorkoutReminderReceiver.EXTRA_DATE_KEY, key)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    }

    private fun cancelWorkoutReminder(key: String) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, WorkoutReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun ensureWorkoutReminderChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            workoutReminderChannelId,
            "Antrenman Hatırlatıcıları",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Planlanan antrenman günleri için hatırlatmalar"
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun requestWorkoutNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        requestPermissions(
            arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
            workoutNotificationPermissionRequestCode
        )
    }

    private fun getWorkoutHistory(key: String): Pair<String, Long>? {
        val raw = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE).getString("WORKOUT_HISTORY_$key", null) ?: return null
        val parts = raw.split("|", limit = 3)
        if (parts.size < 2) return null
        return parts[0] to (parts[1].toLongOrNull() ?: 0L)
    }

    private fun getWorkoutHistoryDetails(key: String): String? {
        val raw = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE).getString("WORKOUT_HISTORY_$key", null) ?: return null
        val parts = raw.split("|", limit = 3)
        if (parts.size < 3) return null
        return try { Uri.decode(parts[2])?.takeIf { it.isNotBlank() } } catch (_: Exception) { parts[2].takeIf { it.isNotBlank() } }
    }

    private fun showWorkoutHistoryDetailsDialog(key: String) {
        val details = getWorkoutHistoryDetails(key) ?: return
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val cardColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val accentColor = appAccentColor()
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val cal = calendarFromDateKey(key)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(dialogBg, 34f, 2, strokeColor)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 22.dpToPx())
        }

        root.addView(TextView(this).apply {
            text = "Antrenman Notları"
            textSize = 22f
            setPremiumFont(isBold = true, isItalic = true)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            includeFontPadding = false
        })

        root.addView(TextView(this).apply {
            text = formatTurkishDate(cal)
            textSize = 13f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(0, 8.dpToPx(), 0, 16.dpToPx())
        })

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                360.dpToPx()
            )
        }
        scroll.addView(TextView(this).apply {
            text = details
            textSize = 13.5f
            setPremiumFont(isBold = false, isItalic = false)
            setTextColor(textColor)
            setLineSpacing(0f, 1.28f)
            background = createRoundedBg(cardColor, 24f, 1, strokeColor)
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
        })
        root.addView(scroll)

        var dialog: AlertDialog? = null
        root.addView(TextView(this).apply {
            text = "Tamam"
            textSize = 15f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16.dpToPx(), 0, 0) }
            addBounceEffect()
            setOnClickListener { dialog?.dismiss() }
        })

        dialog = AlertDialog.Builder(this).setView(root).create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun dateKey(calendar: Calendar): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }

    private fun formatTurkishDate(calendar: Calendar): String {
        val months = arrayOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        return "${calendar.get(Calendar.DAY_OF_MONTH)} ${months[calendar.get(Calendar.MONTH)]}"
    }

    private fun formatDuration(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return when {
            hours > 0 -> "$hours saat $minutes dakika"
            minutes > 0 -> "$minutes dakika $secs saniye"
            else -> "$secs saniye"
        }
    }

    // --- ORTAK ÜST BAR ---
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
            background = createRoundedBg(backgroundColor, 100f, if (strokeColor == Color.TRANSPARENT) 0 else 1, strokeColor)
            setPadding(paddingDp.dpToPx(), paddingDp.dpToPx(), paddingDp.dpToPx(), paddingDp.dpToPx())
            layoutParams = LinearLayout.LayoutParams(sizeDp.dpToPx(), sizeDp.dpToPx())
        }
    }

    private fun createPageToolbar(
        title: String,
        actionView: View? = null,
        showBackButton: Boolean = false,
        onBackClick: (() -> Unit)? = null,
        titleTextSize: Float = 18f
    ): LinearLayout {
        val barColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val strokeColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#E5E5EA")
        val softBgColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(barColor)
            setPadding(24.dpToPx(), 28.dpToPx(), 24.dpToPx(), 14.dpToPx())
            elevation = 8f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            background = createRoundedBg(barColor, 0f, 1, strokeColor)

            // Standart geri butonu: ImageView kullanıldığı için ikon kutu içinde tam ortalanır.
            if (showBackButton) {
                addView(createCircularArrowIcon(textColor, softBgColor, forward = false).apply {
                    contentDescription = "Geri dön"
                    layoutParams = LinearLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                        setMargins(0, 0, 14.dpToPx(), 0)
                    }
                    addBounceEffect()
                    setOnClickListener { onBackClick?.invoke() }
                })
            }

            addView(TextView(context).apply {
                text = title
                textSize = titleTextSize
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                gravity = Gravity.CENTER_VERTICAL
                includeFontPadding = false
                setSingleLine(true)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            actionView?.let {
                addView(it)
                it.layoutParams = (it.layoutParams as? LinearLayout.LayoutParams)?.apply {
                    setMargins(leftMargin, topMargin, 10.dpToPx(), bottomMargin)
                } ?: LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 10.dpToPx(), 0) }
            }

            addView(createBrandBadge(compact = false).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    38.dpToPx()
                )
            })
        }
    }

    // --- ALT MENÜ İKON FONKSİYONLARI ---
    private fun createNavTab(iconRes: Int, title: String, index: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, 2.dpToPx(), 0, 2.dpToPx())
            layoutParams = LinearLayout.LayoutParams(0, 58.dpToPx(), 1f)

            addView(ImageView(context).apply {
                setImageResource(iconRes)
                layoutParams = LinearLayout.LayoutParams(23.dpToPx(), 23.dpToPx()).apply {
                    setMargins(0, 0, 0, 3.dpToPx())
                }
                tag = "ICON"
            })

            addView(TextView(context).apply {
                text = title
                textSize = 10f
                gravity = Gravity.CENTER
                includeFontPadding = false
                setSingleLine(true)
                setPremiumFont(false, false)
                tag = "TEXT"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            })

            addBounceEffect()
            setOnClickListener { viewPager.setCurrentItem(index, true) }
        }
    }

    private fun updateNavSelection(position: Int) {
        val accentColor = appAccentColor()
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")

        for (i in navTabs.indices) {
            val tab = navTabs[i]
            // YENİ: İkonun rengini değiştirmek için ImageView olarak buluyoruz
            val icon = tab.findViewWithTag<ImageView>("ICON")
            val text = tab.findViewWithTag<TextView>("TEXT")
            val isActive = (i == position)

            // Seçili olanı masmavi, diğerlerini gri yap
            icon.setColorFilter(if (isActive) accentColor else subTextColor)
            text.setTextColor(if (isActive) accentColor else subTextColor)
            text.setPremiumFont(isBold = isActive, isItalic = false)
        }
    }

    // --- YARDIMCI FONKSİYONLAR ---
    private fun saveRoutineEditChanges(): Boolean {
        val pref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        val editor = pref.edit()

        val cleanedDays = routineEditDays.map { it.currentName.trim() }

        if (cleanedDays.any { it.isEmpty() }) {
            showThemedToast("Gün adı boş bırakılamaz.", isError = true)
            return false
        }

        val duplicateCheck = cleanedDays.map { it.lowercase(Locale.getDefault()) }
        if (duplicateCheck.distinct().size != duplicateCheck.size) {
            showThemedToast("Gün adları benzersiz olmalı.", isError = true)
            return false
        }

        val savedExerciseLists = routineEditDays.associate { item ->
            item.originalName to pref.getString("${item.originalName}_secilen_hareketler_liste", null)
        }
        val savedExerciseSets = routineEditDays.associate { item ->
            item.originalName to pref.getStringSet("${item.originalName}_secilen_hareketler", null)
        }
        val savedExerciseDetails = routineEditDays.associate { item ->
            item.originalName to pref.getString("${item.originalName}_hareket_detaylari", null)
        }
        val savedExerciseInputs = routineEditDays.associate { item ->
            item.originalName to pref.getString("${item.originalName}_exercise_inputs", null)
        }
        val savedProgramNotes = routineEditDays.associate { item ->
            item.originalName to pref.getString("${item.originalName}_PROGRAM_NOTE", null)
        }

        routineEditDays.forEach { item ->
            editor.remove("${item.originalName}_secilen_hareketler_liste")
            editor.remove("${item.originalName}_secilen_hareketler")
            editor.remove("${item.originalName}_hareket_detaylari")
            editor.remove("${item.originalName}_exercise_inputs")
            editor.remove("${item.originalName}_PROGRAM_NOTE")
        }

        editor.putString("KAYITLI_PROGRAM", cleanedDays.joinToString(","))

        routineEditDays.forEachIndexed { index, item ->
            val newName = cleanedDays[index]

            savedExerciseLists[item.originalName]?.let {
                editor.putString("${newName}_secilen_hareketler_liste", it)
            }

            savedExerciseSets[item.originalName]?.let {
                editor.putStringSet("${newName}_secilen_hareketler", it)
            }

            savedExerciseDetails[item.originalName]?.let {
                editor.putString("${newName}_hareket_detaylari", it)
            }

            savedExerciseInputs[item.originalName]?.let {
                editor.putString("${newName}_exercise_inputs", it)
            }

            savedProgramNotes[item.originalName]?.let {
                editor.putString("${newName}_PROGRAM_NOTE", it)
            }
        }

        editor.apply()
        showThemedToast("Program güncellendi.")
        return true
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

    private fun createRoundedBg(color: Int, radiusDp: Float, strokeWidth: Int = 0, strokeColor: Int = Color.TRANSPARENT): GradientDrawable {
        return GradientDrawable().apply { setColor(color); cornerRadius = radiusDp * resources.displayMetrics.density; if (strokeWidth > 0) setStroke(strokeWidth, strokeColor) }
    }
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    private fun Float.dpToPxFloat(): Float = this * resources.displayMetrics.density
}
