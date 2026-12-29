package com.vsa.studymode

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setStatusBarColor(android.graphics.Color.rgb(20, 21, 43))
        window.setNavigationBarColor(android.graphics.Color.rgb(20, 21, 43))
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        webView = WebView(this).apply {
            setBackgroundColor(android.graphics.Color.rgb(20, 21, 43))
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            addJavascriptInterface(AppBridge(this@MainActivity), "VsaNative")
        }
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    override fun onResume() {
        super.onResume()
        if (::webView.isInitialized) {
            webView.evaluateJavascript(
                "if(window.nativePermissionChanged){window.nativePermissionChanged();}",
                null
            )
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }

    private class AppBridge(private val activity: MainActivity) {
        @JavascriptInterface
        fun getLaunchableApps(): String {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = activity.packageManager.queryIntentActivities(intent, 0)
                .filter { it.activityInfo.packageName != activity.packageName }
                .distinctBy { it.activityInfo.packageName }
                .sortedBy { it.loadLabel(activity.packageManager).toString().lowercase() }
            return JSONArray().apply {
                apps.forEach { info ->
                    put(
                        JSONObject()
                            .put("name", info.loadLabel(activity.packageManager).toString())
                            .put("packageName", info.activityInfo.packageName)
                    )
                }
            }.toString()
        }

        @JavascriptInterface
        fun saveBlockedApps(json: String) {
            val array = JSONArray(json)
            val packages = (0 until array.length()).mapNotNull { array.optString(it, null) }
                .filter { it.isNotBlank() && it != activity.packageName }
                .toSet()
            prefs().edit().putStringSet(KEY_BLOCKED_APPS, packages).apply()
        }

        @JavascriptInterface
        fun saveShortcutsBlocking(shorts: Boolean, reels: Boolean) {
            prefs().edit()
                .putBoolean(KEY_BLOCK_SHORTS, shorts)
                .putBoolean(KEY_BLOCK_REELS, reels)
                .apply()
        }

        @JavascriptInterface
        fun setSessionActive(active: Boolean, strict: Boolean) {
            prefs().edit()
                .putBoolean(KEY_SESSION_ACTIVE, active)
                .putBoolean(KEY_STRICT, active && strict)
                .putInt(KEY_SESSION_PROCESS_ID, if (active) android.os.Process.myPid() else -1)
                .apply()
        }

        @JavascriptInterface
        fun openAccessibilitySettings() {
            activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        @JavascriptInterface
        fun isAccessibilityEnabled(): Boolean =
            AppBlockAccessibilityService.isEnabled(activity)

        private fun prefs() =
            activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    companion object {
        const val PREFS_NAME = "vsa_focus_settings"
        const val KEY_BLOCKED_APPS = "blocked_apps"
        const val KEY_BLOCK_SHORTS = "block_shorts"
        const val KEY_BLOCK_REELS = "block_reels"
        const val KEY_SESSION_ACTIVE = "session_active"
        const val KEY_STRICT = "strict_mode"
        const val KEY_SESSION_PROCESS_ID = "session_process_id"
    }
}
