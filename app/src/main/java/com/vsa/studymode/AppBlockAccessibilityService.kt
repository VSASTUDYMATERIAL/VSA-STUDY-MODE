package com.vsa.studymode

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class AppBlockAccessibilityService : AccessibilityService() {
    private var blocker: View? = null
    private var blockedPackage: String? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (packageName == packageNameOfService()) return

        val prefs = getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val sessionIsCurrentProcess =
            prefs.getInt(MainActivity.KEY_SESSION_PROCESS_ID, -1) == android.os.Process.myPid()
        if (!prefs.getBoolean(MainActivity.KEY_SESSION_ACTIVE, false) || !sessionIsCurrentProcess) {
            removeBlocker()
            return
        }

        val blockedApps = prefs.getStringSet(MainActivity.KEY_BLOCKED_APPS, emptySet()).orEmpty()
        val wholeAppBlocked = packageName in blockedApps
        val shortOrReelBlocked =
            (packageName == YOUTUBE_PACKAGE && prefs.getBoolean(MainActivity.KEY_BLOCK_SHORTS, true) &&
                isShortsOrReels(rootInActiveWindow, "reel_player_page_container", "reel_player")) ||
                (packageName == INSTAGRAM_PACKAGE && prefs.getBoolean(MainActivity.KEY_BLOCK_REELS, true) &&
                    isShortsOrReels(rootInActiveWindow, "clips_viewer_view_pager", "clips_viewer"))

        if (wholeAppBlocked || shortOrReelBlocked) showBlocker(packageName)
        else removeBlocker()
    }

    override fun onInterrupt() = removeBlocker()

    override fun onDestroy() {
        removeBlocker()
        super.onDestroy()
    }

    private fun isShortsOrReels(
        root: AccessibilityNodeInfo?,
        firstIdPart: String,
        secondIdPart: String
    ): Boolean {
        if (root == null) return false
        val resourceIds = mutableListOf<String>()
        collectVisibleContent(root, resourceIds, 0)
        return resourceIds.any {
            it.contains(firstIdPart, ignoreCase = true) ||
                it.contains(secondIdPart, ignoreCase = true)
        }
    }

    private fun collectVisibleContent(
        node: AccessibilityNodeInfo,
        resourceIds: MutableList<String>,
        depth: Int
    ) {
        if (depth > 20 || !node.isVisibleToUser) return
        node.viewIdResourceName?.let(resourceIds::add)
        for (index in 0 until node.childCount) {
            node.getChild(index)?.let { collectVisibleContent(it, resourceIds, depth + 1) }
        }
    }

    private fun showBlocker(targetPackage: String) {
        if (blocker != null && blockedPackage == targetPackage) return
        removeBlocker()
        blockedPackage = targetPackage

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(40), dp(32), dp(40))
            setBackgroundColor(Color.rgb(20, 21, 43))
        }
        content.addView(TextView(this).apply {
            text = "VSA"
            textSize = 42f
            setTextColor(Color.rgb(245, 179, 1))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        content.addView(TextView(this).apply {
            text = "App blocked"
            textSize = 28f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(8))
        })
        content.addView(TextView(this).apply {
            text = "Focus session chal raha hai. Padhai par wapas aao!"
            textSize = 17f
            setTextColor(Color.rgb(196, 198, 238))
            gravity = Gravity.CENTER
        })
        val homeButton = Button(this).apply {
            text = "Home par jao"
            isAllCaps = false
            setOnClickListener {
                performGlobalAction(GLOBAL_ACTION_HOME)
                removeBlocker()
            }
        }
        val buttonParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(28) }
        content.addView(homeButton, buttonParams)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        layoutParams.gravity = Gravity.TOP or Gravity.START
        try {
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(content, layoutParams)
            blocker = content
        } catch (_: WindowManager.BadTokenException) {
            blockedPackage = null
        }
    }

    private fun removeBlocker() {
        blocker?.let {
            try {
                (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it)
            } catch (_: IllegalArgumentException) {
                // The system can remove accessibility overlays during service shutdown.
            }
        }
        blocker = null
        blockedPackage = null
    }

    private fun packageNameOfService() = ComponentName(this, javaClass).packageName
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val INSTAGRAM_PACKAGE = "com.instagram.android"

        fun isEnabled(context: Context): Boolean {
            val expected = ComponentName(context, AppBlockAccessibilityService::class.java)
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabled)
            return splitter.any { ComponentName.unflattenFromString(it) == expected }
        }
    }
}
