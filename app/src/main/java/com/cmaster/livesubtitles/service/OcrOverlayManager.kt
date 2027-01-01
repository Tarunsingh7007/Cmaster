package com.cmaster.livesubtitles.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.DisplayMode
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.data.OcrRegion
import com.cmaster.livesubtitles.data.SessionState
import com.cmaster.livesubtitles.data.SettingsRepository
import com.cmaster.livesubtitles.data.SubtitleAlign
import com.cmaster.livesubtitles.data.SubtitleColorPreset
import com.cmaster.livesubtitles.data.SubtitleFont
import com.cmaster.livesubtitles.data.SubtitleLayout
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Manages:
 * 1. Resizable rolling dual-subtitle overlay (drag move, bottom-right ◢ drag resize, tap-through)
 * 2. Directly MOVABLE & RESIZABLE dashed cyan OCR capture box (pixel-aligned using rawX/rawY
 *    + LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES + FLAG_LAYOUT_NO_LIMITS so it matches
 *    ImageReader pixel coordinates EXACTLY with zero status-bar offset!)
 * 3. Interactive full-screen drag-to-select subtitle box picker
 */
class OcrOverlayManager(
    private val context: Context,
    private val onStopRequested: () -> Unit,
    private val onToggleTapThrough: () -> Unit,
    private val onCycleDisplayMode: () -> Unit,
    private val onCycleWidth: () -> Unit,
    private val onRegionSelected: (OcrRegion, Boolean) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var rootFrame: FrameLayout? = null
    private var headerBar: LinearLayout? = null
    private var badgeView: TextView? = null
    private var modeChip: TextView? = null
    private var lockChip: TextView? = null
    private var resizeHandle: TextView? = null
    private var contentContainer: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isAttached = false

    // Directly movable & resizable OCR watch box
    private var outlineFrame: FrameLayout? = null
    private var outlineLp: WindowManager.LayoutParams? = null
    private var outlineGrip: TextView? = null
    private var outlineTag: TextView? = null
    private var pickerView: View? = null

    private var lastSettings: CmasterSettings = SettingsRepository.settings.value
    private var lastState: SessionState = SessionState()

    fun isLandscape(): Boolean {
        return context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    fun getRealScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            dm.widthPixels to dm.heightPixels
        }
    }

    /** Ensure overlay windows share exact (0,0) top-left origin with MediaProjection/ImageReader! */
    private fun applyEdgeToEdge(lp: WindowManager.LayoutParams) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        lp.flags = lp.flags or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
    }

    fun show() {
        mainHandler.post {
            if (!Settings.canDrawOverlays(context)) return@post
            if (!isAttached) buildAndAttach() else rootFrame?.visibility = View.VISIBLE
            updateOutline(lastState, lastSettings)
            render(lastState, lastSettings)
        }
    }

    fun showRegionPicker() {
        mainHandler.post {
            if (!Settings.canDrawOverlays(context)) return@post
            removePickerInternal()
            outlineFrame?.visibility = View.GONE

            val (screenW, screenH) = getRealScreenSize()
            val landscape = isLandscape()

            val picker = RegionPickerView(
                context = context,
                onConfirmed = { rawLeft, rawTop, rawRight, rawBottom ->
                    removePickerInternal()
                    val w = rawRight - rawLeft
                    val h = rawBottom - rawTop
                    if (w >= dpToPx(36) && h >= dpToPx(18)) {
                        val region = OcrRegion(
                            rx = (rawLeft / screenW).coerceIn(0f, 0.98f),
                            ry = (rawTop / screenH).coerceIn(0f, 0.98f),
                            rw = (w / screenW).coerceIn(0.05f, 1f),
                            rh = (h / screenH).coerceIn(0.03f, 0.8f)
                        )
                        // Auto-position translation box cleanly ABOVE the drawn OCR box!
                        val boxW = dpToPx(lastSettings.overlayWidthDp).coerceAtMost(screenW - dpToPx(16))
                        val boxH = dpToPx(lastSettings.overlayHeightDp).coerceAtMost(screenH - dpToPx(40))
                        val autoX = ((rawLeft + (w - boxW) / 2f).roundToInt()).coerceIn(dpToPx(8), (screenW - boxW - dpToPx(8)).coerceAtLeast(0))
                        val autoY = if (rawTop > boxH + dpToPx(16)) {
                            (rawTop - boxH - dpToPx(10)).roundToInt()
                        } else {
                            (rawBottom + dpToPx(12)).roundToInt().coerceAtMost((screenH - boxH - dpToPx(8)).coerceAtLeast(0))
                        }
                        SettingsRepository.update { cur ->
                            if (landscape) {
                                cur.copy(landscapeRegion = region, overlayX = autoX, overlayY = autoY)
                            } else {
                                cur.copy(portraitRegion = region, overlayX = autoX, overlayY = autoY)
                            }
                        }
                        moveSubtitleOverlay(autoX, autoY)
                        onRegionSelected(region, landscape)
                    } else {
                        updateOutline(lastState, lastSettings)
                    }
                },
                onCancelled = {
                    removePickerInternal()
                    updateOutline(lastState, lastSettings)
                }
            )

            val lp = WindowManager.LayoutParams(
                screenW,
                screenH,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = 0
            }
            applyEdgeToEdge(lp)

            pickerView = picker
            runCatching { windowManager.addView(picker, lp) }
        }
    }

    private fun moveSubtitleOverlay(x: Int, y: Int) {
        val lp = layoutParams ?: return
        val rv = rootFrame ?: return
        lp.x = x
        lp.y = y
        runCatching { windowManager.updateViewLayout(rv, lp) }
    }

    private fun removePickerInternal() {
        pickerView?.let { v -> runCatching { windowManager.removeView(v) } }
        pickerView = null
    }

    fun update(state: SessionState, settings: CmasterSettings) {
        lastState = state
        lastSettings = settings
        mainHandler.post {
            if (!state.isOverlayVisible) {
                rootFrame?.visibility = View.GONE
                outlineFrame?.visibility = View.GONE
                return@post
            }
            if (!isAttached) {
                if (Settings.canDrawOverlays(context) && state.isRunning) {
                    buildAndAttach()
                } else {
                    return@post
                }
            }
            rootFrame?.visibility = View.VISIBLE
            applyWindowFlags(settings)
            render(state, settings)
            updateOutline(state, settings)
        }
    }

    fun onOrientationChanged() {
        mainHandler.post {
            updateOutline(lastState, lastSettings)
        }
    }

    fun remove() {
        mainHandler.post {
            removePickerInternal()
            outlineFrame?.let { v -> runCatching { windowManager.removeView(v) } }
            outlineFrame = null
            outlineLp = null
            outlineGrip = null
            outlineTag = null
            if (isAttached && rootFrame != null) {
                runCatching { windowManager.removeView(rootFrame) }
            }
            rootFrame = null
            headerBar = null
            contentContainer = null
            badgeView = null
            modeChip = null
            lockChip = null
            resizeHandle = null
            layoutParams = null
            isAttached = false
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildAndAttach() {
        val s = lastSettings
        val (screenW, screenH) = getRealScreenSize()
        val widthPx = dpToPx(s.overlayWidthDp).coerceAtMost(screenW - dpToPx(12))
        val heightPx = dpToPx(s.overlayHeightDp).coerceAtMost(screenH - dpToPx(24))

        val lp = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            buildFlags(s.tapThrough),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = s.overlayX.coerceIn(0, (screenW - widthPx).coerceAtLeast(0))
            y = s.overlayY.coerceIn(0, (screenH - heightPx).coerceAtLeast(0))
        }
        applyEdgeToEdge(lp)

        val frame = FrameLayout(context).apply {
            background = createCardBackground(s.bgOpacity, s.tapThrough)
            clipChildren = true
            clipToPadding = true
        }

        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(10))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dpToPx(4))
        }

        val badge = TextView(context).apply {
            text = "CM · OCR"
            setTextColor(Color.parseColor("#67E8F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        badgeView = badge

        val boxBtn = makeChipButton("⬚ Box") { showRegionPicker() }
        val modeBtn = makeChipButton("Both") { onCycleDisplayMode() }
        modeChip = modeBtn
        val sizeBtn = makeChipButton("↔") { onCycleWidth() }
        val lockBtn = makeChipButton(if (s.tapThrough) "\uD83D\uDD12" else "\uD83D\uDD13") { onToggleTapThrough() }
        lockChip = lockBtn
        val closeBtn = makeChipButton("✕") { onStopRequested() }.apply {
            setTextColor(Color.parseColor("#FCA5A5"))
        }

        header.addView(badge)
        header.addView(boxBtn)
        header.addView(spacer(4))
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
            gravity = Gravity.BOTTOM
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        contentContainer = content

        column.addView(header)
        column.addView(content)
        frame.addView(column)

        // Bottom-right drag-to-resize grip (◢)
        val grip = TextView(context).apply {
            text = "◢"
            setTextColor(Color.argb(200, 103, 232, 249))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(dpToPx(6), dpToPx(6), dpToPx(4), dpToPx(2))
            layoutParams = FrameLayout.LayoutParams(dpToPx(28), dpToPx(28)).apply {
                gravity = Gravity.BOTTOM or Gravity.END
            }
        }
        resizeHandle = grip
        frame.addView(grip)

        var rStartW = 0
        var rStartH = 0
        var rTouchX = 0f
        var rTouchY = 0f
        grip.setOnTouchListener { _, event ->
            if (lastSettings.tapThrough) return@setOnTouchListener false
            val curLp = layoutParams ?: return@setOnTouchListener false
            val (sw, sh) = getRealScreenSize()
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    rStartW = curLp.width
                    rStartH = curLp.height
                    rTouchX = event.rawX
                    rTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dw = (event.rawX - rTouchX).roundToInt()
                    val dh = (event.rawY - rTouchY).roundToInt()
                    val minW = dpToPx(200)
                    val maxW = (sw - curLp.x - dpToPx(6)).coerceAtLeast(minW)
                    val minH = dpToPx(72)
                    val maxH = (sh - curLp.y - dpToPx(6)).coerceAtLeast(minH)
                    curLp.width = (rStartW + dw).coerceIn(minW, maxW)
                    curLp.height = (rStartH + dh).coerceIn(minH, maxH)
                    runCatching { windowManager.updateViewLayout(frame, curLp) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val density = context.resources.displayMetrics.density
                    val newWDp = (curLp.width / density).roundToInt().coerceIn(200, 640)
                    val newHDp = (curLp.height / density).roundToInt().coerceIn(68, 420)
                    SettingsRepository.update {
                        it.copy(overlayWidthDp = newWDp, overlayHeightDp = newHDp)
                    }
                    true
                }
                else -> false
            }
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        frame.setOnTouchListener { _, event ->
            if (lastSettings.tapThrough) return@setOnTouchListener false
            val curLp = layoutParams ?: return@setOnTouchListener false
            val (sw, sh) = getRealScreenSize()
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
                    if (abs(dx) > 4 || abs(dy) > 4) moved = true
                    curLp.x = (startX + dx).coerceIn(0, (sw - curLp.width).coerceAtLeast(0))
                    curLp.y = (startY + dy).coerceIn(0, (sh - curLp.height).coerceAtLeast(0))
                    runCatching { windowManager.updateViewLayout(frame, curLp) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        SettingsRepository.update { it.copy(overlayX = curLp.x, overlayY = curLp.y) }
                    }
                    true
                }
                else -> false
            }
        }

        layoutParams = lp
        rootFrame = frame
        runCatching {
            windowManager.addView(frame, lp)
            isAttached = true
        }
    }

    /**
     * Dashed cyan OCR watch box — NOW directly movable AND resizable by dragging!
     * Uses exact real-screen origin (FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS + shortEdges cutout)
     * so what you see inside the dashed box is EXACTLY what ImageReader crops!
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun updateOutline(state: SessionState, s: CmasterSettings) {
        val reg = if (isLandscape()) s.landscapeRegion else s.portraitRegion
        val show = state.isRunning && state.isOverlayVisible && s.showOcrBox && reg != null && pickerView == null
        if (!show || reg == null || !Settings.canDrawOverlays(context)) {
            outlineFrame?.visibility = View.GONE
            return
        }

        val (sw, sh) = getRealScreenSize()
        val x = (reg.rx * sw).roundToInt().coerceIn(0, (sw - 40).coerceAtLeast(0))
        val y = (reg.ry * sh).roundToInt().coerceIn(0, (sh - 30).coerceAtLeast(0))
        val w = (reg.rw * sw).roundToInt().coerceIn(40, (sw - x).coerceAtLeast(40))
        val h = (reg.rh * sh).roundToInt().coerceIn(30, (sh - y).coerceAtLeast(30))

        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (s.tapThrough) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }

        if (outlineFrame == null) {
            val container = FrameLayout(context)
            val borderView = DashedBoxView(context)
            container.addView(
                borderView,
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            )

            // Tiny corner tag "OCR" so user recognizes the movable capture box immediately
            val tag = TextView(context).apply {
                text = "OCR ⤢"
                setTextColor(Color.parseColor("#67E8F9"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dpToPx(5), dpToPx(1), dpToPx(5), dpToPx(1))
                background = GradientDrawable().apply {
                    cornerRadius = dpToPx(4).toFloat()
                    setColor(Color.argb(190, 10, 16, 30))
                }
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    leftMargin = dpToPx(4)
                    topMargin = dpToPx(2)
                }
            }
            outlineTag = tag
            container.addView(tag)

            // Bottom-right resize grip on the OCR box itself
            val grip = TextView(context).apply {
                text = "◢"
                setTextColor(Color.argb(230, 103, 232, 249))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(dpToPx(24), dpToPx(24)).apply {
                    gravity = Gravity.BOTTOM or Gravity.END
                }
            }
            outlineGrip = grip
            container.addView(grip)

            val lp = WindowManager.LayoutParams(
                w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                this.x = x
                this.y = y
            }
            applyEdgeToEdge(lp)

            // Drag dashed box body to MOVE the OCR crop region live!
            var dStartX = 0
            var dStartY = 0
            var dRawX = 0f
            var dRawY = 0f
            container.setOnTouchListener { _, event ->
                if (lastSettings.tapThrough) return@setOnTouchListener false
                val curLp = outlineLp ?: return@setOnTouchListener false
                val (cw, ch) = getRealScreenSize()
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        dStartX = curLp.x
                        dStartY = curLp.y
                        dRawX = event.rawX
                        dRawY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - dRawX).roundToInt()
                        val dy = (event.rawY - dRawY).roundToInt()
                        curLp.x = (dStartX + dx).coerceIn(0, (cw - curLp.width).coerceAtLeast(0))
                        curLp.y = (dStartY + dy).coerceIn(0, (ch - curLp.height).coerceAtLeast(0))
                        runCatching { windowManager.updateViewLayout(container, curLp) }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        persistOutlineRegion(curLp, cw, ch)
                        true
                    }
                    else -> false
                }
            }

            // Drag bottom-right corner grip on dashed box to RESIZE the OCR crop region live!
            var gStartW = 0
            var gStartH = 0
            var gRawX = 0f
            var gRawY = 0f
            grip.setOnTouchListener { _, event ->
                if (lastSettings.tapThrough) return@setOnTouchListener false
                val curLp = outlineLp ?: return@setOnTouchListener false
                val (cw, ch) = getRealScreenSize()
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        gStartW = curLp.width
                        gStartH = curLp.height
                        gRawX = event.rawX
                        gRawY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dw = (event.rawX - gRawX).roundToInt()
                        val dh = (event.rawY - gRawY).roundToInt()
                        val minW = dpToPx(50)
                        val minH = dpToPx(24)
                        curLp.width = (gStartW + dw).coerceIn(minW, (cw - curLp.x).coerceAtLeast(minW))
                        curLp.height = (gStartH + dh).coerceIn(minH, (ch - curLp.y).coerceAtLeast(minH))
                        runCatching { windowManager.updateViewLayout(container, curLp) }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        persistOutlineRegion(curLp, cw, ch)
                        true
                    }
                    else -> false
                }
            }

            outlineFrame = container
            outlineLp = lp
            runCatching { windowManager.addView(container, lp) }
        } else {
            val lp = outlineLp ?: return
            val v = outlineFrame ?: return
            v.visibility = View.VISIBLE
            outlineGrip?.visibility = if (s.tapThrough) View.GONE else View.VISIBLE
            outlineTag?.visibility = if (s.tapThrough) View.GONE else View.VISIBLE
            val baseFlags = if (s.tapThrough) {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            }
            lp.flags = baseFlags
            applyEdgeToEdge(lp)
            if (lp.x != x || lp.y != y || lp.width != w || lp.height != h) {
                lp.x = x; lp.y = y; lp.width = w; lp.height = h
            }
            runCatching { windowManager.updateViewLayout(v, lp) }
        }
    }

    private fun persistOutlineRegion(lp: WindowManager.LayoutParams, screenW: Int, screenH: Int) {
        val landscape = isLandscape()
        val region = OcrRegion(
            rx = (lp.x.toFloat() / screenW).coerceIn(0f, 0.98f),
            ry = (lp.y.toFloat() / screenH).coerceIn(0f, 0.98f),
            rw = (lp.width.toFloat() / screenW).coerceIn(0.05f, 1f),
            rh = (lp.height.toFloat() / screenH).coerceIn(0.03f, 0.8f)
        )
        SettingsRepository.update { cur ->
            if (landscape) cur.copy(landscapeRegion = region) else cur.copy(portraitRegion = region)
        }
        onRegionSelected(region, landscape)
    }

    private fun applyWindowFlags(settings: CmasterSettings) {
        val lp = layoutParams ?: return
        val rv = rootFrame ?: return
        val (sw, sh) = getRealScreenSize()
        val targetWidth = dpToPx(settings.overlayWidthDp).coerceAtMost(sw - dpToPx(12))
        val targetHeight = dpToPx(settings.overlayHeightDp).coerceAtMost(sh - dpToPx(24))
        val targetFlags = buildFlags(settings.tapThrough) or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        if (lp.flags != targetFlags || lp.width != targetWidth || lp.height != targetHeight) {
            lp.flags = targetFlags
            lp.width = targetWidth
            lp.height = targetHeight
            applyEdgeToEdge(lp)
            lp.x = lp.x.coerceIn(0, (sw - lp.width).coerceAtLeast(0))
            lp.y = lp.y.coerceIn(0, (sh - lp.height).coerceAtLeast(0))
            runCatching { windowManager.updateViewLayout(rv, lp) }
        }
        rv.background = createCardBackground(settings.bgOpacity, settings.tapThrough)
        headerBar?.visibility = if (settings.tapThrough) View.GONE else View.VISIBLE
        resizeHandle?.visibility = if (settings.tapThrough) View.GONE else View.VISIBLE
        lockChip?.text = if (settings.tapThrough) "\uD83D\uDD12" else "\uD83D\uDD13"
    }

    private fun buildFlags(tapThrough: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (tapThrough) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        return flags
    }

    private fun render(state: SessionState, s: CmasterSettings) {
        val content = contentContainer ?: return
        val tgtCode = Languages.byCode(s.targetLangCode).code.uppercase()
        val srcCode = s.sourceLangCode.uppercase()
        val msPart = if (state.lastLatencyMs > 0) " · ${state.lastLatencyMs}ms" else ""
        badgeView?.text = "CM · $srcCode → $tgtCode$msPart"
        modeChip?.text = when (s.displayMode) {
            DisplayMode.BOTH -> "Both"
            DisplayMode.ORIGINAL -> "Orig"
            DisplayMode.TRANSLATION -> "Trans"
        }

        content.removeAllViews()

        val lines = state.visibleLines.takeLast(s.visibleHistoryLines.coerceIn(1, 6))
        if (lines.isEmpty()) {
            val msg = state.errorBanner ?: state.statusText.ifBlank { "Watching subtitle box…" }
            content.addView(makeSubtitleTextView(msg, Color.parseColor("#CBD5E1"), s, isBold = false, alpha = 0.9f))
            return
        }

        val origColor = parseColorSafe(s.originalColorHex, SubtitleColorPreset.WHITE.argb)
        val transColor = parseColorSafe(s.translationColorHex, SubtitleColorPreset.ORANGE.argb)

        lines.forEachIndexed { idx, entry ->
            val distanceFromBottom = lines.lastIndex - idx
            val alpha = when (distanceFromBottom) {
                0 -> 1.0f
                1 -> 0.72f
                else -> 0.48f
            }

            val showOrig = (s.displayMode == DisplayMode.BOTH || s.displayMode == DisplayMode.ORIGINAL) && entry.originalText.isNotBlank()
            val showTrans = (s.displayMode == DisplayMode.BOTH || s.displayMode == DisplayMode.TRANSLATION) && entry.translatedText.isNotBlank()

            if (showOrig) content.addView(makeSubtitleTextView(entry.originalText, origColor, s, isBold = false, alpha = alpha))
            if (showTrans) content.addView(makeSubtitleTextView(entry.translatedText, transColor, s, isBold = true, alpha = alpha))
            if (idx < lines.lastIndex) content.addView(spacerV(if (s.subtitleLayout == SubtitleLayout.BY_PHRASE) 5 else 7))
        }
    }

    private fun makeSubtitleTextView(
        text: String,
        color: Int,
        settings: CmasterSettings,
        isBold: Boolean,
        alpha: Float
    ): TextView {
        val base = when (settings.font) {
            SubtitleFont.SYSTEM -> Typeface.DEFAULT
            SubtitleFont.SANS_SERIF -> Typeface.SANS_SERIF
            SubtitleFont.SERIF -> Typeface.SERIF
            SubtitleFont.MONOSPACE -> Typeface.MONOSPACE
        }
        return TextView(context).apply {
            this.text = text
            setTextColor(color)
            this.alpha = alpha
            setTextSize(TypedValue.COMPLEX_UNIT_SP, settings.fontSizePx.toFloat())
            typeface = if (isBold) Typeface.create(base, Typeface.BOLD) else base
            gravity = if (settings.alignment == SubtitleAlign.CENTER) Gravity.CENTER_HORIZONTAL else Gravity.START
            maxLines = settings.maxLines
            ellipsize = TextUtils.TruncateAt.END
            setShadowLayer(4f, 0f, 1.5f, Color.argb(220, 0, 0, 0))
            setLineSpacing(dpToPx(1).toFloat(), 1.06f)
        }
    }

    private fun createCardBackground(opacityPercent: Int, tapThrough: Boolean): GradientDrawable {
        val alpha = ((opacityPercent.coerceIn(0, 100) / 100f) * 240).roundToInt()
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(14).toFloat()
            setColor(Color.argb(alpha, 12, 16, 30))
            if (!tapThrough && alpha > 20) {
                setStroke(dpToPx(1), Color.argb(125, 103, 232, 249))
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
                setColor(Color.argb(145, 30, 41, 70))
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

    private fun dpToPx(dp: Int): Int = (dp * context.resources.displayMetrics.density).roundToInt()

    private fun parseColorSafe(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)

    private class DashedBoxView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(220, 103, 232, 249)
            strokeWidth = 3.5f
            pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
        }
        private val bgPaint = Paint().apply {
            color = Color.argb(18, 56, 189, 248)
        }
        private val rect = RectF()
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            rect.set(2f, 2f, width - 2f, height - 2f)
            canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
            canvas.drawRoundRect(rect, 10f, 10f, paint)
        }
    }

    /**
     * Full-screen interactive drag-to-select rectangle overlay.
     * Uses rawX / rawY for pixel-exact alignment with ImageReader & WindowManager!
     */
    @SuppressLint("ClickableViewAccessibility")
    private class RegionPickerView(
        context: Context,
        private val onConfirmed: (Float, Float, Float, Float) -> Unit,
        private val onCancelled: () -> Unit
    ) : FrameLayout(context) {
        private val dimPaint = Paint().apply { color = Color.argb(115, 5, 8, 18) }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#38BDF8")
            strokeWidth = 5f
        }
        private val fillPaint = Paint().apply { color = Color.argb(42, 56, 189, 248) }
        private val drawRect = RectF()
        private var startRawX = 0f
        private var startRawY = 0f
        private var startLocalX = 0f
        private var startLocalY = 0f
        private var drawing = false

        init {
            setWillNotDraw(false)
            val density = context.resources.displayMetrics.density
            val hint = TextView(context).apply {
                text = "Drag a box over the video subtitles"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding((18 * density).roundToInt(), (10 * density).roundToInt(), (18 * density).roundToInt(), (10 * density).roundToInt())
                background = GradientDrawable().apply {
                    cornerRadius = 24 * density
                    setColor(Color.argb(235, 14, 21, 41))
                    setStroke((1.5f * density).roundToInt(), Color.parseColor("#38BDF8"))
                }
            }
            val cancelBtn = TextView(context).apply {
                text = "Cancel"
                setTextColor(Color.parseColor("#FCA5A5"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding((16 * density).roundToInt(), (8 * density).roundToInt(), (16 * density).roundToInt(), (8 * density).roundToInt())
                background = GradientDrawable().apply {
                    cornerRadius = 20 * density
                    setColor(Color.argb(220, 30, 41, 70))
                }
                setOnClickListener { onCancelled() }
            }
            val topBar = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(hint)
                addView(View(context).apply { layoutParams = LinearLayout.LayoutParams((10 * density).roundToInt(), 1) })
                addView(cancelBtn)
            }
            addView(
                topBar,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    topMargin = (56 * density).roundToInt()
                }
            )
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
            if (drawing) {
                canvas.drawRoundRect(drawRect, 10f, 10f, fillPaint)
                canvas.drawRoundRect(drawRect, 10f, 10f, borderPaint)
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startRawX = event.rawX
                    startRawY = event.rawY
                    startLocalX = event.x
                    startLocalY = event.y
                    drawRect.set(startLocalX, startLocalY, startLocalX, startLocalY)
                    drawing = true
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    drawRect.set(
                        min(startLocalX, event.x),
                        min(startLocalY, event.y),
                        max(startLocalX, event.x),
                        max(startLocalY, event.y)
                    )
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (drawing) {
                        drawing = false
                        // Pass TRUE screen-absolute rawX / rawY so status bar never shifts the box!
                        onConfirmed(
                            min(startRawX, event.rawX),
                            min(startRawY, event.rawY),
                            max(startRawX, event.rawX),
                            max(startRawY, event.rawY)
                        )
                    }
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
