package com.cmaster.livesubtitles.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.DisplayMode
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.data.SessionState
import com.cmaster.livesubtitles.data.SettingsRepository
import com.cmaster.livesubtitles.data.SubtitleAlign
import com.cmaster.livesubtitles.data.SubtitleColorPreset
import com.cmaster.livesubtitles.data.SubtitleEntry
import com.cmaster.livesubtitles.data.SubtitleFont
import com.cmaster.livesubtitles.data.SubtitleLayout
import kotlin.math.roundToInt

/**
 * Manages the system-wide floating subtitle overlay rendered over any app
 * (YouTube, Netflix-free videos, browsers, games, lectures) using WindowManager.
 */
class OverlayManager(
    private val context: Context,
    private val onStopRequested: () -> Unit,
    private val onToggleTapThrough: () -> Unit,
    private val onCycleDisplayMode: () -> Unit,
    private val onCycleWidth: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var rootView: LinearLayout? = null
    private var headerBar: LinearLayout? = null
    private var badgeView: TextView? = null
    private var modeChip: TextView? = null
    private var contentContainer: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isAttached = false

    private var lastSettings: CmasterSettings = SettingsRepository.settings.value
    private var lastState: SessionState = SessionState()

    fun show() {
        mainHandler.post {
            if (!Settings.canDrawOverlays(context)) return@post
            if (!isAttached) {
                buildAndAttach()
            } else {
                rootView?.visibility = View.VISIBLE
            }
            render(lastState, lastSettings)
        }
    }

    fun hide() {
        mainHandler.post {
            rootView?.visibility = View.GONE
        }
    }

    fun remove() {
        mainHandler.post {
            if (isAttached && rootView != null) {
                runCatching { windowManager.removeView(rootView) }
            }
            rootView = null
            headerBar = null
            contentContainer = null
            badgeView = null
            modeChip = null
            layoutParams = null
            isAttached = false
        }
    }

    fun update(state: SessionState, settings: CmasterSettings) {
        lastState = state
        lastSettings = settings
        mainHandler.post {
            if (!state.isOverlayVisible) {
                rootView?.visibility = View.GONE
                return@post
            }
            if (!isAttached) {
                if (Settings.canDrawOverlays(context) && state.isRunning) {
                    buildAndAttach()
                } else {
                    return@post
                }
            }
            rootView?.visibility = View.VISIBLE
            applyWindowFlags(settings)
            render(state, settings)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildAndAttach() {
        val s = lastSettings
        val dm = context.resources.displayMetrics
        val widthPx = dpToPx(s.overlayWidthDp).coerceAtMost(dm.widthPixels - dpToPx(16))

        val lp = WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            buildFlags(s.tapThrough),
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = s.overlayX.coerceIn(0, (dm.widthPixels - widthPx).coerceAtLeast(0))
            y = s.overlayY.coerceIn(0, (dm.heightPixels - dpToPx(120)).coerceAtLeast(0))
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(10))
            background = createCardBackground(s.bgOpacity, s.tapThrough)
        }

        // Compact header toolbar (hidden when tap-through is active)
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dpToPx(6))
        }

        val badge = TextView(context).apply {
            text = "CM · Auto → EN"
            setTextColor(Color.parseColor("#93C5FD"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        badgeView = badge

        val modeBtn = makeChipButton(s.displayMode.label.take(4)) { onCycleDisplayMode() }
        modeChip = modeBtn
        val sizeBtn = makeChipButton("↔") { onCycleWidth() }
        val lockBtn = makeChipButton("\uD83D\uDD13") { onToggleTapThrough() }
        val closeBtn = makeChipButton("✕") { onStopRequested() }.apply {
            setTextColor(Color.parseColor("#FCA5A5"))
        }

        header.addView(badge)
        header.addView(modeBtn)
        header.addView(spacer(4))
        header.addView(sizeBtn)
        header.addView(spacer(4))
        header.addView(lockBtn)
        header.addView(spacer(4))
        header.addView(closeBtn)
        headerBar = header

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        contentContainer = content

        container.addView(header)
        container.addView(content)

        // Drag anywhere on the overlay when tap-through is OFF
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            if (lastSettings.tapThrough) return@setOnTouchListener false
            val curLp = layoutParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = curLp.x
                    startY = curLp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).roundToInt()
                    val dy = (event.rawY - touchY).roundToInt()
                    if (kotlin.math.abs(dx) > 4 || kotlin.math.abs(dy) > 4) moved = true
                    val maxW = (dm.widthPixels - curLp.width).coerceAtLeast(0)
                    val maxH = (dm.heightPixels - dpToPx(80)).coerceAtLeast(0)
                    curLp.x = (startX + dx).coerceIn(0, maxW)
                    curLp.y = (startY + dy).coerceIn(0, maxH)
                    runCatching { windowManager.updateViewLayout(container, curLp) }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        SettingsRepository.update {
                            it.copy(overlayX = curLp.x, overlayY = curLp.y)
                        }
                    }
                    true
                }

                else -> false
            }
        }

        layoutParams = lp
        rootView = container
        runCatching {
            windowManager.addView(container, lp)
            isAttached = true
        }
    }

    private fun applyWindowFlags(settings: CmasterSettings) {
        val lp = layoutParams ?: return
        val rv = rootView ?: return
        val dm = context.resources.displayMetrics
        val targetWidth = dpToPx(settings.overlayWidthDp).coerceAtMost(dm.widthPixels - dpToPx(16))
        val targetFlags = buildFlags(settings.tapThrough)

        if (lp.flags != targetFlags || lp.width != targetWidth) {
            lp.flags = targetFlags
            lp.width = targetWidth
            val maxW = (dm.widthPixels - lp.width).coerceAtLeast(0)
            lp.x = lp.x.coerceIn(0, maxW)
            runCatching { windowManager.updateViewLayout(rv, lp) }
        }
        rv.background = createCardBackground(settings.bgOpacity, settings.tapThrough)
        headerBar?.visibility = if (settings.tapThrough) View.GONE else View.VISIBLE
    }

    private fun buildFlags(tapThrough: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (tapThrough) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return flags
    }

    private fun render(state: SessionState, s: CmasterSettings) {
        val content = contentContainer ?: return
        val srcLabel = if (s.sourceLangCode == "auto") {
            if (state.detectedSourceLang.isNotBlank()) state.detectedSourceLang.uppercase() else "AUTO"
        } else {
            s.sourceLangCode.substringBefore("-").uppercase()
        }
        val tgtLabel = Languages.byCode(s.targetLangCode).code.substringBefore("-").uppercase()
        badgeView?.text = "CM · $srcLabel → $tgtLabel"
        modeChip?.text = when (s.displayMode) {
            DisplayMode.BOTH -> "Both"
            DisplayMode.ORIGINAL -> "Orig"
            DisplayMode.TRANSLATION -> "Trans"
        }

        content.removeAllViews()

        val recent = state.entries.takeLast(4)
        val hasPartial = state.partialOriginal.isNotBlank() || state.partialTranslation.isNotBlank()

        if (recent.isEmpty() && !hasPartial) {
            val statusText = state.errorBanner ?: state.statusText.ifBlank { "Listening for speech…" }
            content.addView(
                makeSubtitleTextView(
                    text = statusText,
                    color = Color.parseColor("#CBD5E1"),
                    settings = s,
                    isBold = false,
                    maxLinesOverride = 2
                )
            )
            return
        }

        val itemsToShow = buildList {
            addAll(recent)
            if (hasPartial) {
                add(
                    SubtitleEntry(
                        originalText = state.partialOriginal,
                        translatedText = state.partialTranslation,
                        speakerId = recent.lastOrNull()?.speakerId ?: 1,
                        isFinal = false
                    )
                )
            }
        }

        val origColorDefault = parseColorSafe(s.originalColorHex, SubtitleColorPreset.WHITE.argb)
        val transColor = parseColorSafe(s.translationColorHex, SubtitleColorPreset.ORANGE.argb)

        when (s.subtitleLayout) {
            SubtitleLayout.BLOCKS -> {
                val origJoined = itemsToShow
                    .mapNotNull { entry ->
                        entry.originalText.trim().takeIf { it.isNotEmpty() }?.let { txt ->
                            if (s.showSpeaker && entry.isFinal) "S${entry.speakerId}: $txt" else txt
                        }
                    }
                    .joinToString(" ")
                val transJoined = itemsToShow
                    .mapNotNull { entry ->
                        entry.translatedText.trim().takeIf { it.isNotEmpty() }
                            ?: if (!entry.isFinal && entry.originalText.isNotBlank() && s.displayMode == DisplayMode.TRANSLATION) "…" else null
                    }
                    .joinToString(" ")

                val lastSpeaker = itemsToShow.lastOrNull()?.speakerId ?: 1
                val origColor = if (s.showSpeaker) {
                    SubtitleColorPreset.speakerColors[(lastSpeaker - 1).coerceIn(0, SubtitleColorPreset.speakerColors.lastIndex)]
                } else {
                    origColorDefault
                }

                if ((s.displayMode == DisplayMode.BOTH || s.displayMode == DisplayMode.ORIGINAL) && origJoined.isNotBlank()) {
                    content.addView(
                        makeSubtitleTextView(origJoined, origColor, s, isBold = false)
                    )
                }
                if (s.displayMode == DisplayMode.BOTH && origJoined.isNotBlank() && transJoined.isNotBlank()) {
                    content.addView(spacerV(4))
                }
                if ((s.displayMode == DisplayMode.BOTH || s.displayMode == DisplayMode.TRANSLATION) && transJoined.isNotBlank()) {
                    content.addView(
                        makeSubtitleTextView(transJoined, transColor, s, isBold = true)
                    )
                }
            }

            SubtitleLayout.BY_PHRASE -> {
                val pairs = itemsToShow.takeLast(2)
                pairs.forEachIndexed { idx, entry ->
                    val spColor = if (s.showSpeaker) {
                        SubtitleColorPreset.speakerColors[(entry.speakerId - 1).coerceIn(0, SubtitleColorPreset.speakerColors.lastIndex)]
                    } else {
                        origColorDefault
                    }
                    val prefix = if (s.showSpeaker) "S${entry.speakerId}: " else ""

                    if ((s.displayMode == DisplayMode.BOTH || s.displayMode == DisplayMode.ORIGINAL) && entry.originalText.isNotBlank()) {
                        content.addView(
                            makeSubtitleTextView(
                                text = prefix + entry.originalText.trim(),
                                color = spColor,
                                settings = s,
                                isBold = false,
                                maxLinesOverride = (s.maxLines / 2).coerceAtLeast(1)
                            )
                        )
                    }
                    val tr = entry.translatedText.trim()
                    if ((s.displayMode == DisplayMode.BOTH || s.displayMode == DisplayMode.TRANSLATION) && tr.isNotBlank()) {
                        content.addView(
                            makeSubtitleTextView(
                                text = tr,
                                color = transColor,
                                settings = s,
                                isBold = true,
                                maxLinesOverride = (s.maxLines / 2).coerceAtLeast(1)
                            )
                        )
                    }
                    if (idx < pairs.lastIndex) content.addView(spacerV(5))
                }
            }
        }
    }

    private fun makeSubtitleTextView(
        text: String,
        color: Int,
        settings: CmasterSettings,
        isBold: Boolean,
        maxLinesOverride: Int? = null
    ): TextView {
        val tf = resolveTypeface(settings.font, isBold)
        val lines = maxLinesOverride ?: settings.maxLines
        return TextView(context).apply {
            this.text = text
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, settings.fontSizePx.toFloat())
            typeface = tf
            gravity = if (settings.alignment == SubtitleAlign.CENTER) Gravity.CENTER_HORIZONTAL else Gravity.START
            maxLines = lines
            ellipsize = TextUtils.TruncateAt.START
            setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0))
            setLineSpacing(dpToPx(1).toFloat(), 1.08f)
        }
    }

    private fun resolveTypeface(font: SubtitleFont, bold: Boolean): Typeface {
        val base = when (font) {
            SubtitleFont.SYSTEM -> Typeface.DEFAULT
            SubtitleFont.SANS_SERIF -> Typeface.SANS_SERIF
            SubtitleFont.SERIF -> Typeface.SERIF
            SubtitleFont.MONOSPACE -> Typeface.MONOSPACE
        }
        return if (bold) Typeface.create(base, Typeface.BOLD) else base
    }

    private fun createCardBackground(opacityPercent: Int, tapThrough: Boolean): GradientDrawable {
        val alpha = ((opacityPercent.coerceIn(0, 100) / 100f) * 240).roundToInt()
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(14).toFloat()
            setColor(Color.argb(alpha, 12, 16, 30))
            if (!tapThrough && alpha > 20) {
                setStroke(dpToPx(1), Color.argb(120, 96, 165, 250))
            }
        }
    }

    private fun makeChipButton(label: String, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dpToPx(7), dpToPx(2), dpToPx(7), dpToPx(2))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(8).toFloat()
                setColor(Color.argb(130, 30, 41, 70))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun spacer(dp: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(dpToPx(dp), 1)
    }

    private fun spacerV(dp: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(1, dpToPx(dp))
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * context.resources.displayMetrics.density).roundToInt()
    }

    private fun parseColorSafe(hex: String, fallback: Int): Int {
        return runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
    }
}
