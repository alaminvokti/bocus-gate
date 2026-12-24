package com.bocusgate.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.bocusgate.app.R
import com.bocusgate.app.data.AppInfoProvider
import com.bocusgate.app.data.PermissionHelper
import com.bocusgate.app.data.UsageTracker

class BlockOverlayManager(
    private val context: Context,
    private val onLeavingBlockedTarget: () -> Unit
) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var overlayView: View? = null
    private var headlineView: TextView? = null
    private var subtitleView: TextView? = null
    private var remainingTextView: TextView? = null
    private var progressTextView: TextView? = null
    private var progressBarView: ProgressBar? = null
    private var studyButtonsContainer: LinearLayout? = null
    private var renderedStudyPackages: Set<String> = emptySet()

    val isShowing: Boolean
        get() = overlayView != null

    fun showOrUpdate(
        targetLabel: String,
        isWebsite: Boolean,
        studyMillis: Long,
        goalMillis: Long,
        studyPackages: Set<String>
    ) {
        if (!PermissionHelper.hasOverlayPermission(context)) {
            hide()
            return
        }

        if (overlayView == null) {
            createAndAttachOverlay(targetLabel, isWebsite, studyMillis, goalMillis, studyPackages)
        } else {
            updateContent(targetLabel, isWebsite, studyMillis, goalMillis, studyPackages)
        }
    }

    fun hide() {
        val view = overlayView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
            // Already detached
        } finally {
            overlayView = null
            headlineView = null
            subtitleView = null
            remainingTextView = null
            progressTextView = null
            progressBarView = null
            studyButtonsContainer = null
            renderedStudyPackages = emptySet()
        }
    }

    private fun createAndAttachOverlay(
        targetLabel: String,
        isWebsite: Boolean,
        studyMillis: Long,
        goalMillis: Long,
        studyPackages: Set<String>
    ) {
        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#F5F7F7F7"))
            isFocusable = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    onLeavingBlockedTarget()
                    hide()
                    AppInfoProvider.goHome(context)
                    true
                } else {
                    false
                }
            }
        }

        val scroll = ScrollView(context).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }

        val outerColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(58), dp(22), dp(46))
        }

        // Tactile Duolingo-style card with chunky bottom lip
        val cardLip = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(26).toFloat()
                setColor(Color.parseColor("#D8D8D8"))
            }
            setPadding(0, 0, 0, dp(6))
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(26), dp(24), dp(24))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(26).toFloat()
                setColor(Color.parseColor("#FFFFFF"))
                setStroke(dp(2), Color.parseColor("#E5E5E5"))
            }
        }

        // Playful chunky Ruby lock badge with lip
        val badgeLip = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#D92525"))
            }
            setPadding(0, 0, 0, dp(4))
        }
        val badgeFace = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FF4B4B"))
            }
        }
        val lockIcon = ImageView(context).apply {
            setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_stat_gate))
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        badgeFace.addView(lockIcon, FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER))
        badgeLip.addView(
            badgeFace,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        card.addView(badgeLip, LinearLayout.LayoutParams(dp(74), dp(78)))

        // Pill badge
        val pill = TextView(context).apply {
            text = "QUEST LOCKED"
            setTextColor(Color.parseColor("#EA2B2B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
            setPadding(dp(14), dp(5), dp(14), dp(5))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(Color.parseColor("#FFDFE0"))
                setStroke(dp(1), Color.parseColor("#FFB8BA"))
            }
        }
        card.addView(
            pill,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(16) }
        )

        // Headline
        val title = TextView(context).apply {
            setTextColor(Color.parseColor("#3C3C3C"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        headlineView = title
        card.addView(
            title,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        )

        val subtitle = TextView(context).apply {
            setTextColor(Color.parseColor("#777777"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
        }
        subtitleView = subtitle
        card.addView(
            subtitle,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )

        // Remaining time game box
        val timeBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#FFF8E6"))
                setStroke(dp(2), Color.parseColor("#FFE082"))
            }
        }

        val remainingLabel = TextView(context).apply {
            text = "FINISH YOUR DAILY QUEST"
            setTextColor(Color.parseColor("#B77900"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        timeBox.addView(remainingLabel)

        val remainingTv = TextView(context).apply {
            setTextColor(Color.parseColor("#FF9600"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        remainingTextView = remainingTv
        timeBox.addView(
            remainingTv,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        )

        val progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            val track = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(Color.parseColor("#E5E5E5"))
            }
            val fill = ClipDrawable(
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(999).toFloat()
                    setColor(Color.parseColor("#58CC02"))
                },
                Gravity.START,
                ClipDrawable.HORIZONTAL
            )
            progressDrawable = LayerDrawable(arrayOf(track, fill)).apply {
                setId(0, android.R.id.background)
                setId(1, android.R.id.progress)
            }
        }
        progressBarView = progressBar
        timeBox.addView(
            progressBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(14)).apply {
                topMargin = dp(12)
            }
        )

        val progressTv = TextView(context).apply {
            setTextColor(Color.parseColor("#6E6E6E"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        progressTextView = progressTv
        timeBox.addView(
            progressTv,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        )

        card.addView(
            timeBox,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18) }
        )

        // Study buttons container
        val buttonsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        studyButtonsContainer = buttonsContainer
        card.addView(
            buttonsContainer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18) }
        )

        // Go Home chunky outline button
        val homeLip = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#CFCFCF"))
            }
            setPadding(0, 0, 0, dp(4))
            setOnClickListener {
                onLeavingBlockedTarget()
                hide()
                AppInfoProvider.goHome(context)
            }
        }
        val homeBtn = TextView(context).apply {
            text = "GO HOME"
            setTextColor(Color.parseColor("#555555"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.06f
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(13), dp(16), dp(13))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#F7F7F7"))
                setStroke(dp(2), Color.parseColor("#E5E5E5"))
            }
        }
        homeLip.addView(
            homeBtn,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        card.addView(
            homeLip,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )

        val footer = TextView(context).apply {
            text = "Strict rule active • No skip allowed!"
            setTextColor(Color.parseColor("#999999"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        card.addView(
            footer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        )

        cardLip.addView(
            card,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        outerColumn.addView(
            cardLip,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        scroll.addView(
            outerColumn,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(
            scroll,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        try {
            windowManager.addView(root, params)
            overlayView = root
            updateContent(targetLabel, isWebsite, studyMillis, goalMillis, studyPackages)
        } catch (_: Exception) {
            overlayView = null
        }
    }

    private fun updateContent(
        targetLabel: String,
        isWebsite: Boolean,
        studyMillis: Long,
        goalMillis: Long,
        studyPackages: Set<String>
    ) {
        val remainingMillis = (goalMillis - studyMillis).coerceAtLeast(0L)
        val progress = if (goalMillis > 0L) {
            ((studyMillis.toDouble() / goalMillis.toDouble()) * 1000.0).toInt().coerceIn(0, 1000)
        } else {
            0
        }

        headlineView?.text = if (isWebsite) {
            "$targetLabel is blocked!"
        } else {
            "$targetLabel is locked!"
        }
        subtitleView?.text = "Complete your daily study Quest to unlock it."
        remainingTextView?.text = "${UsageTracker.formatDuration(remainingMillis)} left"
        progressBarView?.progress = progress
        progressTextView?.text =
            "${UsageTracker.formatDurationShort(studyMillis)} / ${UsageTracker.formatDurationShort(goalMillis)} studied"

        if (renderedStudyPackages != studyPackages) {
            rebuildStudyButtons(studyPackages)
            renderedStudyPackages = studyPackages
        }
    }

    private fun rebuildStudyButtons(studyPackages: Set<String>) {
        val container = studyButtonsContainer ?: return
        container.removeAllViews()

        val sortedApps = studyPackages
            .map { pkg -> pkg to AppInfoProvider.getAppLabel(context, pkg) }
            .sortedBy { it.second.lowercase() }
            .take(4)

        sortedApps.forEachIndexed { index, (pkg, label) ->
            val lipColor = if (index == 0) "#46A302" else "#1899D6"
            val faceColor = if (index == 0) "#58CC02" else "#1CB0F6"

            val btnLip = FrameLayout(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(16).toFloat()
                    setColor(Color.parseColor(lipColor))
                }
                setPadding(0, 0, 0, dp(4))
                setOnClickListener {
                    onLeavingBlockedTarget()
                    hide()
                    AppInfoProvider.launchApp(context, pkg)
                }
            }

            val btnFace = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(16).toFloat()
                    setColor(Color.parseColor(faceColor))
                }
            }

            val icon = AppInfoProvider.getAppIcon(context, pkg)
            if (icon != null) {
                val iv = ImageView(context).apply {
                    setImageDrawable(icon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                btnFace.addView(
                    iv,
                    LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(10) }
                )
            }

            val tv = TextView(context).apply {
                text = "OPEN ${label.uppercase()}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.04f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            btnFace.addView(tv)

            btnLip.addView(
                btnFace,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )

            container.addView(
                btnLip,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index > 0) topMargin = dp(8)
                }
            )
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }
}
