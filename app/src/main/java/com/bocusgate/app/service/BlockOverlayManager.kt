package com.bocusgate.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.ClipDrawable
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
    private val onLeavingBlockedApp: () -> Unit
) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var overlayView: View? = null
    private var blockedTitleView: TextView? = null
    private var remainingTextView: TextView? = null
    private var progressTextView: TextView? = null
    private var progressBarView: ProgressBar? = null
    private var studyButtonsContainer: LinearLayout? = null
    private var renderedStudyPackages: Set<String> = emptySet()

    val isShowing: Boolean
        get() = overlayView != null

    fun showOrUpdate(
        blockedPackage: String,
        studyMillis: Long,
        goalMillis: Long,
        studyPackages: Set<String>
    ) {
        if (!PermissionHelper.hasOverlayPermission(context)) {
            hide()
            return
        }

        if (overlayView == null) {
            createAndAttachOverlay(blockedPackage, studyMillis, goalMillis, studyPackages)
        } else {
            updateContent(blockedPackage, studyMillis, goalMillis, studyPackages)
        }
    }

    fun hide() {
        val view = overlayView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
            // Already removed or window detached
        } finally {
            overlayView = null
            blockedTitleView = null
            remainingTextView = null
            progressTextView = null
            progressBarView = null
            studyButtonsContainer = null
            renderedStudyPackages = emptySet()
        }
    }

    private fun createAndAttachOverlay(
        blockedPackage: String,
        studyMillis: Long,
        goalMillis: Long,
        studyPackages: Set<String>
    ) {
        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#F50A0F1A"))
            isFocusable = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    onLeavingBlockedApp()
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
            setPadding(dp(22), dp(56), dp(22), dp(44))
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(28), dp(24), dp(24))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#131B2E"))
                setStroke(dp(1), Color.parseColor("#2A3550"))
            }
        }

        // Lock badge
        val badgeFrame = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#26F43F5E"))
                setStroke(dp(1), Color.parseColor("#59F43F5E"))
            }
        }
        val shieldIcon = ImageView(context).apply {
            setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_stat_gate))
            setColorFilter(Color.parseColor("#FB7185"))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        badgeFrame.addView(
            shieldIcon,
            FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER)
        )
        card.addView(badgeFrame, LinearLayout.LayoutParams(dp(72), dp(72)))

        // Strict lock pill
        val pill = TextView(context).apply {
            text = "STRICT LOCK ACTIVE"
            setTextColor(Color.parseColor("#FDA4AF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(Color.parseColor("#22F43F5E"))
            }
        }
        card.addView(
            pill,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18) }
        )

        // Headline
        val title = TextView(context).apply {
            text = "Bocus Gate Locked"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        card.addView(
            title,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        )

        // Blocked app subtitle
        val blockedTv = TextView(context).apply {
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
        }
        blockedTitleView = blockedTv
        card.addView(
            blockedTv,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )

        // Remaining time box
        val timeBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#0D1524"))
                setStroke(dp(1), Color.parseColor("#1E293B"))
            }
        }

        val remainingLabel = TextView(context).apply {
            text = "STUDY TIME REMAINING"
            setTextColor(Color.parseColor("#64748B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        timeBox.addView(remainingLabel)

        val remainingTv = TextView(context).apply {
            setTextColor(Color.parseColor("#F59E0B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f)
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
                setColor(Color.parseColor("#1E293B"))
            }
            val fill = ClipDrawable(
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(999).toFloat()
                    setColor(Color.parseColor("#10B981"))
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
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)).apply {
                topMargin = dp(12)
            }
        )

        val progressTv = TextView(context).apply {
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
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
            ).apply { topMargin = dp(20) }
        )

        // Study apps action buttons
        val buttonsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        studyButtonsContainer = buttonsContainer
        card.addView(
            buttonsContainer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(20) }
        )

        // Go Home button (no skip/bypass!)
        val homeBtn = TextView(context).apply {
            text = "Go Home"
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#1C2740"))
                setStroke(dp(1), Color.parseColor("#334155"))
            }
            setOnClickListener {
                onLeavingBlockedApp()
                hide()
                AppInfoProvider.goHome(context)
            }
        }
        card.addView(
            homeBtn,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )

        // Strict reminder footer
        val footer = TextView(context).apply {
            text = "No skip allowed. Complete your study goal to unlock."
            setTextColor(Color.parseColor("#64748B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
        }
        card.addView(
            footer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(16) }
        )

        outerColumn.addView(
            card,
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
            updateContent(blockedPackage, studyMillis, goalMillis, studyPackages)
        } catch (_: Exception) {
            overlayView = null
        }
    }

    private fun updateContent(
        blockedPackage: String,
        studyMillis: Long,
        goalMillis: Long,
        studyPackages: Set<String>
    ) {
        val blockedName = AppInfoProvider.getAppLabel(context, blockedPackage)
        val remainingMillis = (goalMillis - studyMillis).coerceAtLeast(0L)
        val progress = if (goalMillis > 0L) {
            ((studyMillis.toDouble() / goalMillis.toDouble()) * 1000.0).toInt().coerceIn(0, 1000)
        } else {
            0
        }

        blockedTitleView?.text = "$blockedName is locked until you finish studying."
        remainingTextView?.text = "${UsageTracker.formatDuration(remainingMillis)} left"
        progressBarView?.progress = progress
        progressTextView?.text =
            "${UsageTracker.formatDurationShort(studyMillis)} completed of ${UsageTracker.formatDurationShort(goalMillis)}"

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
            val btn = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(13), dp(16), dp(13))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(14).toFloat()
                    setColor(
                        if (index == 0) Color.parseColor("#10B981")
                        else Color.parseColor("#16322B")
                    )
                    if (index > 0) {
                        setStroke(dp(1), Color.parseColor("#1F6F56"))
                    }
                }
                setOnClickListener {
                    onLeavingBlockedApp()
                    hide()
                    AppInfoProvider.launchApp(context, pkg)
                }
            }

            val icon = AppInfoProvider.getAppIcon(context, pkg)
            if (icon != null) {
                val iv = ImageView(context).apply {
                    setImageDrawable(icon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                btn.addView(
                    iv,
                    LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(10) }
                )
            }

            val tv = TextView(context).apply {
                text = "Open $label"
                setTextColor(
                    if (index == 0) Color.parseColor("#041F16")
                    else Color.parseColor("#6EE7B7")
                )
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            btn.addView(tv)

            container.addView(
                btn,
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
