package com.vikasdeswal.goofyfish

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityOptionsCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.vikasdeswal.goofyfish.ui.AboutScreen
import com.vikasdeswal.goofyfish.ui.GoofyTheme
import com.vikasdeswal.goofyfish.ui.LauncherScreen

/**
 * The launcher: a grid of every bundled game, plus an About screen.
 *
 * A `slug` string extra is forwarded to [GameActivity] (which is not exported), so adb can open a game:
 * `adb shell am start -S -n com.vikasdeswal.goofyfish/.MainActivity --es slug chopping`.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Shows the fish on the icon background while the app starts (Theme.GoofyFish.Starting); no extra delay.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) forwardSlug(intent)
        // The launcher is always light, so force dark status/nav bar icons even in system dark mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            GoofyTheme {
                var showAbout by rememberSaveable { mutableStateOf(false) }
                if (showAbout) {
                    BackHandler { showAbout = false }
                    AboutScreen(onBack = { showAbout = false })
                } else {
                    LauncherScreen(onPlay = { openGame(this, it.slug) }, onAbout = { showAbout = true })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        forwardSlug(intent)
    }

    private fun forwardSlug(intent: Intent) {
        val slug = intent.getStringExtra(GameActivity.EXTRA_SLUG) ?: return
        intent.removeExtra(GameActivity.EXTRA_SLUG)
        openGame(this, slug)
    }
}

/** Opens a game with a short fade (the close fade is in [GameActivity.finish]) and remembers it as last played. */
private fun openGame(context: Context, slug: String) {
    LauncherPrefs(context).lastPlayed = slug
    val fade = ActivityOptionsCompat.makeCustomAnimation(context, R.anim.game_fade_in, R.anim.hold)
    context.startActivity(Intent(context, GameActivity::class.java).putExtra(GameActivity.EXTRA_SLUG, slug), fade.toBundle())
}
