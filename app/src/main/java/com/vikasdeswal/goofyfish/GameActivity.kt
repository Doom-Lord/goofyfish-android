package com.vikasdeswal.goofyfish

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.Toast
import android.webkit.ConsoleMessage
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader

/**
 * Hosts one game in a plain WebView, full-screen and immersive.
 *
 * Start it with `Intent(context, GameActivity::class.java).putExtra(EXTRA_SLUG, "chopping")`, or from adb via
 * MainActivity, which forwards its `slug` extra here:
 * `adb shell am start -n com.vikasdeswal.goofyfish/.MainActivity --es slug chopping`.
 */
class GameActivity : ComponentActivity() {

    private lateinit var webView: WebView

    /** Spinner over the (white) WebView until the game page has finished loading. */
    private var loading: View? = null

    /** A camera request from the page (Mirror) waiting for the Android permission dialog. */
    private var pendingCameraRequest: PermissionRequest? = null

    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val request = pendingCameraRequest ?: return@registerForActivityResult
        pendingCameraRequest = null
        if (granted) {
            request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
        } else {
            request.deny()
            // The game then offers "Play by touch". If the user ticked "don't ask again", Android won't show the
            // dialog any more, so say where to turn it back on.
            if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                Toast.makeText(this, R.string.camera_denied_hint, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val slug = intent.getStringExtra(EXTRA_SLUG)
        if (slug.isNullOrBlank() || !SLUG_PATTERN.matches(slug)) {
            Log.w(TAG, "Missing or invalid slug extra: $slug")
            finish()
            return
        }

        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Draw into the punch-hole area too; games paint their own background there.
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.decorView.setBackgroundColor(Color.WHITE)
        // Hardware volume keys change media volume (what Web Audio plays on) even before the first sound.
        volumeControlStream = AudioManager.STREAM_MUSIC
        requestHighestRefreshRate()

        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        webView = createWebView(this)
        GameShims.install(this, webView, slug)
        val spinner = ProgressBar(this).apply {
            isIndeterminate = true
            indeterminateTintList = ColorStateList.valueOf(LOADING_TINT)
        }
        loading = spinner
        setContentView(
            FrameLayout(this).apply {
                setBackgroundColor(Color.WHITE)
                addView(webView)
                addView(spinner, FrameLayout.LayoutParams(SPINNER_PX, SPINNER_PX, Gravity.CENTER))
            },
        )
        hideSystemBars()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            // DECISIONS.md: back returns to the launcher immediately.
            override fun handleOnBackPressed() = finish()
        })

        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(gameUrl(slug))
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(context: Context): WebView {
        val assetLoader = WebViewAssetLoader.Builder()
            .setDomain(WebViewAssetLoader.DEFAULT_DOMAIN)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()

        return WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(Color.WHITE)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
                textZoom = 100
            }
            webViewClient = GameWebViewClient(
                handlers = listOf(AssetLoaderHandler(assetLoader), OfflineInterceptor(context)),
                onLeaveGame = { finish() },
                onPageLoaded = ::hideLoading,
            )
            webChromeClient = GameChromeClient(
                onPermissionRequest = ::onWebPermissionRequest,
                onPermissionRequestCanceled = { if (pendingCameraRequest === it) pendingCameraRequest = null },
            )
        }
    }

    private fun hideLoading() {
        val view = loading ?: return
        loading = null
        view.animate().alpha(0f).setDuration(150).withEndAction { view.visibility = View.GONE }.start()
    }

    /** Fades the game out over the launcher (the open fade is passed by MainActivity's `openGame`). */
    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION") // overrideActivityTransition needs API 34; the S20 FE is API 33.
        overridePendingTransition(R.anim.hold, R.anim.game_fade_out)
    }

    /**
     * The page asked for a device resource. Only the camera (video capture, used by Mirror) from the app's own
     * asset origin is allowed, and only after the Android CAMERA permission is granted. Everything else is denied.
     */
    private fun onWebPermissionRequest(request: PermissionRequest) {
        val origin = request.origin
        val resources = request.resources.toSet()
        Log.i(TAG, "Web permission request from $origin: $resources")
        val fromApp = origin.scheme == "https" && origin.host == WebViewAssetLoader.DEFAULT_DOMAIN
        if (!fromApp || resources != setOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) {
            request.deny()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
            return
        }
        pendingCameraRequest?.deny()
        pendingCameraRequest = request
        cameraPermission.launch(Manifest.permission.CAMERA)
    }

    /**
     * Asks for the fastest display mode at the current resolution (120 Hz on the S20 FE when
     * Settings → Display → Motion smoothness is "Adaptive"; with "Standard" only 60 Hz exists).
     */
    private fun requestHighestRefreshRate() {
        @Suppress("DEPRECATION")
        val display = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay) ?: return
        val current = display.mode
        val best = display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: return
        Log.i(TAG, "Display mode ${best.modeId}: ${best.refreshRate} Hz (current ${current.refreshRate} Hz)")
        window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
    }

    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        if (::webView.isInitialized) {
            webView.onPause()
            webView.pauseTimers()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::webView.isInitialized) {
            webView.resumeTimers()
            webView.onResume()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::webView.isInitialized) webView.saveState(outState)
    }

    override fun onDestroy() {
        pendingCameraRequest?.deny()
        pendingCameraRequest = null
        if (::webView.isInitialized) {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SLUG = "slug"
        private const val TAG = "GameActivity"
        private val SLUG_PATTERN = Regex("[a-z0-9-]+")
        private const val LOADING_TINT = 0xFFF59E0B.toInt() // GoofyYellowDeep
        private val SPINNER_PX get() = (48 * android.content.res.Resources.getSystem().displayMetrics.density).toInt()
        const val ASSET_ORIGIN = "https://${WebViewAssetLoader.DEFAULT_DOMAIN}"

        fun gameUrl(slug: String) = "$ASSET_ORIGIN/assets/games/$slug.html"
    }
}

/**
 * Answers a WebView request, or returns null to let the next handler try. Phase 4 adds an
 * OfflineInterceptor here that serves bundled copies of external fonts and scripts.
 */
fun interface RequestHandler {
    fun handle(request: WebResourceRequest): WebResourceResponse?
}

/** Serves `https://appassets.androidplatform.net/assets/...` from the APK's assets. */
class AssetLoaderHandler(private val loader: WebViewAssetLoader) : RequestHandler {
    override fun handle(request: WebResourceRequest): WebResourceResponse? = loader.shouldInterceptRequest(request.url)
}

/**
 * Runs each request through [handlers] in order.
 *
 * Navigation rules: links to other games (`/assets/games/...`) stay in the WebView; any other link on the
 * app's own origin (the games' "← All games" link is `href="/"`) calls [onLeaveGame], which returns to the
 * launcher; links to other sites open in the external browser.
 */
class GameWebViewClient(
    private val handlers: List<RequestHandler>,
    private val onLeaveGame: () -> Unit,
    private val onPageLoaded: () -> Unit = {},
) : WebViewClient() {

    override fun onPageFinished(view: WebView, url: String) = onPageLoaded()

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        for (handler in handlers) {
            handler.handle(request)?.let { return it }
        }
        return null
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val url = request.url
        if (url.host == WebViewAssetLoader.DEFAULT_DOMAIN && url.scheme == "https") {
            if (url.path.orEmpty().startsWith("/assets/games/")) return false
            if (request.isForMainFrame) onLeaveGame()
            return true
        }
        try {
            view.context.startActivity(
                Intent(Intent.ACTION_VIEW, url.toString().toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: ActivityNotFoundException) {
            Log.w("GameWebViewClient", "No app to open $url", e)
        }
        return true
    }
}

/** Forwards the game's JS console to logcat under the tag `GoofyWeb`. */
open class ConsoleLoggingChromeClient : WebChromeClient() {
    override fun onConsoleMessage(message: ConsoleMessage): Boolean {
        val text = "${message.message()} (${message.sourceId().substringAfterLast('/')}:${message.lineNumber()})"
        when (message.messageLevel()) {
            ConsoleMessage.MessageLevel.ERROR -> Log.e(WEB_TAG, text)
            ConsoleMessage.MessageLevel.WARNING -> Log.w(WEB_TAG, text)
            ConsoleMessage.MessageLevel.DEBUG -> Log.d(WEB_TAG, text)
            ConsoleMessage.MessageLevel.TIP -> Log.v(WEB_TAG, text)
            else -> Log.i(WEB_TAG, text)
        }
        return true
    }

    private companion object {
        const val WEB_TAG = "GoofyWeb"
    }
}

/** Console logging plus camera/microphone permission requests, which go to the activity. */
class GameChromeClient(
    private val onPermissionRequest: (PermissionRequest) -> Unit,
    private val onPermissionRequestCanceled: (PermissionRequest) -> Unit,
) : ConsoleLoggingChromeClient() {
    override fun onPermissionRequest(request: PermissionRequest) = onPermissionRequest.invoke(request)
    override fun onPermissionRequestCanceled(request: PermissionRequest) = onPermissionRequestCanceled.invoke(request)
}
