package com.vikasdeswal.goofyfish

import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.io.IOException

/**
 * Serves bundled copies (`assets/vendor/`, filled by `scripts/fetch-vendor.sh`) of the games' external
 * fonts and scripts, so every game works in airplane mode without touching the upstream HTML.
 *
 * Requests to the app's own origin are left to the next handler. Any other external request that isn't
 * in the table below is logged at WARN under `GoofyWeb` (so new upstream dependencies show up in logcat)
 * and let through to the network. Mirror's MediaPipe downloads rely on that until Phase 5.
 */
class OfflineInterceptor(context: Context) : RequestHandler {

    private val assets = context.applicationContext.assets

    private class Rule(val matches: (Uri, String) -> Boolean, val assetPath: String?, val mimeType: String)

    private val rules = listOf(
        // <link href="https://fonts.googleapis.com/css2?family=Balsamiq+Sans:wght@400&display=swap">
        Rule(
            matches = { uri, url ->
                uri.host == "fonts.googleapis.com" && uri.path == "/css2" &&
                    (url.contains("family=Balsamiq+Sans") || url.contains("family=Balsamiq%20Sans"))
            },
            assetPath = "vendor/fonts/balsamiq-sans.css",
            mimeType = "text/css",
        ),
        // Font files: the local CSS points at the bundled woff2, so these shouldn't be requested any more.
        Rule(
            matches = { uri, _ -> uri.host == "fonts.gstatic.com" },
            assetPath = null,
            mimeType = "font/woff2",
        ),
        // Knockdown: <script src="https://cdn.jsdelivr.net/npm/planck@1.0.6/dist/planck.min.js">
        Rule(
            matches = { uri, _ -> uri.host == "cdn.jsdelivr.net" && uri.path == "/npm/planck@1.0.6/dist/planck.min.js" },
            assetPath = "vendor/planck/planck.min.js",
            mimeType = "application/javascript",
        ),
    )

    override fun handle(request: WebResourceRequest): WebResourceResponse? {
        val uri = request.url
        if (uri.scheme != "https" && uri.scheme != "http") return null
        if (uri.host == ASSET_HOST) return null

        val url = uri.toString()
        val rule = rules.firstOrNull { it.matches(uri, url) }
        if (rule == null) {
            Log.w(WEB_TAG, "External request passed through to the network: $url")
            return null
        }
        if (rule.assetPath == null) {
            Log.w(WEB_TAG, "Unexpected request answered with 204: $url")
            return WebResourceResponse(rule.mimeType, null, 204, "No Content", CORS_HEADERS, ByteArrayInputStream(ByteArray(0)))
        }
        return try {
            val stream = assets.open(rule.assetPath)
            Log.d(TAG, "Served $url from assets/${rule.assetPath}")
            WebResourceResponse(rule.mimeType, "utf-8", 200, "OK", CORS_HEADERS, stream)
        } catch (e: IOException) {
            Log.e(TAG, "Bundled asset missing for $url (assets/${rule.assetPath}); run scripts/fetch-vendor.sh", e)
            null
        }
    }

    private companion object {
        const val TAG = "OfflineInterceptor"
        const val WEB_TAG = "GoofyWeb"
        const val ASSET_HOST = "appassets.androidplatform.net"
        val CORS_HEADERS = mapOf(
            "Access-Control-Allow-Origin" to "*",
            "Cache-Control" to "max-age=31536000",
        )
    }
}
