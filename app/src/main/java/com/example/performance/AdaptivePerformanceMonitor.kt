package com.example.performance

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Choreographer
import android.view.Display
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * User-selectable rendering & refresh-rate mode (persisted in DataStore).
 */
enum class PerformanceMode(val labelBn: String, val labelEn: String) {
    AUTO("অটো", "Auto"),
    HIGH("হাই (Max Hz)", "High"),
    BALANCED("ব্যালেন্সড", "Balanced"),
    POWER_SAVING("সেভিং", "Power Save");

    companion object {
        fun fromStored(raw: String?): PerformanceMode {
            if (raw.isNullOrBlank()) return AUTO
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
        }
    }
}

/**
 * Active runtime rendering tier applied to animations, transitions, and display refresh hints.
 */
enum class EffectivePerformanceTier {
    HIGH,
    BALANCED,
    POWER_SAVING
}

val LocalPerformanceTier = compositionLocalOf { EffectivePerformanceTier.HIGH }

/**
 * Pure, unit-testable frame-budget & tier evaluation logic.
 * Uses real frame timings vs actual display refresh budget (never fabricates FPS).
 */
object AdaptiveTierEvaluator {

    const val FALLBACK_REFRESH_HZ = 60f
    private const val SAMPLE_WINDOW_FRAMES = 45
    private const val MAX_VALID_FRAME_MS = 250f // ignore pauses/dialog switches

    fun resolveInitialTier(mode: PerformanceMode, reduceMotion: Boolean): EffectivePerformanceTier {
        if (reduceMotion && mode == PerformanceMode.AUTO) {
            return EffectivePerformanceTier.POWER_SAVING
        }
        return when (mode) {
            PerformanceMode.AUTO -> EffectivePerformanceTier.HIGH
            PerformanceMode.HIGH -> EffectivePerformanceTier.HIGH
            PerformanceMode.BALANCED -> EffectivePerformanceTier.BALANCED
            PerformanceMode.POWER_SAVING -> EffectivePerformanceTier.POWER_SAVING
        }
    }

    /**
     * Evaluates a completed window of real frame durations against the display vsync budget.
     * Steps down quickly under sustained frame drops and recovers gradually when consistently smooth.
     */
    fun evaluateWindow(
        currentTier: EffectivePerformanceTier,
        mode: PerformanceMode,
        reduceMotion: Boolean,
        avgFrameMs: Float,
        droppedRatio: Float,
        targetRefreshHz: Float,
        consecutiveSmoothWindows: Int,
        consecutiveJankWindows: Int
    ): WindowDecision {
        if (mode != PerformanceMode.AUTO) {
            return WindowDecision(resolveInitialTier(mode, reduceMotion), 0, 0)
        }
        if (reduceMotion) {
            return WindowDecision(EffectivePerformanceTier.POWER_SAVING, 0, 0)
        }

        val safeHz = targetRefreshHz.coerceAtLeast(30f)
        val budgetMs = 1000f / safeHz
        val isJanky = droppedRatio >= 0.25f || avgFrameMs > budgetMs * 1.45f
        val isSmooth = droppedRatio <= 0.05f && avgFrameMs <= budgetMs * 1.15f

        val nextJank = if (isJanky) consecutiveJankWindows + 1 else 0
        val nextSmooth = if (isSmooth) consecutiveSmoothWindows + 1 else 0

        val nextTier = when {
            nextJank >= 2 -> when (currentTier) {
                EffectivePerformanceTier.HIGH -> EffectivePerformanceTier.BALANCED
                EffectivePerformanceTier.BALANCED -> EffectivePerformanceTier.POWER_SAVING
                EffectivePerformanceTier.POWER_SAVING -> EffectivePerformanceTier.POWER_SAVING
            }
            nextSmooth >= 4 -> when (currentTier) {
                EffectivePerformanceTier.POWER_SAVING -> EffectivePerformanceTier.BALANCED
                EffectivePerformanceTier.BALANCED -> EffectivePerformanceTier.HIGH
                EffectivePerformanceTier.HIGH -> EffectivePerformanceTier.HIGH
            }
            else -> currentTier
        }

        return if (nextTier != currentTier) {
            WindowDecision(nextTier, 0, 0)
        } else {
            WindowDecision(currentTier, nextSmooth, nextJank)
        }
    }

    /**
     * Picks the best resolution-matched Display.Mode for the desired target refresh rate cap.
     * Returns null if display modes are unavailable or changing mode is unnecessary.
     */
    fun pickPreferredRefreshRate(
        availableRatesHz: List<Float>,
        tier: EffectivePerformanceTier
    ): Float? {
        val valid = availableRatesHz.filter { it >= 30f && it.isFinite() }
        if (valid.isEmpty()) return null
        return when (tier) {
            EffectivePerformanceTier.HIGH -> valid.maxOrNull()
            EffectivePerformanceTier.BALANCED -> {
                val under95 = valid.filter { it <= 95f }
                under95.maxOrNull() ?: valid.minByOrNull { abs(it - 60f) }
            }
            EffectivePerformanceTier.POWER_SAVING -> {
                valid.minByOrNull { abs(it - 60f) }
            }
        }
    }

    data class WindowDecision(
        val nextTier: EffectivePerformanceTier,
        val smoothWindows: Int,
        val jankWindows: Int
    )

    internal fun windowSize(): Int = SAMPLE_WINDOW_FRAMES
    internal fun maxValidFrameMs(): Float = MAX_VALID_FRAME_MS
}

/**
 * Lifecycle-aware native Android display refresh rate & frame-pacing controller.
 * - Detects real hardware max refresh rate via DisplayManager (60/90/120Hz+).
 * - Applies WindowManager preferredDisplayModeId / preferredRefreshRate for the active tier.
 * - Monitors real frame intervals via Choreographer ONLY while Activity is resumed (zero background drain).
 */
class AdaptivePerformanceMonitor(private val context: Context) : Choreographer.FrameCallback {

    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var choreographer: Choreographer? = null
    private var isMonitoring = false
    private var displayListenerRegistered = false

    private var currentMode: PerformanceMode = PerformanceMode.AUTO
    private var lastFrameNanos: Long = 0L
    private var windowFrames: Int = 0
    private var windowDroppedFrames: Int = 0
    private var windowFrameMsSum: Float = 0f
    private var smoothWindows: Int = 0
    private var jankWindows: Int = 0

    private val _isReducedMotion = MutableStateFlow(readSystemReducedMotion())
    val isReducedMotion: StateFlow<Boolean> = _isReducedMotion.asStateFlow()

    private val _displayRefreshHz = MutableStateFlow(readCurrentMaxRefreshRateHz())
    val displayRefreshHz: StateFlow<Float> = _displayRefreshHz.asStateFlow()

    private val _effectiveTier = MutableStateFlow(
        AdaptiveTierEvaluator.resolveInitialTier(currentMode, _isReducedMotion.value)
    )
    val effectiveTier: StateFlow<EffectivePerformanceTier> = _effectiveTier.asStateFlow()

    private val _observedFps = MutableStateFlow(0)
    val observedFps: StateFlow<Int> = _observedFps.asStateFlow()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshDisplayInfo()
        override fun onDisplayRemoved(displayId: Int) = refreshDisplayInfo()
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) refreshDisplayInfo()
        }
    }

    fun setMode(mode: PerformanceMode) {
        if (currentMode == mode) return
        currentMode = mode
        smoothWindows = 0
        jankWindows = 0
        _isReducedMotion.value = readSystemReducedMotion()
        _effectiveTier.value = AdaptiveTierEvaluator.resolveInitialTier(mode, _isReducedMotion.value)
    }

    fun start() {
        _isReducedMotion.value = readSystemReducedMotion()
        refreshDisplayInfo()
        if (!displayListenerRegistered) {
            runCatching {
                displayManager?.registerDisplayListener(displayListener, mainHandler)
                displayListenerRegistered = true
            }
        }
        if (!isMonitoring) {
            isMonitoring = true
            lastFrameNanos = 0L
            resetWindow()
            choreographer = Choreographer.getInstance()
            choreographer?.postFrameCallback(this)
        }
    }

    fun stop() {
        isMonitoring = false
        lastFrameNanos = 0L
        choreographer?.removeFrameCallback(this)
        if (displayListenerRegistered) {
            runCatching { displayManager?.unregisterDisplayListener(displayListener) }
            displayListenerRegistered = false
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isMonitoring) return

        val prev = lastFrameNanos
        lastFrameNanos = frameTimeNanos
        if (prev != 0L) {
            val deltaMs = (frameTimeNanos - prev) / 1_000_000f
            if (deltaMs > 0f && deltaMs <= AdaptiveTierEvaluator.maxValidFrameMs()) {
                val targetHz = _displayRefreshHz.value.coerceAtLeast(30f)
                val budgetMs = 1000f / targetHz
                windowFrames++
                windowFrameMsSum += deltaMs
                if (deltaMs > budgetMs * 1.5f) {
                    windowDroppedFrames++
                }
                if (windowFrames >= AdaptiveTierEvaluator.windowSize()) {
                    val avgMs = windowFrameMsSum / windowFrames
                    val droppedRatio = windowDroppedFrames.toFloat() / windowFrames
                    val fps = (1000f / avgMs).roundToInt().coerceIn(1, targetHz.roundToInt().coerceAtLeast(60))
                    _observedFps.value = fps

                    val decision = AdaptiveTierEvaluator.evaluateWindow(
                        currentTier = _effectiveTier.value,
                        mode = currentMode,
                        reduceMotion = _isReducedMotion.value,
                        avgFrameMs = avgMs,
                        droppedRatio = droppedRatio,
                        targetRefreshHz = targetHz,
                        consecutiveSmoothWindows = smoothWindows,
                        consecutiveJankWindows = jankWindows
                    )
                    smoothWindows = decision.smoothWindows
                    jankWindows = decision.jankWindows
                    if (decision.nextTier != _effectiveTier.value) {
                        _effectiveTier.value = decision.nextTier
                    }
                    resetWindow()
                }
            }
        }

        choreographer?.postFrameCallback(this)
    }

    /**
     * Requests the highest practical resolution-matched refresh rate supported by the device display.
     */
    fun applyPreferredRefreshRate(activity: Activity, tier: EffectivePerformanceTier) {
        val window = activity.window ?: return
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        } ?: return

        val attrs = window.attributes
        val currentModeObj = display.mode
        val sameResModes = display.supportedModes.filter {
            it.physicalWidth == currentModeObj.physicalWidth &&
                it.physicalHeight == currentModeObj.physicalHeight
        }.ifEmpty { display.supportedModes.toList() }

        val targetHz = AdaptiveTierEvaluator.pickPreferredRefreshRate(
            availableRatesHz = sameResModes.map { it.refreshRate },
            tier = tier
        ) ?: return

        val bestMode = sameResModes.minByOrNull { abs(it.refreshRate - targetHz) }
        var changed = false
        if (bestMode != null && attrs.preferredDisplayModeId != bestMode.modeId) {
            attrs.preferredDisplayModeId = bestMode.modeId
            changed = true
        }
        if (abs(attrs.preferredRefreshRate - targetHz) > 0.5f) {
            attrs.preferredRefreshRate = targetHz
            changed = true
        }
        if (changed) {
            window.attributes = attrs
        }
    }

    private fun refreshDisplayInfo() {
        _displayRefreshHz.value = readCurrentMaxRefreshRateHz()
    }

    private fun readCurrentMaxRefreshRateHz(): Float {
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            ?: return AdaptiveTierEvaluator.FALLBACK_REFRESH_HZ
        val modesMax = display.supportedModes.maxOfOrNull { it.refreshRate }
        val activeRate = display.refreshRate
        return maxOf(modesMax ?: 0f, activeRate, AdaptiveTierEvaluator.FALLBACK_REFRESH_HZ)
    }

    private fun readSystemReducedMotion(): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)

    private fun resetWindow() {
        windowFrames = 0
        windowDroppedFrames = 0
        windowFrameMsSum = 0f
    }
}
