package com.example.chromeredirect

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.example.chromeredirect.data.RedirectDomainLogic
import com.example.chromeredirect.data.RedirectRepository

class RedirectService : AccessibilityService() {

    private lateinit var repository: RedirectRepository
    private var lastRedirectElapsedMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repository = RedirectRepository(this)
    }

    override fun onInterrupt() {
        // No ongoing feedback state to interrupt.
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!::repository.isInitialized) {
            repository = RedirectRepository(this)
        }
        if (!repository.isRedirectEnabled()) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastRedirectElapsedMs < REDIRECT_COOLDOWN_MS) return

        val root = rootInActiveWindow ?: return
        if (CHROME_PACKAGE != root.packageName?.toString()) return

        val urlBarNodes = root.findAccessibilityNodeInfosByViewId(CHROME_URL_BAR_ID)
        if (urlBarNodes.isNullOrEmpty()) return

        val rules = repository.loadRulesMap()
        if (rules.isEmpty()) return

        for (node in urlBarNodes) {
            if (node.isFocused) continue
            val barText = node.text?.toString() ?: continue

            val destination = RedirectDomainLogic.findRedirectTarget(barText, rules)
            if (destination != null) {
                lastRedirectElapsedMs = SystemClock.elapsedRealtime()
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(destination)).apply {
                        setPackage(CHROME_PACKAGE)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (_: Exception) {
                    // Ignore failures when Chrome cannot handle the target URI.
                }
                return
            }
        }
    }

    companion object {
        private const val CHROME_PACKAGE = "com.android.chrome"
        private const val CHROME_URL_BAR_ID = "com.android.chrome:id/url_bar"
        private const val REDIRECT_COOLDOWN_MS = 2500L
    }
}
