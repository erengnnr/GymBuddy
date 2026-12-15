package com.example.gymbuddy

import android.animation.LayoutTransition
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import java.util.Locale
import kotlin.math.roundToInt

class RecipesActivity : AppCompatActivity() {

    private var isDarkMode = true

    private data class RecipeDefinition(
        val title: String,
        val ratePrefKey: String,
        val tags: List<String>,
        val ingredients: String,
        val preparation: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        val sharedPref = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
        isDarkMode = sharedPref.getBoolean("IS_DARK_MODE", true)

        val bgColor = Color.parseColor(if (isDarkMode) "#000000" else "#F8F9FA")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        mainContainer.addView(createPageToolbar("Tarifler"))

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
                title = "EN ÇOK SEVİLEN TARİFLER",
                subtitle = "Protein ve karbonhidrat odaklı pratik öğünleri keşfet"
            )
        )

        recipeDefinitions().forEach { recipe ->
            content.addView(
                createRecipeCard(
                    title = recipe.title,
                    ratePrefKey = recipe.ratePrefKey,
                    tags = recipe.tags,
                    ingredients = recipe.ingredients,
                    preparation = recipe.preparation
                )
            )
        }

        setContentView(mainContainer)
    }

    private fun recipeDefinitions(): List<RecipeDefinition> {
        return listOf(
            RecipeDefinition(
                title = "Proteinli Muzlu Shake",
                ratePrefKey = "RATE_RECIPE_PROTEIN_SHAKE",
                tags = listOf("≈35g Protein", "≈450 kcal", "5 dk"),
                ingredients = "• 1 adet büyük boy muz\n• 300 ml yarım yağlı süt\n• 1 ölçek (30g) whey protein tozu\n• 3 yemek kaşığı yulaf ezmesi\n• 1 tatlı kaşığı fıstık ezmesi\n• İsteğe bağlı buz ve tarçın",
                preparation = "Tüm malzemeleri blender'a ekle. Pürüzsüz ve akışkan bir kıvam alana kadar yaklaşık 45–60 saniye yüksek devirde karıştır. Daha koyu kıvam için sütü azaltabilir, daha ferah bir içim için birkaç parça buz ekleyebilirsin."
            ),
            RecipeDefinition(
                title = "Yulaflı Protein Pankek",
                ratePrefKey = "RATE_RECIPE_PROTEIN_PANCAKE",
                tags = listOf("≈44g Protein", "≈540 kcal", "15 dk"),
                ingredients = "• 1 adet orta boy muz\n• 2 adet yumurta\n• 40 g yulaf ezmesi\n• 1 ölçek (30g) vanilyalı whey protein\n• 50 ml süt\n• 1 çay kaşığı kabartma tozu\n• Tarçın\n• Tavayı yağlamak için çok az yağ",
                preparation = "Muz, yumurta, yulaf, whey, süt, kabartma tozu ve tarçını blender'da pürüzsüzleştir. Yapışmaz tavayı orta-düşük ateşte ısıt. Karışımdan küçük pankekler dök; yüzeyde kabarcıklar oluşunca çevir ve diğer tarafı 1–2 dakika pişir. Whey nedeniyle yüksek ateş kullanma; dışı yanmadan içinin pişmesi için küçük pankekler daha iyi sonuç verir."
            ),
            RecipeDefinition(
                title = "Çikolatalı Protein Puding",
                ratePrefKey = "RATE_RECIPE_PROTEIN_PUDDING",
                tags = listOf("≈45g Protein", "≈310 kcal", "5 dk"),
                ingredients = "• 200 g süzme yoğurt veya skyr\n• 1 ölçek (30g) çikolatalı whey protein\n• 1 yemek kaşığı şekersiz kakao\n• 60–80 ml süt\n• İsteğe bağlı tatlandırıcı\n• Bir tutam tuz\n• Üzeri için çilek veya birkaç parça bitter çikolata",
                preparation = "Yoğurt, whey, kakao, tuz ve sütün yarısını bir kapta karıştır. Kıvamı açmak için kalan sütü azar azar ekle. Pürüzsüz olduğunda 10–15 dakika buzdolabında beklet; bu süre whey ve kakaonun kıvamı koyulaştırmasını sağlar. Servisten hemen önce meyve ekle."
            ),
            RecipeDefinition(
                title = "Yoğurtlu Protein Bowl",
                ratePrefKey = "RATE_RECIPE_PROTEIN_BOWL",
                tags = listOf("≈50g Protein", "≈500 kcal", "5 dk"),
                ingredients = "• 250 g yüksek proteinli yoğurt veya süzme yoğurt\n• 25 g whey protein\n• 30 g yulaf ezmesi\n• 100 g çilek, yaban mersini veya karışık meyve\n• 10 g fıstık ezmesi\n• Tarçın\n• İsteğe bağlı 1 tatlı kaşığı bal",
                preparation = "Yoğurt ile whey proteini topak kalmayana kadar karıştır. Yulafı ekleyip 2–3 dakika beklet. Üzerine meyveleri, fıstık ezmesini ve tarçını yerleştir. Daha yumuşak yulaf için bir gece önceden hazırlayabilir; daha düşük kalorili seçenek için balı çıkartabilirsin."
            ),
            RecipeDefinition(
                title = "Muzlu Cream of Rice",
                ratePrefKey = "RATE_RECIPE_CREAM_OF_RICE",
                tags = listOf("≈105g Karbonhidrat", "≈530 kcal", "10 dk"),
                ingredients = "• 80 g pirinç unu\n• 250 ml yarım yağlı süt\n• 150 ml su\n• 1 adet orta boy muz\n• 1 tatlı kaşığı bal\n• Tarçın\n• Bir tutam tuz\n• İsteğe bağlı birkaç damla vanilya aroması",
                preparation = "Pirinç ununu, sütü ve suyu tencereye soğukken ekleyip çırpıcıyla tamamen karıştır. Orta-düşük ateşte sürekli karıştırarak 5–7 dakika pişir. Karışım muhallebi kıvamına gelince ocaktan al; ezilmiş muzu, balı, tarçını ve tuzu ekleyip karıştır. Daha akışkan bir kıvam için azar azar sıcak su veya süt ekleyebilirsin. Antrenman öncesinde tüketeceksen balı azaltabilir, daha yüksek karbonhidratlı bir öğün için üzerine ekstra muz ekleyebilirsin."
            )
        )
    }

    private fun createRecipeCard(
        title: String,
        ratePrefKey: String,
        tags: List<String>,
        ingredients: String,
        preparation: String
    ): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softBgColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#333333" else "#E5E5EA")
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

            // Animasyon Motoru
            layoutTransition = LayoutTransition()
        }

        // --- ÜST KISIM (Her zaman görünür) ---
        val headerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(Color.TRANSPARENT, 0f)
            addBounceEffect()
        }

        val averageChip = createAverageRatingChip(softBgColor, accentColor, strokeColor)
        loadAverageRating(ratePrefKey, averageChip)

        headerLayout.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 12.dpToPx())

            addView(TextView(context).apply {
                text = title
                textSize = 18f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(textColor)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            addView(averageChip)
        })

        // Çipler (Tags)
        val tagsLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 12.dpToPx())
        }
        for (tag in tags) {
            tagsLayout.addView(TextView(this).apply {
                text = tag
                textSize = 11f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                background = createRoundedBg(softBgColor, 100f, 1, strokeColor)
                setPadding(12.dpToPx(), 6.dpToPx(), 12.dpToPx(), 6.dpToPx())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 8.dpToPx(), 0) }
            })
        }
        headerLayout.addView(tagsLayout)

        val expandIndicatorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 4.dpToPx(), 0, 0)
        }
        expandIndicatorRow.addView(TextView(this).apply {
            text = "Detayları Gör"
            textSize = 13f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(subTextColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val arrowIcon = TextView(this).apply {
            text = "▼"
            textSize = 14f
            setTextColor(subTextColor)
        }
        expandIndicatorRow.addView(arrowIcon)
        headerLayout.addView(expandIndicatorRow)
        card.addView(headerLayout)

        // --- GENİŞLEYEN KISIM (Başlangıçta Gizli) ---
        val expandableContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, 16.dpToPx(), 0, 0)
        }

        expandableContent.addView(View(this).apply {
            setBackgroundColor(strokeColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1.dpToPx()).apply {
                setMargins(0, 0, 0, 16.dpToPx())
            }
        })

        expandableContent.addView(TextView(this).apply {
            text = "Malzemeler"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(accentColor)
            setPadding(0, 0, 0, 8.dpToPx())
        })
        expandableContent.addView(TextView(this).apply {
            text = ingredients
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(textColor)
            setLineSpacing(0f, 1.25f)
            setPadding(0, 0, 0, 16.dpToPx())
        })

        expandableContent.addView(TextView(this).apply {
            text = "Hazırlanışı"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(accentColor)
            setPadding(0, 0, 0, 8.dpToPx())
        })
        expandableContent.addView(TextView(this).apply {
            text = preparation
            textSize = 13f
            setPremiumFont(false, false)
            setTextColor(textColor)
            setLineSpacing(0f, 1.25f)
        })

        expandableContent.addView(createInteractiveRatingModule(
            itemTitle = title,
            prefKey = ratePrefKey,
            averageChip = averageChip
        ))

        card.addView(expandableContent)

        // Tıklama Mantığı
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
                startActivity(Intent(this@RecipesActivity, HomeActivity::class.java).apply {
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

            // V39: Uygulama geneliyle aynı gerçek geri ikonu ve animasyonsuz dönüş.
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

    private fun finishSmoothly() {
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        finishSmoothly()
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