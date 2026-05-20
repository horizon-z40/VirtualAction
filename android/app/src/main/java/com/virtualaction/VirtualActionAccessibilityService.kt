package com.virtualaction

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

data class TapExecutionResult(val success: Boolean, val message: String)

class VirtualActionAccessibilityService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeService = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        val current = activeService?.get()
        if (current === this) {
            activeService = null
        }
        super.onDestroy()
    }

    private fun performTap(
        x: Int,
        y: Int,
        durationMs: Long,
        onComplete: (TapExecutionResult) -> Unit
    ) {
        mainHandler.post {
            val path = Path().apply {
                moveTo(x.toFloat(), y.toFloat())
            }
            val gesture = GestureDescription.Builder()
                .addStroke(
                    GestureDescription.StrokeDescription(
                        path,
                        0L,
                        durationMs.coerceIn(1L, 5_000L)
                    )
                )
                .build()
            val completed = AtomicBoolean(false)
            val accepted = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (completed.compareAndSet(false, true)) {
                            onComplete(TapExecutionResult(true, "tap completed"))
                        }
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (completed.compareAndSet(false, true)) {
                            onComplete(TapExecutionResult(false, "tap cancelled"))
                        }
                    }
                },
                mainHandler
            )
            if (!accepted && completed.compareAndSet(false, true)) {
                onComplete(TapExecutionResult(false, "gesture dispatch rejected"))
            }
        }
    }

    companion object {
        @Volatile
        private var activeService: WeakReference<VirtualActionAccessibilityService>? = null

        fun isEnabled(): Boolean = activeService?.get() != null

        fun tap(
            x: Int,
            y: Int,
            durationMs: Long,
            onComplete: (TapExecutionResult) -> Unit
        ): Boolean {
            val service = activeService?.get() ?: return false
            service.performTap(x, y, durationMs, onComplete)
            return true
        }
    }
}
