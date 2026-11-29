package com.keihix.app.byok

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent

/**
 * Chrome Custom Tabs を用いたキー発行ポータル起動とクリップボード読み取りヘルパー。
 */
object ByokBrowserLauncher {

    /**
     * Chrome Custom Tabs でキー発行ポータルを開く。
     * Custom Tabs に対応していない環境では通常のブラウザ Intent にフォールバックする。
     */
    fun openKeyPortal(
        context: Context,
        url: String,
        toolbarColorArgb: Int? = null
    ): Boolean {
        val uri = Uri.parse(url)
        return try {
            val builder = CustomTabsIntent.Builder()
            if (toolbarColorArgb != null) {
                val colorScheme = CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(toolbarColorArgb)
                    .build()
                builder.setDefaultColorSchemeParams(colorScheme)
            }
            val customTabsIntent = builder.build()
            if (context !is Activity) {
                customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            customTabsIntent.launchUrl(context, uri)
            true
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(fallbackIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * クリップボードの先頭テキストを安全に読み取る。
     */
    fun readClipboardText(context: Context): String? {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return null
            if (!clipboard.hasPrimaryClip()) return null
            val clip = clipboard.primaryClip ?: return null
            if (clip.itemCount <= 0) return null
            clip.getItemAt(0)?.coerceToText(context)?.toString()
        } catch (_: Exception) {
            null
        }
    }
}
