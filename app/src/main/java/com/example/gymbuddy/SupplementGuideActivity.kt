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
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat

class SupplementGuideActivity : AppCompatActivity() {

    private var isDarkMode = true
    private var selectedCategory: SupplementCategory? = null

    private lateinit var toolbarTitle: TextView
    private lateinit var contentHost: FrameLayout

    private enum class Tier(
        val code: String,
        val title: String,
        val description: String
    ) {
        S("S", "En Güçlü Seçenekler", "Kanıtı güçlü, etkisi anlamlı ve kullanım amacı nettir."),
        A("A", "Güçlü / Amaca Özel", "Doğru hedef ve kullanıcıda anlamlı katkı sağlayabilir."),
        B("B", "Koşula Bağlı", "Etkisi daha küçük, kişiye veya kullanım senaryosuna bağlıdır."),
        C("C", "Zayıf Kanıt / Düşük Öncelik", "Çoğu kullanıcı için düşük fiyat-performanslı veya gereksizdir.")
    }

    private data class SupplementDefinition(
        val id: String,
        val name: String,
        val shortSummary: String,
        val whatItDoes: String,
        val whoFor: String,
        val evidence: String,
        val averageUse: String,
        val timing: String,
        val preferredForm: String,
        val realisticExpectation: String,
        val cautions: String,
        val sources: String,
        val sexDifferences: String? = null
    )

    private data class RankedSupplement(
        val supplement: SupplementDefinition,
        val tier: Tier,
        val categoryNote: String,
        val tags: List<String>
    )

    private data class SupplementCategory(
        val id: String,
        val title: String,
        val fullTitle: String,
        val subtitle: String,
        val backgroundRes: Int,
        val supplements: List<RankedSupplement>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        isDarkMode = getSharedPreferences("GymBuddyHafiza", Context.MODE_PRIVATE)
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
        renderCurrentScreen()
    }

    private fun renderCurrentScreen() {
        contentHost.removeAllViews()
        val category = selectedCategory
        if (category == null) {
            toolbarTitle.text = "Supplement Rehberi"
            contentHost.addView(renderCategorySelection())
        } else {
            toolbarTitle.text = category.title
            contentHost.addView(renderTierList(category))
        }
    }

    private fun renderCategorySelection(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dpToPx(), 18.dpToPx(), 20.dpToPx(), 24.dpToPx())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val categoryItems = categories()
        categoryItems.forEachIndexed { index, category ->
            container.addView(
                createCategoryCard(category).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                    ).apply {
                        if (index != categoryItems.lastIndex) {
                            setMargins(0, 0, 0, 14.dpToPx())
                        }
                    }
                }
            )
        }

        return container
    }

    private fun createCategoryCard(category: SupplementCategory): FrameLayout {
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#D9D9DE")
        val accentColor = appAccentColor()

        return FrameLayout(this).apply {
            background = createRoundedBg(
                Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF"),
                34f,
                2,
                strokeColor
            )
            clipToOutline = true
            elevation = 12f
            minimumHeight = 122.dpToPx()
            addBounceEffect()
            setOnClickListener {
                selectedCategory = category
                renderCurrentScreen()
            }

            addView(ImageView(context).apply {
                setImageResource(category.backgroundRes)
                scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = if (isDarkMode) 0.72f else 0.84f
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })

            addView(View(context).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(
                        Color.parseColor("#F2000000"),
                        Color.parseColor("#A6000000"),
                        Color.parseColor("#33000000")
                    )
                )
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(22.dpToPx(), 14.dpToPx(), 90.dpToPx(), 14.dpToPx())
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )

                addView(TextView(context).apply {
                    text = category.title
                    textSize = if (category.title.length > 18) 20f else 23f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(Color.WHITE)
                    includeFontPadding = false
                    maxLines = 1
                })

                addView(TextView(context).apply {
                    text = category.subtitle
                    textSize = 12f
                    setPremiumFont(false, false)
                    setTextColor(Color.parseColor("#E5E5EA"))
                    setLineSpacing(0f, 1.15f)
                    maxLines = 2
                    setPadding(0, 7.dpToPx(), 0, 0)
                })
            })

            addView(createCircularArrowIcon(
                iconColor = Color.BLACK,
                backgroundColor = accentColor,
                forward = true,
                sizeDp = 42,
                paddingDp = 10
            ).apply {
                contentDescription = "${category.title} kategorisini aç"
                layoutParams = FrameLayout.LayoutParams(42.dpToPx(), 42.dpToPx()).apply {
                    gravity = Gravity.CENTER_VERTICAL or Gravity.END
                    setMargins(0, 0, 18.dpToPx(), 0)
                }
            })
        }
    }

    private fun renderTierList(category: SupplementCategory): View {
        val scrollView = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            isFillViewport = true
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dpToPx(), 18.dpToPx(), 20.dpToPx(), 48.dpToPx())
        }
        scrollView.addView(content)

        content.addView(createCategoryHeaderCard(category))
        content.addView(createEvidenceNoticeCard())

        var rankNumber = 1
        Tier.values().forEach { tier ->
            val tierItems = category.supplements.filter { it.tier == tier }
            if (tierItems.isEmpty()) return@forEach

            content.addView(createTierHeader(tier))
            tierItems.forEach { ranked ->
                content.addView(createSupplementCard(ranked, rankNumber))
                rankNumber++
            }
        }

        content.addView(createSafetyNoticeCard())
        return scrollView
    }

    private fun createCategoryHeaderCard(category: SupplementCategory): FrameLayout {
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")

        return FrameLayout(this).apply {
            background = createRoundedBg(
                Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF"),
                34f,
                2,
                strokeColor
            )
            clipToOutline = true
            elevation = 10f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                158.dpToPx()
            ).apply { setMargins(0, 0, 0, 16.dpToPx()) }

            addView(ImageView(context).apply {
                setImageResource(category.backgroundRes)
                scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = if (isDarkMode) 0.68f else 0.82f
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })

            addView(View(context).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(
                        Color.parseColor("#F0000000"),
                        Color.parseColor("#A8000000"),
                        Color.parseColor("#22000000")
                    )
                )
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(22.dpToPx(), 18.dpToPx(), 92.dpToPx(), 18.dpToPx())
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )

                addView(TextView(context).apply {
                    text = category.fullTitle
                    textSize = 22f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(Color.WHITE)
                    includeFontPadding = false
                    maxLines = 2
                })

                addView(TextView(context).apply {
                    text = "S, A, B ve C tier sırasına göre kanıt ve kullanım değerini incele."
                    textSize = 12.5f
                    setPremiumFont(false, false)
                    setTextColor(Color.parseColor("#E5E5EA"))
                    setLineSpacing(0f, 1.18f)
                    setPadding(0, 8.dpToPx(), 0, 0)
                })
            })
        }
    }

    private fun createEvidenceNoticeCard(): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#242426" else "#FFF8D8")
        val textColor = Color.parseColor(if (isDarkMode) "#F2F2F7" else "#3B3420")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A9A9AE" else "#6C675A")
        val strokeColor = Color.parseColor(if (isDarkMode) "#5C5122" else "#E3CE69")
        val accentColor = appAccentColor()

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            background = createRoundedBg(cardColor, 26f, 1.dpToPx(), strokeColor)
            setPadding(16.dpToPx(), 15.dpToPx(), 16.dpToPx(), 15.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 20.dpToPx()) }

            addView(TextView(context).apply {
                text = "i"
                textSize = 13f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                background = createRoundedBg(accentColor, 100f)
                layoutParams = LinearLayout.LayoutParams(28.dpToPx(), 28.dpToPx()).apply {
                    setMargins(0, 1.dpToPx(), 12.dpToPx(), 0)
                }
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                addView(TextView(context).apply {
                    text = "Tier nasıl belirleniyor?"
                    textSize = 13.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(textColor)
                    includeFontPadding = false
                })

                addView(TextView(context).apply {
                    text = "Bilimsel kanıt, beklenen etki, güvenlik ve fiyat-performans birlikte değerlendirilir. Popülerlik ve kullanıcı yorumları sıralamayı tek başına belirlemez."
                    textSize = 12f
                    setPremiumFont(false, false)
                    setTextColor(subTextColor)
                    setLineSpacing(0f, 1.22f)
                    setPadding(0, 5.dpToPx(), 0, 0)
                })
            })
        }
    }

    private fun createTierHeader(tier: Tier): LinearLayout {
        val tierColor = tierColor(tier)
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#8E8E93" else "#6C757D")

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2.dpToPx(), 8.dpToPx(), 2.dpToPx(), 12.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            addView(TextView(context).apply {
                text = tier.code
                textSize = 22f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(if (tier == Tier.S) Color.BLACK else Color.WHITE)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(tierColor, 18f)
                layoutParams = LinearLayout.LayoutParams(48.dpToPx(), 48.dpToPx()).apply {
                    setMargins(0, 0, 14.dpToPx(), 0)
                }
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                addView(TextView(context).apply {
                    text = tier.title
                    textSize = 17f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                })

                addView(TextView(context).apply {
                    text = tier.description
                    textSize = 11.5f
                    setPremiumFont(false, false)
                    setTextColor(subTextColor)
                    setPadding(0, 4.dpToPx(), 0, 0)
                    maxLines = 2
                })
            })
        }
    }

    private fun createSupplementCard(ranked: RankedSupplement, rankNumber: Int): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softColor = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A6" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#343436" else "#E5E5EA")
        val tierColor = tierColor(ranked.tier)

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
            setOnClickListener { showSupplementDialog(ranked) }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL

                addView(TextView(context).apply {
                    text = rankNumber.toString()
                    textSize = 13f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(if (ranked.tier == Tier.S) Color.BLACK else Color.WHITE)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    background = createRoundedBg(tierColor, 100f)
                    layoutParams = LinearLayout.LayoutParams(36.dpToPx(), 36.dpToPx()).apply {
                        setMargins(0, 0, 12.dpToPx(), 0)
                    }
                })

                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                    addView(TextView(context).apply {
                        text = ranked.supplement.name
                        textSize = 17f
                        setPremiumFont(isBold = true, isItalic = false)
                        setTextColor(textColor)
                        includeFontPadding = false
                        maxLines = 2
                    })

                    addView(TextView(context).apply {
                        text = ranked.categoryNote
                        textSize = 12f
                        setPremiumFont(false, false)
                        setTextColor(subTextColor)
                        setLineSpacing(0f, 1.18f)
                        setPadding(0, 5.dpToPx(), 8.dpToPx(), 0)
                        maxLines = 3
                    })
                })

                addView(createCircularArrowIcon(
                    iconColor = tierColor,
                    backgroundColor = softColor,
                    forward = true,
                    sizeDp = 38,
                    paddingDp = 10,
                    strokeColor = strokeColor
                ).apply {
                    contentDescription = "${ranked.supplement.name} detaylarını aç"
                })
            })

            if (ranked.tags.isNotEmpty()) {
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(48.dpToPx(), 12.dpToPx(), 0, 0)

                    ranked.tags.take(3).forEach { tag ->
                        addView(TextView(context).apply {
                            text = tag
                            textSize = 9.8f
                            setPremiumFont(isBold = true, isItalic = false)
                            setTextColor(tierColor)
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

    private fun createSafetyNoticeCard(): LinearLayout {
        val cardColor = Color.parseColor(if (isDarkMode) "#211A1A" else "#FFF2F2")
        val textColor = Color.parseColor(if (isDarkMode) "#F2F2F7" else "#3A2424")
        val subTextColor = Color.parseColor(if (isDarkMode) "#B7A5A5" else "#775C5C")
        val strokeColor = Color.parseColor(if (isDarkMode) "#6E3D3D" else "#E7BABA")

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(cardColor, 26f, 1.dpToPx(), strokeColor)
            setPadding(18.dpToPx(), 16.dpToPx(), 18.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 8.dpToPx(), 0, 0) }

            addView(TextView(context).apply {
                text = "ÖNEMLİ GÜVENLİK NOTU"
                textSize = 12.5f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                includeFontPadding = false
            })

            addView(TextView(context).apply {
                text = "Bu rehber eğitim amaçlıdır; tıbbi tanı veya tedavi yerine geçmez. 18 yaş altı kişiler, hamile veya emzirenler, kronik hastalığı bulunanlar ve düzenli ilaç kullananlar supplement başlamadan önce sağlık profesyoneline danışmalıdır."
                textSize = 11.8f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                setLineSpacing(0f, 1.23f)
                setPadding(0, 7.dpToPx(), 0, 0)
            })
        }
    }

    private fun showSupplementDialog(ranked: RankedSupplement) {
        val supplement = ranked.supplement
        val dialogBg = Color.parseColor(if (isDarkMode) "#1C1C1E" else "#FFFFFF")
        val softBg = Color.parseColor(if (isDarkMode) "#2C2C2E" else "#F1F3F5")
        val textColor = Color.parseColor(if (isDarkMode) "#FFFFFF" else "#1A1A1A")
        val subTextColor = Color.parseColor(if (isDarkMode) "#A0A0A6" else "#6C757D")
        val strokeColor = Color.parseColor(if (isDarkMode) "#3A3A3C" else "#E5E5EA")
        val tierColor = tierColor(ranked.tier)
        val accentColor = appAccentColor()

        val outer = FrameLayout(this).apply {
            setPadding(0, 0, 0, 0)
        }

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

        val dialog = AlertDialog.Builder(this)
            .setView(outer)
            .create()

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 16.dpToPx())

            addView(TextView(context).apply {
                text = ranked.tier.code
                textSize = 19f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(if (ranked.tier == Tier.S) Color.BLACK else Color.WHITE)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(tierColor, 16f)
                layoutParams = LinearLayout.LayoutParams(44.dpToPx(), 44.dpToPx()).apply {
                    setMargins(0, 0, 12.dpToPx(), 0)
                }
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                addView(TextView(context).apply {
                    text = supplement.name
                    textSize = 21f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                    maxLines = 2
                })

                addView(TextView(context).apply {
                    text = "${ranked.tier.code} Tier • ${ranked.tier.title}"
                    textSize = 11.5f
                    setPremiumFont(isBold = true, isItalic = false)
                    setTextColor(tierColor)
                    setPadding(0, 4.dpToPx(), 0, 0)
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

        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(softBg, 24f, 2, tierColor)
            setPadding(16.dpToPx(), 15.dpToPx(), 16.dpToPx(), 15.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 14.dpToPx()) }

            addView(TextView(context).apply {
                text = "BU KATEGORİDEKİ YERİ"
                textSize = 10.5f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(tierColor)
                includeFontPadding = false
            })

            addView(TextView(context).apply {
                text = ranked.categoryNote
                textSize = 12.5f
                setPremiumFont(false, false)
                setTextColor(textColor)
                setLineSpacing(0f, 1.23f)
                setPadding(0, 7.dpToPx(), 0, 0)
            })
        })

        addPopupInfoCard(
            parent = content,
            number = "01",
            title = "NE İŞE YARAR?",
            body = supplement.whatItDoes,
            textColor = textColor,
            subTextColor = subTextColor,
            softBg = softBg,
            strokeColor = strokeColor,
            accentColor = accentColor
        )

        addPopupInfoCard(
            parent = content,
            number = "02",
            title = "KİMLER İÇİN ANLAMLI?",
            body = supplement.whoFor,
            textColor = textColor,
            subTextColor = subTextColor,
            softBg = softBg,
            strokeColor = strokeColor,
            accentColor = accentColor
        )

        addEvidenceExpectationCard(
            parent = content,
            evidence = supplement.evidence,
            expectation = supplement.realisticExpectation,
            textColor = textColor,
            subTextColor = subTextColor,
            softBg = softBg,
            strokeColor = strokeColor,
            accentColor = accentColor
        )

        addUsageGuideCard(
            parent = content,
            supplement = supplement,
            textColor = textColor,
            subTextColor = subTextColor,
            softBg = softBg,
            strokeColor = strokeColor,
            accentColor = accentColor
        )

        addWarningCard(
            parent = content,
            body = supplement.cautions,
            textColor = textColor
        )

        content.addView(TextView(this).apply {
            text = "KAPAT"
            textSize = 14f
            setPremiumFont(isBold = true, isItalic = false)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createRoundedBg(accentColor, 100f)
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 4.dpToPx(), 0, 0) }
            addBounceEffect()
            setOnClickListener { dialog.dismiss() }
        })

        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.setOnShowListener {
            dialog.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.94f).toInt(),
                (resources.displayMetrics.heightPixels * 0.90f).toInt()
            )
        }
        dialog.show()
    }

    private fun addPopupInfoCard(
        parent: LinearLayout,
        number: String,
        title: String,
        body: String,
        textColor: Int,
        subTextColor: Int,
        softBg: Int,
        strokeColor: Int,
        accentColor: Int
    ) {
        parent.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            background = createRoundedBg(softBg, 26f, 1, strokeColor)
            setPadding(14.dpToPx(), 14.dpToPx(), 15.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 11.dpToPx()) }

            addView(TextView(context).apply {
                text = number
                textSize = 11f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(accentColor, 100f)
                layoutParams = LinearLayout.LayoutParams(34.dpToPx(), 34.dpToPx()).apply {
                    setMargins(0, 1.dpToPx(), 12.dpToPx(), 0)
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
                    text = title
                    textSize = 11f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                })

                addView(TextView(context).apply {
                    text = body
                    textSize = 12.4f
                    setPremiumFont(false, false)
                    setTextColor(subTextColor)
                    setLineSpacing(0f, 1.24f)
                    setPadding(0, 7.dpToPx(), 0, 0)
                })
            })
        })
    }

    private fun addEvidenceExpectationCard(
        parent: LinearLayout,
        evidence: String,
        expectation: String,
        textColor: Int,
        subTextColor: Int,
        softBg: Int,
        strokeColor: Int,
        accentColor: Int
    ) {
        val innerBg = Color.parseColor(if (isDarkMode) "#232325" else "#FFFFFF")

        parent.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(softBg, 26f, 1, strokeColor)
            setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 11.dpToPx()) }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, 11.dpToPx())

                addView(TextView(context).apply {
                    text = "03"
                    textSize = 11f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(Color.BLACK)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    background = createRoundedBg(accentColor, 100f)
                    layoutParams = LinearLayout.LayoutParams(34.dpToPx(), 34.dpToPx()).apply {
                        setMargins(0, 0, 12.dpToPx(), 0)
                    }
                })

                addView(TextView(context).apply {
                    text = "KANIT VE GERÇEKÇİ BEKLENTİ"
                    textSize = 11f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                    maxLines = 2
                })
            })

            addView(createPopupValueBlock(
                label = "KANIT DÜZEYİ",
                value = evidence,
                subTextColor = subTextColor,
                backgroundColor = innerBg,
                strokeColor = strokeColor,
                accentColor = accentColor
            ))

            addView(createPopupValueBlock(
                label = "NE BEKLEMELİSİN?",
                value = expectation,
                subTextColor = subTextColor,
                backgroundColor = innerBg,
                strokeColor = strokeColor,
                accentColor = accentColor
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 9.dpToPx(), 0, 0) }
            })
        })
    }

    private fun createPopupValueBlock(
        label: String,
        value: String,
        subTextColor: Int,
        backgroundColor: Int,
        strokeColor: Int,
        accentColor: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(backgroundColor, 20f, 1, strokeColor)
            setPadding(13.dpToPx(), 11.dpToPx(), 13.dpToPx(), 11.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            addView(TextView(context).apply {
                text = label
                textSize = 9.8f
                setPremiumFont(isBold = true, isItalic = false)
                setTextColor(accentColor)
                includeFontPadding = false
            })

            addView(TextView(context).apply {
                text = value
                textSize = 12.1f
                setPremiumFont(false, false)
                setTextColor(subTextColor)
                setLineSpacing(0f, 1.22f)
                setPadding(0, 6.dpToPx(), 0, 0)
            })
        }
    }

    private fun addUsageGuideCard(
        parent: LinearLayout,
        supplement: SupplementDefinition,
        textColor: Int,
        subTextColor: Int,
        softBg: Int,
        strokeColor: Int,
        accentColor: Int
    ) {
        val rows = mutableListOf(
            "ORTALAMA KULLANIM" to supplement.averageUse,
            "KULLANIM ZAMANI" to supplement.timing,
            "TERCİH EDİLEN FORM" to supplement.preferredForm
        )

        supplement.sexDifferences?.takeIf { it.isNotBlank() }?.let {
            rows.add("KADIN / ERKEK FARKI" to it)
        }

        parent.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg(softBg, 26f, 1, strokeColor)
            setPadding(14.dpToPx(), 14.dpToPx(), 14.dpToPx(), 8.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 11.dpToPx()) }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, 8.dpToPx())

                addView(TextView(context).apply {
                    text = "04"
                    textSize = 11f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(Color.BLACK)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    background = createRoundedBg(accentColor, 100f)
                    layoutParams = LinearLayout.LayoutParams(34.dpToPx(), 34.dpToPx()).apply {
                        setMargins(0, 0, 12.dpToPx(), 0)
                    }
                })

                addView(TextView(context).apply {
                    text = "KULLANIM REHBERİ"
                    textSize = 11f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                })
            })

            rows.forEachIndexed { index, row ->
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(2.dpToPx(), 10.dpToPx(), 2.dpToPx(), 10.dpToPx())

                    addView(TextView(context).apply {
                        text = row.first
                        textSize = 9.7f
                        setPremiumFont(isBold = true, isItalic = false)
                        setTextColor(accentColor)
                        includeFontPadding = false
                    })

                    addView(TextView(context).apply {
                        text = row.second
                        textSize = 12.1f
                        setPremiumFont(false, false)
                        setTextColor(subTextColor)
                        setLineSpacing(0f, 1.22f)
                        setPadding(0, 5.dpToPx(), 0, 0)
                    })
                })

                if (index != rows.lastIndex) {
                    addView(View(context).apply {
                        setBackgroundColor(strokeColor)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1.dpToPx()
                        )
                    })
                }
            }
        })
    }

    private fun addWarningCard(
        parent: LinearLayout,
        body: String,
        textColor: Int
    ) {
        val warningColor = Color.parseColor("#FF7A7A")
        val warningBg = Color.parseColor(if (isDarkMode) "#2A1D1D" else "#FFF1F1")
        val warningStroke = Color.parseColor(if (isDarkMode) "#704040" else "#E7B7B7")
        val warningText = Color.parseColor(if (isDarkMode) "#D8BEBE" else "#775757")

        parent.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            background = createRoundedBg(warningBg, 26f, 1, warningStroke)
            setPadding(14.dpToPx(), 14.dpToPx(), 15.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 11.dpToPx()) }

            addView(TextView(context).apply {
                text = "05"
                textSize = 11f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = createRoundedBg(warningColor, 100f)
                layoutParams = LinearLayout.LayoutParams(34.dpToPx(), 34.dpToPx()).apply {
                    setMargins(0, 1.dpToPx(), 12.dpToPx(), 0)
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
                    text = "UYARILAR"
                    textSize = 11f
                    setPremiumFont(isBold = true, isItalic = true)
                    setTextColor(textColor)
                    includeFontPadding = false
                })

                addView(TextView(context).apply {
                    text = body
                    textSize = 12.3f
                    setPremiumFont(false, false)
                    setTextColor(warningText)
                    setLineSpacing(0f, 1.24f)
                    setPadding(0, 7.dpToPx(), 0, 0)
                })
            })
        })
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
                setOnClickListener { handleBack() }
            })

            toolbarTitle = TextView(context).apply {
                text = "Supplement Rehberi"
                textSize = 18f
                setPremiumFont(isBold = true, isItalic = true)
                setTextColor(textColor)
                gravity = Gravity.CENTER_VERTICAL
                includeFontPadding = false
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            addView(toolbarTitle)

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

    private fun handleBack() {
        if (selectedCategory != null) {
            selectedCategory = null
            renderCurrentScreen()
        } else {
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        handleBack()
    }

    private fun categories(): List<SupplementCategory> {
        val s = supplementDefinitions()

        return listOf(
            SupplementCategory(
                id = "fat_loss",
                title = "Yağ Kaybı",
                fullTitle = "Yağ Kaybı ve Kilo Kontrolü",
                subtitle = "Tokluk, performans ve diyet sürecine destek olan seçenekler.",
                backgroundRes = R.drawable.bg_supplement_fat_loss,
                supplements = listOf(
                    ranked(s, "protein", Tier.S, "Kalori açığında protein hedefini tamamlamanın en pratik yollarından biridir; doğrudan yağ yakıcı değildir.", "Yeni başlayanlar", "Protein açığı varsa"),
                    ranked(s, "caffeine", Tier.S, "Yağ yakımından çok enerji, antrenman performansı ve iştah kontrolüne küçük katkı sağlar.", "Hızlı etki", "Tolerans önemli"),
                    ranked(s, "psyllium", Tier.A, "Tokluk ve lif alımını artırabilir; kilo kaybı etkisi küçük olsa da sağlık ve uyum açısından değerlidir.", "Lif açığı varsa", "Günlük kullanım"),
                    ranked(s, "creatine", Tier.B, "Yağ yakmaz; diyet sırasında antrenman kalitesini ve yağsız kütleyi korumaya yardımcı olabilir.", "Performans desteği", "Su ağırlığı yapabilir"),
                    ranked(s, "green_tea", Tier.B, "Ortalama yağ kaybı etkisi küçüktür; demlenmiş çay, yüksek doz ekstrakta göre daha güvenli tercihtir.", "Küçük etki", "Ekstrakta dikkat"),
                    ranked(s, "l_carnitine", Tier.B, "Bazı gruplarda küçük ve yavaş bir etki görülebilir; sağlıklı gençlerde sonuçlar değişkendir.", "Koşula bağlı", "Uzun süreli kullanım"),
                    ranked(s, "cla", Tier.C, "Çalışmalardaki yağ kaybı etkisi çok küçük ve tutarsızdır; fiyat-performansı düşüktür.", "Çoğu kişi için gereksiz", "Zayıf etki"),
                    ranked(s, "bromelain", Tier.C, "Sindirim veya farklı klinik amaçlarla pazarlansa da yağ kaybını artırdığına dair güvenilir kanıt yoktur.", "Yağ yakıcı değil", "Kanıt yetersiz"),
                    ranked(s, "garcinia", Tier.C, "Kilo kaybı kanıtı zayıftır ve bazı ürünlerle karaciğer güvenliği endişeleri bildirilmiştir.", "Önerilmez", "Güvenlik riski"),
                    ranked(s, "stimulant_burners", Tier.C, "Yohimbine ve sinefrin içeren ürünlerin faydası sınırlı, kalp-damar ve anksiyete riski daha yüksektir.", "İleri risk", "Doktorsuz kullanma")
                )
            ),
            SupplementCategory(
                id = "strength",
                title = "Güç ve Performans",
                fullTitle = "Güç ve Antrenman Performansı",
                subtitle = "Kuvvet, tekrar kalitesi ve yüksek yoğunluklu performans desteği.",
                backgroundRes = R.drawable.bg_supplement_strength,
                supplements = listOf(
                    ranked(s, "creatine", Tier.S, "Kısa süreli yüksek yoğunluklu işlerde güç, tekrar kapasitesi ve antrenman adaptasyonu için en güçlü seçenektir.", "En güçlü kanıt", "Yeni başlayanlar için uygun"),
                    ranked(s, "caffeine", Tier.S, "Algılanan eforu azaltabilir ve birçok egzersiz türünde performansı akut olarak artırabilir.", "Antrenman öncesi", "Uykuya dikkat"),
                    ranked(s, "beta_alanine", Tier.A, "Özellikle yaklaşık 1–10 dakika süren yoğun eforlarda kas tamponlama kapasitesine destek olur.", "Yükleme gerekir", "Yoğun efor"),
                    ranked(s, "sodium_bicarbonate", Tier.A, "Tekrarlanan yüksek yoğunluklu eforlarda küçük-orta katkı sağlayabilir; mide toleransı kullanımı sınırlar.", "İleri düzey", "Mide riski"),
                    ranked(s, "citrulline", Tier.B, "Kan akışı ve tekrar performansı için popülerdir; araştırma sonuçları olumlu ama tutarlı değildir.", "Pump desteği", "Kanıt karışık"),
                    ranked(s, "nitrate", Tier.B, "Pancar kaynaklı nitrat bazı dayanıklılık ve tekrarlı efor senaryolarında yardımcı olabilir.", "Dayanıklılık", "Koşula bağlı"),
                    ranked(s, "betaine", Tier.B, "Güç ve güç üretiminde küçük katkı ihtimali vardır; kanıt havuzu kreatin kadar güçlü değildir.", "Küçük etki", "Orta kanıt"),
                    ranked(s, "arginine", Tier.C, "Ağızdan alınan argininin kan akışı ve performans etkisi çoğu çalışmada zayıf veya yoktur.", "Citrulline daha mantıklı", "Düşük öncelik"),
                    ranked(s, "zma", Tier.C, "Eksiklik yoksa testosteron, güç veya kas artışı sağlaması beklenmez.", "Eksiklik varsa anlamlı", "Pazarlama güçlü"),
                    ranked(s, "bcaa", Tier.C, "Günlük protein yeterliyse güç ve kas kazanımı için ek avantajı çok düşüktür.", "Protein yeterliyse gereksiz", "Düşük fiyat-performans"),
                    ranked(s, "tribulus", Tier.C, "Tribulus ve benzeri doğal testosteron artırıcıların güç veya testosteron üzerine güvenilir etkisi gösterilmemiştir.", "Önerilmez", "Kanıt zayıf")
                )
            ),
            SupplementCategory(
                id = "muscle",
                title = "Kas ve Hipertrofi",
                fullTitle = "Hipertrofi ve Toparlanma",
                subtitle = "Kas protein sentezi, hacim ve toparlanmaya yönelik seçenekler.",
                backgroundRes = R.drawable.bg_supplement_hypertrophy,
                supplements = listOf(
                    ranked(s, "protein", Tier.S, "Günlük protein hedefi yemekle karşılanmıyorsa kas gelişimi için en pratik ve doğrudan destektir.", "Temel destek", "Protein açığı varsa"),
                    ranked(s, "creatine", Tier.S, "Direnç antrenmanıyla birlikte güç ve antrenman hacmini artırarak uzun vadeli kas kazanımına destek olur.", "En güçlü kanıt", "Günlük kullanım"),
                    ranked(s, "eaa", Tier.A, "Tam öğün veya yeterli protein erişimi olmadığında kas protein sentezini destekleyebilir.", "Koşula bağlı A", "Protein yetersizse"),
                    ranked(s, "hmb", Tier.B, "Yeni başlayan, uzun ara sonrası dönen veya ağır kas hasarı yaşayan kişilerde toparlanmaya katkı ihtimali daha yüksektir.", "Koşula bağlı", "3 g/gün"),
                    ranked(s, "citrulline", Tier.B, "Akut pump ve bazı tekrar performansı ölçümlerinde fayda gösterebilir; doğrudan hipertrofi kanıtı sınırlıdır.", "Pump", "Dolaylı katkı"),
                    ranked(s, "caffeine", Tier.B, "Daha kaliteli antrenman yapmayı kolaylaştırabilir; doğrudan kas yapıcı değildir ve uyku bozulursa ters etki yaratabilir.", "Performans", "Uyku öncelikli"),
                    ranked(s, "omega3", Tier.B, "Düşük balık tüketimi veya belirli gruplarda toparlanma ve genel sağlık için anlamlı olabilir; hipertrofi etkisi net değildir.", "Sağlık desteği", "Koşula bağlı"),
                    ranked(s, "tart_cherry", Tier.B, "Yoğun dönemlerde ağrı ve toparlanma hissine küçük destek sağlayabilir; sürekli kullanım şart değildir.", "Toparlanma", "Dönemsel kullanım"),
                    ranked(s, "bcaa", Tier.C, "Yeterli protein ve özellikle whey/EAA alımı varken ek BCAA çoğu kişi için gereksizdir.", "Çoğu kişi için gereksiz", "Eksik amino profili"),
                    ranked(s, "glutamine", Tier.C, "Sağlıklı sporcularda kas kazanımı ve güç için belirgin avantaj sağlamaz.", "Klinik kullanım farklı", "Düşük öncelik"),
                    ranked(s, "zma", Tier.C, "Magnezyum veya çinko eksikliği yoksa hipertrofi ve testosteron artışı beklenmez.", "Eksiklik varsa", "Doğrudan kas yapmaz"),
                    ranked(s, "tribulus", Tier.C, "Testosteron artırıcı karışımlar kas kazanımı için güvenilir sonuç göstermez.", "Önerilmez", "Pazarlama ürünü")
                )
            ),
            SupplementCategory(
                id = "health",
                title = "Genel Sağlık",
                fullTitle = "Genel Sağlık ve Eksiklik Desteği",
                subtitle = "Vitamin, mineral, lif ve günlük sağlık desteğini ihtiyaca göre değerlendir.",
                backgroundRes = R.drawable.bg_supplement_health,
                supplements = listOf(
                    ranked(s, "vitamin_d", Tier.S, "Eksiklik veya düşük kan düzeyi varsa yüksek önceliklidir; yeterli düzeyde ekstra dozun ek faydası beklenmez.", "Eksiklik varsa S", "Tahlil odaklı"),
                    ranked(s, "vitamin_b12", Tier.S, "Veganlar, emilim sorunu olanlar ve tanılı eksiklikte çok değerlidir; herkese rutin olarak gerekmez.", "Veganlar için önemli", "Eksiklik varsa S"),
                    ranked(s, "psyllium", Tier.A, "Lif alımı düşük kişilerde bağırsak düzeni, tokluk, LDL kolesterol ve glisemik kontrol için anlamlı olabilir.", "Günlük sağlık", "Bol su gerekir"),
                    ranked(s, "omega3", Tier.A, "Yağlı balık tüketimi düşük olanlarda EPA+DHA açığını tamamlayabilir; yüksek tedavi dozları doktorla planlanır.", "Balık azsa", "EPA+DHA toplamına bak"),
                    ranked(s, "magnesium", Tier.A, "Düşük alım veya eksiklikte kas-sinir fonksiyonları için anlamlıdır; eksiklik yoksa etkisi daha sınırlıdır.", "Eksiklik varsa", "Elemental doza bak"),
                    ranked(s, "multivitamin", Tier.B, "Düzensiz veya kısıtlı beslenenlerde küçük açıkları kapatabilir; iyi beslenmenin yerini tutmaz.", "Beslenme açığı varsa", "Megadozdan kaçın"),
                    ranked(s, "probiotic", Tier.B, "Etki ürünün türüne değil, belirli bakteri suşu ve hedeflenen duruma bağlıdır.", "Suş bazlı", "Herkese aynı değil"),
                    ranked(s, "electrolytes", Tier.B, "Uzun süren, sıcak ortamda yapılan veya çok terlenen egzersizlerde sıvı ve sodyum yerine koymaya yardımcı olur.", "Uzun/sıcak antrenman", "Sodyum odaklı"),
                    ranked(s, "zinc", Tier.B, "Eksiklikte bağışıklık ve birçok biyolojik süreç için önemlidir; yüksek doz uzun kullanım risklidir.", "Eksiklik varsa", "Bakır dengesine dikkat"),
                    ranked(s, "calcium", Tier.B, "Beslenmeyle yeterli kalsiyum alınamıyorsa kemik sağlığı için açığı tamamlar; gıda önceliklidir.", "Diyet açığı varsa", "Tek doz sınırlı"),
                    ranked(s, "iron", Tier.C, "Rastgele kullanım için C tierdir; tanılı demir eksikliğinde ise sağlık profesyoneli tarafından tedavi edilir.", "Tahlil şart", "Kendi kendine kullanma"),
                    ranked(s, "detox_blends", Tier.C, "Detox, greens ve bağışıklık karışımları çoğunlukla belirsiz dozlu ve zayıf kanıtlıdır.", "Çoğu kişi için gereksiz", "İçerik belirsiz")
                )
            )
        )
    }

    private fun ranked(
        definitions: Map<String, SupplementDefinition>,
        id: String,
        tier: Tier,
        categoryNote: String,
        vararg tags: String
    ): RankedSupplement {
        return RankedSupplement(
            supplement = requireNotNull(definitions[id]) { "Supplement tanımı bulunamadı: $id" },
            tier = tier,
            categoryNote = categoryNote,
            tags = tags.toList()
        )
    }

    private fun supplementDefinitions(): Map<String, SupplementDefinition> {
        fun item(
            id: String,
            name: String,
            shortSummary: String,
            whatItDoes: String,
            whoFor: String,
            evidence: String,
            averageUse: String,
            timing: String,
            preferredForm: String,
            realisticExpectation: String,
            cautions: String,
            sources: String,
            sexDifferences: String? = null
        ) = SupplementDefinition(
            id, name, shortSummary, whatItDoes, whoFor, evidence, averageUse,
            timing, preferredForm, realisticExpectation, cautions, sources, sexDifferences
        )

        return listOf(
            item(
                "protein",
                "Protein Tozu",
                "Yemekle tamamlanamayan günlük protein hedefini pratik biçimde karşılar.",
                "Kas protein sentezi, toparlanma ve kalori açığında yağsız kütlenin korunmasına destek olur. Etki, tozun kendisinden çok günlük toplam protein hedefinin tamamlanmasından gelir.",
                "Günlük proteinini yemekle tamamlayamayan, yoğun antrenman yapan veya pratik öğün arayan yetişkinler.",
                "Kas gelişimi ve toparlanma için güçlü kanıt vardır. Yeterli protein tüketen kişide ekstra ölçeklerin faydası azalır.",
                "Bir porsiyonda genellikle 20–40 g protein. Aktif yetişkinlerde günlük toplam protein çoğu hedef için yaklaşık 1.2–2.0 g/kg aralığında planlanır.",
                "Zamanlama ikincildir. Antrenman çevresinde veya protein açığı olan herhangi bir öğünde kullanılabilir.",
                "Whey konsantre/izole; süt tüketmeyenlerde iyi amino asit profiline sahip bezelye-pirinç gibi bitkisel karışımlar.",
                "Tek başına kas yapmaz. Direnç antrenmanı, yeterli enerji ve toplam proteinle birlikte küçük ama güvenilir katkı sağlar.",
                "Süt alerjisi, laktoz hassasiyeti veya böbrek hastalığında ürün seçimi ve toplam protein sağlık profesyoneliyle değerlendirilmelidir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; ISSN protein ve egzersiz pozisyon bildirisi."
            ),
            item(
                "creatine",
                "Kreatin Monohidrat",
                "Yüksek yoğunluklu efor ve direnç antrenmanı adaptasyonu için en güçlü kanıta sahip spor supplementidir.",
                "Kas fosfokreatin depolarını artırarak kısa süreli yüksek yoğunluklu eforlarda enerji yenilenmesini destekler; zamanla daha kaliteli antrenman yapılmasını kolaylaştırır.",
                "Kuvvet, hipertrofi, sprint veya tekrarlı yüksek yoğunluklu çalışma yapan sağlıklı yetişkinler.",
                "Güç, tekrar kapasitesi ve direnç antrenmanı kazanımları için çok güçlü ve tutarlı kanıt vardır.",
                "Günde 3–5 g. İsteğe bağlı yükleme: 5–7 gün boyunca toplam 20 g/gün, 4 doza bölünür; yükleme şart değildir.",
                "Her gün düzenli kullanım önemlidir; saatinin önemi düşüktür. Öğünle almak mide toleransını artırabilir.",
                "Sade kreatin monohidrat. Daha pahalı ester, tamponlu veya özel formların üstünlüğü güvenilir biçimde gösterilmemiştir.",
                "İlk haftalarda hücre içi su artışı nedeniyle tartıda 0.5–2 kg artış görülebilir. Etki yağ artışı değildir.",
                "Böbrek hastalığı, gebelik/emzirme veya 18 yaş altı kullanımda profesyonel değerlendirme gerekir. Yeterli sıvı alımı sürdürülmelidir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; ISSN kreatin güvenlik ve etkinlik pozisyon bildirisi."
            ),
            item(
                "caffeine",
                "Kafein",
                "Performans, odak ve algılanan efor üzerinde hızlı etki gösterebilen güçlü bir uyarıcıdır.",
                "Adenozin reseptörlerini bloke ederek uyanıklığı artırır, algılanan yorgunluğu azaltabilir ve birçok egzersiz türünde akut performansı destekleyebilir.",
                "Kafeini tolere eden ve uyku saatine yeterli mesafe bırakabilen sağlıklı yetişkinler.",
                "Dayanıklılık ve bazı yüksek yoğunluklu performans ölçümlerinde güçlü kanıt vardır; bireysel yanıt değişir.",
                "Başlangıç için 1–3 mg/kg; araştırmalarda sık kullanılan aralık 3–6 mg/kg'dır. Sağlıklı yetişkinlerde toplam günlük alım genellikle 400 mg altında tutulur.",
                "Egzersizden yaklaşık 30–60 dakika önce. Gece uykusunu bozuyorsa antrenman performansı kazancından daha fazla zarar verebilir.",
                "Kahve veya dozu açıkça yazan tablet/kapsül. Saf kafein tozu doz hatası riski nedeniyle tercih edilmemelidir.",
                "Enerji ve performansta küçük-orta akut artış beklenebilir; yağ kaybı etkisi tek başına sınırlıdır ve tolerans gelişebilir.",
                "Anksiyete, çarpıntı, tansiyon, reflü ve uyku sorunlarını artırabilir. Gebelikte toplam kafein sınırı daha düşüktür; profesyonel öneri gerekir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; ISSN kafein ve egzersiz performansı pozisyon bildirisi."
            ),
            item(
                "psyllium",
                "Psyllium / Çözünür Lif",
                "Tokluk ve bağırsak düzeni için suyla jel oluşturan çözünür lif kaynağıdır.",
                "Mide-bağırsak içinde su tutarak hacim ve kıvam oluşturur; dışkı düzeni, tokluk, LDL kolesterol ve yemek sonrası glikoz üzerinde yardımcı olabilir.",
                "Günlük lif alımı düşük, kabızlık yaşayan veya tokluk desteği arayan yetişkinler.",
                "Bağırsak düzeni ve bazı kardiyometabolik göstergelerde güçlü; kilo kaybında ise küçük ve destekleyici etki beklenir.",
                "Genellikle 5 g ile başlanır; toleransa göre günde 1–2 kez kullanılabilir. Her dozla en az 250–300 ml su içilmelidir.",
                "Öğünlerden önce veya gün içinde düzenli. İlaçlardan genellikle en az 2 saat ayrı alınması daha güvenlidir.",
                "Katkısız psyllium kabuğu veya açıkça belirtilmiş çözünür lif ürünü.",
                "Tokluğu ve düzeni iyileştirebilir; tek başına büyük kilo kaybı oluşturmaz.",
                "Yetersiz suyla alınması boğulma veya tıkanma riski doğurabilir. Yutma güçlüğü, bağırsak darlığı veya ciddi sindirim hastalığında kullanılmamalıdır.",
                "Klinik lif araştırmaları ve sağlık kuruluşlarının çözünür lif rehberleri."
            ),
            item(
                "green_tea",
                "Yeşil Çay / EGCG",
                "Kafein ve kateşinler üzerinden küçük termojenik etki gösterebilir.",
                "Kateşinler ve kafein enerji harcamasını sınırlı ölçüde artırabilir; etki kişiden kişiye ve kafein alışkanlığına göre değişir.",
                "Yeşil çayı tolere eden ve küçük bir destek arayan yetişkinler; temel kilo verme yöntemi olarak görülmemelidir.",
                "Kilo kaybı etkisi ortalama olarak küçük ve tutarsızdır. Demlenmiş çayın güvenlik profili konsantre ekstraktlardan daha iyidir.",
                "Demlenmiş çay için günde 2–3 fincan yaygın kullanımdır. Ekstraktlarda EGCG miktarı ürünler arasında değiştiği için standart güvenli doz varsayılmamalıdır.",
                "Demlenmiş çay gün içinde; konsantre ekstrakt aç karnına alınmamalıdır.",
                "Demlenmiş yeşil çay. Yüksek doz konsantre EGCG ürünleri yerine düşük ve şeffaf içerikli ürünler tercih edilmelidir.",
                "Kilo kaybına katkı birkaç yüz gram düzeyinde kalabilir veya hiç fark edilmeyebilir.",
                "Kafein yan etkileri ve konsantre ekstraktlarda karaciğer hasarı riski vardır. Karaciğer hastalığı veya düzenli ilaç kullanımında profesyonel görüş gerekir.",
                "NIH ODS kilo verme supplementleri ve egzersiz supplementleri değerlendirmeleri; güvenlik bildirimleri."
            ),
            item(
                "l_carnitine",
                "L-Karnitin",
                "Yağ asitlerinin enerji üretiminde kullanılmasına katılır; oral supplementin etkisi çoğu sağlıklı kişide sınırlıdır.",
                "Uzun zincirli yağ asitlerinin mitokondriye taşınmasında rol alır. Supplement almak otomatik olarak daha fazla yağ yakımı anlamına gelmez.",
                "Eksiklik riski olanlar, bazı klinik gruplar veya uzun süreli kullanımın değerlendirildiği özel senaryolar.",
                "Kilo ve performans etkileri küçük ve değişkendir; sağlıklı genç sporcularda güçlü kanıt yoktur.",
                "Çalışmalarda genellikle 1–3 g/gün; pratikte 2 g/gün sık görülür.",
                "Günlük ve uzun süreli kullanılır; akut antrenman öncesi etkisi beklenmemelidir.",
                "Spor amaçlı ürünlerde L-karnitin L-tartrat; ürünün toplam L-karnitin miktarı açıkça belirtilmelidir.",
                "Etki varsa bile yavaş ve küçüktür; kalori açığı olmadan anlamlı yağ kaybı oluşturmaz.",
                "Mide bulantısı, ishal ve balık kokusuna benzer vücut kokusu yapabilir. Tiroid ilacı ve bazı nöbet ilaçlarıyla etkileşim ihtimali değerlendirilmelidir.",
                "Sistematik derlemeler ve NIH ODS performans supplementi değerlendirmeleri."
            ),
            item(
                "cla",
                "CLA",
                "Konjuge linoleik asit olarak pazarlanır; yağ kaybı etkisi küçük ve güvenilir değildir.",
                "Yağ metabolizmasını etkileyebileceği öne sürülür, ancak insan çalışmalarındaki sonuçlar sınırlı ve tutarsızdır.",
                "Çoğu sağlıklı kullanıcı için öncelikli bir seçenek değildir.",
                "Yağ kaybında düşük kaliteli ve küçük etki; spor performansında anlamlı fayda gösterilmemiştir.",
                "Çalışmalarda çoğunlukla 3–6 g/gün kullanılmıştır; zayıf fayda nedeniyle rutin öneri oluşturmaz.",
                "Zamanlama önemli değildir.",
                "Özel bir üstün form gösterilmemiştir.",
                "Büyük veya gözle görünür yağ kaybı beklenmemelidir.",
                "Mide-bağırsak şikayetleri yapabilir; glikoz ve lipid metabolizması üzerinde istenmeyen etkiler bildirilebilir.",
                "Kilo verme supplementlerine ilişkin sistematik derlemeler ve sağlık kuruluşu değerlendirmeleri."
            ),
            item(
                "bromelain",
                "Bromelain",
                "Ananas kaynaklı enzimdir; yağ yakıcı olarak kullanılmasını destekleyen güvenilir kanıt yoktur.",
                "Protein parçalayan enzim aktivitesine sahiptir; farklı klinik ve sindirim amaçları araştırılmıştır ancak yağ kaybını artırdığı gösterilmemiştir.",
                "Yağ kaybı amacıyla kullanacak kişiler için uygun bir öncelik değildir.",
                "Kilo kaybı için yetersiz kanıt.",
                "Yağ kaybı için kanıta dayalı standart doz yoktur.",
                "Yağ kaybı açısından anlamlı zamanlama yoktur.",
                "Yağ kaybı için önerilen üstün form yoktur.",
                "Yağ kaybı beklenmemelidir.",
                "Kan sulandırıcı ilaçlarla etkileşim ve alerji riski olabilir.",
                "Klinik bromelain derlemeleri; kilo kaybı için destekleyici kaliteli veri bulunmamaktadır."
            ),
            item(
                "garcinia",
                "Garcinia Cambogia",
                "Kilo verme ürünü olarak pazarlanır; etkinlik zayıf, güvenlik ise belirsizdir.",
                "Hidroksisitrik asit üzerinden iştah veya yağ sentezini etkilediği öne sürülür, ancak insan sonuçları güvenilir değildir.",
                "Kilo vermek isteyen kişiler için önerilen bir seçenek değildir.",
                "Düşük ve tutarsız kanıt; bazı ürünlerle karaciğer hasarı bildirimleri vardır.",
                "Güvenilir fayda olmadığı için standart kullanım dozu önerilmez.",
                "Önerilen zamanlama yoktur.",
                "Önerilen form yoktur.",
                "Anlamlı kilo kaybı beklenmemelidir.",
                "Karaciğer hasarı, ilaç etkileşimleri ve çok bileşenli ürünlerde içerik belirsizliği riski vardır.",
                "NIH ODS kilo verme supplementi değerlendirmeleri ve güvenlik bildirimleri."
            ),
            item(
                "stimulant_burners",
                "Yohimbine / Sinefrin Karışımları",
                "Güçlü uyarıcı etkili yağ yakıcı ürünlerdir; risk-fayda dengesi çoğu kullanıcı için kötüdür.",
                "Kalp hızı, tansiyon ve uyarılmayı artırarak enerji harcamasını kısa süreli etkileyebilir.",
                "Doktor gözetimi olmayan genel kullanıcı için uygun değildir.",
                "Fayda sınırlı; kardiyovasküler ve psikiyatrik yan etki riski anlamlıdır.",
                "Güvenlik nedeniyle uygulamada kullanım dozu önerilmez.",
                "Önerilmez.",
                "Önerilen form yoktur; çok bileşenli stimulant karışımlarından kaçınılmalıdır.",
                "Küçük ve geçici uyarıcı etki, büyük yağ kaybına dönüşmez.",
                "Çarpıntı, hipertansiyon, panik, ritim bozukluğu ve ilaç etkileşimi riski vardır. Kafeinle birlikte risk artar.",
                "NIH ODS kilo verme ve performans supplementi güvenlik değerlendirmeleri."
            ),
            item(
                "beta_alanine",
                "Beta-Alanin",
                "Kas karnosinini artırarak yoğun eforda asitlenmeye karşı tamponlama kapasitesine destek olur.",
                "Kas içi karnosin düzeyini zamanla yükseltir; özellikle kısa-orta süreli yüksek yoğunluklu eforlarda yorgunluğu geciktirebilir.",
                "Sprint, CrossFit, kürek, dövüş sporları veya 1–10 dakikalık yoğun setler yapan yetişkinler.",
                "Belirli yoğun efor türlerinde orta-güçlü; uzun dayanıklılık ve tek tekrar kuvvetinde daha zayıf kanıt.",
                "Günde toplam 3.2–6.4 g, küçük dozlara bölünerek en az 2–4 hafta.",
                "Akut saatinden çok günlük yükleme önemlidir. Bölünmüş dozlar karıncalanmayı azaltır.",
                "Sade beta-alanin veya yavaş salımlı form.",
                "Etkisi kreatinden daha küçük ve hedefe özeldir; birkaç haftadan önce belirgin fayda beklenmez.",
                "Geçici karıncalanma ve kaşıntı yapabilir; tek seferde yüksek doz yerine bölmek gerekir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; ISSN beta-alanin pozisyon bildirisi."
            ),
            item(
                "sodium_bicarbonate",
                "Sodyum Bikarbonat",
                "Yüksek yoğunluklu eforda oluşan asit yükünü tamponlayabilen güçlü fakat mide açısından zor bir ergogeniktir.",
                "Kandaki tampon kapasitesini artırarak tekrarlanan sprintler ve yoğun eforlarda performans düşüşünü azaltabilir.",
                "Mide toleransını önceden test edebilen ileri düzey sporcular.",
                "Kısa ve tekrarlı yüksek yoğunluklu aktivitelerde orta-güçlü kanıt.",
                "0.2–0.3 g/kg; düşük dozdan başlanmalı ve tek denemede yarış/antrenman günü kullanılmamalıdır.",
                "Genellikle egzersizden 60–180 dakika önce; öğünle ve bölünmüş biçimde tolerans daha iyi olabilir.",
                "Gıda sınıfı sodyum bikarbonat veya dozu açık kapsül formu.",
                "Bazı kişilerde küçük-orta performans artışı; bazı kişilerde mide şikayeti nedeniyle performans düşüşü.",
                "Bulantı, ishal, karın ağrısı ve yüksek sodyum yükü. Hipertansiyon, böbrek veya kalp hastalığında uygun olmayabilir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; spor beslenmesi konsensusları."
            ),
            item(
                "citrulline",
                "L-Sitrülin / Sitrülin Malat",
                "Nitrik oksit üretimini ve kan akışını destekleyebilir; pump ve tekrar performansı için kullanılır.",
                "Vücutta arginine dönüşerek nitrik oksit yolunu destekler. Bazı çalışmalarda tekrar sayısı ve ağrı ölçümleri iyileşmiştir.",
                "Pump hissi veya yüksek hacimli direnç antrenmanında küçük akut destek arayan yetişkinler.",
                "Araştırmalar karışık; olumlu sonuçlar olsa da kreatin ve kafein kadar tutarlı değildir.",
                "Saf L-sitrülin 3–6 g veya sitrülin malat 6–8 g; ürünün malat oranı açık olmalıdır.",
                "Antrenmandan yaklaşık 30–60 dakika önce.",
                "Saf L-sitrülin veya oranı doğrulanmış sitrülin malat.",
                "Pump ve birkaç ek tekrar görülebilir; doğrudan büyük kas kazanımı beklenmemelidir.",
                "Mide rahatsızlığı ve tansiyon düşüklüğü yapabilir. Tansiyon ilaçları veya nitrat ilaçlarıyla profesyonel değerlendirme gerekir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; sitrülin performans sistematik derlemeleri."
            ),
            item(
                "nitrate",
                "Pancar / Nitrat",
                "Nitrik oksit yoluyla egzersiz ekonomisi ve bazı dayanıklılık ölçümlerine destek olabilir.",
                "Nitrat ağız bakterileri ve vücut yoluyla nitrik okside dönüştürülür; kan akışı ve oksijen kullanım verimliliğini etkileyebilir.",
                "Dayanıklılık, tekrarlı sprint veya yüksek yoğunluklu interval yapan; özellikle rekreasyonel seviyedeki yetişkinler.",
                "Dayanıklılık ve zaman denemelerinde orta; direnç antrenmanında daha sınırlı kanıt.",
                "Yaklaşık 5–9 mmol nitrat, ürün etiketine göre kabaca 300–560 mg nitrat.",
                "Egzersizden yaklaşık 2–3 saat önce.",
                "Nitrat miktarı standardize edilmiş pancar suyu veya shot. Sadece 'pancar tozu' yazması yeterli değildir.",
                "Bazı kişilerde küçük performans artışı; iyi antrenmanlı elitlerde yanıt daha düşük olabilir.",
                "Tansiyon düşüklüğü yapabilir. Antibakteriyel ağız gargarası nitrat dönüşümünü azaltabilir. Böbrek taşı riski olanlar ürün içeriğini değerlendirmelidir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; nitrat performans derlemeleri."
            ),
            item(
                "betaine",
                "Betain",
                "Hücre hidrasyonu ve metilasyon üzerinden güç performansına küçük katkı ihtimali olan bir bileşiktir.",
                "Kreatin sentezi, hücre hidrasyonu ve nitrik oksit yollarını etkileyebileceği düşünülür.",
                "Temel supplementleri ve beslenmesi oturmuş, küçük ek katkı arayan ileri kullanıcılar.",
                "Sınırlı ve karışık kanıt; olası etki mütevazıdır.",
                "Çalışmalarda sık kullanılan miktar 2.5 g/gündür.",
                "Günlük; antrenman saatinin kritik olduğu gösterilmemiştir.",
                "Betain anhidroz.",
                "Küçük güç veya iş kapasitesi katkısı olabilir; hiç fark görülmemesi yaygındır.",
                "Yüksek dozlarda mide rahatsızlığı olabilir. Kolesterol ve metabolik durumla ilgili özel sağlık sorunlarında profesyonel görüş alınmalıdır.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; betain performans çalışmaları."
            ),
            item(
                "arginine",
                "L-Arjinin",
                "Nitrik oksit öncülüdür ancak ağızdan alındığında performans etkisi çoğu çalışmada zayıftır.",
                "Nitrik oksit üretimine katılır; bağırsak ve karaciğer metabolizması nedeniyle oral kullanımda kaslara ulaşan miktar sınırlı olabilir.",
                "Genel spor kullanıcısı için düşük önceliklidir; sitrülin genellikle daha mantıklı seçenektir.",
                "Kan akışı, güç ve dayanıklılık için sınırlı ve çelişkili kanıt.",
                "Araştırmalarda 2–10 g ve daha yüksek dozlar denenmiştir; düşük fayda nedeniyle standart öneri yoktur.",
                "Antrenman öncesi pazarlansa da güvenilir zamanlama etkisi gösterilmemiştir.",
                "Üstün form gösterilmemiştir.",
                "Belirgin pump veya güç artışı beklenmemelidir.",
                "Yüksek dozlarda bulantı, ishal ve tansiyon düşüklüğü olabilir. Herpes öyküsü ve tansiyon ilaçlarında dikkat gerekir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu."
            ),
            item(
                "zma",
                "ZMA",
                "Çinko, magnezyum ve B6 karışımıdır; eksiklik yoksa testosteron veya kas artışı sağlaması beklenmez.",
                "İçerdiği mineraller normal biyolojik işlevler için gereklidir, ancak özel ZMA kombinasyonunun fazladan anabolik etkisi gösterilmemiştir.",
                "Sadece beslenme veya tahlille çinko/magnezyum açığı belirlenen kişilerde içerikler ayrı ayrı değerlendirilebilir.",
                "Sağlıklı ve yeterli beslenen sporcularda testosteron, güç ve kas artışı için zayıf kanıt.",
                "Etiket dozunu aşmamak gerekir; toplam günlük çinko ve elemental magnezyum miktarı diğer supplementlerle birlikte hesaplanmalıdır.",
                "Magnezyum bazı kişilerde akşam daha iyi tolere edilir; özel ZMA zamanlamasının üstünlüğü yoktur.",
                "Eksik olan mineralin şeffaf dozlu tekli formu; magnezyum için bisglisinat/sitrat, çinko için glukonat/sitrat gibi formlar.",
                "Eksiklik düzelirse uyku veya genel iyilik hali iyileşebilir; eksiklik yoksa anabolik etki beklenmez.",
                "Yüksek çinko bakır eksikliği; yüksek magnezyum ishal yapabilir. Antibiyotik ve tiroid ilaçlarıyla zaman aralığı gerekebilir.",
                "NIH ODS magnezyum ve çinko bilgi notları; spor performansı araştırmaları."
            ),
            item(
                "bcaa",
                "BCAA",
                "Lösin, izolösin ve valin içerir; tam protein yeterliyse ek faydası sınırlıdır.",
                "Kas protein sentezi sinyalini kısmen başlatabilir ancak tüm esansiyel amino asitler olmadan tam yanıt için yeterli değildir.",
                "Uzun süre aç antrenman yapan ve protein erişimi olmayan kişilerde geçici seçenek olabilir; çoğu kullanıcı için tam protein daha değerlidir.",
                "Kas, güç ve toparlanma için tam protein veya EAA'ya üstünlük gösteren güçlü kanıt yoktur.",
                "Ürünlerde genellikle 5–10 g kullanılır; yeterli protein varsa rutin doz önerilmez.",
                "Zamanlama önemsizdir; ihtiyaç varsa antrenman çevresinde kullanılabilir.",
                "BCAA yerine tam EAA veya kaliteli protein kaynağı tercih edilir.",
                "Yeterli protein alan kişide fark hissedilmemesi beklenir.",
                "Gereksiz maliyet ve bazı ürünlerde tatlandırıcı yükü dışında genel dozlarda büyük risk beklenmez; özel metabolik hastalıklarda kullanılmamalıdır.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; protein metabolizması araştırmaları."
            ),
            item(
                "tribulus",
                "Tribulus / Testosteron Artırıcılar",
                "Doğal testosteron artırıcı olarak pazarlanır; güç, kas veya testosteron için güvenilir fayda göstermez.",
                "Bitkisel bileşenlerin hormon üretimini artırdığı öne sürülür, ancak sağlıklı erkeklerde bu iddia desteklenmemiştir.",
                "Genel spor kullanıcısı için önerilmez.",
                "Testosteron, güç ve yağsız kütle artışı için zayıf veya olumsuz kanıt.",
                "Güvenilir fayda olmadığı için standart kullanım dozu önerilmez.",
                "Önerilen zamanlama yoktur.",
                "Önerilen form yoktur; çok bileşenli 'test booster' karışımlarından kaçınılmalıdır.",
                "Hormon veya kas artışı beklenmemelidir.",
                "Ürün saflığı, ilaç benzeri gizli içerikler ve karaciğer riskleri sorun olabilir.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; Tribulus klinik çalışmaları."
            ),
            item(
                "eaa",
                "EAA",
                "Tüm esansiyel amino asitleri sağlar; öğün veya protein erişimi olmadığında yararlı olabilir.",
                "Kas protein sentezi için gerekli dokuz esansiyel amino asidi birlikte sağlar.",
                "Aç antrenman yapan, iştahı düşük veya tam öğüne erişemeyen kişiler.",
                "Kas protein sentezi için biyolojik temel güçlüdür; yeterli günlük protein varken ekstra fayda küçüktür.",
                "Genellikle 8–15 g; yeterli lösin ve tüm esansiyel amino asitleri içeren ürün.",
                "Antrenman öncesi/sonrası veya öğün arası; toplam günlük protein daha önemlidir.",
                "Şeffaf amino asit miktarlı, lösin içeren tam EAA karışımı.",
                "Protein açığı varsa faydalı; normal bir protein öğününe üstün değildir.",
                "Böbrek hastalığı veya özel amino asit metabolizma bozukluklarında profesyonel değerlendirme gerekir.",
                "ISSN protein ve egzersiz pozisyon bildirisi; esansiyel amino asit araştırmaları."
            ),
            item(
                "hmb",
                "HMB",
                "Lösin metabolitidir; kas hasarı ve yıkımının yüksek olduğu özel dönemlerde daha anlamlı olabilir.",
                "Kas protein yıkımını azaltma ve hasarlı kasın toparlanmasını destekleme yolları üzerinden çalışır.",
                "Yeni başlayanlar, uzun aradan dönenler, çok ağır bloklar veya enerji açığı yaşayan belirli kullanıcılar.",
                "Toparlanma ve kas hasarında karışık; iyi antrenmanlı gençlerde hipertrofi etkisi sınırlı.",
                "Günde toplam 3 g, genellikle 3 doza bölünür.",
                "Günlük; antrenman çevresine bölünebilir ancak düzenlilik daha önemlidir.",
                "Kalsiyum HMB veya HMB serbest asit; üstünlük kesin değildir.",
                "Koşula bağlı küçük fayda; kreatin ve yeterli protein kadar temel değildir.",
                "Tipik kısa dönem dozlarda iyi tolere edilir; uzun dönem veri daha sınırlıdır.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; ISSN HMB pozisyon bildirisi."
            ),
            item(
                "omega3",
                "Omega-3 (EPA + DHA)",
                "Düşük balık tüketiminde EPA ve DHA alımını tamamlar; genel sağlık etkileri hedefe göre değişir.",
                "Hücre zarları, inflamasyon sinyalleri ve kardiyovasküler işlevlerde rol alan EPA/DHA sağlar.",
                "Haftada yağlı balık tüketimi düşük olanlar veya sağlık profesyoneli tarafından belirli hedef için önerilen yetişkinler.",
                "Trigliserid düşürmede güçlü; genel sağlıklı kişilerde diğer sonuçlar daha koşula bağlıdır. Hipertrofi etkisi net değildir.",
                "Etikette balık yağı toplamı değil EPA+DHA toplamı değerlendirilir. Genel ürünlerde 500–1000 mg/gün EPA+DHA sık görülür; yüksek tedavi dozları doktorla planlanır.",
                "Yağ içeren bir öğünle almak emilimi ve toleransı artırabilir.",
                "EPA+DHA miktarı açık, oksidasyon ve ağır metal testleri yapılmış balık yağı veya alg yağı.",
                "Balık tüketimi düşükse beslenme açığını kapatır; doğrudan hızlı kas veya yağ kaybı beklenmemelidir.",
                "Kan sulandırıcılarla ve yüksek dozlarda kanama riski değerlendirilmelidir. Reflü ve balık kokulu geğirme yapabilir.",
                "NIH ODS Omega-3 Yağ Asitleri sağlık profesyoneli bilgi notu."
            ),
            item(
                "tart_cherry",
                "Tart Cherry / Vişne Ekstresi",
                "Yoğun egzersiz sonrası ağrı ve toparlanma göstergelerine küçük destek sağlayabilir.",
                "Polifenoller üzerinden oksidatif stres ve inflamasyon yanıtlarını etkileyebilir.",
                "Turnuva, yüksek hacimli blok veya kısa süreli yoğun toparlanma ihtiyacı olan sporcular.",
                "Kas ağrısı ve toparlanmada karışık fakat bazı olumlu sonuçlar; performans artışı için yetersiz kanıt.",
                "Ürüne göre yaklaşık 30–60 ml konsantre veya 480–1000 mg standardize ekstrakt; ürün eşdeğerliği değişir.",
                "Yoğun egzersizden birkaç gün önce başlayıp 2–3 gün sonrasına kadar dönemsel kullanılabilir.",
                "Montmorency gibi kaynağı ve polifenol standardizasyonu belirtilmiş ürün.",
                "Ağrı hissinde küçük azalma olabilir; temel toparlanma olan uyku ve beslenmenin yerini tutmaz.",
                "Şeker içeren konsantrelerde kalori; kan şekeri veya ilaç kullananlarda ürün içeriğine dikkat.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; tart cherry toparlanma çalışmaları."
            ),
            item(
                "glutamine",
                "Glutamin",
                "Bağırsak ve bağışıklık hücreleri için önemli amino asittir; sağlıklı sporcuda kas kazanımı etkisi zayıftır.",
                "Azot taşınması ve hızlı bölünen hücrelerin enerji metabolizmasında rol alır.",
                "Belirli klinik durumlar uzman gözetiminde değerlendirilir; genel hipertrofi kullanıcısı için öncelikli değildir.",
                "Sağlıklı ağırlık antrenmanı yapanlarda güç, kas ve vücut kompozisyonu için düşük kanıt.",
                "Kas kazanımı için kanıta dayalı standart doz yoktur; ürünlerde 5–10 g yaygındır.",
                "Zamanlama önemli değildir.",
                "Sade L-glutamin; fakat rutin kas amacıyla öneri oluşturmaz.",
                "Kas büyümesi veya toparlanmada belirgin fark beklenmemelidir.",
                "Karaciğer, böbrek hastalığı veya kanser tedavisinde profesyonel görüş olmadan kullanılmamalıdır.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu."
            ),
            item(
                "vitamin_d",
                "D Vitamini",
                "Kemik, kas ve bağışıklık işlevleri için gereklidir; en anlamlı kullanım düşük kan düzeyini düzeltmektir.",
                "Kalsiyum emilimi, kemik mineralizasyonu ve birçok hücresel süreçte rol alır.",
                "Düşük güneş maruziyeti, koyu ten, emilim sorunu veya ölçülmüş düşük 25(OH)D düzeyi olan kişiler.",
                "Eksikliği düzeltmek için güçlü; yeterli düzeyi olan kişide performans veya sağlık için ekstra yüksek doz faydası gösterilmemiştir.",
                "Yetişkin günlük gereksinimi çoğunlukla 600–800 IU'dur. Supplement ve tedavi dozu kan düzeyi ve profesyonel değerlendirmeye göre belirlenir; yetişkin üst sınırı genellikle 4000 IU/gündür.",
                "Yağ içeren öğünle alınabilir. Günün saatinden çok düzenlilik önemlidir.",
                "D3 (kolekalsiferol) yaygın tercihtir; D2 de kullanılabilir. Doz etikette IU veya mikrogram olarak açık olmalıdır.",
                "Eksiklik varsa belirgin yarar; yeterli düzeyde fazlası daha iyi değildir.",
                "Yüksek dozlar hiperkalsemi, böbrek taşı ve ritim sorunlarına yol açabilir. Tahlilsiz yüksek doz kullanılmamalıdır.",
                "NIH ODS D Vitamini sağlık profesyoneli bilgi notu."
            ),
            item(
                "vitamin_b12",
                "Vitamin B12",
                "Sinir sistemi ve kırmızı kan hücresi üretimi için gereklidir; vegan beslenmede kritik olabilir.",
                "DNA sentezi, nörolojik işlev ve normal kan hücresi üretiminde rol alır.",
                "Veganlar, bazı vejetaryenler, ileri yaş, mide-bağırsak emilim sorunu veya metformin/asit baskılayıcı kullananlar.",
                "Eksikliği önleme ve düzeltmede güçlü; yeterli düzeyde enerji artırıcı değildir.",
                "Yetişkin günlük gereksinimi 2.4 mikrogramdır. Oral supplement dozları emilim sınırlı olduğu için daha yüksek olabilir; koruma ve tedavi dozu kişiye göre değişir.",
                "Günün herhangi bir saatinde; düzenli kullanım önemlidir.",
                "Siyanokobalamin iyi çalışılmış ve stabil; metilkobalamin de kullanılabilir. Asıl önemli olan yeterli doz ve düzenliliktir.",
                "Eksiklik belirtileri ve kan değerleri düzelebilir; eksiklik yoksa ekstra enerji beklenmemelidir.",
                "Nörolojik belirti veya anemi şüphesinde yalnız supplement almak yerine tıbbi değerlendirme gerekir.",
                "NIH ODS Vitamin B12 sağlık profesyoneli bilgi notu."
            ),
            item(
                "magnesium",
                "Magnezyum",
                "Kas-sinir işlevi ve enerji metabolizmasında görev alır; düşük alımda daha anlamlıdır.",
                "Yüzlerce enzimin çalışmasına, kas kasılması-gevşemesi ve sinir iletimine katkı sağlar.",
                "Beslenme alımı düşük, laboratuvarla eksiklik riski gösterilen veya belirli klinik ihtiyaçları olan yetişkinler.",
                "Eksikliği düzeltmede güçlü; sağlıklı ve yeterli alımı olan sporcuda performans/uyku etkisi daha sınırlıdır.",
                "Supplementte genellikle 100–200 mg elemental magnezyumla başlanır. Sadece supplementlerden gelen yetişkin üst sınırı ishal riski nedeniyle 350 mg/gündür; gıdadaki magnezyum bu sınıra dahil değildir.",
                "Mide toleransına göre öğünle veya akşam. Saatin özel üstünlüğü gösterilmemiştir.",
                "Magnezyum bisglisinat/glisinat iyi tolere edilebilir; sitrat kabızlığa yardımcı olabilir. Etikette elemental magnezyuma bakılır.",
                "Eksiklik varsa kramp veya genel iyilik halinde düzelme olabilir; herkeste uyku ilacı gibi çalışmaz.",
                "İshal yapabilir. Böbrek yetmezliğinde birikme riski vardır. Antibiyotik ve tiroid ilaçlarından birkaç saat ayrı alınmalıdır.",
                "NIH ODS Magnezyum sağlık profesyoneli bilgi notu.",
                "Toplam günlük gereksinim yaşa göre değişir; yetişkin erkeklerde yaklaşık 400–420 mg, kadınlarda 310–320 mg'dır."
            ),
            item(
                "multivitamin",
                "Multivitamin",
                "Beslenmedeki küçük vitamin-mineral açıklarını kapatabilir; dengeli beslenmenin yerine geçmez.",
                "Birden fazla mikro besini tek üründe sağlar.",
                "Kalori kısıtlı, çok seçici, yoğun kısıtlamalı veya düzensiz beslenen kişiler.",
                "Eksiklik riskini azaltmada mantıklı; sağlıklı ve yeterli beslenen kişide yaşam süresi veya performans için büyük fayda gösterilmemiştir.",
                "Genellikle günde 1 porsiyon; çoğu bileşeni günlük değerin yaklaşık %100'ü civarında olan ürünler tercih edilir.",
                "Öğünle almak toleransı artırabilir.",
                "Megadoz içermeyen, içerikleri şeffaf ve üçüncü taraf testli ürün. Demir sadece ihtiyaç varsa bulunmalıdır.",
                "Küçük açıkları kapatabilir; enerjiyi veya bağışıklığı anında yükseltmez.",
                "A, D, E, K vitaminleri ve bazı mineraller yüksek dozda birikebilir. Diğer supplementlerle toplam doz kontrol edilmelidir.",
                "NIH ODS vitamin-mineral bilgi notları ve multivitamin araştırmaları."
            ),
            item(
                "probiotic",
                "Probiyotik",
                "Canlı mikroorganizma supplementidir; etki ürün türünden çok belirli suşa ve hedeflenen duruma bağlıdır.",
                "Bazı suşlar bağırsak mikrobiyotası, ishal, şişkinlik veya belirli sindirim durumları üzerinde etkili olabilir.",
                "Belirli şikayeti için kanıtlı suş önerilmiş kişiler; rastgele genel sağlık ürünü arayanlarda sonuç belirsizdir.",
                "Suş ve hastalık/şikayet özelinde değişir; tüm probiyotikler birbirinin yerine geçmez.",
                "Evrensel CFU veya doz yoktur. Ürün, kanıtlı tam suş adı ve son kullanma tarihindeki canlı miktarıyla seçilmelidir.",
                "Ürün talimatına göre; bazıları yemekle, bazıları aç alınır.",
                "Cins, tür ve suş kodu açıkça yazan; saklama koşulları belirtilen ürün.",
                "Doğru suş doğru durumda fayda sağlayabilir; 'daha fazla CFU her zaman daha iyi' değildir.",
                "Bağışıklığı ciddi baskılanmış veya ağır hastalarda enfeksiyon riski nedeniyle doktor önerisi gerekir.",
                "Suş bazlı klinik kılavuzlar ve probiyotik sistematik derlemeleri."
            ),
            item(
                "electrolytes",
                "Elektrolit Karışımı",
                "Uzun, sıcak veya çok terlemeli egzersizde özellikle sodyum ve sıvı kaybını yerine koyar.",
                "Sodyum başta olmak üzere terle kaybedilen mineralleri ve sıvı tutulumunu destekler.",
                "60–90 dakikadan uzun egzersiz yapan, sıcak ortamda çalışan veya çok tuzlu terleyen kişiler.",
                "Uygun koşullarda güçlü fizyolojik gerekçe; kısa ve serin antrenmanlarda çoğunlukla su ve normal beslenme yeterlidir.",
                "Başlangıç noktası olarak uzun/sıcak egzersizde saatte yaklaşık 300–600 mg sodyum; yoğun terleyenlerde ihtiyaç daha yüksek olabilir.",
                "Egzersiz öncesi hidrasyonla başlayıp egzersiz sırasında bölünmüş kullanım.",
                "Sodyum miktarı açık, şeker ve diğer mineralleri ihtiyaca uygun ürün.",
                "Doğru senaryoda performans ve baş ağrısı/kramp riskine yardımcı olabilir; kısa antrenmanda fark beklenmez.",
                "Hipertansiyon, böbrek veya kalp hastalığında sodyum planı profesyonelle yapılmalıdır. Aşırı yalnız su tüketimi de hiponatremi riski taşır.",
                "NIH ODS Egzersiz ve Atletik Performans bilgi notu; spor hidrasyon konsensusları."
            ),
            item(
                "zinc",
                "Çinko",
                "Bağışıklık, protein sentezi ve birçok enzimin işlevi için gereklidir; eksiklik yoksa yüksek doz fayda sağlamaz.",
                "Bağışıklık, yara iyileşmesi, DNA/protein sentezi ve normal hormon işlevlerinde rol alır.",
                "Düşük alım, emilim sorunu veya laboratuvar/klinik bulguyla eksiklik riski olan kişiler.",
                "Eksikliği düzeltmede güçlü; sağlıklı kişide testosteron veya bağışıklığı normalin üstüne çıkarma kanıtı zayıf.",
                "Günlük gereksinim erkeklerde yaklaşık 11 mg, kadınlarda 8 mg'dır. Supplementte 10–15 mg sık görülür; yetişkin üst sınırı 40 mg/gündür.",
                "Mide bulantısını azaltmak için öğünle; antibiyotiklerden ayrı alınmalıdır.",
                "Çinko glukonat, sitrat veya pikolinat; asıl önemli olan elemental çinko dozu.",
                "Eksiklik düzelirse yarar görülür; fazlası testosteronu artırmaz.",
                "Uzun süre yüksek doz bakır eksikliği, anemi ve nörolojik sorun yapabilir.",
                "NIH ODS Çinko sağlık profesyoneli bilgi notu.",
                "Günlük gereksinim erkeklerde kadınlardan biraz yüksektir; gebelik ve emzirmede ihtiyaç değişir."
            ),
            item(
                "calcium",
                "Kalsiyum",
                "Kemik ve kas fonksiyonu için gereklidir; supplement yalnız beslenme açığını tamamlamak için düşünülmelidir.",
                "Kemik mineral yapısı, kas kasılması, sinir iletimi ve hücresel sinyallerde görev alır.",
                "Süt/yoğurt veya kalsiyumdan zengin alternatifleri az tüketen, ölçülmüş düşük alımı olan kişiler.",
                "Yetersiz alımı düzeltmede güçlü; yeterli alım varken fazladan supplementin yararı sınırlıdır.",
                "Toplam günlük hedef çoğu yetişkinde yaklaşık 1000 mg, bazı ileri yaş gruplarında 1200 mg'dır. Supplement gerekiyorsa tek seferde 500 mg veya daha az daha iyi emilir.",
                "Kalsiyum karbonat öğünle; sitrat yemek bağımsız alınabilir. Dozlar gün içine bölünebilir.",
                "Mide asidi düşük veya asit baskılayıcı kullananlarda kalsiyum sitrat; diğerlerinde karbonat ekonomik olabilir.",
                "Beslenme açığını kapatır; kas gelişimini hızlandırmaz.",
                "Kabızlık ve böbrek taşı riskini artırabilir. Demir ve tiroid ilaçlarından ayrı alınmalıdır.",
                "NIH ODS Kalsiyum sağlık profesyoneli bilgi notu.",
                "İhtiyaç yaşa ve yaşam dönemine göre değişir; menopoz sonrası kadınlarda hedef daha yüksek olabilir."
            ),
            item(
                "iron",
                "Demir",
                "Oksijen taşıma ve enerji metabolizması için gereklidir; eksiklik yokken kullanılması risklidir.",
                "Hemoglobin ve miyoglobinin parçasıdır; dokulara oksijen taşınmasını destekler.",
                "Tahlille düşük ferritin/demir eksikliği belirlenenler, yoğun adet kanaması olanlar, gebeler veya sık kan bağışlayanlar — sağlık profesyoneli gözetiminde.",
                "Demir eksikliği anemisinde performans ve sağlık için güçlü; eksiklik olmayan kişide performans artırmaz.",
                "Kendi kendine tedavi dozu önerilmez. Günlük gereksinim yetişkin erkeklerde 8 mg, premenopozal kadınlarda 18 mg, gebelikte 27 mg'dır; tedavi dozu farklıdır.",
                "Doktor planına göre. Kalsiyum, çay/kahve ve bazı ilaçlardan ayrı alınması gerekebilir.",
                "Tanıya göre ferroz sülfat, glukonat veya farklı formlar; etikette elemental demir miktarı esas alınır.",
                "Eksiklik varsa yorgunluk ve performans düzelebilir; eksiklik yoksa yarar yerine zarar riski vardır.",
                "Bulantı, kabızlık ve karın ağrısı yaygındır. Fazlası toksiktir ve çocuklar için özellikle tehlikelidir. Hemokromatozda kullanılmaz.",
                "NIH ODS Demir sağlık profesyoneli bilgi notu.",
                "Menstrüasyon nedeniyle premenopozal kadınların gereksinimi erkeklerden yüksektir; gebelikte daha da artar."
            ),
            item(
                "detox_blends",
                "Detox / Greens / Bağışıklık Karışımları",
                "Çok sayıda düşük doz bileşeni tek üründe sunar; iddiaları çoğunlukla içerik dozlarından daha büyüktür.",
                "Antioksidan, sindirim, bağışıklık veya detoks gibi geniş iddialar kullanır; vücudun karaciğer ve böbrek detoks sistemlerinin yerini almaz.",
                "Çoğu sağlıklı kullanıcı için gerekli değildir.",
                "Ürünler birbirinden çok farklıdır; genel sağlık, enerji veya hastalıktan korunma için güçlü ortak kanıt yoktur.",
                "Standart ve kanıta dayalı doz yoktur.",
                "Özel zamanlama yoktur.",
                "Tek bir eksiklik varsa o besinin şeffaf dozlu tekli formu daha mantıklıdır.",
                "Sebze-meyve tüketiminin ve dengeli beslenmenin yerini tutmaz.",
                "Bitkisel etkileşimler, yüksek vitamin dozları, ağır metal veya etikette olmayan içerik riski olabilir.",
                "NIH ODS supplement güvenliği ve içerik değerlendirmeleri."
            )
        ).associateBy { it.id }
    }

    private fun tierColor(tier: Tier): Int {
        return when (tier) {
            Tier.S -> Color.parseColor("#FFD54A")
            Tier.A -> Color.parseColor("#66BB6A")
            Tier.B -> Color.parseColor("#42A5F5")
            Tier.C -> Color.parseColor("#FF8A65")
        }
    }

    private fun appAccentColor(): Int {
        return Color.parseColor(if (isDarkMode) "#FFD54A" else "#F5B800")
    }

    private fun View.addBounceEffect() {
        setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start()
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> view.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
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
