package fr.tvinterface.calme

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

/**
 * Fire OS cannot change its home app, and keeps the Home key to itself. This
 * service watches for the Amazon home screen instead and sends the TV back to
 * the Freebox Pop whenever it is in front.
 *
 * Opening the home screen gives an event; pressing Home on it again does not,
 * and a switch can be lost while the home screen animates in. So while the
 * home screen was the last window opened and is still the active one, the
 * service checks again every [RECHECK_MS].
 */
class HomeGuard : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())
    private var onAmazonHome = false
    private var sentAt = 0L

    private val recheck = object : Runnable {
        override fun run() {
            if (!onAmazonHome) return
            if (rootInActiveWindow?.packageName == AMAZON_HOME) sendToPop()
            main.postDelayed(this, RECHECK_MS)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString().orEmpty()
        // The same package also hosts search, store and settings pages; only
        // the home screen itself is replaced.
        val home = pkg == AMAZON_HOME && cls.startsWith(AMAZON_HOME_ACTIVITY)
        // Dialogs and toasts over the home screen do not take it away.
        if (!home && pkg in PASSING) return
        onAmazonHome = home
        main.removeCallbacks(recheck)
        if (home) {
            sendToPop()
            main.postDelayed(recheck, RECHECK_MS)
        }
    }

    private fun sendToPop() {
        val now = SystemClock.elapsedRealtime()
        if (now - sentAt < MIN_GAP_MS) return
        sentAt = now
        showCalme(this)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        main.removeCallbacks(recheck)
        super.onDestroy()
    }

    private companion object {
        const val AMAZON_HOME = "com.amazon.tv.launcher"
        const val AMAZON_HOME_ACTIVITY = "com.amazon.tv.launcher.ui.HomeActivity"
        const val RECHECK_MS = 1_500L
        const val MIN_GAP_MS = 1_200L
        val PASSING = setOf("com.android.systemui", "android")
    }
}
