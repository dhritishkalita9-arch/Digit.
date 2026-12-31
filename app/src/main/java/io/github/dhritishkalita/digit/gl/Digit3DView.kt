package io.github.dhritishkalita.digit.gl

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import io.github.dhritishkalita.digit.data.DigitMaterial
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class Digit3DView(
    context: Context,
    initialMaterial: DigitMaterial,
    private val onTapCopy: () -> Unit,
    private val onSpinDetent: (fast: Boolean, velocityNorm: Float) -> Unit
) : GLSurfaceView(context), LifecycleEventObserver {

    val renderer: Digit3DRenderer
    private var lastX = 0f
    private var lastY = 0f
    private var lastMoveMs = 0L
    private var lastDetentDeg = 0f
    private var dragged = false
    private var overlayCovered = false

    fun setOverlayCovered(covered: Boolean) {
        if (overlayCovered == covered) return
        overlayCovered = covered
        renderMode = if (covered) RENDERMODE_WHEN_DIRTY else RENDERMODE_CONTINUOUSLY
        if (!covered) requestRender()
    }

    private val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            if (dragged) return false
            renderer.triggerBounce(0.28f)
            onTapCopy()
            return true
        }
        override fun onLongPress(e: MotionEvent) {
            if (dragged) return
            renderer.triggerShake()
            onTapCopy()
        }
    })

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        renderer = Digit3DRenderer(context, initialMaterial)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        when (event) {
            Lifecycle.Event.ON_RESUME -> onResume()
            Lifecycle.Event.ON_PAUSE -> onPause()
            else -> {}
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN && !renderer.isInsideHero(event.x, event.y)) {
            return false
        }
        detector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                lastX = event.x; lastY = event.y
                lastDetentDeg = renderer.spinYaw
                dragged = false
                renderer.isDragging = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastX; val dy = event.y - lastY
                if (abs(dx) > 3f || abs(dy) > 3f) dragged = true
                lastX = event.x; lastY = event.y
                lastMoveMs = event.eventTime
                renderer.spinYaw = (renderer.spinYaw + dx * 0.42f).coerceIn(-165f, 165f)
                renderer.spinPitch = (renderer.spinPitch + dy * 0.28f).coerceIn(-48f, 48f)
                renderer.spinVelYaw = dx * 5.2f
                renderer.spinVelPitch = dy * 2.8f
                if (abs(renderer.spinYaw - lastDetentDeg) >= 22f) {
                    lastDetentDeg = renderer.spinYaw
                    val velNorm = (abs(dx) / 30f).coerceIn(0f, 1f)
                    onSpinDetent(abs(dx) > 16f, velNorm)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (event.eventTime - lastMoveMs > 85L) {
                    renderer.spinVelYaw = 0f
                    renderer.spinVelPitch = 0f
                }
                renderer.isDragging = false
                if (!dragged) performClick()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()
}
