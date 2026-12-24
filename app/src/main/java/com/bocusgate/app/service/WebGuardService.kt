package com.bocusgate.app.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.bocusgate.app.data.GatePreferences
import com.bocusgate.app.data.PermissionHelper
import com.bocusgate.app.data.UsageTracker

class WebGuardService : AccessibilityService() {

    private lateinit var prefs: GatePreferences
    private lateinit var overlayManager: BlockOverlayManager
    private var suppressUntilMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = GatePreferences(this)
        overlayManager = BlockOverlayManager(this) {
            suppressUntilMs = System.currentTimeMillis() + ACTION_COOLDOWN_MS
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!::prefs.isInitialized || !::overlayManager.isInitialized) return
        val pkg = event?.packageName?.toString() ?: return

        val blockedDomains = prefs.blockedWebsites
        if (!prefs.isStrictLockActive || !prefs.isConfigured() || blockedDomains.isEmpty()) {
            overlayManager.hide()
            return
        }

        // Only inspect known browsers; hide our web overlay when user leaves browser
        if (!SUPPORTED_BROWSERS.contains(pkg)) {
            if (pkg != packageName) {
                overlayManager.hide()
            }
            return
        }

        if (!PermissionHelper.hasUsageAccess(this) || !PermissionHelper.hasOverlayPermission(this)) {
            overlayManager.hide()
            return
        }

        val studyMillis = UsageTracker.getTotalStudyMillisToday(this, prefs.studyPackages)
        if (studyMillis >= prefs.goalMillis) {
            overlayManager.hide()
            return
        }

        if (System.currentTimeMillis() < suppressUntilMs) return

        val root = rootInActiveWindow ?: return
        val urlText = extractBrowserUrl(root, pkg)
        if (urlText.isNullOrBlank()) return

        val matchedDomain = GatePreferences.matchesBlockedDomain(urlText, blockedDomains)
        if (matchedDomain != null) {
            overlayManager.showOrUpdate(
                targetLabel = matchedDomain,
                isWebsite = true,
                studyMillis = studyMillis,
                goalMillis = prefs.goalMillis,
                studyPackages = prefs.studyPackages
            )
        } else {
            overlayManager.hide()
        }
    }

    override fun onInterrupt() {
        if (::overlayManager.isInitialized) {
            overlayManager.hide()
        }
    }

    override fun onDestroy() {
        if (::overlayManager.isInitialized) {
            overlayManager.hide()
        }
        super.onDestroy()
    }

    private fun extractBrowserUrl(root: AccessibilityNodeInfo, browserPkg: String): String? {
        // 1. Try known URL bar view IDs for popular browsers
        val candidateIds = URL_BAR_IDS[browserPkg] ?: DEFAULT_URL_BAR_IDS
        for (viewId in candidateIds) {
            val nodes = try {
                root.findAccessibilityNodeInfosByViewId(viewId)
            } catch (_: Exception) {
                null
            }
            if (!nodes.isNullOrEmpty()) {
                for (node in nodes) {
                    val text = node.text?.toString()?.trim()
                    if (!text.isNullOrEmpty() && text.contains(".")) {
                        return text
                    }
                }
            }
        }

        // 2. Fallback: look for first EditText / address-like node in top area containing a dot
        return findUrlNodeRecursive(root, depth = 0)
    }

    private fun findUrlNodeRecursive(node: AccessibilityNodeInfo?, depth: Int): String? {
        if (node == null || depth > 7) return null
        val cls = node.className?.toString() ?: ""
        if (cls.contains("EditText", ignoreCase = true)) {
            val text = node.text?.toString()?.trim()
            if (!text.isNullOrEmpty() && text.contains(".") && !text.contains(" ")) {
                return text
            }
        }
        for (i in 0 until node.childCount) {
            val found = findUrlNodeRecursive(node.getChild(i), depth + 1)
            if (found != null) return found
        }
        return null
    }

    companion object {
        private const val ACTION_COOLDOWN_MS = 1800L

        private val SUPPORTED_BROWSERS = setOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.brave.browser",
            "com.microsoft.emmx",
            "org.mozilla.firefox",
            "org.mozilla.fenix",
            "com.opera.browser",
            "com.opera.mini.native",
            "com.sec.android.app.sbrowser",
            "com.heytap.browser",
            "com.coloros.browser",
            "com.duckduckgo.mobile.android",
            "com.kiwibrowser.browser",
            "com.vivaldi.browser"
        )

        private val DEFAULT_URL_BAR_IDS = listOf(
            "com.android.chrome:id/url_bar"
        )

        private val URL_BAR_IDS = mapOf(
            "com.android.chrome" to listOf("com.android.chrome:id/url_bar"),
            "com.chrome.beta" to listOf("com.chrome.beta:id/url_bar"),
            "com.chrome.dev" to listOf("com.chrome.dev:id/url_bar"),
            "com.brave.browser" to listOf("com.brave.browser:id/url_bar"),
            "com.microsoft.emmx" to listOf("com.microsoft.emmx:id/url_bar"),
            "com.kiwibrowser.browser" to listOf("com.kiwibrowser.browser:id/url_bar"),
            "com.vivaldi.browser" to listOf("com.vivaldi.browser:id/url_bar"),
            "org.mozilla.firefox" to listOf(
                "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
                "org.mozilla.firefox:id/toolbar_display_url"
            ),
            "org.mozilla.fenix" to listOf(
                "org.mozilla.fenix:id/mozac_browser_toolbar_url_view",
                "org.mozilla.fenix:id/toolbar_display_url"
            ),
            "com.opera.browser" to listOf("com.opera.browser:id/url_field"),
            "com.opera.mini.native" to listOf("com.opera.mini.native:id/url_field"),
            "com.sec.android.app.sbrowser" to listOf("com.sec.android.app.sbrowser:id/location_bar_edit_text"),
            "com.heytap.browser" to listOf(
                "com.heytap.browser:id/url_bar",
                "com.heytap.browser:id/search_box"
            ),
            "com.coloros.browser" to listOf(
                "com.coloros.browser:id/url_bar",
                "com.coloros.browser:id/search_box"
            ),
            "com.duckduckgo.mobile.android" to listOf("com.duckduckgo.mobile.android:id/omnibarTextInput")
        )
    }
}
