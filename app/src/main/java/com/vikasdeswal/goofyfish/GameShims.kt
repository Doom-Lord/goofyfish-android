package com.vikasdeswal.goofyfish

import android.content.Context
import android.util.Log
import android.webkit.WebView
import androidx.annotation.RawRes
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/**
 * Per-game compatibility scripts, injected at document start so the upstream HTML stays untouched.
 * Each script also checks `location.pathname` itself, so it is harmless if another game loads in the same WebView.
 */
object GameShims {
    private const val TAG = "GameShims"

    private val shims: Map<String, Int> = mapOf(
        // Type Fight: on-screen keyboard support (see the comment at the top of the script).
        "typing" to R.raw.typing_keyboard,
    )

    fun install(context: Context, webView: WebView, slug: String) {
        @RawRes val res = shims[slug] ?: return
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            Log.w(TAG, "DOCUMENT_START_SCRIPT not supported; $slug runs without its shim")
            return
        }
        val script = context.resources.openRawResource(res).bufferedReader().use { it.readText() }
        WebViewCompat.addDocumentStartJavaScript(webView, script, setOf(GameActivity.ASSET_ORIGIN))
        Log.i(TAG, "Installed shim for $slug")
    }
}
